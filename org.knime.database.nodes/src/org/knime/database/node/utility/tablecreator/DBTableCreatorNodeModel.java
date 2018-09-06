package org.knime.database.node.utility.tablecreator;

import java.util.List;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.knime.base.node.io.database.DBNodeModel;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.BufferedDataTable;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.database.agent.ddl.DBStructureManipulator;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBUniqueConstraint;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.node.utility.tablecreator.util.DBTableCreatorConfiguration;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.port.DBSessionPortObjectSpec;
import org.knime.database.session.DBSession;

/**
 * This is the model implementation of DBTableCreator.
 *
 * @author Mor Kalla
 */
public class DBTableCreatorNodeModel extends DBNodeModel {

    private static final String FLOW_VARIABLE_SCHEMA = "schema";

    private static final String FLOW_VARIABLE_TABLE_NAME = "tableName";

    private final DBTableCreatorConfiguration m_config = new DBTableCreatorConfiguration();

    /**
     * Constructor for DBTableCreatorNodeModel.
     */
    protected DBTableCreatorNodeModel() {
        super(new PortType[]{DBSessionPortObject.TYPE, BufferedDataTable.TYPE_OPTIONAL},
            new PortType[]{DBSessionPortObject.TYPE});
    }

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {
        if (inSpecs[0] == null || !(inSpecs[0] instanceof DBSessionPortObjectSpec)) {
            throw new InvalidSettingsException("No valid database connection available.");
        }

        final DBSessionPortObjectSpec dbSpec = (DBSessionPortObjectSpec)inSpecs[0];
        final DBSession session = dbSpec.getDBSession();
        final DBStructureManipulator structureManipulator = session.getAgent(DBStructureManipulator.class);

        m_config.setDBCreateTableTypeMapping(structureManipulator.getDBCreateTableTypeMapping());
        final Optional<String> columnChangeMessage = m_config.updateSQLTypes();

        columnChangeMessage.ifPresent(this::setWarningMessage);

        m_config.setTableSpec((DataTableSpec)inSpecs[1]);
        final boolean isColumnsEmpty = m_config.getColumns().isEmpty();

        if (m_config.getTableSpec() != null && (m_config.useDynamicSettings() || isColumnsEmpty)) {
            m_config.loadColumnSettingsFromTableSpec(m_config.getTableSpec());
            m_config.updateKeysWithDynamicSettings();
            m_config.getUseDynamicSettingsModel().setBooleanValue(true);
        }

        if (StringUtils.isBlank(m_config.getTableName())) {
            throw new InvalidSettingsException("Table name is empty.");
        }

        if (m_config.getTableSpec() == null && m_config.useDynamicSettings()) {
            throw new InvalidSettingsException("Dynamic settings enabled but no input table available.");
        }

        if (isColumnsEmpty) {
            throw new InvalidSettingsException("At least one column must be defined.");
        }

        final DefaultDBTable tableName = new DefaultDBTable(m_config.getTableName(), m_config.getSchema());

        pushFlowVariables(tableName.getSchemaName(), tableName.getName());
        return new PortObjectSpec[]{inSpecs[0]};
    }

    @Override
    protected PortObject[] execute(final PortObject[] inData, final ExecutionContext exec) throws Exception {

        exec.setMessage("Creating table");
        final DBSessionPortObject dbSpec = (DBSessionPortObject)inData[0];

        final DBSession session = dbSpec.getDBSession();
        final DBStructureManipulator structureManipulator = session.getAgent(DBStructureManipulator.class);

        final DBColumn[] columns = m_config.getColumns().toArray(new DBColumn[0]);
        final List<DBUniqueConstraint> keys = m_config.getKeys();
        final DBUniqueConstraint[] uniqueConstraints = keys.toArray(new DBUniqueConstraint[0]);

        final DefaultDBTable tableName = new DefaultDBTable(m_config.getTableName(), m_config.getSchema());

        final CreateTableParameters tableParameters = CreateTableParameters
            .builder(tableName, columns, uniqueConstraints).withIfNotExists(!m_config.failIfTableExists())
            .withAdditionalSQLStatement(m_config.getAdditionalOptions()).withTemporary(m_config.isTempTable()).build();

        structureManipulator.createTable(exec, tableParameters);
        pushFlowVariables(tableName.getSchemaName(), tableName.getName());
        return new PortObject[]{dbSpec};
    }

    @Override
    protected void saveSettingsTo(final NodeSettingsWO settings) {
        m_config.saveSettingsForModel(settings);
    }

    @Override
    protected void loadValidatedSettingsFrom(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_config.loadSettingsForModel(settings);
    }

    @Override
    protected void validateSettings(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_config.validateSettings(settings);
    }

    @Override
    protected void reset() {
        // nothing to reset
    }

    private void pushFlowVariables(final String schema, final String tableName) {
        pushFlowVariableString(FLOW_VARIABLE_SCHEMA, schema);
        pushFlowVariableString(FLOW_VARIABLE_TABLE_NAME, tableName);
    }

}
