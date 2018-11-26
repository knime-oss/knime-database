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
 *   Sep 21, 2017 (Tobias): created
 */
package org.knime.database.session.impl;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Objects;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.connection.ConnectionProvider;
import org.knime.database.connection.impl.DBConnectionManagerAttributes;
import org.knime.database.connection.impl.monitored.MonitoredConnection;
import org.knime.database.connection.transaction.TransactionConnection;
import org.knime.database.connection.transaction.impl.TransactionalConnection;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.session.DBSession;

/**
 * {@link DBSession} implementation that supports a single transaction.
 *
 * @author Noemi Balassa
 * @author Tobias Koetter
 */
public abstract class TransactionDBSession implements CloseableDBSession {

    private static class TransactionalConnectionProvider implements ConnectionProvider {
        private final AttributeValueRepository m_attributeValues;

        private final TransactionConnection m_transactionalConnection;

        TransactionalConnectionProvider(final AttributeValueRepository attributeValues,
            final TransactionConnection transactionalConnection) {
            m_attributeValues = Objects.requireNonNull(attributeValues, "attributeValues");
            m_transactionalConnection = Objects.requireNonNull(transactionalConnection, "transactionalConnection");
        }

        @Override
        public Connection getConnection(final ExecutionMonitor monitor) throws SQLException {
            // The monitor may be different each time the method is called.
            return monitor != null
                && m_attributeValues.get(DBConnectionManagerAttributes.ATTRIBUTE_STATEMENT_CANCELLATION_ENABLED)
                    ? new MonitoredConnection(m_transactionalConnection, monitor,
                        m_attributeValues
                            .get(DBConnectionManagerAttributes.ATTRIBUTE_STATEMENT_CANCELLATION_POLLING_PERIOD))
                    : m_transactionalConnection;
        }
    }

    private DBSession m_session;

    private final ConnectionProvider m_connectionProvider;

    /**
     * Constructs a {@link TransactionDBSession}.
     *
     * @param session the original {@link DBSession} that should be wrapped in a transaction
     * @throws SQLException if a database error occurs.
     */
    public TransactionDBSession(final DBSession session) throws SQLException {
        m_session = session;
        final TransactionalConnection connection;
        try {
            connection = new TransactionalConnection(m_session.getConnectionProvider().getConnection(null));
        } catch (final CanceledExecutionException canceledException) {
            throw new RuntimeException(canceledException.getMessage(), canceledException);
        }
        try {
            m_connectionProvider = new TransactionalConnectionProvider(session.getAttributeValues(), connection);
        } catch (Error | RuntimeException error) {
            try (Connection connectionToClose = connection) {
                throw error;
            }
        }
    }

    @Override
    public ConnectionProvider getConnectionProvider() {
        return m_connectionProvider;
    }

}
