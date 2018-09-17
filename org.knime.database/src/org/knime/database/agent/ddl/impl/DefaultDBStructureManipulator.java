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
 *   Sep 27, 2017 (Viktor_Buria): created
 */
package org.knime.database.agent.ddl.impl;

import static java.util.Objects.requireNonNull;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.NodeLogger;
import org.knime.database.SQLCommand;
import org.knime.database.SQLQuery;
import org.knime.database.agent.ddl.DBCreateTableTypeMapping;
import org.knime.database.agent.ddl.DBStructureManipulator;
import org.knime.database.agent.ddl.DropTableParameters;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.connection.ConnectionProvider;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.impl.SQL92DBSQLDialect;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.util.closeable.AutoRollback;
import org.knime.database.util.closeable.AutoSetAutoCommit;

/**
 * Default {@link DBStructureManipulator} implementation.
 *
 * @author Viktor Buria
 */
public class DefaultDBStructureManipulator implements DBStructureManipulator {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DefaultDBStructureManipulator.class);

    private final AttributeValueRepository m_attributeValues;

    private final ConnectionProvider m_connectionProvider;

    private final DBSQLDialect m_dialect;

    private final DBCreateTableTypeMapping m_createTypeMapping;

    /**
     * Constructor for {@link DefaultDBStructureManipulator}.
     *
     * @param attributeValues the {@linkplain AttributeValueRepository attribute values} derived from the default and
     *            user settings.
     * @param connectionProvider the provider of DB connections.
     * @param dialect the {@link DBSQLDialect} interface to create an SQL statements.
     * @param createTypeMapping the {@link DBCreateTableTypeMapping} interface for table creation types
     */
    public DefaultDBStructureManipulator(final AttributeValueRepository attributeValues,
        final ConnectionProvider connectionProvider, final DBSQLDialect dialect,
        final DBCreateTableTypeMapping createTypeMapping) {
        m_attributeValues = requireNonNull(attributeValues, "attributeValues");
        m_connectionProvider = requireNonNull(connectionProvider, "connectionProvider");
        m_dialect = requireNonNull(dialect, "dialect");
        m_createTypeMapping = requireNonNull(createTypeMapping, "createTypeMapping");
    }

    @Override
    public DBCreateTableTypeMapping getDBCreateTableTypeMapping() {
        return m_createTypeMapping;
    }

    @Override
    public void dropTable(final ExecutionMonitor executionMonitor, final DropTableParameters parameters)
        throws CanceledExecutionException, SQLException {
        executionMonitor.checkCanceled();
        try (Connection connection = m_connectionProvider.getConnection(executionMonitor);
                Statement statement = connection.createStatement();
                AutoSetAutoCommit setAutoCommit = new AutoSetAutoCommit(connection, false);
                AutoRollback autoRollback = new AutoRollback(connection)) {
            final SQLCommand dropTableCommand =
                m_dialect.dataDefinition().getDropTableStatement(parameters.getTable(), parameters.isCascade());

            if (parameters.isFailIfNotExists() || isTableExists(connection, parameters.getTable())) {
                statement.execute(dropTableCommand.getSQL());
                executionMonitor
                    .setMessage(String.format("Table %s has been successfully dropped.", parameters.getTable()));
            } else {
                executionMonitor
                    .setMessage(String.format("Table %s does not exist in database.", parameters.getTable()));
            }

            autoRollback.commit();
        }
    }

    @Override
    public void createTable(final ExecutionMonitor executionMonitor, final CreateTableParameters parameters)
        throws CanceledExecutionException, SQLException {
        executionMonitor.checkCanceled();
        try (Connection connection = m_connectionProvider.getConnection(executionMonitor);
                AutoSetAutoCommit setAutoCommit = new AutoSetAutoCommit(connection, false);
                AutoRollback autoRollback = new AutoRollback(connection)) {

            if (parameters.isIfNotExists()
                && m_attributeValues.get(SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_CREATE_TABLE_IF_NOT_EXISTS).isEmpty()
                && isTableExists(connection, parameters.getTableName())) {
                return;
            }

            final SQLCommand command = m_dialect.dataDefinition().getCreateTableStatement(parameters);
            try (Statement statement = connection.createStatement()) {
                LOGGER.debug("Executing SQL statement \"" + command.getSQL() + "\"");
                statement.execute(command.getSQL());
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
    private boolean isTableExists(final Connection connection, final DefaultDBTable table) throws SQLException {
        final NodeLogger logger = NodeLogger.getLogger(getClass());
        final String tableName = m_dialect.createFullName(table);
        logger.debug("Checking if table " + tableName + " exists");
        final SQLQuery ifExistsQuery = m_dialect.dataManipulation().getTableExistsStatement(table);
        final String query = ifExistsQuery.getQuery();
        logger.debug("Execute query: " + query);
        try (Statement statement = connection.createStatement(); ResultSet rs = statement.executeQuery(query)) {
            logger.debug("Table " + tableName + " exists");
            return true;
        } catch (SQLException ex) {
            logger.debug("Got exception while checking for existence of table '" + tableName + "': " + ex.getMessage(),
                ex);
            return false; // we assume this is because the table does not exist; must be fixed!!!
        }
    }

    @Override
    public void createTableAsSelect(final ExecutionMonitor executionMonitor, final DefaultDBTable table,
        final SQLQuery sql) throws CanceledExecutionException, SQLException {
        executionMonitor.checkCanceled();
        try (Connection connection = m_connectionProvider.getConnection(executionMonitor);
                Statement statement = connection.createStatement();
                AutoSetAutoCommit setAutoCommit = new AutoSetAutoCommit(connection, false);
                AutoRollback autoRollback = new AutoRollback(connection)) {
            final SQLCommand[] commands = m_dialect.dataDefinition().getCreateTableAsSelectStatement(table, sql);
            for (SQLCommand command : commands) {
                statement.execute(command.getSQL());
            }

            autoRollback.commit();
        }
    }

    @Override
    public void executeStatements(final ExecutionMonitor executionMonitor, final SQLCommand... statements)
        throws CanceledExecutionException, SQLException {
        executionMonitor.checkCanceled();
        try (Connection connection = m_connectionProvider.getConnection(executionMonitor);
                Statement statement = connection.createStatement();
                AutoSetAutoCommit setAutoCommit = new AutoSetAutoCommit(connection, false);
                AutoRollback autoRollback = new AutoRollback(connection)) {

            for (SQLCommand stmt : statements) {
                executionMonitor.checkCanceled();
                statement.executeUpdate(stmt.getSQL());
            }
            autoRollback.commit();
        }
    }

    @Override
    public void renameTable(final ExecutionMonitor executionMonitor, final DefaultDBTable sourceTable,
        final DefaultDBTable targetTable) throws CanceledExecutionException, SQLException {
        executionMonitor.checkCanceled();
        try (Connection connection = m_connectionProvider.getConnection(executionMonitor);
                AutoSetAutoCommit setAutoCommit = new AutoSetAutoCommit(connection, false);
                AutoRollback autoRollback = new AutoRollback(connection)) {

            final SQLCommand command = m_dialect.dataManipulation().createRenameCommand(sourceTable.getSchemaName(),
                sourceTable.getName(), targetTable.getName());
            try (Statement statement = connection.createStatement()) {
                LOGGER.debug("Executing SQL statement \"" + command.getSQL() + "\"");
                statement.execute(command.getSQL());
            }
            autoRollback.commit();
        }
    }
}
