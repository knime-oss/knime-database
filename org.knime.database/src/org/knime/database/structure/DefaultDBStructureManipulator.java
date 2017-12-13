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
 *   Sep 27, 2017 (Viktor_Buria): created
 */
package org.knime.database.structure;

import static java.util.Objects.requireNonNull;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.stream.Collectors;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.NodeLogger;
import org.knime.database.api.DBSessionParameters;
import org.knime.database.api.DBStatementGenerator;
import org.knime.database.api.DBStatementManipulator;
import org.knime.database.api.SQLQuery;
import org.knime.database.api.impl.DBTableName;
import org.knime.database.connection.ConnectionProvider;
import org.knime.database.core.AutoRollback;
import org.knime.database.core.AutoSetAutoCommit;

/**
 * Default implementation of {@link DBStructureManipulator} interface
 *
 * @author Viktor Buria, KNIME
 */
public class DefaultDBStructureManipulator implements DBStructureManipulator {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DefaultDBStructureManipulator.class);

    private final ConnectionProvider m_connectionProvider;

    private final DBStatementManipulator m_statementManipulator;

    private final DBStatementGenerator m_statementGenerator;

    private final DBTableStatmentCreator m_statmentCreator;

    /**
     * Constructor
     *
     * @param sessionParameters the {@link DBSessionParameters} instance to provide DB connections, properties and
     *            transaction handler
     * @param statementManipulator the {@link DBStatementManipulator} interface to create an SQL statement
     * @param statementGenerator the {@link DBStatementGenerator} to create predefined complex SQL statements
     */
    public DefaultDBStructureManipulator(final DBSessionParameters sessionParameters,
        final DBStatementManipulator statementManipulator, final DBStatementGenerator statementGenerator) {
        requireNonNull(sessionParameters);
        requireNonNull(sessionParameters.getConnectionProvider());
        requireNonNull(statementManipulator);
        requireNonNull(statementGenerator);
        m_connectionProvider = sessionParameters.getConnectionProvider();
        m_statementManipulator = statementManipulator;
        m_statementGenerator = statementGenerator;
        m_statmentCreator = statementGenerator.getDBTableStatmentCreator();
        requireNonNull(m_statmentCreator);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void dropTable(final ExecutionMonitor executionMonitor, final DropTableParameters parameters)
        throws CanceledExecutionException, SQLException {
        executionMonitor.checkCanceled();
        try (final Connection connection = m_connectionProvider.getConnection();
                final Statement statement = connection.createStatement();
                final AutoSetAutoCommit setAutoCommit = new AutoSetAutoCommit(connection, false);
                final AutoRollback autoRollback = new AutoRollback(connection)) {
            final SQLQuery dropTableQuery =
                m_statementGenerator.getDropTableStatement(parameters.getTable(), parameters.isCascade());

            if (parameters.isFailIfNotExists() || isTableExists(connection, parameters.getTable())) {
                statement.execute(dropTableQuery.getQuery());
                executionMonitor.setMessage(String.format("Table %s sucessful droped", parameters.getTable()));
            } else {
                executionMonitor.setMessage(String.format("Table %s  does not exist in db", parameters.getTable()));
            }

            autoRollback.commit();
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void createTable(final ExecutionMonitor executionMonitor, final CreateTableParameters parameters)
        throws CanceledExecutionException, SQLException {
        executionMonitor.checkCanceled();
        try (final Connection connection = m_connectionProvider.getConnection();
                final AutoSetAutoCommit setAutoCommit = new AutoSetAutoCommit(connection, false);
                final AutoRollback autoRollback = new AutoRollback(connection)) {

            if (parameters.isIfNotExists() && !m_statementManipulator.supportsIfNotExists()
                && isTableExists(connection, parameters.getTableName())) {
                return;
            }

            final SQLQuery query = m_statmentCreator.getCreateTableStatment(parameters);
            try (final Statement statement = connection.createStatement()) {
                LOGGER.debug("Executing SQL statement \"" + query.getQuery() + "\"");
                statement.execute(query.getQuery());
            }
            autoRollback.commit();
        }
    }

    /**
     * Returns whether the given table name exists in the database denoted by the connection.
     *
     * @param connection a database connection
     * @param table the table's name
     * @return <code>true</code> if the table exists, <code>false</code> otherwise
     * @throws SQLException if an DB error occurs
     */
    protected boolean isTableExists(final Connection connection, final DBTableName table) throws SQLException {
        final NodeLogger logger = NodeLogger.getLogger(getClass());
        final String tableName = m_statementManipulator.getSQLTableName(table);
        logger.debug("Checking if table " + tableName + " exists");
        final SQLQuery ifExistsQuery = m_statementGenerator.getTableExistsStatement(table);
        final String query = ifExistsQuery.getQuery();
        logger.debug("Execute query: " + query);
        try (ResultSet rs = connection.createStatement().executeQuery(query)) {
            logger.debug("Table " + tableName + " exists");
            return true;
        } catch (SQLException ex) {
            logger.debug("Got exception while checking for existence of table '" + tableName + "': " + ex.getMessage(),
                ex);
            return false; // we assume this is because the table does not exist; must be fixed!!!
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void createTableAsSelect(final ExecutionMonitor executionMonitor, final DBTableName table,
        final SQLQuery sql) throws CanceledExecutionException, SQLException {
        executionMonitor.checkCanceled();
        try (final Connection connection = m_connectionProvider.getConnection();
                final Statement statement = connection.createStatement();
                final AutoSetAutoCommit setAutoCommit = new AutoSetAutoCommit(connection, false);
                final AutoRollback autoRollback = new AutoRollback(connection)) {

            final SQLQuery[] queries = m_statementGenerator.getCreateTableAsSelectStatement(table, sql);
            for (SQLQuery query : queries) {
                statement.execute(query.getQuery());
            }

            autoRollback.commit();
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void createTableAsSelect(final ExecutionMonitor executionMonitor, final DBTableName table,
        final DBTableName oldTable, final String[] columns) throws CanceledExecutionException, SQLException {

        String columsString =
            Arrays.stream(columns).map(m_statementManipulator::quoteIdentifier).collect(Collectors.joining(", "));

        String queryString = String.format("SELECT %s FROM %s", columsString,
            m_statementManipulator.getSQLTableName(oldTable.getSchemaName(), oldTable.getName()));

        SQLQuery query = new SQLQuery(queryString);
        createTableAsSelect(executionMonitor, table, query);

    }

}
