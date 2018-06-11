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
 *   May 09, 2018 (Viktor_Buria): created
 */
package org.knime.database.connection.impl.logged;

import static org.knime.database.connection.logger.MethodCall.KEY_SQL;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import org.knime.database.connection.impl.AbstractPreparedStatementWrapper;
import org.knime.database.connection.logger.Loggable;
import org.knime.database.connection.logger.MethodCall;

/**
 * {@link PreparedStatement} wrapper that add logger for JDBC operations.
 *
 * @author Viktor Buria
 */
public class LoggedPreparedStatement extends AbstractPreparedStatementWrapper implements Loggable {

    private final LoggedConnection m_connection;

    private final List<String> m_currentBatch = new ArrayList<>();

    private final String m_sql;

    /**
     * Constructs a {@link LoggedPreparedStatement}.
     *
     * @param connection the {@link LoggedConnection} object that produces the statement.
     * @param statement the {@link PreparedStatement} object to wrap.
     * @param sql the original SQL statement.
     */
    public LoggedPreparedStatement(final LoggedConnection connection, final PreparedStatement statement,
        final String sql) {
        super(connection, statement);
        m_connection = connection;
        m_sql = sql;
    }

    // Statement

    @Override
    public ResultSet executeQuery(final String sql) throws SQLException {
        final MethodCall methodCall = new MethodCall(this, "executeQuery", sql).addParameter(KEY_SQL, sql);
        m_connection.getLogger().logMethodCall(methodCall);
        try {
            return super.executeQuery(sql);
        } catch (SQLException e) {
            m_connection.getLogger().logException(methodCall, e);
            throw e;
        }
    }

    @Override
    public int executeUpdate(final String sql) throws SQLException {
        final MethodCall methodCall = new MethodCall(this, "executeUpdate", sql).addParameter(KEY_SQL, sql);
        m_connection.getLogger().logMethodCall(methodCall);
        try {
            return super.executeUpdate(sql);
        } catch (SQLException e) {
            m_connection.getLogger().logException(methodCall, e);
            throw e;
        }
    }

    @Override
    public boolean execute(final String sql) throws SQLException {
        final MethodCall methodCall = new MethodCall(this, "execute", sql).addParameter(KEY_SQL, sql);
        m_connection.getLogger().logMethodCall(methodCall);
        try {
            return super.execute(sql);
        } catch (SQLException e) {
            m_connection.getLogger().logException(methodCall, e);
            throw e;
        }
    }

    @Override
    public int[] executeBatch() throws SQLException {
        final String[] sqls = m_currentBatch.toArray(new String[0]);
        final MethodCall methodCall = new MethodCall(this, "executeBatch", sqls);
        m_connection.getLogger().logMethodCall(methodCall);
        final int[] result;
        try {
            result = super.executeBatch();
        } catch (SQLException e) {
            m_connection.getLogger().logException(methodCall, e);
            throw e;
        }
        m_currentBatch.clear();
        return result;
    }

    @Override
    public int executeUpdate(final String sql, final int autoGeneratedKeys) throws SQLException {
        final MethodCall methodCall = new MethodCall(this, "executeUpdate", sql).addParameter(KEY_SQL, sql)
            .addParameter("autoGeneratedKeys", autoGeneratedKeys);
        m_connection.getLogger().logMethodCall(methodCall);
        try {
            return super.executeUpdate(sql, autoGeneratedKeys);
        } catch (SQLException e) {
            m_connection.getLogger().logException(methodCall, e);
            throw e;
        }
    }

    @Override
    public int executeUpdate(final String sql, final int[] columnIndexes) throws SQLException {
        final MethodCall methodCall = new MethodCall(this, "executeUpdate", sql).addParameter(KEY_SQL, sql)
            .addParameter("columnIndexes", columnIndexes);
        m_connection.getLogger().logMethodCall(methodCall);
        try {
            return super.executeUpdate(sql, columnIndexes);
        } catch (SQLException e) {
            m_connection.getLogger().logException(methodCall, e);
            throw e;
        }
    }

