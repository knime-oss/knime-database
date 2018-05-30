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
 *   May 09, 2018 (Noemi_Balassa): created
 */
package org.knime.database.connection.impl.monitored;

import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;

import org.knime.core.node.ExecutionMonitor;
import org.knime.database.connection.impl.AbstractResultSetWrapper;

/**
 * {@link ResultSet} wrapper that assigns an {@link ExecutionMonitor} for reporting or receiving execution updates.
 *
 * @author Noemi Balassa
 */
public class MonitoredResultSet extends AbstractResultSetWrapper {

    private static Statement requireMonitoredStatement(final Statement statement) {
        if (statement != null && !(statement instanceof MonitoredStatement)
            && !(statement instanceof MonitoredPreparedStatement)
            && !(statement instanceof MonitoredCallableStatement)) {
            throw new IllegalArgumentException("statement must be a monitored statement");
        }
        return statement;
    }

    private final MonitoredConnection m_connection;

    /**
     * Constructs a {@link MonitoredConnection}.
     *
     * @param connection the {@link MonitoredConnection} object that indirectly or directly produces the result set.
     * @param statement the {@link Statement} object that produces the result set. May be {@code null}.
     * @param resultSet the {@link ResultSet} object to wrap.
     * @throws IllegalArgumentException if {@code statement} is not {@code null} and not an instance of either
     *             {@link MonitoredStatement}, {@link MonitoredPreparedStatement}, or
     *             {@link MonitoredCallableStatement}.
     */
    public MonitoredResultSet(final MonitoredConnection connection, final Statement statement,
        final ResultSet resultSet) {
        super(requireMonitoredStatement(statement), resultSet);
        m_connection = Objects.requireNonNull(connection, "connection");
    }

    @Override
    protected Array wrap(final Array array) throws SQLException {
        return m_connection.wrap(array);
    }

}
