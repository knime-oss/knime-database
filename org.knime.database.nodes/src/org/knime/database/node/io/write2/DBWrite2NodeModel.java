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
 *
 * History
 *   Jun 25, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.io.write2;

import java.sql.SQLException;
import java.sql.SQLType;

import org.apache.commons.lang3.exception.ExceptionUtils;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.container.ColumnRearranger;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.KNIMEException;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.node.parameters.legacy.nodeimpl.WebUINodeConfiguration;
import org.knime.database.DBDataObject;
import org.knime.database.agent.ddl.DBStructureManipulator;
import org.knime.database.agent.ddl.DropTableParameters;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.agent.writer.InputData;
import org.knime.database.agent.writer.InsertParameters;
import org.knime.database.agent.writer.UIParameters;
import org.knime.database.agent.writer.dml.DMLResult;
import org.knime.database.agent.writer.dml.DMLStatusListener;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBUniqueConstraint;
import org.knime.database.model.DBTable;
import org.knime.database.node.io.DBManipulation2NodeModel;
import org.knime.database.node.io.write2.DBWrite2NodeSettings.ActionOnExistingTable;
import org.knime.database.node.utility.tablecreator.util.DBTableCreatorConfiguration2;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;

/**
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 */
@SuppressWarnings({"restriction", "deprecation"})
public class DBWrite2NodeModel extends DBManipulation2NodeModel<DBWrite2NodeSettings, InsertParameters> {

    DBWrite2NodeModel(final WebUINodeConfiguration configuration) {
        super(configuration, DBWrite2NodeSettings.class);
    }

    //flag that indicates if the node model is in configure or in execute state
    private boolean m_inConfigure = false;

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs, final DBWrite2NodeSettings modelSettings)
        throws InvalidSettingsException {
        m_inConfigure = true;
        try {
            return super.configure(inSpecs, modelSettings);
        } finally {
            m_inConfigure = false;
        }
    }

    @Override
    protected InsertParameters createParameters(final UIParameters uiParameters, final InputData inputData,
        final String[] setColumns, final String[] whereColumns,
        final DataTypeMappingConfiguration<SQLType> knimeToExternal, final DMLStatusListener statusListener) {
        return statusListener == null // Forced line break.
            ? new InsertParameters(uiParameters, inputData, setColumns, knimeToExternal)
            : new InsertParameters(uiParameters, inputData, setColumns, knimeToExternal, statusListener);
    }

    @Override
    protected DBDataObject createDbDataObject(final ExecutionMonitor exec, final DBSession session,
        final DataTypeMappingConfiguration<SQLType> externalToKnime, final DBTable table)
        throws CanceledExecutionException, InvalidSettingsException, SQLException {
        if ((getSettings().get().m_actionOnTableExisting == ActionOnExistingTable.REMOVE_TABLE && m_inConfigure)
            || !session.getAgent(DBMetadataReader.class).isExistingTable(exec, table)) {
            //we do not return any spec of the existing table if we drop it since the spec might change
            //or if the table does not exist yet
            return null;
        }
        return super.createDbDataObject(exec, session, externalToKnime, table);
    }

    @Override
    protected DMLResult executeWriter(final ExecutionMonitor exec, final DBSession session, final DBWriter writer,
        final InsertParameters params, final DBTable table) throws Exception {
        final boolean tableExist = session.getAgent(DBMetadataReader.class).isExistingTable(exec, table);
        final var actionOnExist = getSettings().get().m_actionOnTableExisting;
        final boolean dropExistingTable = actionOnExist == ActionOnExistingTable.REMOVE_TABLE;
        if (tableExist && actionOnExist == ActionOnExistingTable.FAIL) {
            throw new KNIMEException("The database already contains the selected table.");
        }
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

            final DBTableCreatorConfiguration2 tableCreatorConfig = new DBTableCreatorConfiguration2();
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

            final CreateTableParameters tableParameters =
                CreateTableParameters.builder(table, columns, new DBUniqueConstraint[0]).build();

            structureManipulator.createTable(exec, tableParameters);
            exec.setMessage("Database table created.");
        }
        return writer.insert(exec, table, params);
    }

}
