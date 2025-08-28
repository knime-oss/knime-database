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

package org.knime.database.agent.ddl.impl;

import static java.util.Objects.requireNonNull;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.NodeLogger;
import org.knime.database.SQLCommand;
import org.knime.database.SQLQuery;
import org.knime.database.agent.DBAgentFactory;
import org.knime.database.agent.ddl.DBStructureManipulator;
import org.knime.database.agent.ddl.DropTableParameters;
import org.knime.database.agent.sampling.DBSampling;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeCollection;
import org.knime.database.attribute.AttributeCollection.Accessibility;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.impl.SQL92DBSQLDialect;
import org.knime.database.model.DBTable;
import org.knime.database.session.DBSession;
import org.knime.database.session.DBSessionReference;

/**
 * Default {@link DBStructureManipulator} implementation.
 *
 * @author Viktor Buria
 */
public class DefaultDBStructureManipulator implements DBStructureManipulator {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DefaultDBStructureManipulator.class);

    /**
     * Attribute that indicates the capability of database random function with seed option.
     * @since 5.7
     */
    public static final Attribute<Boolean> ATTRIBUTE_CAPABILITY_FETCH_STATEMENT_RESULT;

    /**
     * The {@link AttributeCollection} of this {@link DBSampling}.
     *
     * @see DBAgentFactory#getAttributes(Class)
     * @since 5.7
     */
    public static final AttributeCollection ATTRIBUTES;

    static {
        final AttributeCollection.Builder builder = AttributeCollection.builder();
        ATTRIBUTE_CAPABILITY_FETCH_STATEMENT_RESULT = builder.add(Accessibility.EDITABLE,
            "knime.db.dialect.sql.capability.ddl.fetch.result", false, "Fetch result of DB SQL Executor as debug log",
            "If selected DB SQL Executor reads the result of a statement as debug message into the KNIME log.");
        ATTRIBUTES = builder.build();

    }


    private final DBSessionReference m_sessionReference;

    /**
     * Constructor for {@link DefaultDBStructureManipulator}.
     *
     * @param sessionReference the reference to the agent's session.
     */
    public DefaultDBStructureManipulator(final DBSessionReference sessionReference) {
        m_sessionReference = requireNonNull(sessionReference, "sessionReference");
    }

    @Override
    public void dropTable(final ExecutionMonitor executionMonitor, final DropTableParameters parameters)
        throws CanceledExecutionException, SQLException {
        executionMonitor.checkCanceled();
        final DBSession session = m_sessionReference.get();
        try (Connection connection = session.getConnectionProvider().getConnection(executionMonitor);
                Statement statement = connection.createStatement()) {
            final SQLCommand dropTableCommand = session.getDialect().dataDefinition()
                .getDropTableStatement(parameters.getTable(), parameters.isCascade());
            if (parameters.isFailIfNotExists() || isTableExists(connection, parameters.getTable())) {
                statement.execute(dropTableCommand.getSQL());
                executionMonitor
                    .setMessage(String.format("Table %s has been successfully dropped.", parameters.getTable()));
            } else {
                executionMonitor
                    .setMessage(String.format("Table %s does not exist in database.", parameters.getTable()));
            }
        }
    }

    @Override
    public void createTable(final ExecutionMonitor executionMonitor, final CreateTableParameters parameters)
        throws CanceledExecutionException, SQLException {
        executionMonitor.checkCanceled();
        final DBSession session = m_sessionReference.get();
        try (Connection connection = session.getConnectionProvider().getConnection(executionMonitor)) {
            if (parameters.isIfNotExists() && session.getAttributeValues()
                .get(SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_CREATE_TABLE_IF_NOT_EXISTS).isEmpty()
                && isTableExists(connection, parameters.getTableName())) {
                return;
            }
            final SQLCommand command = session.getDialect().dataDefinition().getCreateTableStatement(parameters);
            try (Statement statement = connection.createStatement()) {
                statement.execute(command.getSQL());
            }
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
    private boolean isTableExists(final Connection connection, final DBTable table) throws SQLException {
        final NodeLogger logger = NodeLogger.getLogger(getClass());
        final DBSQLDialect dialect = m_sessionReference.get().getDialect();
        final String tableName = dialect.createFullName(table);
        logger.debug("Checking if table " + tableName + " exists");
        final SQLQuery ifExistsQuery = dialect.dataManipulation().getTableExistsStatement(table);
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
    public void createTableAsSelect(final ExecutionMonitor executionMonitor, final DBTable table, final SQLQuery sql)
        throws CanceledExecutionException, SQLException {
        executionMonitor.checkCanceled();
        executeStatements(executionMonitor,
            m_sessionReference.get().getDialect().dataDefinition().getCreateTableAsSelectStatement(table, sql));
    }

    @Override
    public void executeStatements(final ExecutionMonitor executionMonitor, final SQLCommand... statements)
        throws CanceledExecutionException, SQLException {
        executionMonitor.checkCanceled();
        final var session = m_sessionReference.get();
        try (Connection connection = session.getConnectionProvider().getConnection(executionMonitor);
                Statement statement = connection.createStatement()) {
            for (final SQLCommand command : statements) {
                executionMonitor.checkCanceled();
                boolean hasResultSet = statement.execute(command.getSQL());
                final var fetchResult = session.getAttributeValues().get(ATTRIBUTE_CAPABILITY_FETCH_STATEMENT_RESULT);
                if (fetchResult) {
                    final StringBuilder resultBuffer = new StringBuilder();
                    while (true) {
                        if (hasResultSet) {
                            try (ResultSet rs = statement.getResultSet()) {
                                final ResultSetMetaData metaData = rs.getMetaData();
                                final int columnCount = metaData.getColumnCount();

                                // Append column names
                                for (int i = 1; i <= columnCount; i++) {
                                    resultBuffer.append(metaData.getColumnName(i)).append("\t");
                                }
                                resultBuffer.append("\n");
                                // Append row data
                                while (rs.next()) {
                                    for (int i = 1; i <= columnCount; i++) {
                                        final var value = rs.getObject(i);
                                        if (value == null) {
                                            resultBuffer.append("NULL");
                                        } else {
                                            resultBuffer.append(value.toString()
                                                .replace("\n", "\\n")  //escape new line
                                                .replace("\t", "\\t")  //escape tab
                                                .replace("\r", "\\r"))  //escape carriage return
                                                .append("\t");
                                        }
                                    }
                                    resultBuffer.append("\n");
                                }
                            }
                            resultBuffer.append("\n\n");
                        } else {
                            int updateCount = statement.getUpdateCount();
                            if (updateCount == -1) {
                                // No more results
                                break;
                            }
                            resultBuffer.append("Update count: " + updateCount);
                            resultBuffer.append("\n\n");
                        }
                        hasResultSet = statement.getMoreResults();
                    }
                    LOGGER.debug("Statement results:\n" + resultBuffer);
                }
            }
        }
    }

    @Override
    public void renameTable(final ExecutionMonitor executionMonitor, final DBTable sourceTable,
        final DBTable targetTable) throws CanceledExecutionException, SQLException {
        executionMonitor.checkCanceled();
        final DBSession session = m_sessionReference.get();
        try (Connection connection = session.getConnectionProvider().getConnection(executionMonitor)) {
            final SQLCommand command = session.getDialect().dataManipulation()
                .createRenameCommand(sourceTable, targetTable);
            try (Statement statement = connection.createStatement()) {
                LOGGER.debug("Executing SQL statement \"" + command.getSQL() + "\"");
                statement.execute(command.getSQL());
            }
        }
    }

    @Override
    public void replaceTableAsSelect(final ExecutionMonitor executionMonitor, final DBTable table, final SQLQuery sql)
        throws CanceledExecutionException, SQLException {
        executionMonitor.checkCanceled();
        executeStatements(executionMonitor,
            m_sessionReference.get().getDialect().dataDefinition().getReplaceTableAsSelectStatement(table, sql));
    }
}
