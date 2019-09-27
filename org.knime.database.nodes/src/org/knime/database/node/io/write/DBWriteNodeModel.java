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
package org.knime.database.node.io.write;

import java.sql.SQLException;
import java.sql.SQLType;

import org.apache.commons.lang3.exception.ExceptionUtils;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.container.ColumnRearranger;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.defaultnodesettings.SettingsModelBoolean;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.DBDataObject;
import org.knime.database.agent.ddl.DBStructureManipulator;
import org.knime.database.agent.ddl.DropTableParameters;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.agent.writer.InsertParameters;
import org.knime.database.agent.writer.dml.DMLResult;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBUniqueConstraint;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.node.io.DBManipulationConfig;
import org.knime.database.node.io.insert.DBInsertNodeModel;
import org.knime.database.node.utility.tablecreator.util.DBTableCreatorConfiguration;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;

/**
 * Constructor for DBWriterNodeModel.
 *
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 */
public class DBWriteNodeModel extends DBInsertNodeModel {

    private final SettingsModelBoolean m_dropExisting = createDropExistingTableModel();

    //flag that indicates if the node model is in configure or in execute state
    private boolean m_inConfigure = true;

    /**
     * The drop existing table model.
     * @return the drop existing table model
     */
    static SettingsModelBoolean createDropExistingTableModel() {
        return new SettingsModelBoolean("dropExisting", false);
    }

    /**
     * Constructs a {@link DBWriteNodeModel} object.
     *
     * @param config the given {@link DBManipulationConfig} to help save load and validate data.
     * @param statusColumnPrefix prefix value for the additional columns (status + warning)
     */
    public DBWriteNodeModel(final DBManipulationConfig config, final String statusColumnPrefix) {
        super(config, statusColumnPrefix);
    }

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {
        m_inConfigure = true;
        return super.configure(inSpecs);
    }

    @Override
    protected DBDataObject createDbDataObject(final ExecutionMonitor exec, final DBSession session,
        final DataTypeMappingConfiguration<SQLType> externalToKnime, final String schemaName, final String tableName)
        throws CanceledExecutionException, InvalidSettingsException, SQLException {
        final boolean tableExist = session.getAgent(DBMetadataReader.class).isExistingTable(exec,
            new DefaultDBTable(tableName, schemaName));
        if (!tableExist || (m_dropExisting.getBooleanValue() && m_inConfigure)) {
            return null;
        }
        return super.createDbDataObject(exec, session, externalToKnime, schemaName, tableName);
    }

    @Override
    protected PortObject[] execute(final PortObject[] inData, final ExecutionContext exec) throws Exception {
        m_inConfigure = false;
        return super.execute(inData, exec);
    }

    @Override
    protected DMLResult executeWriter(final ExecutionMonitor exec, final DBSession session, final DBWriter writer,
        final InsertParameters params, final DefaultDBTable table) throws Exception {
        final boolean tableExist = session.getAgent(DBMetadataReader.class).isExistingTable(exec, table);
        final boolean dropExistingTable = m_dropExisting.getBooleanValue();
        if (tableExist && dropExistingTable) {
            exec.setMessage("Removing existing database table...");
            final DBStructureManipulator structureManipulator = session.getAgent(DBStructureManipulator.class);
            final DropTableParameters parameters = new DropTableParameters(table, false, false);
            try {
                structureManipulator.dropTable(exec, parameters);
            } catch (SQLException ex) {
                Throwable cause = ExceptionUtils.getRootCause(ex);
                if (cause == null) {
                    cause = ex;
                }
                throw new InvalidSettingsException("Error while validating drop statement: " + cause.getMessage(), ex);
            }
            exec.setMessage("Existing database table removed.");
        }
        if (!tableExist || dropExistingTable) {
            exec.setMessage("Start to create database table based on input table...");
            final DBStructureManipulator structureManipulator = session.getAgent(DBStructureManipulator.class);

            final DBTableCreatorConfiguration tableCreatorConfig = new DBTableCreatorConfiguration();
            tableCreatorConfig.setDBTypeMappingInfo(
                DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType()),
                params.getDataTypeMappingConfiguration());
            //keep only the include columns
            final DataTableSpec inputTableSpec = params.getInputData().getRowInput().getDataTableSpec();
            final String[] setColumns = params.setColumns();
            final ColumnRearranger columnRearranger = new ColumnRearranger(inputTableSpec);
            columnRearranger.keepOnly(setColumns);
            tableCreatorConfig.loadColumnSettingsFromTableSpec(columnRearranger.createSpec());

            final DBColumn[] columns = tableCreatorConfig.getColumns().toArray(new DBColumn[0]);

            final CreateTableParameters tableParameters = CreateTableParameters
                .builder(table, columns, new DBUniqueConstraint[0]).build();

            structureManipulator.createTable(exec, tableParameters);
            exec.setMessage("Database table created.");
        }
        return super.executeWriter(exec, session, writer, params, table);
    }

    @Override
    protected void loadValidatedSettingsFromInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        super.loadValidatedSettingsFromInternal(settings);
        m_dropExisting.loadSettingsFrom(settings);
    }

    @Override
    protected void saveSettingsToInternal(final NodeSettingsWO settings) {
        super.saveSettingsToInternal(settings);
        m_dropExisting.saveSettingsTo(settings);
    }

}
