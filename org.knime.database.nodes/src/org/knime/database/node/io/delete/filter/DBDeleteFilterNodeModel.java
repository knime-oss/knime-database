/*
 * ------------------------------------------------------------------------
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
 * ------------------------------------------------------------------------
 */

package org.knime.database.node.io.delete.filter;

import java.sql.SQLException;
import java.sql.SQLType;

import org.apache.commons.lang3.StringUtils;
import org.knime.base.data.filter.row.dialog.component.DefaultGroupTypes;
import org.knime.base.data.filter.row.dialog.model.GroupType;
import org.knime.base.data.filter.row.dialog.model.Node;
import org.knime.core.data.DataCell;
import org.knime.core.data.DataColumnSpecCreator;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.data.RowKey;
import org.knime.core.data.def.DefaultRow;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.BufferedDataContainer;
import org.knime.core.node.BufferedDataTable;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.context.NodeCreationConfiguration;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.database.DBDataObject;
import org.knime.database.SQLQuery;
import org.knime.database.agent.deletefilter.DBDeleteFilter;
import org.knime.database.agent.deletefilter.DBDeleteFilterResult;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.agent.rowfilter.registry.DBOperatorRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.dialect.DBSQLDialect.DataManipulationLanguage;
import org.knime.database.model.DBTable;
import org.knime.database.node.DBNodeModel;
import org.knime.database.node.util.ConfigureExecutionMonitor;
import org.knime.database.node.util.DBNodeModelHelper;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.port.DBPortObject;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.port.DBSessionPortObjectSpec;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;

/**
 * Node model class for Database Delete Filter node.
 *
 * @author Zkriya Rakhimberdiyev
 */
public class DBDeleteFilterNodeModel extends DBNodeModel {

    /**
     * Configuration key for conditions.
     */
    static final String CFG_CONDITIONS = "conditions";

    private static final String MSG_NO_TABLE_SELECTED = "Please enter a valid table name.";

    private static final String MSG_FILTERS_NOT_SPECIFIED =
        "No filters specified. Deleting all rows from the selected database table!";

    /**
     * Available {@link GroupType}s for the database Row Filter.
     */
    static final GroupType[] GROUP_TYPES = new GroupType[]{DefaultGroupTypes.AND, DefaultGroupTypes.OR};

    private final DBDeleteFilterConfig m_config = new DBDeleteFilterConfig(CFG_CONDITIONS, GROUP_TYPES);

    private final boolean m_returnData;

    private DBDataPortObjectSpec m_dataSpec;

    /**
     * Constructs a {@link DBDeleteFilterNodeModel} object.
     *
     * @param creationConfig {@link NodeCreationConfiguration}
     */
    public DBDeleteFilterNodeModel(final NodeCreationConfiguration creationConfig) {
        super(creationConfig.getPortConfig().orElseThrow(IllegalStateException::new).getInputPorts(),
            creationConfig.getPortConfig().orElseThrow(IllegalStateException::new).getOutputPorts());

        final PortType[] outputPortTypes =
            creationConfig.getPortConfig().orElseThrow(IllegalStateException::new).getOutputPorts();
        m_returnData = (DBDataPortObject.TYPE.equals(outputPortTypes[1]));
    }

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {

        final DBPortObject dbPortObject = DBNodeModelHelper.asDBPortObject(inSpecs[0]);
        final DBSession session = dbPortObject.getDBSession();
        final ConfigureExecutionMonitor exec = new ConfigureExecutionMonitor(session);

        if (StringUtils.isBlank(m_config.getTableModel().getTable())) {
            throw new InvalidSettingsException(MSG_NO_TABLE_SELECTED);
        }
        m_config.setTypeModel(session.getDBType());
        if (m_config.getRowFilterModel().getRoot() == null) {
            setWarningMessage(MSG_FILTERS_NOT_SPECIFIED);
        }

        final DBTypeMappingService<?, ?> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());

        m_dataSpec =
            DBDataPortObjectSpec
                .create(exec, dbPortObject,
                    () -> createDbDataObject(exec, session, dbPortObject.getExternalToKnimeTypeMapping()
                        .resolve(mappingService, DataTypeMappingDirection.EXTERNAL_TO_KNIME),
                        m_config.getTableModel().toDBTable()));
        if (m_dataSpec == null) {
            return null;
        }
        final DataTableSpec dataTableSpec = m_dataSpec.getDataTableSpec();
        m_config.getRowFilterModel().validate(dataTableSpec, DBOperatorRegistry.getInstance(session.getDBType()));