    @Override
    public int executeUpdate(final String sql, final String[] columnNames) throws SQLException {
        final MethodCall methodCall = new MethodCall(this, "executeUpdate", sql).addParameter(KEY_SQL, sql)
            .addParameter("columnNames", columnNames);
        m_connection.getLogger().logMethodCall(methodCall);
        try {
            return super.executeUpdate(sql, columnNames);
        } catch (SQLException e) {
            m_connection.getLogger().logException(methodCall, e);
            throw e;
        }
    }

    @Override
    public boolean execute(final String sql, final int autoGeneratedKeys) throws SQLException {
        final MethodCall methodCall = new MethodCall(this, "execute", sql).addParameter(KEY_SQL, sql)
            .addParameter("autoGeneratedKeys", autoGeneratedKeys);
        m_connection.getLogger().logMethodCall(methodCall);
        try {
            return super.execute(sql, autoGeneratedKeys);
        } catch (SQLException e) {
            m_connection.getLogger().logException(methodCall, e);
            throw e;
        }
    }

    @Override
    public boolean execute(final String sql, final int[] columnIndexes) throws SQLException {
        final MethodCall methodCall = new MethodCall(this, "execute", sql).addParameter(KEY_SQL, sql)
            .addParameter("columnIndexes", columnIndexes);
        m_connection.getLogger().logMethodCall(methodCall);
        try {
            return super.execute(sql, columnIndexes);
        } catch (SQLException e) {
            m_connection.getLogger().logException(methodCall, e);
            throw e;
        }
    }

    @Override
    public boolean execute(final String sql, final String[] columnNames) throws SQLException {
        final MethodCall methodCall =
            new MethodCall(this, "execute", sql).addParameter(KEY_SQL, sql).addParameter("columnNames", columnNames);
        m_connection.getLogger().logMethodCall(methodCall);
        try {
            return super.execute(sql, columnNames);
        } catch (SQLException e) {
            m_connection.getLogger().logException(methodCall, e);
            throw e;
        }
    }

    // Prepared statement
    // ATTENTION! Update the callable statement if changed!

    @Override
    public ResultSet executeQuery() throws SQLException {
        final MethodCall methodCall = new MethodCall(this, "executeQuery", m_sql);
        m_connection.getLogger().logMethodCall(methodCall);
        try {
            return super.executeQuery();
        } catch (SQLException e) {
            m_connection.getLogger().logException(methodCall, e);
            throw e;
        }
    }

    @Override
    public int executeUpdate() throws SQLException {
        final MethodCall methodCall = new MethodCall(this, "executeUpdate", m_sql);
        m_connection.getLogger().logMethodCall(methodCall);
        try {
            return super.executeUpdate();
        } catch (SQLException e) {
            m_connection.getLogger().logException(methodCall, e);
            throw e;
        }
    }

    @Override
    public boolean execute() throws SQLException {
        final MethodCall methodCall = new MethodCall(this, "execute", m_sql);
        m_connection.getLogger().logMethodCall(methodCall);
        try {
            return super.execute();
        } catch (SQLException e) {
            m_connection.getLogger().logException(methodCall, e);
            throw e;
        }
    }

    @Override
    public void addBatch() throws SQLException {
        m_currentBatch.add(m_sql);
        super.addBatch();
    }

    @Override
    public void addBatch(final String sql) throws SQLException {
        m_currentBatch.add(sql);
        super.addBatch(sql);
    }

    @Override
    public void clearBatch() throws SQLException {
        super.clearBatch();
        m_currentBatch.clear();
    }

    @Override
    public String getClassType() {
        return "PreparedStatement";
    }

    @Override
    public Long getConnectionID() {
        return m_connection.getConnectionID();
    }

    // Abstract

    @Override
    protected ResultSet wrap(final ResultSet resultSet) throws SQLException {
        return m_connection.wrap(this, resultSet);
    }

}
