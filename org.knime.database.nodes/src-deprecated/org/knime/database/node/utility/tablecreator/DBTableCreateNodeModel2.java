/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME AG, Zurich, Switzerland
 *  Website: http://www.knime.com; Email: contact@knime.com
 *
 *  This program is free software; you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License, Version 3, as
 *  published by the Free Software Foundation.
 *
 *  This program is distributed in the hope that it will be useful, but
 *  WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with this program; if not, see <http://www.gnu.org/licenses>.
 *
 *  Additional permission under GNU GPL version 3 section 7:
 *
 *  KNIME interoperates with ECLIPSE solely via ECLIPSE's plug-in APIs.
 *  Hence, KNIME and ECLIPSE are both independent programs and are not
 *  derived from each other. Should, however, the interpretation of the
 *  GNU GPL Version 3 ("License") under any applicable laws result in
 *  KNIME and ECLIPSE being a combined program, KNIME AG herewith grants
 *  you the additional permission to use and propagate KNIME together with
 *  ECLIPSE with only the license terms in place for ECLIPSE applying to
 *  ECLIPSE and the GNU GPL Version 3 applying for KNIME, provided the
 *  license terms of ECLIPSE themselves allow for the respective use and
 *  propagation of ECLIPSE together with KNIME.
 *
 *  Additional permission relating to nodes for KNIME that extend the Node
 *  Extension (and in particular that are based on subclasses of NodeModel,
 *  NodeDialog, and NodeView) and that only interoperate with KNIME through
 *  standard APIs ("Nodes"):
 *  Nodes are deemed to be separate and independent programs and to not be
 *  covered works.  Notwithstanding anything to the contrary in the
 *  License, the License does not apply to Nodes, you are not required to
 *  license Nodes under the License, and you are granted a license to
 *  prepare and propagate Nodes, in each case even if such Nodes are
 *  propagated with or for interoperation with KNIME.  The owner of a Node
 *  may freely choose the license terms applicable to such Node, including
 *  when such Node is propagated with or for interoperation with KNIME.
 * ---------------------------------------------------------------------
 */

package org.knime.database.node.utility.tablecreator;

import static org.knime.database.node.utility.tablecreator.util.DBTableCreatorExistingTableOption.IGNORE;

import java.sql.SQLType;
import java.util.List;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.context.NodeCreationConfiguration;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.database.agent.ddl.DBStructureManipulator;
import org.knime.database.agent.ddl.DropTableParameters;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBUniqueConstraint;
import org.knime.database.model.DBTable;
import org.knime.database.node.DBNodeModel;
import org.knime.database.node.util.DBNodeModelHelper;
import org.knime.database.node.utility.tablecreator.util.DBTableCreatorConfiguration2;
import org.knime.database.node.utility.tablecreator.util.DBTableCreatorExistingTableOption;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBPortObject;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.port.DBSessionPortObjectSpec;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;

/**
 * This is the model implementation of DBTableCreator.
 *
 * @author Mor Kalla
 */
@Deprecated
public class DBTableCreateNodeModel2 extends DBNodeModel {

    /**No column specified error message.*/
    public static final String MSG_NO_COLUMN = "At least one column must be defined.";

    /**No table error message.*/
    public static final String MSG_EMPTY_TABLE = "Table name is empty.";

    private final DBTableCreatorConfiguration2 m_config = new DBTableCreatorConfiguration2();

    private final boolean m_returnData;

