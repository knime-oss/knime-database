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

package org.knime.node.workflow.migration.model;

import static java.util.Collections.emptyMap;
import static java.util.Collections.emptySet;
import static java.util.Collections.unmodifiableSet;
import static java.util.Objects.requireNonNull;
import static org.knime.node.workflow.migration.util.Strings.DEFAULT_INDENT_SIZE;
import static org.knime.node.workflow.migration.util.Strings.addSpace;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.knime.core.node.port.PortType;
import org.knime.core.node.port.flowvariable.FlowVariablePortObject;
import org.knime.core.node.workflow.ConnectionContainer;
import org.knime.core.node.workflow.ConnectionID;
import org.knime.core.node.workflow.NodePort;

/**
 * A port of a node within a workflow migration model.
 *
 * @author Noemi Balassa
 */
public class MigrationNodePort {

    private static void appendConnectionList(final StringBuilder buffer, final Set<MigrationNodeConnection> connections,
        final int indentSize) {
        if (!connections.isEmpty()) {
            boolean separate = false;
            for (final MigrationNodeConnection connection : connections) {
                if (separate) {
                    buffer.append(',');
                } else {
                    separate = true;
                }
                addSpace(buffer.append('\n'), indentSize).append(connection);
            }
        }
    }

    private final Set<MigrationNodeConnection> m_connections;

    private final String m_id;

    private final boolean m_input;

    private final Set<MigrationNodeConnection> m_metaconnections;

    private final MigrationNode m_migrationNode;

    private final NodePort m_port;

    private final Set<MigrationNodeConnection> m_unmodifiableConnections;

    private final Set<MigrationNodeConnection> m_unmodifiableMetaconnections;

    /**
     * Constructs a {@link MigrationNodePort} without connections.
     *
     * @param migrationNode the node whose port is constructed.
     * @param input whether the port is an input port ({@code true}) or an output port ({@code false}).
     * @param port the corresponding port implementation on the node container.
     * @throws NullPointerException if {@code migrationNode} or {@code port} is {@code null}.
     */
    MigrationNodePort(final MigrationNode migrationNode, final boolean input, final NodePort port) {
        this(migrationNode, input, port, emptySet(), emptySet(), emptyMap(), emptyMap());
    }

    /**
     * Constructs a {@link MigrationNodePort}.
     *
     * @param migrationNode the node whose port is constructed.
     * @param input whether the port is an input port ({@code true}) or an output port ({@code false}).
     * @param port the corresponding port implementation on the node container.
     * @param connections the connections to or from the port. (Only available when the model for an existing node is
     *            being created.)
     * @param metaconnections the connections to or from the port at a metanode boundary, connected either to nodes
     *            within the sub-workflow or other ports on the same metanode's boundary.
     * @param originalModelConnections the node connections in the containing workflow, associated with their original
     *            unique identifiers.
     * @param originalModelMetaconnections the metanode connections within the contained workflow, associated with their
     *            original unique identifiers.
     * @throws NullPointerException if {@code migrationNode}, {@code port}, {@code connections},
     *             {@code metaconnections}, {@code originalModelConnections}, or {@code originalModelMetaonnections} is
     *             {@code null}.
     */
    MigrationNodePort(final MigrationNode migrationNode, final boolean input, final NodePort port,
        final Set<ConnectionContainer> connections, final Set<ConnectionContainer> metaconnections,
        final Map<ConnectionID, MigrationNodeConnection> originalModelConnections,
        final Map<ConnectionID, MigrationNodeConnection> originalModelMetaconnections) {
        m_migrationNode = requireNonNull(migrationNode, "migrationNode");
        m_port = requireNonNull(port, "port");
        if (input) {
            m_id = "[" + port.getPortIndex() + "]->" + migrationNode.getId();
        } else {
            m_id = migrationNode.getId() + "->[" + port.getPortIndex() + ']';
        }
        m_input = input;
        // Regular connections
        if (requireNonNull(connections, "connections").isEmpty()) {
            m_connections = emptySet();
            m_unmodifiableConnections = emptySet();
        } else {
            final Set<MigrationNodeConnection> migrationNodeConnections = new HashSet<>(connections.size());
            for (final ConnectionContainer connection : connections) {
                final MigrationNodeConnection migrationNodeConnection = originalModelConnections
                    .computeIfAbsent(connection.getID(), id -> new MigrationNodeConnection(connection));
                if (input) {
                    migrationNodeConnection.setDestinationPort(this);
                } else {
                    migrationNodeConnection.setSourcePort(this);
                }
                migrationNodeConnections.add(migrationNodeConnection);
            }
            m_connections = migrationNodeConnections;
            m_unmodifiableConnections = unmodifiableSet(migrationNodeConnections);
        }
        // Metanode-only connections
        if (requireNonNull(metaconnections, "metaconnections").isEmpty()) {
            m_metaconnections = emptySet();
            m_unmodifiableMetaconnections = emptySet();
        } else {
            final Set<MigrationNodeConnection> metanodeConnections = new HashSet<>(metaconnections.size());
            for (final ConnectionContainer connection : metaconnections) {
                final MigrationNodeConnection metanodeConnection = originalModelMetaconnections
                    .computeIfAbsent(connection.getID(), id -> new MigrationNodeConnection(connection));
                if (input) {
                    metanodeConnection.setSourcePort(this);
                } else {
                    metanodeConnection.setDestinationPort(this);
                }
                metanodeConnections.add(metanodeConnection);
            }
            m_metaconnections = metanodeConnections;
            m_unmodifiableMetaconnections = unmodifiableSet(metanodeConnections);
        }
    }

