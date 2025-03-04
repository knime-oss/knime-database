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
package org.knime.database.connection.impl;

import static java.util.Objects.requireNonNull;

import java.sql.Connection;
import java.sql.SQLException;

import org.knime.core.node.NodeLogger;
import org.knime.database.connection.wrappers.AbstractConnectionWrapper;

/**
 * {@link Connection} wrapper that lets its wrapped connection be returned to its manager, i.e.&nbsp;relinquished.
 * <p>
 * This class' closed status reflects whether its wrapped connection has been relinquished and/or closed.
 * </p>
 *
 * @author Noemi Balassa
 */
public abstract class AbstractRelinquishableConnection extends AbstractConnectionWrapper {
    private static final NodeLogger LOGGER = NodeLogger.getLogger(AbstractRelinquishableConnection.class);

    private final DBConnectionManager m_manager;

    private boolean m_relinquished;

    /**
     * Constructs a {@link AbstractRelinquishableConnection} object.
     *
     * @param connection the {@link Connection} object to wrap.
     * @param manager the manager of the connection.
     */
    protected AbstractRelinquishableConnection(final Connection connection, final DBConnectionManager manager) {
        super(connection);
        m_manager = requireNonNull(manager, "manager");
    }

    @Override
    public void close() throws SQLException {
        relinquishConnection();
    }

    @Override
    public boolean isClosed() throws SQLException {
        if (m_relinquished) {
            return true;
        }
        if (super.isClosed()) {
            //the connection has been closed by the server but hasn't been relinquished -> relinquish it!
            LOGGER.debug("Connection closed by the database server. Relinquishing connection...");
            relinquishConnection();
            return true;
        }
        return false;
    }

    private void relinquishConnection() {
        if (!m_relinquished) {
            m_manager.relinquishConnection(this);
            LOGGER.debug("The connection has been relinquished.");
        }
    }

    @Override
    protected void ensureOpenConnectionWrapper() throws SQLException {
        if (isClosed()) {
            final StringBuilder buffer = new StringBuilder("Connection has already been ");
            if (m_relinquished) {
                buffer.append("relinquished");
                if (super.isClosed()) {
                    buffer.append(" and closed");
                }
            } else {
                buffer.append("closed");
            }
            throw new SQLException(buffer.append('.').toString());
        }
    }

    /**
     * Marks this object as a wrapper whose connection has been relinquished.
     */
    void markRelinquished() {
        m_relinquished = true;
    }
}
