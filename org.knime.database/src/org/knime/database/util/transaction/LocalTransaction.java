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
 * ------------------------------------------------------------------------
 */
package org.knime.database.util.transaction;

import static java.util.Objects.requireNonNull;
import static org.knime.database.connection.DBConnectionManagerAttributes.ATTRIBUTE_TRANSACTION_ENABLED;

import java.sql.Connection;
import java.sql.SQLException;

import org.knime.database.session.DBSession;

/**
 * An object that groups statements into a local, small-scale transaction, until it is closed, by disabling the
 * auto-commit mode of a connection if the mode is enabled and transactions are enabled in the session settings.
 * <p>
 * If the described conditions do not permit the mode change, only {@linkplain #isActive() inactive} local transactions,
 * which do not affect the connection, can be created.
 * </p>
 * <p>
 * An {@linkplain #isActive() inactive} local transaction object's methods do not throw any exception.
 * </p>
 * <p>
 * Instances of this class are not thread-safe.
 * </p>
 *
 * @author Noemi Balassa
 */
public class LocalTransaction implements AutoCloseable {

    private final Connection m_connection;

    private boolean m_active;

    /**
     * Constructs a {@link LocalTransaction} object.
     *
     * @param connection the database connection whose auto-commit mode to disable if transactions are supported.
     * @param session the current database session.
     * @throws SQLException if a database error occurs.
     */
    public LocalTransaction(final Connection connection, final DBSession session) throws SQLException {
        m_connection = requireNonNull(connection, "connection");
        final boolean active =
            requireNonNull(session, "session").getAttributeValues().get(ATTRIBUTE_TRANSACTION_ENABLED)
                && connection.getAutoCommit();
        if (active) {
            connection.setAutoCommit(false);
        }
        m_active = active;
    }

    /**
     * Commits this local transaction. If this transaction is not active, this method is a no-op.
     *
     * @throws SQLException if a database error occurs.
     * @see Connection#commit()
     * @see #isActive()
     */
    public void commit() throws SQLException {
        if (m_active) {
            m_connection.commit();
        }
    }

    /**
     * Closes this local transaction, enabling auto-commit mode again if this transaction is {@linkplain #isActive()
     * active}. If this transaction is not active, this method is a no-op.
     *
     * @throws SQLException if a database error occurs.
     * @see #isActive()
     */
    @Override
    public void close() throws SQLException {
        if (m_active) {
            m_active = false;
            m_connection.setAutoCommit(true);
        }
    }

    /**
     * Rolls this local transaction back. If this transaction is not active, this method is a no-op.
     *
     * @throws SQLException if a database error occurs.
     * @see Connection#rollback()
     * @see #isActive()
     */
    public void rollback() throws SQLException {
        if (m_active) {
            m_connection.rollback();
        }
    }

    /**
     * Gets whether this local transaction is active. An inactive transaction, for whom this method returns
     * {@code false}, does not affect the connection in any way.
     *
     * @return {@code true} iff this local transaction is active and performs operations on the connection.
     */
    public boolean isActive() {
        return m_active;
    }

}