    /**
     * Constructor for DBTableCreateNodeModel.
     * @param creationConfig the {@link NodeCreationConfiguration}
     */
    DBTableCreateNodeModel2(final NodeCreationConfiguration creationConfig) {
        super(creationConfig.getPortConfig().orElseThrow(IllegalStateException::new).getInputPorts(),
            creationConfig.getPortConfig().orElseThrow(IllegalStateException::new).getOutputPorts());
        final PortType[] outputPortTypes =
            creationConfig.getPortConfig().orElseThrow(IllegalStateException::new).getOutputPorts();

        final PortType dbOutputType;
        if (outputPortTypes.length == 1) {
            dbOutputType = outputPortTypes[0];
        } else {
            dbOutputType = outputPortTypes[1];
        }
        m_returnData = (DBDataPortObject.TYPE.equals(dbOutputType));
    }

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {
        //table spec could be missing due to dynamic input port
        final DataTableSpec tableSpec;
        final int dbPortIdx;
        if (inSpecs.length == 1) {
            tableSpec = null;
            dbPortIdx = 0;
        } else {
            tableSpec = (DataTableSpec)inSpecs[0];
            dbPortIdx = 1;
        }
        final DBPortObject dbPortObject = DBNodeModelHelper.asDBPortObject(inSpecs[dbPortIdx]);
        final DBTypeMappingService<?, ?> mappingService =
                DBTypeMappingRegistry.getInstance().getDBTypeMappingService(dbPortObject.getDBSession().getDBType());
        final DataTypeMappingConfiguration<SQLType> knimeToExternal = dbPortObject
                .getKnimeToExternalTypeMapping().resolve(mappingService, DataTypeMappingDirection.KNIME_TO_EXTERNAL);
        m_config.setDBTypeMappingInfo(mappingService, knimeToExternal);
        final Optional<String> columnChangeMessage = m_config.updateSQLTypes();

        columnChangeMessage.ifPresent(this::setWarningMessage);
        m_config.setTableSpec(tableSpec);
        final boolean isColumnsEmpty = m_config.getColumns().isEmpty();

        if (m_config.getTableSpec() != null && (m_config.useDynamicSettings() || isColumnsEmpty)) {
            m_config.loadColumnSettingsFromTableSpec(m_config.getTableSpec());
            m_config.updateKeysWithDynamicSettings();
            m_config.getUseDynamicSettingsModel().setBooleanValue(true);
        }

        final DBTable dbTable = m_config.getSelectedTable();
        if (StringUtils.isBlank(dbTable.getName())) {
            throw new InvalidSettingsException(MSG_EMPTY_TABLE);
        }

        if (m_config.getTableSpec() == null && m_config.useDynamicSettings()) {
            throw new InvalidSettingsException("Dynamic settings enabled but no input table available.");
        }

        if (isColumnsEmpty) {
            throw new InvalidSettingsException(MSG_NO_COLUMN);
        }

        //Output
        final PortObjectSpec result = m_returnData ? null : new DBSessionPortObjectSpec(dbPortObject);
        if (tableSpec != null) {
            return new PortObjectSpec[]{tableSpec, result};
        }
        return new PortObjectSpec[]{result};
    }

    @Override
    protected PortObject[] execute(final PortObject[] inData, final ExecutionContext exec) throws Exception {

        final int dbPortIdx = inData.length == 1 ? 0 : 1;

        exec.setMessage("Creating table");
        final DBPortObject dbPortObject = (DBPortObject)inData[dbPortIdx];

        final DBSession session = dbPortObject.getDBSession();
        final DBStructureManipulator structureManipulator = session.getAgent(DBStructureManipulator.class);

        final DBColumn[] columns = m_config.getColumns().toArray(new DBColumn[0]);
        final List<DBUniqueConstraint> keys = m_config.getKeys();
        final DBUniqueConstraint[] uniqueConstraints = keys.toArray(new DBUniqueConstraint[0]);

        final DBTable dbTable = m_config.getSelectedTable();

        final DBTableCreatorExistingTableOption ifTableExists = m_config.getIfTableExistsOption();

        if (DBTableCreatorExistingTableOption.REPLACE.equals(ifTableExists)) {
            //drop cascade and do not fail if it does not exist
            final DropTableParameters parameters = new DropTableParameters(dbTable, true, false);
            structureManipulator.dropTable(exec, parameters);
        }
        final CreateTableParameters tableParameters = CreateTableParameters
            .builder(dbTable, columns, uniqueConstraints).withIfNotExists(IGNORE.equals(ifTableExists))
            .withAdditionalSQLStatement(m_config.getAdditionalOptions()).withTemporary(m_config.isTempTable()).build();

        structureManipulator.createTable(exec, tableParameters);
        //Output
        final PortObject result = m_returnData ? new DBDataPortObject(dbPortObject,
            session.getAgent(DBMetadataReader.class).getDBDataObject(exec, dbTable,
                dbPortObject.getExternalToKnimeTypeMapping().resolve(
                    DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType()),
                    DataTypeMappingDirection.EXTERNAL_TO_KNIME)))
            : new DBSessionPortObject(dbPortObject);

        if (inData.length == 2) {
            return new PortObject[]{inData[0], result};
        }
        return new PortObject[]{result};
    }

    @Override
    protected void saveSettingsToInternal(final NodeSettingsWO settings) {
        m_config.saveSettingsForModel(settings);
    }

    @Override
    protected void loadValidatedSettingsFromInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_config.loadSettingsForModel(settings);
    }

    @Override
    protected void validateSettingsInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_config.validateSettings(settings);
    }
}