        //Output
        final DataTableSpec dataStatusSpec = createStatusAndErrorTableSpec();
        final PortObjectSpec portSpec = m_returnData ? m_dataSpec : new DBSessionPortObjectSpec(dbPortObject);

        return new PortObjectSpec[]{dataStatusSpec, portSpec};
    }

    private static DBDataObject createDbDataObject(final ExecutionMonitor exec, final DBSession session,
        final DataTypeMappingConfiguration<SQLType> externalToKnime, final DBTable table)
        throws CanceledExecutionException, InvalidSettingsException, SQLException {

        final DataManipulationLanguage dialect = session.getDialect().dataManipulation();
        final SQLQuery query = dialect.createSelectStatement(table);

        return session.getAgent(DBMetadataReader.class).getDBDataObject(exec, query, externalToKnime);
    }

    @Override
    protected PortObject[] execute(final PortObject[] inData, final ExecutionContext exec)
        throws InvalidSettingsException, CanceledExecutionException, SQLException {
        exec.setMessage("Retrieving metadata from database");

        final DBPortObject dbPortObject = (DBPortObject)inData[0];
        final DBSession session = dbPortObject.getDBSession();
        final DBTable table = m_config.getTableModel().toDBTable();

        final Node root = m_config.getRowFilterModel().getRoot();
        final DBDeleteFilterResult deleteFilterResult = executeDeleteFilter(session, exec, table, root);

        final DBTypeMappingService<?, ?> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());

        final DBDataObject data = m_dataSpec != null ? m_dataSpec.getData()
            : createDbDataObject(exec, session, dbPortObject.getExternalToKnimeTypeMapping().resolve(mappingService,
                DataTypeMappingDirection.EXTERNAL_TO_KNIME), table);

        //Output
        final PortObject portObject =
            m_returnData ? new DBDataPortObject(dbPortObject, data) : new DBSessionPortObject(dbPortObject);

        return new PortObject[]{statusDataTable(exec, deleteFilterResult), portObject};
    }

    private static DBDeleteFilterResult executeDeleteFilter(final DBSession session, final ExecutionContext exec,
        final DBTable table, final Node root) throws InvalidSettingsException, CanceledExecutionException {
        return session.getAgent(DBDeleteFilter.class).executeDelete(exec, table, root,
            DBOperatorRegistry.getInstance(session.getDBType()));
    }

    private static DataTableSpec createStatusAndErrorTableSpec() {
        return new DataTableSpec(new DataColumnSpecCreator("DeleteStatus", IntCell.TYPE).createSpec(),
            new DataColumnSpecCreator("DeleteError", StringCell.TYPE).createSpec());
    }

    private static BufferedDataTable statusDataTable(final ExecutionContext exec, final DBDeleteFilterResult result) {
        final BufferedDataContainer container = exec.createDataContainer(createStatusAndErrorTableSpec());

        final DataCell statusCell = new IntCell(result.getNoOfRowsAffected());
        final DataCell errorCell =
            result.getWarning() != null ? new StringCell(result.getWarning()) : DataType.getMissingCell();

        final DataRow row = new DefaultRow(RowKey.createRowKey(0L), statusCell, errorCell);

        container.addRowToTable(row);
        container.close();
        return container.getTable();
    }

    @Override
    protected void resetInternal() {
        m_dataSpec = null;
    }

    @Override
    protected void saveSettingsToInternal(final NodeSettingsWO settings) {
        m_config.saveSettingsTo(settings);
    }

    @Override
    protected void validateSettingsInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        // validates settings for rowFilterModel only if the table name is the same
        // otherwise passes null; the state of rowFilterModel is validated in configure method.
        final DataTableSpec dataTableSpec =
            m_dataSpec != null && m_dataSpec.getDataTableSpec().getName().equals(m_config.getTableModel().getTable())
                ? m_dataSpec.getDataTableSpec() : null;

        m_config.validateSettings(settings, dataTableSpec);
    }

    @Override
    protected void loadValidatedSettingsFromInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_config.loadValidatedSettingsFrom(settings);
    }
}
