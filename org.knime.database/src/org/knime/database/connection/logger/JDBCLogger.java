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
 *   May 31, 2018 (viktor): created
 */
package org.knime.database.connection.logger;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeLogger.LEVEL;
import org.knime.database.connection.DBConnectionParameters;

/**
 * Logger that shows all JDBC calls on INFO level (exception ResultSet calls).
 *
 * @author Viktor Buria
 */
public class JDBCLogger {

    private final NodeLogger m_jdbcLogger = NodeLogger.getLogger("org.knime.database.jdbc_audit");

    private final JDBCLoggerConfig m_configuration;

    /**
     * Constructs a {@link JDBCLogger}.
     *
     * @param configuration the logger configurations.
     */
    public JDBCLogger(final JDBCLoggerConfig configuration) {
        m_configuration = configuration;
    }

    /**
     * Logs a {@link SQLException} when JDBC methods throws it.
     *
     * @param methodCall a description of the name and call parameters of the method generated the {@link SQLException}.
     * @param exception the {@link SQLException} that was thrown.
     */
    public void logException(final MethodCall methodCall, final SQLException exception) {
        if (m_jdbcLogger.isEnabledFor(LEVEL.ERROR) && m_configuration.isLogErrors()) {
            final StringBuilder message = new StringBuilder();
            appendHeader(message, methodCall);
            final String[] sqls = methodCall.getSqls();
            if (sqls.length > 0) {
                appendSQLs(message, sqls);
            }
            message.append("\nCAUSE\t ").append(exception.getMessage());
            m_jdbcLogger.error(message.toString());
        }
    }

    /**
     * Logs a JDBC method call.
     *
     * @param methodCall a description of the name and call parameters of the method that generated the SQLs.
     */
    public void logMethodCall(final MethodCall methodCall) {
        if (m_jdbcLogger.isInfoEnabled()) {
            final StringBuilder message = new StringBuilder();
            appendHeader(message, methodCall);
            final String[] sqls = methodCall.getSqls();
            if (sqls.length > 0) {
                appendSQLs(message, sqls);
            }
            m_jdbcLogger.info(message.toString());
        }
    }

    private static void appendHeader(final StringBuilder message, final MethodCall methodCall) {
        final Loggable loggable = methodCall.getTarget();
        message.append(loggable.getConnectionID()).append(". ");
        message.append(loggable.getClassType()).append(".").append(methodCall.getMethodName());
        message.append("(");
        final String parameters = methodCall.getAsStringParameters().entrySet().stream()
            .map(e -> e.getKey() + "=" + e.getValue()).collect(Collectors.joining(", "));
        message.append(parameters);
        message.append(")");
    }

    /**
     * Compute SQL statements for the log message.
     *
     * @param message the {@link StringBuilder} to compose the log message.
     * @param sqls the SQLs for a splitting and formating.
     */
    void appendSQLs(final StringBuilder message, final String... sqls) {
        message.append(": ");
        final String[] compressed = compressSQLs(sqls);
        final String sql =
            compressed.length == 1 ? compressed[0] : Arrays.stream(compressed).collect(Collectors.joining(" ;\n"));
        message.append(sql);
        message.append(" ;");
    }

    /**
     * Compress input SQL statements to improve the JDBC logger's performance.
     *
     * @param sqls the SQL statements that occurred.
     * @return the array of compressed SQL statements.
     */
    String[] compressSQLs(final String... sqls) {
        if (sqls.length < 2) {
            return sqls;
        }

        final List<String> compressedSQLs = new ArrayList<>();
        String current = null;
        int counter = 1;
        for (String sql : sqls) {
            if (current == null) {
                current = sql;
            } else if (sql.equals(current)) {
                counter += 1;
            } else {
                compressedSQLs.add("(" + counter + "): " + current);
                current = sql;
                counter = 1;
            }
        }
        compressedSQLs.add("(" + counter + "): " + current);
        return compressedSQLs.toArray(new String[0]);
    }

    /**
     * Called whenever a new connection is created.
     *
     * @param loggable a wrapped connection that was created.
     * @param parameters a {@link DBConnectionParameters} for the wrapped connection.
     */
    public void logConnectionOpened(final Loggable loggable, final DBConnectionParameters parameters) {
        final StringBuilder message = new StringBuilder();
        message.append(loggable.getConnectionID()).append(". Connection opened for URL ");
        message.append(parameters.getJdbcUrl());

        final String userName = parameters.getUserName();
        if (StringUtils.isNotBlank(userName)) {
            message.append(" and user ").append(userName);
        }

        m_jdbcLogger.info(message.toString());
    }

    /**
     * Called whenever a connection is closed.
     *
     * @param loggable a wrapped connection that was closed.
     */
    public void logConnectionClosed(final Loggable loggable) {
        m_jdbcLogger.info(loggable.getConnectionID() + ". Connection closed");
    }

}
