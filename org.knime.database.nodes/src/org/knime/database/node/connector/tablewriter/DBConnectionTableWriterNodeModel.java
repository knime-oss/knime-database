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
 * -------------------------------------------------------------------
 *
 */
package org.knime.database.node.connector.tablewriter;

import java.sql.SQLException;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.defaultnodesettings.DialogComponentButtonGroup;
import org.knime.core.node.defaultnodesettings.SettingsModelString;
import org.knime.database.DBDataObject;
import org.knime.database.SQLQuery;
import org.knime.database.agent.ddl.DBStructureManipulator;
import org.knime.database.agent.ddl.DropTableParameters;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.node.DBDataNodeModel;
import org.knime.database.node.component.dbrowser.SettingsModelDBMetadata;
import org.knime.database.session.DBSession;

/**
 * Node model representing a connection table writer.
 *
 * @author Gal Rubinstein
 */
public class DBConnectionTableWriterNodeModel extends DBDataNodeModel {

    private static final NodeLogger LOG = NodeLogger.getLogger(DBConnectionTableWriterNodeModel.class);

    /**
     * Configuration key for table override.
     */
    public static final String CFG_TABLE_OVERRIDE = "table_override";

    /**
     * Configuration key for table appending.
     */
    public static final String CFG_TABLE_APPEND = "table_append";

    /**
     * Configuration key for fail if table exist.
     */
    public static final String CFG_TABLE_EXIST_FAIL = "table_exist_fail";

    private final SettingsModelDBMetadata m_tableSelectModel = createSettingsModelDBMetadata();

    private final SettingsModelString m_tableExistCommand = createTableExistingOptionSetting();

    /**
     * Created a setting holder for the table exist functionality.
     *
     * @return a setting holder for the table exist functionality.
     */
    static SettingsModelString createTableExistingOptionSetting() {
        return new SettingsModelString("table_exist_command",
            DBConnectorTableWriterExistingTableOption.OVERWITE.name());
    }

    /**
     * {@link SettingsModelDBMetadata} creator method.
     *
     * @return a new instance.
     */
    protected static SettingsModelDBMetadata createSettingsModelDBMetadata() {
        return new SettingsModelDBMetadata("dbTable");
    }

    /**
     * Create the option radio group for table exist functionality.
     *
     * @param option settings to hold to selected option.
     * @return component to use to display select the desired option.
     */
    protected DialogComponentButtonGroup createTableExistOptions(final SettingsModelString option) {
        return new DialogComponentButtonGroup(option, null, false, DBConnectorTableWriterExistingTableOption.values());
    }

    @Override
    protected DBDataObject configure(final DBSession session, final DBDataObject dbDataObject)
        throws InvalidSettingsException {
        return dbDataObject;
    }

    @Override
    protected DBDataObject execute(final ExecutionContext exec, final DBSession session, final DBDataObject data)
        throws Exception {
        final DefaultDBTable table = new DefaultDBTable(m_tableSelectModel.getTable(), m_tableSelectModel.getSchema());

        final boolean tableExist = session.getAgent(DBMetadataReader.class).isTableExist(exec, table);
        if (!tableExist) {
            session.getAgent(DBStructureManipulator.class).createTableAsSelect(exec, table, data.getQuery());
        } else {
            final DBConnectorTableWriterExistingTableOption option =
                DBConnectorTableWriterExistingTableOption.getByName(m_tableExistCommand.getStringValue());

            switch (option) {
                case FAIL:
                    exec.setMessage("Table exists");
                    throw new Exception("Table exists");
                case OVERWITE:
                    final DBStructureManipulator manipulator = session.getAgent(DBStructureManipulator.class);
                    final DefaultDBTable tmpTable =
                        new DefaultDBTable(session.getDialect().getTempTableName(), m_tableSelectModel.getSchema());
                    manipulator.createTableAsSelect(exec, tmpTable, data.getQuery());
                    manipulator.dropTable(exec, new DropTableParameters(table, true));
                    manipulator.renameTable(exec, tmpTable, table);
                    break;
                default: //APPEND
                    session.getAgent(DBWriter.class).insertAsSelect(exec, table, data);
                    break;
            }
        }

        return createDBDataObject(exec, session,
            session.getDialect().dataManipulation().createSelectStatement(table.getSchemaName(), table.getName()));
    }

    @Override
    protected void saveSettingsToInternal(final NodeSettingsWO settings) {
        m_tableExistCommand.saveSettingsTo(settings);
        m_tableSelectModel.saveSettingsTo(settings);
    }

    @Override
    protected void validateSettingsInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_tableSelectModel.validateSettings(settings);
    }

    @Override
    protected void loadValidatedSettingsFromInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_tableExistCommand.loadSettingsFrom(settings);
        m_tableSelectModel.loadSettingsFrom(settings);
    }

    private static DBDataObject createDBDataObject(final ExecutionMonitor exec, final DBSession session,
        final SQLQuery newQuery) throws CanceledExecutionException, SQLException, InvalidSettingsException {
        return session.getAgent(DBMetadataReader.class).getDBDataObject(exec, newQuery);
    }

}
