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
 *   Sep 20, 2018 (Noemi_Balassa): created
 */
package org.knime.node.workflow.migration.model;

import static java.util.Objects.requireNonNull;

import org.knime.core.node.workflow.ConnectionContainer;
import org.knime.core.node.workflow.ConnectionContainer.ConnectionType;

/**
 * A connection between nodes within a workflow migration model.
 *
 * @author Noemi Balassa
 */
public class MigrationNodeConnection {

    /**
     * The possible states of a connection in a workflow migration model.
     *
     * @author Noemi Balassa
     */
    public enum State {
            /**
             * The connection is not to be changed.
             */
            ORIGINAL,
            /**
             * The connection is to be removed.
             */
            TO_BE_REMOVED(ORIGINAL),
            /**
             * The connection has been removed.
             */
            REMOVED(TO_BE_REMOVED),
            /**
             * The connection has been removed but it is to be restored.
             */
            TO_BE_RESTORED(ORIGINAL),
            /**
             * The connection has been successfully restored.
             */
            RESTORED(TO_BE_RESTORED),
            /**
             * The connection is to be newly added.
             */
            TO_BE_ADDED,
            /**
             * The connection has been successfully added.
             */
            ADDED(TO_BE_ADDED);

        private final State m_previous;

        /**
         * Constructs a {@link State}.
         */
        State() {
            m_previous = null;
        }

        /**
         * Constructs a {@link State} with a required previous state.
         *
         * @param previous a required previous state.
         */
        State(final State previous) {
            m_previous = requireNonNull(previous, "previous");
        }

        /**
         * Gets the required previous state of the connection.
         *
         * @return the required previous state.
         */
        public State getPrevious() {
            return m_previous;
        }
    }

    private final ConnectionContainer m_connection;

    private MigrationNodePort m_destinationPort;

    private String m_id;

    private MigrationNodePort m_sourcePort;

    private State m_state = State.ORIGINAL;

    /**
     * Constructs a {@link MigrationNodeConnection}.
     *
     * @param connection the container of the connection within the workflow.
     * @throws NullPointerException if {@code connection} is {@code null}.
     */
    MigrationNodeConnection(final ConnectionContainer connection) {
        m_connection = requireNonNull(connection, "connection");
    }

    /**
     * Constructs a {@link MigrationNodeConnection}.
     *
     * @param connection the container of the connection within the workflow.
     * @param sourcePort the source port.
     * @param destinationPort the destination port.
     * @throws NullPointerException if {@code connection}, {@code sourcePort}, or {@code destinationPort} is
     *             {@code null}.
     */
    MigrationNodeConnection(final ConnectionContainer connection, final MigrationNodePort sourcePort,
        final MigrationNodePort destinationPort) {
        m_connection = requireNonNull(connection, "connection");
        m_sourcePort = requireNonNull(sourcePort, "sourcePort");
        m_destinationPort = requireNonNull(destinationPort, "destinationPort");
        m_state = State.ADDED;
    }

    /**
     * Gets the destination port to which this connection is connected, i.e. the destination of the data that gets
     * transmitted through this connection.
     *
     * @return a {@link MigrationNodePort} object.
     */
    public MigrationNodePort getDestinationPort() {
        final MigrationNodePort destinationPort = m_destinationPort;
        if (destinationPort == null) {
            throw new IllegalStateException("The destination port has not been initialized!");
        }
        return m_destinationPort;
    }

    /**
     * Gets the unique identifier of this node connection within the containing workflow.
     *
     * @return the unique identifier of this node connection.
     */
    public String getId() {
        final String id = m_id;
        if (id == null) {
            throw new IllegalStateException("The destination or source port has not been initialized!");
        }
        return id;
    }

    /**
     * Gets the source port to which this connection is connected, i.e. the source of the data that gets transmitted
     * through this connection.
     *
     * @return a {@link MigrationNodePort} object.
     */
    public MigrationNodePort getSourcePort() {
        final MigrationNodePort sourcePort = m_sourcePort;
        if (sourcePort == null) {
            throw new IllegalStateException("The source port has not been initialized!");
        }
        return sourcePort;
    }

    /**
     * Gets the state of this connection.
     *
     * @return the state of this connection.
     */
    public State getState() {
        return m_state;
    }

    /**
     * Gets the type of the connection.
     *
     * @return a {@link ConnectionType} constant.
     */
    public ConnectionType getType() {
        return m_connection.getType();
    }

    /**
     * Gets whether this connection is connected to a port on a sub-workflow boundary.
     *
     * @return {@code true} iff this connection is at a sub-workflow boundary.
     */
    public boolean isMetaconnection() {
        return getType() != ConnectionType.STD;
    }

    @Override
    public String toString() {
        return "MigrationNodeConnection(id=" + m_id + ", state=" + m_state + ", container=" + m_connection
            + ", metaconnection=" + isMetaconnection() + ')';
    }

    /**
     * Gets the container of this connection.
     *
     * @return a {@link ConnectionContainer} object.
     */
    ConnectionContainer getConnectionContainer() {
        if (m_connection == null) {
            throw new UnsupportedOperationException("There is no associated container in the workflow.");
        }
        return m_connection;
    }

    /**
     * Sets the destination port of this connection.
     *
     * @param destinationPort the destination port.
     */
    void setDestinationPort(final MigrationNodePort destinationPort) {
        if (m_destinationPort != null) {
            throw new IllegalStateException("The destination port has already been initialized!");
        }
        m_destinationPort = requireNonNull(destinationPort, "destinationPort");
        setId();
    }

    /**
     * Sets the source port of this connection.
     *
     * @param sourcePort the source port.
     */
    void setSourcePort(final MigrationNodePort sourcePort) {
        if (m_sourcePort != null) {
            throw new IllegalStateException("The source port has already been initialized!");
        }
        m_sourcePort = requireNonNull(sourcePort, "sourcePort");
        setId();
    }

    /**
     * Sets the state of this connection.
     *
     * @param state the new state of the connection.
     * @throws IllegalStateException of the current state of this connection is not the {@linkplain State#getPrevious()
     *             required previous state} of the new state.
     * @throws NullPointerException if {@code state} is {@code null}.
     */
    void setState(final State state) {
        if (requireNonNull(state, "state").getPrevious() != m_state) {
            throw new IllegalStateException(
                "Node connection migration state transition is not possible from " + m_state + " to " + state + '.');
        }
        m_state = state;
    }

    private void setId() {
        final MigrationNodePort destinationPort = m_destinationPort;
        final MigrationNodePort sourcePort = m_sourcePort;
        if (destinationPort != null && sourcePort != null) {
            m_id = sourcePort.getId() + "-->" + destinationPort.getId();
        }
    }

}
