package org.knime.database.node.tablecreator;

import org.apache.commons.lang3.StringUtils;
import org.knime.base.node.io.database.DBNodeModel;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.BufferedDataTable;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.database.api.DBSession;
import org.knime.database.api.DBStatementGenerator;
import org.knime.database.api.KNIMEDBProperties;
import org.knime.database.api.impl.DBTableName;
import org.knime.database.node.tablecreator.util.DBTableCreatorConfiguration;
import org.knime.database.node.tablecreator.util.TypeConverterUtil;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.port.DBSessionPortObjectSpec;
import org.knime.database.structure.CreateTableParameters;
import org.knime.database.structure.DBColumn;
import org.knime.database.structure.DBKey;
import org.knime.database.structure.DBStructureManipulator;
import org.knime.database.structure.DBTableStatmentCreator;
import org.knime.database.types.registry.DBTypeConverterRegistry;

/**
 * This is the model implementation of DBTableCreator.
 *
 * @author Budi Yanto, KNIME.com
 */
public class DBTableCreatorNodeModel extends DBNodeModel {

    private static final String FLOW_VARIABLE_SCHEMA = "schema";

    private static final String FLOW_VARIABLE_TABLE_NAME = "tableName";

    private final DBTableCreatorConfiguration m_config = new DBTableCreatorConfiguration();

    /**
     * Constructor for the node model.
     */
    protected DBTableCreatorNodeModel() {
        super(new PortType[]{DBSessionPortObject.TYPE, BufferedDataTable.TYPE_OPTIONAL},
            new PortType[]{DBSessionPortObject.TYPE});
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {
        if (inSpecs[0] == null && !(inSpecs[0] instanceof DBSessionPortObjectSpec)) {
            throw new InvalidSettingsException("No valid database connection available.");
        }

        final DBSessionPortObjectSpec dbSpec = (DBSessionPortObjectSpec)inSpecs[0];

        DBSession dbSession = dbSpec.getDBSession();
        final KNIMEDBProperties knimeDBProperties = dbSession.getKNIMEDBProperties();
        final DBTypeConverterRegistry dbTypeConverterRegistry = dbSession.getTypeConverterRegistry();

        final TypeConverterUtil typeConverterUtil =
            new TypeConverterUtil(dbTypeConverterRegistry, knimeDBProperties, dbSession.getDBType().getName());

        m_config.updateTypeConverter(typeConverterUtil);
        m_config.setTableSpec((DataTableSpec)inSpecs[1]);
        final boolean isColumnsEmpty = m_config.getColumns().isEmpty();

        if (m_config.getTableSpec() != null && (m_config.useDynamicSettings() || isColumnsEmpty)) {
            m_config.loadColumnSettingsFromTableSpec(m_config.getTableSpec());
            m_config.updateKeysWithDynamicSettings();
        }

        if (m_config.getTableSpec() == null && m_config.useDynamicSettings()) {
            throw new InvalidSettingsException("Dynamic settings enabled but no input table available.");
        }

        if (isColumnsEmpty) {
            throw new InvalidSettingsException("At least one column must be defined.");
        }

        final DBColumn[] columns = m_config.getColumns().stream().toArray(DBColumn[]::new);
        final DBKey[] keys = m_config.getKeys().stream().toArray(DBKey[]::new);

        DBTableName tableName = new DBTableName(getTableName(), m_config.getSchema());

        CreateTableParameters tableParameters = CreateTableParameters.builder(tableName, columns, keys)
            .withIfNotExists(m_config.ifNotExists()).withAdditionalSQLStatement(m_config.getAdditionalOptions())
            .withTemporary(m_config.isTempTable()).build();

        DBStatementGenerator dbStatementGenerator = dbSession.getDBStatmentGenerator();
        DBTableStatmentCreator dbTableStatmentCreator = dbStatementGenerator.getDBTableStatmentCreator();
        dbTableStatmentCreator.getCreateTableStatment(tableParameters);

        try {
            dbTableStatmentCreator.getCreateTableStatment(tableParameters);
        } catch (Exception e) {
            throw new InvalidSettingsException(e.getMessage());
        }

        pushFlowVariables(tableName.getSchemaName(), tableName.getName());
        return new PortObjectSpec[]{inSpecs[0]};
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected PortObject[] execute(final PortObject[] inData, final ExecutionContext exec) throws Exception {

        exec.setMessage("Creating table");
        final DBSessionPortObject dbSpec = (DBSessionPortObject)inData[0];

        DBSession dbSession = dbSpec.getDBSession();
        final DBStructureManipulator structureManipulator = dbSession.getDBStructureManipulator();

        final DBColumn[] columns = m_config.getColumns().stream().toArray(DBColumn[]::new);
        final DBKey[] keys = m_config.getKeys().stream().toArray(DBKey[]::new);

        DBTableName tableName = new DBTableName(getTableName(), m_config.getSchema());

        CreateTableParameters tableParameters = CreateTableParameters.builder(tableName, columns, keys)
            .withIfNotExists(m_config.ifNotExists()).withAdditionalSQLStatement(m_config.getAdditionalOptions())
            .withTemporary(m_config.isTempTable()).build();

        structureManipulator.createTable(new ExecutionMonitor(), tableParameters);
        pushFlowVariables(tableName.getSchemaName(), tableName.getName());
        return new PortObject[]{dbSpec};
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void saveSettingsTo(final NodeSettingsWO settings) {
        m_config.saveSettingsForModel(settings);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void loadValidatedSettingsFrom(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_config.loadSettingsForModel(settings);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void validateSettings(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_config.validateSettings(settings);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void reset() {
        // nothing to reset
    }

    /**
     * Push the schema and table name flow variables
     *
     * @param schema the schema to push
     * @param tableName the table name to push
     */
    private void pushFlowVariables(final String schema, final String tableName) {
        pushFlowVariableString(FLOW_VARIABLE_SCHEMA, schema);
        pushFlowVariableString(FLOW_VARIABLE_TABLE_NAME, tableName);
    }

    private String getTableName() {
        return (StringUtils.isBlank(m_config.getTableName())) ? DBTableCreatorConfiguration.DEF_TABLE_NAME
            : m_config.getTableName();
    }
}
