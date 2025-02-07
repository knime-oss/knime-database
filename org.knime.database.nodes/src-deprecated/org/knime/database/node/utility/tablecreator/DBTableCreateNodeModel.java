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

import java.sql.SQLType;
import java.util.List;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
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
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBUniqueConstraint;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.node.DBNodeModel;
import org.knime.database.node.util.DBNodeModelHelper;
import org.knime.database.node.utility.tablecreator.util.DBTableCreatorConfiguration;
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
public class DBTableCreateNodeModel extends DBNodeModel {

    /**No column specified error message.*/
    public static final String MSG_NO_COLUMN = "At least one column must be defined.";

    /**No table error message.*/
    public static final String MSG_EMPTY_TABLE = "Table name is empty.";

    private static final String FLOW_VARIABLE_SCHEMA = "schema";

    private static final String FLOW_VARIABLE_TABLE_NAME = "tableName";

    private final DBTableCreatorConfiguration m_config = new DBTableCreatorConfiguration();

    /**
     * Constructor for DBTableCreateNodeModel.
     */
    protected DBTableCreateNodeModel() {
        super(new PortType[]{DBSessionPortObject.TYPE, BufferedDataTable.TYPE_OPTIONAL},
            new PortType[]{DBSessionPortObject.TYPE});
    }

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {

        final DBSessionPortObjectSpec sessionSpec = DBNodeModelHelper.asDBSessionPortObjectSpec(inSpecs[0]);

        final DBTypeMappingService<?, ?> mappingService =
                DBTypeMappingRegistry.getInstance().getDBTypeMappingService(sessionSpec.getDBSession().getDBType());
        final DataTypeMappingConfiguration<SQLType> knimeToExternal = sessionSpec
                .getKnimeToExternalTypeMapping().resolve(mappingService, DataTypeMappingDirection.KNIME_TO_EXTERNAL);
        m_config.setDBTypeMappingInfo(mappingService, knimeToExternal);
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
            throw new InvalidSettingsException(MSG_EMPTY_TABLE);
        }

        if (m_config.getTableSpec() == null && m_config.useDynamicSettings()) {
            throw new InvalidSettingsException("Dynamic settings enabled but no input table available.");
        }

        if (isColumnsEmpty) {
            throw new InvalidSettingsException(MSG_NO_COLUMN);
        }

        final DefaultDBTable tableName = new DefaultDBTable(m_config.getTableName(), m_config.getSchema());

        pushFlowVariables(tableName.getSchema(), tableName.getName());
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
        pushFlowVariables(tableName.getSchema(), tableName.getName());
        return new PortObject[]{dbSpec};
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

    private void pushFlowVariables(final Optional<String> schema, final String tableName) {
        pushFlowVariableString(FLOW_VARIABLE_SCHEMA, schema.orElse(""));
        pushFlowVariableString(FLOW_VARIABLE_TABLE_NAME, tableName);
    }

}
