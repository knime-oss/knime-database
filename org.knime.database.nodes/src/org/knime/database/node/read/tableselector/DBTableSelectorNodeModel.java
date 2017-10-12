/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME GmbH, Konstanz, Germany
 *  Website: http://www.knime.org; Email: contact@knime.org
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
 *  KNIME and ECLIPSE being a combined program, KNIME GMBH herewith grants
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
 *   Sep 13, 2017 (Tobias): created
 */
package org.knime.database.node.read.tableselector;

import org.knime.core.node.ExecutionContext;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.port.database.DatabaseUtility;
import org.knime.core.node.port.database.StatementManipulator;
import org.knime.database.api.DBDataObject;
import org.knime.database.api.DBSession;
import org.knime.database.api.DBSessionInformation;
import org.knime.database.api.SQLQuery;
import org.knime.database.metadata.dialog.SettingsModelDBMetadata;
import org.knime.database.node.AbstractDBDataCreatorNodeModel;
import org.knime.database.session.DBSessionCache;

/**
 *
 * @author Tobias Koetter, KNIME
 */
public class DBTableSelectorNodeModel extends AbstractDBDataCreatorNodeModel {

    private final SettingsModelDBMetadata m_model = createModel();

    static SettingsModelDBMetadata createModel() {
        return new SettingsModelDBMetadata("dbTable");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected DBDataObject configure(final DBSessionInformation sessionInfo) throws InvalidSettingsException {
        if ((m_model.getTable() == null) || m_model.getTable().isEmpty()) {
            throw new InvalidSettingsException("No query configured");
        }
        return createDBDataObject();
//        DatabaseConnectionPortObjectSpec incomingConnection = (DatabaseConnectionPortObjectSpec)inSpecs[0];
//        DatabaseConnectionSettings connSettings = incomingConnection.getConnectionSettings(getCredentialsProvider());
//        if (!connSettings.getRetrieveMetadataInConfigure()) {
//            return new PortObjectSpec[1];
//        }
//
//        DatabaseUtility utility = connSettings.getUtility();
//        String sql = getSQL(utility, m_model);
//        DatabaseQueryConnectionSettings querySettings = new DatabaseQueryConnectionSettings(connSettings, sql);
//        final DBReader conn = utility.getReader(querySettings);
//
//        try {
//            DataTableSpec tableSpec = conn.getDataTableSpec(getCredentialsProvider());
//            return new PortObjectSpec[] {new DatabasePortObjectSpec(tableSpec, querySettings)};
//        } catch (SQLException ex) {
//            Throwable cause = ExceptionUtils.getRootCause(ex);
//            if (cause == null) {
//                cause = ex;
//            }
//            throw new InvalidSettingsException(
//                "Error while validating SQL query '" + sql + "' : " + cause.getMessage(), ex);
//        }
    }

    /**
     * @return
     */
    private DBDataObject createDBDataObject() {
        return new DBDataObject(new SQLQuery("SELECT * FROM TABLE"), null, null);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected DBDataObject execute(final ExecutionContext exec, final DBSessionInformation sessionInfo) throws Exception {
        exec.setMessage("Retrieving metadata from database");
        final DBSession session = DBSessionCache.getOrCreate(sessionInfo);
        return createDBDataObject();
//        session.get
//        DatabaseConnectionPortObject incomingConnection = (DatabaseConnectionPortObject)inObjects[0];
//        DatabaseConnectionSettings connSettings = incomingConnection.getConnectionSettings(getCredentialsProvider());
//
//        final DatabaseUtility utility = connSettings.getUtility();
//        String sqlStmt = getSQL(utility, m_model);
//
//        DatabaseQueryConnectionSettings querySettings = new DatabaseQueryConnectionSettings(connSettings, sqlStmt);
//
//        DBReader conn = utility.getReader(querySettings);
//        try {
//            DataTableSpec tableSpec = conn.getDataTableSpec(getCredentialsProvider());
//
//            return new PortObject[] {new DatabasePortObject(new DatabasePortObjectSpec(tableSpec, querySettings))};
//        } catch (SQLException ex) {
//            Throwable cause = org.apache.commons.lang3.exception.ExceptionUtils.getRootCause(ex);
//            if (cause == null) {
//                cause = ex;
//            }
//            throw new InvalidSettingsException("Error while validating SQL query: " + cause.getMessage(), ex);
//        }
    }

    private static String getSQL(final DatabaseUtility utility, final SettingsModelDBMetadata model) {
        //TODO: Move statement generation to DBSession
        StatementManipulator manipulator = utility.getStatementManipulator();
        String schema = model.getSchema();
        String table = model.getTable();

        StringBuilder sql = new StringBuilder("SELECT * FROM ");
        if (schema != null && ! schema.isEmpty()) {
            sql.append(manipulator.quoteIdentifier(schema));
            sql.append(".");
        }
        sql.append(manipulator.quoteIdentifier(table));
        String sqlStmt = sql.toString();
        return sqlStmt;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void saveSettingsToInternal(final NodeSettingsWO settings) {
        m_model.saveSettingsTo(settings);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void validateSettingsInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_model.validateSettings(settings);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void loadValidatedSettingsFromInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_model.loadSettingsFrom(settings);
    }
}