    @Override
    public boolean equals(final Object obj) {
        if (obj == this) {
            return true;
        }
        if (obj == null || obj.getClass() != getClass()) {
            return false;
        }
        final MigrationNodePort other = (MigrationNodePort)obj;
        return m_migrationNode == other.m_migrationNode && m_id.equals(other.m_id);
    }

    /**
     * Gets the connections between this port and others.
     *
     * @return a set of {@link MigrationNodeConnection} objects.
     */
    public Set<MigrationNodeConnection> getConnections() {
        return m_unmodifiableConnections;
    }

    /**
     * Gets the unique identifier of this node port within the containing workflow.
     *
     * @return the unique identifier of this node port.
     */
    public String getId() {
        return m_id;
    }

    /**
     * Gets the index of this port.
     *
     * @return an {@code int} value.
     */
    public int getIndex() {
        return m_port.getPortIndex();
    }

    /**
     * Gets the connections between this port on a metanode boundary and either nodes within the boundary or other ports
     * on the same metanode boundary.
     *
     * @return a set of {@link MigrationNodeConnection} objects.
     */
    public Set<MigrationNodeConnection> getMetaconnections() {
        return m_unmodifiableMetaconnections;
    }

    /**
     * Gets the node whose port this instance is.
     *
     * @return a {@link MigrationNode} object.
     */
    public MigrationNode getMigrationNode() {
        return m_migrationNode;
    }

    /**
     * Gets the type of this port.
     *
     * @return a {@link PortType} object.
     */
    public PortType getType() {
        return m_port.getPortType();
    }

    @Override
    public int hashCode() {
        return m_id.hashCode();
    }

    /**
     * Gets whether this port is connected.
     *
     * @return {@code true} iff this port has at least one connection that has not (yet) been permanently removed.
     */
    public boolean isConnected() {
        for (final MigrationNodeConnection connection : m_connections) {
            if (connection.getStatus() != MigrationNodeConnection.Status.REMOVED) {
                return true;
            }
        }
        return false;
    }

    /**
     * Gets whether this port is an input port ({@code true}) or an output port ({@code false}).
     *
     * @return {@code true} if this is an input port, {@code false} if it is an output port.
     */
    public boolean isInputPort() {
        return m_input;
    }

    /**
     * Gets whether this port is mandatory. E.g. the flow variable ports on most nodes.
     *
     * @return {@code true} iff this port is mandatory and cannot be removed.
     */
    public boolean isMandatory() {
        return !m_migrationNode.isOriginalMetanode() && m_port.getPortIndex() == 0
            && m_port.getPortType().equals(FlowVariablePortObject.TYPE);
    }

    @Override
    public String toString() {
        return toString(0);
    }

    /**
     * Returns an indented string representation of this port.
     *
     * @param indentSize the size of the indent before every line.
     * @return an indented string representation of this node.
     */
    public String toString(final int indentSize) {
        final int childIndentSize = indentSize + DEFAULT_INDENT_SIZE;
        final StringBuilder buffer = new StringBuilder();
        addSpace(buffer, indentSize).append("MigrationNodePort(id=").append(m_id).append(", type=")
            .append(m_port.getPortType()).append(", name=").append(m_port.getPortName()).append(", node=")
            .append(m_migrationNode.toShortString()).append(", connections=[");
        appendConnectionList(buffer, getConnections(), childIndentSize);
        addSpace(buffer.append('\n'), indentSize).append("], metaconnections=[");
        appendConnectionList(buffer, getMetaconnections(), childIndentSize);
        return addSpace(buffer.append('\n'), indentSize).append("])").toString();
    }

}
