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

package org.knime.workflow.migration;

import static java.util.Collections.emptyList;
import static java.util.Collections.emptyMap;
import static java.util.Collections.emptySet;
import static java.util.Collections.unmodifiableList;
import static java.util.Collections.unmodifiableSet;
import static java.util.Objects.requireNonNull;
import static org.knime.workflow.migration.MigrationMessage.Severity.INFORMATION;
import static org.knime.workflow.migration.MigrationMessage.Severity.WARNING;
import static org.knime.workflow.migration.MigrationNodeMatchResult.NO_MATCH;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.knime.core.node.BufferedDataTable;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeModel;
import org.knime.core.node.context.ModifiableNodeCreationConfiguration;
import org.knime.core.node.port.MetaPortInfo;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortType;
import org.knime.core.node.workflow.ConnectionContainer;
import org.knime.core.node.workflow.ConnectionContainer.ConnectionType;
import org.knime.core.node.workflow.NodeContainer;
import org.knime.core.node.workflow.NodeID;
import org.knime.core.node.workflow.WorkflowManager;
import org.knime.core.util.Pair;
import org.knime.workflow.migration.model.MigrationNode;
import org.knime.workflow.migration.model.MigrationNodeConnection;
import org.knime.workflow.migration.model.MigrationNodePort;
import org.knime.workflow.migration.model.MigrationWorkflow;

/**
 * Container with methods that support the migration of the nodes and connections of a (sub-)workflow.
 *
 * @author Noemi Balassa
 */
public class WorkflowMigrationManager {

    @FunctionalInterface
    private interface Visitor<T> {
        /**
         * Accepts a graph element. If this method returns {@code false} then further elements <strong>may not
         * be</strong> visited, depending on the graph traversal algorithm.
         *
         * @param t the element to accept.
         * @return {@code true} iff traversal of the graph is to be continued.
         * @throws MigrationException if an error occurs during the operation.
         */
        boolean accept(T t) throws MigrationException;
    }

    private static final NodeLogger LOGGER = NodeLogger.getLogger(WorkflowMigrationManager.class);

    private static final MetaPortInfo[] EMPTY_METAPORT_INFO_ARRAY = new MetaPortInfo[0];

    private static final PortType[] NO_PORTS = {};

    private static final Visitor<Object> NOOP_VISITOR = object -> true;

    /**
     * Tests whether two port types could be connected.
     *
     * @param sourcePortType the type of the source port.
     * @param destinationPortType the type of the destination port.
     * @return {@code true} iff the two port types are compatible.
     * @throws NullPointerException if {@code sourcePortType} or {@code destinationPortType} is {@code null}.
     */
    static boolean connectable(final PortType sourcePortType, final PortType destinationPortType) {
        final Class<? extends PortObject> sourceClass =
            requireNonNull(sourcePortType, "sourcePortType").getPortObjectClass();
        final Class<? extends PortObject> destinationClass =
            requireNonNull(destinationPortType, "destinationPortType").getPortObjectClass();
        return sourceClass == destinationClass
            || !(sourceClass == BufferedDataTable.class ^ destinationClass == BufferedDataTable.class)
                && (sourceClass.isAssignableFrom(destinationClass) || destinationClass.isAssignableFrom(sourceClass));
    }

    /**
     * Gets the common (sub-)workflow of two ports, in which a connection between them can be created.
     *
     * @param sourcePort the source port.
     * @param destinationPort the destination port.
     * @param connectionType the type of the connection that would be made between the two ports.
     * @return the common (sub-)workflow manager.
     * @throws NullPointerException if {@code sourcePort}, {@code destinationPort}, or {@code connectionType} is
     *             {@code null}.
     * @throws IllegalArgumentException if no common (sub-)workflow exists for the arguments.
     */
    static WorkflowManager getWorkflowManager(final MigrationNodePort sourcePort,
        final MigrationNodePort destinationPort, final ConnectionType connectionType) {
        requireNonNull(sourcePort, "sourcePort");
        final MigrationNode destinationNode = requireNonNull(destinationPort, "destinationPort").getMigrationNode();
        requireNonNull(connectionType, "connectionType");
        final MigrationWorkflow destinationWorkflow = destinationNode.getMigrationWorkflow();
        final MigrationWorkflow destinationSubWorkflow = destinationNode.getMigrationSubWorkflow();
        if (destinationSubWorkflow == null) {
            // +------+    +-----+
            // |      |    |     |
            // | s->d | or s->d  |
            // |      |    |     |
            // +------+    +-----+
            return destinationWorkflow.getWorkflowManager();
        }
        final MigrationNode sourceNode = sourcePort.getMigrationNode();
        final MigrationWorkflow sourceWorkflow = sourceNode.getMigrationWorkflow();
        final MigrationWorkflow sourceSubWorkflow = sourceNode.getMigrationSubWorkflow();
        if (sourceWorkflow == destinationWorkflow && connectionType == ConnectionType.STD) {
            // +------+
            // |      |
            // | s->d |
            // |      |
            // +------+
            return sourceWorkflow.getWorkflowManager();
        } else if (sourceSubWorkflow == null || destinationSubWorkflow == sourceWorkflow) {
            // +-----+    +-----+
            // |     |    |     |
            // |  s->d +? |     s
            // |     |    |     |
            // +-----+    +-----+
            return sourceWorkflow.getWorkflowManager();
        } else if (sourceSubWorkflow == destinationSubWorkflow && connectionType == ConnectionType.WFMTHROUGH) {
            // +-----+
            // |     |
            // s---->d
            // |     |
            // +-----+
            return destinationSubWorkflow.getWorkflowManager();
        } else if (destinationWorkflow == sourceSubWorkflow) {
            // +-----+   +-----+
            // |     |   |     |
            // s->d  | + d     |
            // |     |   |     |
            // +-----+   +-----+
            return destinationWorkflow.getWorkflowManager();
        } else {
            throw new IllegalArgumentException(
                "No common (sub-)workflow found for the two ports and the connection type.");
        }
    }

    private static void changeMetanodeInputPorts(final MigrationNode migrationNode,
        final List<MetaPortInfo> metaportInfo) {
        final WorkflowManager workflowManager =
            migrationNode.getMigrationWorkflow().getWorkflowManager();
        if (migrationNode.isOriginalMetanode()) {
            workflowManager.changeMetaNodeInputPorts(migrationNode.getOriginalNodeId(),
                metaportInfo.toArray(EMPTY_METAPORT_INFO_ARRAY));
        } else { // Component
            workflowManager.changeSubNodeInputPorts(migrationNode.getOriginalNodeId(),
                metaportInfo.toArray(EMPTY_METAPORT_INFO_ARRAY));
        }
    }

    private static void changeMetanodeOutputPorts(final MigrationNode migrationNode,
        final List<MetaPortInfo> metaportInfo) {
        final WorkflowManager workflowManager =
            migrationNode.getMigrationWorkflow().getWorkflowManager();
        if (migrationNode.isOriginalMetanode()) {
            workflowManager.changeMetaNodeOutputPorts(migrationNode.getOriginalNodeId(),
                metaportInfo.toArray(EMPTY_METAPORT_INFO_ARRAY));
        } else { // Component
            workflowManager.changeSubNodeOutputPorts(migrationNode.getOriginalNodeId(),
                metaportInfo.toArray(EMPTY_METAPORT_INFO_ARRAY));
        }
    }

    private static MigrationMessage<MigrationNodeConnection>
        connectionRestorationFailureMessage(final MigrationNodeConnection connection, final String reason) {
        requireNonNull(connection, "connection");
        requireNonNull(reason, "reason");
        return new MigrationMessage<>(connection, WARNING,
            "The connection  could not be restored because ".concat(reason));
    }

    private static Set<MigrationNodePort>
        getNonMetaDestinationPortsThroughOriginalConnections(final MigrationNodePort sourcePort) {
        final List<MigrationNodePort> ports = new ArrayList<>();
        ports.add(requireNonNull(sourcePort, "sourcePort"));
        final Set<MigrationNodePort> result = new LinkedHashSet<>();
        for (int i = 0; i < ports.size(); ++i) {
            final MigrationNodePort port = ports.get(i);
            final MigrationNode destinationNode = port.getMigrationNode();
            final Set<MigrationNodeConnection> outputConnections =
                port.isInputPort()
                    ? destinationNode.isOriginalMetanode() ? port.getMetaconnections()
                        : destinationNode.isOriginalComponent()
                            ? destinationNode.getVirtualSourceNode().getOriginalOutputPorts().get(port.getIndex())
                                .getConnections()
                            : destinationNode.isOriginalVirtual() ? destinationNode.getComponent()
                                .getOriginalOutputPorts().get(port.getIndex()).getConnections() : null
                    : port.getConnections();
            if (outputConnections == null) {
                if (port == sourcePort) {
                    throw new IllegalArgumentException("sourcePort is not a possible source: " + sourcePort);
                }
                if (destinationNode.getStatus() == MigrationNode.Status.ORIGINAL) {
                    result.add(port);
                }
                final MigrationNodePort newDestinationPort = destinationNode.getNewPortAssociatedWith(port);
                if (newDestinationPort != null) {
                    result.add(newDestinationPort);
                }
                continue;
            }
            if (outputConnections.isEmpty()) {
                continue;
            }
            int insertIndex = i;
            for (final MigrationNodeConnection outputConnection : outputConnections) {
                if (outputConnection.getStatus() != MigrationNodeConnection.Status.REMOVED) {
                    ports.add(++insertIndex, outputConnection.getDestinationPort());
                }
            }
        }
        return result;
    }

    private static MigrationNodePort
        getNonMetaSourcePortThroughOriginalConnections(final MigrationNodePort destinationPort) {
        MigrationNodePort port = requireNonNull(destinationPort, "destinationPort");
        for (;;) {
            final MigrationNode sourceNode = port.getMigrationNode();
            final Set<MigrationNodeConnection> inputConnections =
                port.isInputPort() ? port.getConnections()
                    : sourceNode.isOriginalMetanode() ? port.getMetaconnections() : sourceNode.isOriginalComponent()
                        ? sourceNode.getVirtualDestinationNode().getOriginalInputPorts().get(port.getIndex())
                            .getConnections()
                        : sourceNode.isOriginalVirtual()
                            ? sourceNode.getComponent().getOriginalInputPorts().get(port.getIndex()).getConnections()
                            : null;
            if (inputConnections == null) {
                if (port == destinationPort) {
                    throw new IllegalArgumentException(
                        "destinationPort is not a possible destination: " + destinationPort);
                }
                return sourceNode.getStatus() == MigrationNode.Status.ORIGINAL ? port
                    : sourceNode.getNewPortAssociatedWith(port);
            }
            if (inputConnections.isEmpty()) {
                return null;
            }
            MigrationNodePort sourcePort = null;
            for (final MigrationNodeConnection inputConnection : inputConnections) {
                if (inputConnection.getStatus() != MigrationNodeConnection.Status.REMOVED) {
                    if (sourcePort != null) {
                        throw new IllegalStateException(
                            "There are multiple active input connections to the port: " + port);
                    }
                    sourcePort = inputConnection.getSourcePort();
                }
            }
            if (sourcePort == null) {
                return null;
            }
            port = sourcePort;
        }
    }

    private static WorkflowManager getWorkflowManager(final MigrationNodeConnection connection) {
        return getWorkflowManager(requireNonNull(connection, "connection").getSourcePort(),
            connection.getDestinationPort(), connection.getType());
    }

    private static boolean isPrecedingNodeNotVisited(final List<MigrationNodePort> ports,
        final BitSet visitedNodeInputPorts, final BitSet visitedNodeOutputPorts) {
        for (final MigrationNodePort port : ports) {
            for (final MigrationNodeConnection connection : port.getConnections()) {
                final ConnectionType connectionType = connection.getType();
                if (!(connectionType == ConnectionType.STD ? visitedNodeOutputPorts : visitedNodeInputPorts)
                    .get(connection.getSourcePort().getMigrationNode().getId())) {
                    // Sanity check: visitedNodeInputPorts should contain the metanode.
                    assert connectionType == ConnectionType.STD;
                    return true;
                }
            }
        }
        return false;
    }

    private static Map<MigrationNodePort, Integer> migrateInputMetaports(final AbstractMigrationWorkflow workflow,
        final MigrationNode migrationNode, final Set<MigrationNodePort> portsToKeep,
        final Map<MigrationNodePort, MigrationNodePort> metaToSourcePort,
        final Map<MigrationNodePort, Set<MigrationNodePort>> metaToDestinationPorts,
        final Map<MigrationNodePort, Map<MigrationNodePort, Set<MigrationNodePort>>> sourceToMetaToDestinationPorts,
        final Map<MigrationNodePort, Map<PortType, Pair<Integer, Set<MigrationNodePort>>>> // Forced line break.
        sourcePortToMetaportTypeToDestinationPorts) throws MigrationException {
        // Add all the original ports and assign them to original or new non-meta source ports.
        final List<MigrationNodePort> originalInputPorts = migrationNode.getOriginalInputPorts();
        final Map<MigrationNodePort, Integer> originalPortToNewIndex = new LinkedHashMap<>(originalInputPorts.size());
        int index = 0;
        for (final MigrationNodePort port : originalInputPorts) {
            final Set<MigrationNodePort> destinationPorts = new HashSet<>();
            metaToDestinationPorts.put(port, destinationPorts);
            final PortType portType = port.getType();
            final MigrationNodePort nonMetaSourcePort = getNonMetaSourcePortThroughOriginalConnections(port);
            if (nonMetaSourcePort != null) {
                if (metaToSourcePort.put(port, nonMetaSourcePort) != null) {
                    throw new IllegalStateException("There are multiple active input connections to the port: " + port);
                }
                if (connectable(nonMetaSourcePort.getType(), portType)) {
                    sourceToMetaToDestinationPorts
                        .computeIfAbsent(nonMetaSourcePort, sourcePortKey -> new LinkedHashMap<>())
                        .put(port, destinationPorts);
                }
            }
            if (port.isMandatory()) {
                portsToKeep.add(port);
                originalPortToNewIndex.put(port, index++);
            }
        }
        final Map<MigrationNodePort, MigrationNodePort> originalPortToOriginalAlternative =
            new HashMap<>(originalInputPorts.size());
        final List<PortType> newPortTypes = new LinkedList<>();
        for (final MigrationNodePort port : originalInputPorts) {
            final MigrationNodePort sourcePort = metaToSourcePort.get(port);
            if (sourcePort == null) {
                continue; // None of the metaconnections can be restored.
            }
            final PortType portType = port.getType();
            final PortType sourcePortType = sourcePort.getType();
            final Set<MigrationNodePort> destinationPorts = metaToDestinationPorts.get(port);
            if (!destinationPorts.isEmpty()) {
                if (!originalPortToNewIndex.containsKey(port)) {
                    portsToKeep.add(port);
                    originalPortToNewIndex.put(port, index++);
                } else {
                    throw new MigrationException(
                        "The port already has an index ( " + originalPortToNewIndex.get(port) + "): " + port);
                }
            }
            final boolean compatibleWithSource = connectable(sourcePort.getType(), portType);
            portLoop: for (final MigrationNodePort destinationPort // Forced line break.
                    : getNonMetaDestinationPortsThroughOriginalConnections(port)) {
                final PortType destinationPortType = destinationPort.getType();
                if (compatibleWithSource && connectable(portType, destinationPortType)) {
                    if (!originalPortToNewIndex.containsKey(port)) {
                        portsToKeep.add(port);
                        originalPortToNewIndex.put(port, index++);
                    } else if (destinationPorts.isEmpty()) {
                        throw new MigrationException("A port to be kept has also been replaced: " + port);
                    }
                    destinationPorts.add(destinationPort);
                } else if (connectable(sourcePortType, destinationPortType)) {
                    // Find or create a new metaport to connect through
                    // An original port
                    // (e.g. the source that had 2 output ports now only has one that provides all the data)
                    for (final Map.Entry<MigrationNodePort, Set<MigrationNodePort>> entry // Forced line break.
                            : sourceToMetaToDestinationPorts.getOrDefault(sourcePort, emptyMap()).entrySet()) {
                        final MigrationNodePort alternativePort = entry.getKey();
                        if (connectable(alternativePort.getType(), destinationPortType)) {
                            if (originalPortToNewIndex.containsKey(port)) {
                                throw new MigrationException(
                                    "A port having an alternative is also to be kept: " + port);
                            } else {
                                final MigrationNodePort existingAlternativePort =
                                    originalPortToOriginalAlternative.get(port);
                                if (existingAlternativePort == null) {
                                    originalPortToOriginalAlternative.put(port, alternativePort);
                                } else if (existingAlternativePort != alternativePort) {
                                    throw new MigrationException("A port has multiple alternatives: " + port + '\n'
                                        + existingAlternativePort + '\n' + alternativePort);
                                }
                            }
                            entry.getValue().add(destinationPort);
                            if (!originalPortToNewIndex.containsKey(alternativePort)) {
                                portsToKeep.add(port);
                                originalPortToNewIndex.put(alternativePort, index++);
                            }
                            continue portLoop; // This connection is done.
                        }
                    }
                    // A new port
                    final Map<PortType, Pair<Integer, Set<MigrationNodePort>>> metaportTypeToDestinationPorts =
                        sourcePortToMetaportTypeToDestinationPorts.computeIfAbsent(sourcePort,
                            sourcePortKey -> new LinkedHashMap<>());
                    for (final Map.Entry<PortType, Pair<Integer, Set<MigrationNodePort>>> entry // Forced line break.
                            : metaportTypeToDestinationPorts.entrySet()) {
                        if (connectable(entry.getKey(), destinationPortType)) {
                            final Pair<Integer, Set<MigrationNodePort>> indexAndDestinationPorts = entry.getValue();
                            indexAndDestinationPorts.getSecond().add(destinationPort);
                            if (!originalPortToNewIndex.containsKey(port)) {
                                originalPortToNewIndex.put(port, indexAndDestinationPorts.getFirst());
                            } else if (!destinationPorts.isEmpty()) {
                                throw new MigrationException("A port to be replaced is also to be kept: " + port);
                            }
                            continue portLoop; // This connection is done.
                        }
                    }
                    final int newIndex = index++;
                    newPortTypes.add(sourcePortType);
                    assert originalPortToNewIndex.size() + newPortTypes.size() == index;
                    final Set<MigrationNodePort> typeDestinationPorts = new HashSet<>();
                    metaportTypeToDestinationPorts.put(sourcePortType, new Pair<>(newIndex, typeDestinationPorts));
                    typeDestinationPorts.add(destinationPort);
                    if (!originalPortToNewIndex.containsKey(port)) {
                        originalPortToNewIndex.put(port, newIndex);
                    } else if (!destinationPorts.isEmpty()) {
                        throw new MigrationException("A port to be replaced is also to be kept: " + port);
                    }
                }
            }
        }
        // Calculate the new input ports
        final boolean metanode = migrationNode.isOriginalMetanode();
        final MigrationNode virtualNode = metanode ? null : migrationNode.getVirtualSourceNode();
        assert portsToKeep.size() + newPortTypes.size() == index;
        final List<MetaPortInfo> metaportInfo = new ArrayList<>(index);
        int infoIndex = 0;
        // Keep only the original ports still used and add new ports
        for (final Map.Entry<MigrationNodePort, Set<MigrationNodePort>> entry : metaToDestinationPorts.entrySet()) {
            final MigrationNodePort port = entry.getKey();
            if (!entry.getValue().isEmpty() || port.isMandatory()) {
                final int newIndex = originalPortToNewIndex.get(port);
                while (infoIndex < newIndex) {
                    for (final Iterator<PortType> iterator = newPortTypes.iterator(); iterator.hasNext();) {
                        final PortType type = iterator.next();
                        metaportInfo.add(MetaPortInfo.builder().setPortType(type).setNewIndex(infoIndex++).build());
                        iterator.remove();
                    }
                }
                assert infoIndex == newIndex;
                metaportInfo.add(MetaPortInfo.builder().setPortType(port.getType()).setOldIndex(port.getIndex())
                    .setNewIndex(infoIndex++).build());
            }
            for (final MigrationNodeConnection connection : port.getConnections()) {
                if (connection.getStatus() == MigrationNodeConnection.Status.ORIGINAL) {
                    removeConnection(workflow, connection);
                }
            }
            @SuppressWarnings("null") // Wrong branch evaluation
            final Set<MigrationNodeConnection> metaconnections = metanode ? port.getMetaconnections()
                : virtualNode.getOriginalOutputPorts().get(port.getIndex()).getConnections();
            for (final MigrationNodeConnection metaconnection : metaconnections) {
                if (metaconnection.getStatus() == MigrationNodeConnection.Status.ORIGINAL) {
                    removeConnection(workflow, metaconnection);
                }
            }
        }
        for (final PortType type : newPortTypes) {
            metaportInfo.add(MetaPortInfo.builder().setPortType(type).setNewIndex(infoIndex++).build());
        }
        assert metaportInfo.size() == index;
        // Apply the changes
        changeMetanodeInputPorts(migrationNode, metaportInfo);
        for (final Map.Entry<MigrationNodePort, MigrationNodePort> entry : originalPortToOriginalAlternative
            .entrySet()) {
            originalPortToNewIndex.put(entry.getKey(), originalPortToNewIndex.get(entry.getValue()));
        }
        return originalPortToNewIndex;
    }

    private static Map<MigrationNodePort, Integer> migrateOutputMetaports(final AbstractMigrationWorkflow workflow,
        final MigrationNode migrationNode, final Set<MigrationNodePort> portsToKeep,
        final Map<MigrationNodePort, MigrationNodePort> metaToSourcePort,
        final Map<MigrationNodePort, Set<MigrationNodePort>> metaToDestinationPorts,
        final Map<MigrationNodePort, Map<MigrationNodePort, Set<MigrationNodePort>>> sourceToMetaToDestinationPorts,
        final Map<MigrationNodePort, Map<PortType, Pair<Integer, Set<MigrationNodePort>>>> // Forced line break.
        sourcePortToMetaportTypeToDestinationPorts) throws MigrationException {
        // Add all the original ports and assign them to original or new non-meta source ports.
        final List<MigrationNodePort> originalOutputPorts = migrationNode.getOriginalOutputPorts();
        final Map<MigrationNodePort, Integer> originalPortToNewIndex = new LinkedHashMap<>(originalOutputPorts.size());
        int index = 0;
        for (final MigrationNodePort port : originalOutputPorts) {
            final Set<MigrationNodePort> destinationPorts = new HashSet<>();
            metaToDestinationPorts.put(port, destinationPorts);
            final PortType portType = port.getType();
            final MigrationNodePort nonMetaSourcePort = getNonMetaSourcePortThroughOriginalConnections(port);
            if (nonMetaSourcePort != null) {
                if (metaToSourcePort.put(port, nonMetaSourcePort) != null) {
                    throw new IllegalStateException("There are multiple active input connections to the port: " + port);
                }
                if (connectable(nonMetaSourcePort.getType(), portType)) {
                    sourceToMetaToDestinationPorts
                        .computeIfAbsent(nonMetaSourcePort, sourcePortKey -> new LinkedHashMap<>())
                        .put(port, destinationPorts);
                }
            }
            if (port.isMandatory()) {
                portsToKeep.add(port);
                originalPortToNewIndex.put(port, index++);
            }
        }
        final Map<MigrationNodePort, MigrationNodePort> originalPortToOriginalAlternative =
            new HashMap<>(originalOutputPorts.size());
        final List<PortType> newPortTypes = new LinkedList<>();
        for (final MigrationNodePort port : originalOutputPorts) {
            final MigrationNodePort sourcePort = metaToSourcePort.get(port);
            if (sourcePort == null) {
                continue; // None of the connections can be restored.
            }
            final PortType portType = port.getType();
            final PortType sourcePortType = sourcePort.getType();
            final Set<MigrationNodePort> destinationPorts = metaToDestinationPorts.get(port);
            if (!destinationPorts.isEmpty()) {
                if (!originalPortToNewIndex.containsKey(port)) {
                    portsToKeep.add(port);
                    originalPortToNewIndex.put(port, index++);
                } else {
                    throw new MigrationException(
                        "The port already has an index ( " + originalPortToNewIndex.get(port) + "): " + port);
                }
            }
            final boolean compatibleWithSource = connectable(sourcePort.getType(), portType);
            portLoop: for (final MigrationNodePort destinationPort // Forced line break.
                    : getNonMetaDestinationPortsThroughOriginalConnections(port)) {
                final PortType destinationPortType = destinationPort.getType();
                if (compatibleWithSource && connectable(portType, destinationPortType)) {
                    if (!originalPortToNewIndex.containsKey(port)) {
                        portsToKeep.add(port);
                        originalPortToNewIndex.put(port, index++);
                    } else if (destinationPorts.isEmpty()) {
                        throw new MigrationException("A port to be kept has also been replaced: " + port);
                    }
                    destinationPorts.add(destinationPort);
                } else if (connectable(sourcePortType, destinationPortType)) {
                    // Find or create a new metaport to connect through
                    // An original port
                    // (e.g. the source that had 2 output ports now only has one that provides all the data)
                    for (final Map.Entry<MigrationNodePort, Set<MigrationNodePort>> entry // Forced line break.
                            : sourceToMetaToDestinationPorts.getOrDefault(sourcePort, emptyMap()).entrySet()) {
                        final MigrationNodePort alternativePort = entry.getKey();
                        if (connectable(alternativePort.getType(), destinationPortType)) {
                            if (originalPortToNewIndex.containsKey(port)) {
                                throw new MigrationException(
                                    "A port having an alternative is also to be kept: " + port);
                            } else {
                                final MigrationNodePort existingAlternativePort =
                                    originalPortToOriginalAlternative.get(port);
                                if (existingAlternativePort == null) {
                                    originalPortToOriginalAlternative.put(port, alternativePort);
                                } else if (existingAlternativePort != alternativePort) {
                                    throw new MigrationException("A port has multiple alternatives: " + port + '\n'
                                        + existingAlternativePort + '\n' + alternativePort);
                                }
                            }
                            entry.getValue().add(destinationPort);
                            if (!originalPortToNewIndex.containsKey(alternativePort)) {
                                portsToKeep.add(port);
                                originalPortToNewIndex.put(alternativePort, index++);
                            }
                            continue portLoop; // This connection is done.
                        }
                    }
                    // A new port
                    final Map<PortType, Pair<Integer, Set<MigrationNodePort>>> metaportTypeToDestinationPorts =
                        sourcePortToMetaportTypeToDestinationPorts.computeIfAbsent(sourcePort,
                            sourcePortKey -> new LinkedHashMap<>());
                    for (final Map.Entry<PortType, Pair<Integer, Set<MigrationNodePort>>> entry // Forced line break.
                            : metaportTypeToDestinationPorts.entrySet()) {
                        if (connectable(entry.getKey(), destinationPortType)) {
                            final Pair<Integer, Set<MigrationNodePort>> indexAndDestinationPorts = entry.getValue();
                            indexAndDestinationPorts.getSecond().add(destinationPort);
                            if (!originalPortToNewIndex.containsKey(port)) {
                                originalPortToNewIndex.put(port, indexAndDestinationPorts.getFirst());
                            } else if (!destinationPorts.isEmpty()) {
                                throw new MigrationException("A port to be replaced is also to be kept: " + port);
                            }
                            continue portLoop; // This connection is done.
                        }
                    }
                    final int newIndex = index++;
                    newPortTypes.add(sourcePortType);
                    assert originalPortToNewIndex.size() + newPortTypes.size() == index;
                    final Set<MigrationNodePort> typeDestinationPorts = new HashSet<>();
                    metaportTypeToDestinationPorts.put(sourcePortType, new Pair<>(newIndex, typeDestinationPorts));
                    typeDestinationPorts.add(destinationPort);
                    if (!originalPortToNewIndex.containsKey(port)) {
                        originalPortToNewIndex.put(port, newIndex);
                    } else if (!destinationPorts.isEmpty()) {
                        throw new MigrationException("A port to be replaced is also to be kept: " + port);
                    }
                }
            }
        }
        // Calculate the new output ports
        final boolean metanode = migrationNode.isOriginalMetanode();
        final MigrationNode virtualNode = metanode ? null : migrationNode.getVirtualDestinationNode();
        assert portsToKeep.size() + newPortTypes.size() == index;
        final List<MetaPortInfo> metaportInfo = new ArrayList<>(index);
        int infoIndex = 0;
        // Keep only the original ports still used and add new ports
        for (final Map.Entry<MigrationNodePort, Set<MigrationNodePort>> entry : metaToDestinationPorts.entrySet()) {
            final MigrationNodePort port = entry.getKey();
            if (!entry.getValue().isEmpty() || port.isMandatory()) {
                final int newIndex = originalPortToNewIndex.get(port);
                while (infoIndex < newIndex) {
                    for (final Iterator<PortType> iterator = newPortTypes.iterator(); iterator.hasNext();) {
                        final PortType type = iterator.next();
                        metaportInfo.add(MetaPortInfo.builder().setPortType(type).setNewIndex(infoIndex++).build());
                        iterator.remove();
                    }
                }
                assert infoIndex == newIndex;
                metaportInfo.add(MetaPortInfo.builder().setPortType(port.getType()).setOldIndex(port.getIndex())
                    .setNewIndex(infoIndex++).build());
            }
            @SuppressWarnings("null") // Wrong branch evaluation
            final Set<MigrationNodeConnection> metaconnections = metanode ? port.getMetaconnections()
                : virtualNode.getOriginalInputPorts().get(port.getIndex()).getConnections();
            for (final MigrationNodeConnection metaconnection : metaconnections) {
                if (metaconnection.getStatus() == MigrationNodeConnection.Status.ORIGINAL) {
                    removeConnection(workflow, metaconnection);
                }
            }
            for (final MigrationNodeConnection connection : port.getConnections()) {
                if (connection.getStatus() == MigrationNodeConnection.Status.ORIGINAL) {
                    removeConnection(workflow, connection);
                }
            }
        }
        for (final PortType type : newPortTypes) {
            metaportInfo.add(MetaPortInfo.builder().setPortType(type).setNewIndex(infoIndex++).build());
        }
        assert metaportInfo.size() == index;
        // Apply the changes
        changeMetanodeOutputPorts(migrationNode, metaportInfo);
        for (final Map.Entry<MigrationNodePort, MigrationNodePort> entry : originalPortToOriginalAlternative
            .entrySet()) {
            originalPortToNewIndex.put(entry.getKey(), originalPortToNewIndex.get(entry.getValue()));
        }
        return originalPortToNewIndex;
    }

    private static void removeConnection(final AbstractMigrationWorkflow workflow,
        final MigrationNodeConnection connection) {
        final MigrationNodeConnection.Status newStatus;
        switch (requireNonNull(connection, "connection").getStatus()) {
            case ORIGINAL:
                newStatus = MigrationNodeConnection.Status.TO_BE_RESTORED;
                break;
            case TO_BE_REMOVED:
                newStatus = MigrationNodeConnection.Status.REMOVED;
                break;
            case TO_BE_RESTORED:
                newStatus = null;
                break;
            default:
                throw new IllegalArgumentException(
                    "connection cannot be removed according to its current status: " + connection);
        }
        final WorkflowManager workflowManager = getWorkflowManager(connection);
        workflowManager.removeConnection(workflow.getConnectionContainer(connection));
        if (newStatus != null) {
            workflow.setConnectionStatus(connection, newStatus);
        }
    }

    private static void visitPortsAndPushConnections(final List<MigrationNodePort> ports,
        final Visitor<? super MigrationNodePort> portVisitor, final Deque<MigrationNodeConnection> connectionStack)
        throws MigrationException {
        for (final MigrationNodePort port : ports) {
            portVisitor.accept(port);
            connectionStack.addAll(port.getConnections());
        }
    }

    /**
     * Cache to avoid creating multiple instances of the same factory, used only in {@code synchronized} methods.
     */
    private final Map<Class<? extends NodeFactory<?>>, NodeFactory<?>> m_factories = new HashMap<>();

    private Set<MigrationNode> m_matchedNodes = emptySet();

    private boolean m_matchingComplete;

    private volatile MigrationWorkflow m_migrationWorkflow;

    private final WorkflowManager m_workflowManager;

    /**
     * Constructs a {@link WorkflowMigrationManager}.
     *
     * @param workflowManager the {@link WorkflowManager} object to wrap.
     */
    public WorkflowMigrationManager(final WorkflowManager workflowManager) {
        m_workflowManager = requireNonNull(workflowManager, "workflowManager");
    }

    /**
     * Analyzes the workflow.
     *
     * @param executionMonitor the {@link ExecutionMonitor} for propagating progress information and detecting
     *            cancellation.
     * @throws MigrationException if an error occurs during the operation.
     * @throws NullPointerException if {@code executionMonitor} is {@code null}.
     */
    public synchronized void analyze(final ExecutionMonitor executionMonitor) throws MigrationException {
        requireNonNull(executionMonitor, "executionMonitor");
        if (m_matchingComplete) {
            throw new IllegalStateException("The workflow has already been analyzed.");
        }
        m_workflowManager.resetAndConfigureAll();
        matchRules(getWorkflow(), NodeMigrationRuleRegistry.getInstance().getRules(), executionMonitor);
        m_matchingComplete = true;
    }

    /**
     * Gets the nodes that have matched migration rules during the analysis of the workflow.
     *
     * @return an unmodifiable set of {@link MigrationNode} objects.
     * @see #analyze(ExecutionMonitor)
     */
    public Set<MigrationNode> getMatchedNodes() {
        return m_matchedNodes;
    }

    /**
     * Gets the migration model of the workflow.
     *
     * @return a {@link MigrationWorkflow} object.
     */
    public MigrationWorkflow getWorkflow() {
        MigrationWorkflow migrationWorkflow = m_migrationWorkflow;
        if (migrationWorkflow == null) {
            synchronized (this) {
                migrationWorkflow = m_migrationWorkflow;
                if (migrationWorkflow == null) {
                    migrationWorkflow = new MigrationWorkflow(m_workflowManager);
                    m_migrationWorkflow = migrationWorkflow;
                }
            }
        }
        return migrationWorkflow;
    }

    /**
     * Gets whether there is at least one node in the workflow that a migration rule matches.
     *
     * @return {@code true} iff there is at least one node in the workflow that a migration rule matches.
     */
    public boolean hasMatchingRule() {
        final Collection<NodeMigrationRule> rules = NodeMigrationRuleRegistry.getInstance().getRules();
        final boolean[] result = {false};
        try {
            visitOriginalWorkflowElements(node -> {
                LOGGER.debugWithFormat("Visiting node: %s, %s", node.getId(), node.getOriginalNodeId());
                for (final NodeMigrationRule rule : rules) {
                    final MigrationNodeMatchResult matchResult = rule.match(node);
                    if (matchResult != NO_MATCH && !matchResult.getNodeActions().isEmpty()) {
                        result[0] = true;
                        return false;
                    }
                }
                return true;
            }, NOOP_VISITOR, NOOP_VISITOR);
        } catch (final Throwable throwable) {
            LOGGER.error("An error occurred during migration rule matching.", throwable);
        }
        return result[0];
    }

    /**
     * Gets a string listing the nodes and connections within this workflow.
     *
     * @return a string.
     */
    public String listNodesAndConnections() {
        final WorkflowManager workflowManager = m_workflowManager;
        final Collection<NodeContainer> nodes = workflowManager.getNodeContainers();
        if (nodes.isEmpty()) {
            return "";
        }
        final StringBuilder buffer = new StringBuilder("Nodes:\n");
        for (final NodeContainer node : nodes) {
            buffer.append(node.getDisplayLabel()).append('\n');
        }
        buffer.append("\nConnections:\n");
        for (final ConnectionContainer connection : workflowManager.getConnectionContainers()) {
            buffer.append(connection.getID()).append(": ").append(connection.getSource()).append('>')
                .append(connection.getSourcePort()).append(" \u2192 ").append(connection.getDest()).append('>')
                .append(connection.getDestPort()).append('\n');
        }
        return buffer.toString();
    }

    /**
     * Migrates the workflow.
     *
     * @param executionMonitor the {@link ExecutionMonitor} for propagating progress information and detecting
     *            cancellation.
     * @return a list of connection migration messages.
     * @throws MigrationException if an error occurs during the operation.
     * @throws NullPointerException if {@code executionMonitor} is {@code null}.
     */
    public synchronized List<MigrationMessage<MigrationNodeConnection>> migrate(final ExecutionMonitor executionMonitor)
        throws MigrationException {
        requireNonNull(executionMonitor, "executionMonitor");
        if (!m_matchingComplete) {
            throw new IllegalStateException("The workflow has not been analyzed yet.");
        }
        // AbstractMigrationWorkflow instead of MigrationWorkflow makes
        // the protected methods visible without casting each time.
        final AbstractMigrationWorkflow workflow = getWorkflow();
        updateConnectionStatuses(workflow, executionMonitor);
        removeOriginalNodesAndConnections(workflow, executionMonitor);
        addNodes(workflow, executionMonitor);
        migrateNodes(workflow, executionMonitor);
        migrateMetanodes(workflow, executionMonitor);
        return addConnections(workflow, executionMonitor);
    }

    private List<MigrationMessage<MigrationNodeConnection>> addConnections(final AbstractMigrationWorkflow workflow,
        final ExecutionMonitor executionMonitor) throws MigrationException {
        executionMonitor.setMessage("Restoring connections.");
        final List<MigrationMessage<MigrationNodeConnection>> messages = new ArrayList<>();
        visitWorkflowElements(NOOP_VISITOR, NOOP_VISITOR, connection -> {
            if (connection.getStatus() == MigrationNodeConnection.Status.TO_BE_RESTORED) {
                MigrationNodePort sourcePort = connection.getSourcePort();
                final MigrationNode sourceNode = sourcePort.getMigrationNode();
                final NodeID sourceNodeId;
                if (sourceNode.getStatus() == MigrationNode.Status.ORIGINAL) {
                    sourceNodeId = sourceNode.getOriginalNodeId();
                } else {
                    sourcePort = sourceNode.getNewPortAssociatedWith(sourcePort);
                    sourceNodeId = sourceNode.getNewNodeId();
                }
                if (sourcePort == null) {
                    LOGGER.warn("Its not possible to restore connection " + connection.getId()
                        + " because no new source port is available.");
                    messages
                        .add(connectionRestorationFailureMessage(connection, "the source port has no replacement."));
                    return true;
                }
                MigrationNodePort destinationPort = connection.getDestinationPort();
                final MigrationNode destinationNode = destinationPort.getMigrationNode();
                final NodeID destinationNodeId;
                if (destinationNode.getStatus() == MigrationNode.Status.ORIGINAL) {
                    destinationNodeId = destinationNode.getOriginalNodeId();
                } else {
                    destinationPort = destinationNode.getNewPortAssociatedWith(destinationPort);
                    destinationNodeId = destinationNode.getNewNodeId();
                }
                if (destinationPort == null) {
                    LOGGER.warn("Its not possible to restore connection " + connection.getId()
                        + " because no new destination port is available.");
                    messages.add(
                        connectionRestorationFailureMessage(connection, "the destination port has no replacement."));
                    return true;
                }
                if (!connectable(sourcePort.getType(), destinationPort.getType())) {
                    messages.add(connectionRestorationFailureMessage(connection, "the ports are not compatible."));
                    return true;
                }
                try {
                    final WorkflowManager workflowManager = getWorkflowManager(connection);
                    workflowManager.addConnection(sourceNodeId, sourcePort.getIndex(), destinationNodeId,
                        destinationPort.getIndex());
                    workflow.setConnectionStatus(connection, MigrationNodeConnection.Status.RESTORED);
                } catch (final IllegalArgumentException exception) {
                    LOGGER.warn("Connection " + connection.getId() + " could not be restored.", exception);
                    messages.add(connectionRestorationFailureMessage(connection, "an error occurred: " + exception));
                }
            }
            return true;
        });
        LOGGER.debugWithFormat("Workflow after new connection addition: %s", workflow);
        return messages.isEmpty() ? emptyList() : unmodifiableList(messages);
    }

    private void addNodes(final AbstractMigrationWorkflow workflow, final ExecutionMonitor executionMonitor)
        throws MigrationException {
        executionMonitor.setMessage("Adding new nodes.");
        visitOriginalWorkflowElements(node -> {
            final MigrationNode.Status nodeStatus = node.getStatus();
            final boolean toBeReplacedWithMany = nodeStatus == MigrationNode.Status.TO_BE_REPLACED_WITH_MANY;
            if (toBeReplacedWithMany || nodeStatus == MigrationNode.Status.TO_BE_REPLACED) {
                final WorkflowManager workflowManager =
                    node.getMigrationWorkflow().getWorkflowManager();
                final NodeContainer newNode;
                final NodeContainer originalNode = workflow.getOriginalNodeContainer(node);
                if (toBeReplacedWithMany) {
                    newNode = workflowManager.createAndAddSubWorkflow(NO_PORTS, NO_PORTS, originalNode.getName() + '*');
                } else {
                    final ModifiableNodeCreationConfiguration creationConfig =
                        node.getMigrationRule().getReplacementNodeCreationConfig(node, node.getMatchResult());
                    final var replacementNodeFactoryClass = node.getMigrationRule()
                            .getReplacementNodeFactoryClass(node, node.getMatchResult());
                    final var replacementNodeFactory = getNodeFactory(replacementNodeFactoryClass);
                    final NodeID newNodeId = workflowManager
                            .addNodeAndApplyContext(replacementNodeFactory, creationConfig, -1);
                    newNode = workflowManager.getNodeContainer(newNodeId);
                }
                newNode.setCustomDescription(originalNode.getCustomDescription());
                newNode.setUIInformation(originalNode.getUIInformation());
                newNode.getNodeAnnotation().getData().copyFrom(originalNode.getNodeAnnotation().getData(), true);
                workflow.setNewNode(node, newNode, false); // Never virtual.
                workflow.setNodeStatus(node,
                    toBeReplacedWithMany ? MigrationNode.Status.REPLACED_WITH_MANY : MigrationNode.Status.REPLACED);
            }
            return true;
        }, NOOP_VISITOR, NOOP_VISITOR);
        LOGGER.debugWithFormat("Workflow after new node addition: %s", workflow);
    }

    private synchronized <T extends NodeModel> NodeFactory<T>
        getNodeFactory(final Class<? extends NodeFactory<T>> factoryClass) throws MigrationException {
        requireNonNull(factoryClass, "factoryClass");
        final Map<Class<? extends NodeFactory<?>>, NodeFactory<?>> factories = m_factories;
        final NodeFactory<?> cachedFactory = factories.get(factoryClass);
        if (cachedFactory == null) {
            try {
                final NodeFactory<T> factory = factoryClass.getDeclaredConstructor().newInstance();
                factory.init();
                factories.put(factoryClass, factory);
                return factory;
            } catch (final ReflectiveOperationException exception) {
                throw new MigrationException(exception);
            }
        }
        return factoryClass.cast(cachedFactory);
    }

    private void matchRules(final AbstractMigrationWorkflow workflow, final Collection<NodeMigrationRule> rules,
        final ExecutionMonitor executionMonitor) throws MigrationException {
        final Set<MigrationNode> matchedNodes = new LinkedHashSet<>();
        visitOriginalWorkflowElements(node -> {
            executionMonitor.setMessage("Analyzing node #" + node.getOriginalAbsoluteNodeIdSuffix() + '.');
            LOGGER.debugWithFormat("Visiting node: %s, %s", node.getId(), node.getOriginalNodeId());
            for (final NodeMigrationRule rule : rules) {
                final MigrationNodeMatchResult matchResult = rule.match(node);
                if (matchResult != NO_MATCH && !matchResult.getNodeActions().isEmpty()) {
                    final Map<MigrationNode, NodeMigrationAction> actions = matchResult.getNodeActions();
                    // These restrictions may be alleviated in the future.
                    if (actions.size() > 1) {
                        throw new UnsupportedOperationException(
                            "Rules are currently only allowed to match a single node.");
                    } else if (!actions.containsKey(node)) {
                        throw new UnsupportedOperationException("The rule must affect the matched node.");
                    }
                    for (final Map.Entry<MigrationNode, NodeMigrationAction> actionEntry : actions.entrySet()) {
                        switch (actionEntry.getValue()) {
                            case REPLACE:
                                workflow.setNodeMatchResult(node, rule, matchResult);
                                workflow.setNodeStatus(node, MigrationNode.Status.TO_BE_REPLACED);
                                node.addFirstMessage(INFORMATION,
                                    "Replaced by "
                                        + getNodeFactory(rule.getReplacementNodeFactoryClass(node, matchResult))
                                            .getNodeName()
                                        + '.');
                                break;
                            case REPLACE_WITH_MANY:
                                workflow.setNodeMatchResult(node, rule, matchResult);
                                workflow.setNodeStatus(node, MigrationNode.Status.TO_BE_REPLACED_WITH_MANY);
                                node.addFirstMessage(INFORMATION, "Replaced by multiple nodes.");
                                break;
                            default:
                                throw new IllegalStateException(
                                    "Unhandled node migration action: " + actionEntry.getValue());
                        }
                        matchedNodes.add(node);
                    }
                }
            }
            return true;
        }, NOOP_VISITOR, NOOP_VISITOR);
        if (!matchedNodes.isEmpty()) {
            m_matchedNodes = unmodifiableSet(matchedNodes);
        }
        LOGGER.debugWithFormat("Workflow after rule matching: %s", workflow);
    }

    private void migrateMetanodes(final AbstractMigrationWorkflow workflow, final ExecutionMonitor executionMonitor)
        throws MigrationException {
        executionMonitor.setMessage("Migrating metanodes.");
        // Reused variables
        final Set<MigrationNodePort> portsToKeep = new HashSet<>();
        final Map<MigrationNodePort, MigrationNodePort> metaToSourcePort = new HashMap<>();
        final Map<MigrationNodePort, Set<MigrationNodePort>> metaToDestinationPorts = new LinkedHashMap<>();
        final Map<MigrationNodePort, Map<MigrationNodePort, Set<MigrationNodePort>>> sourceToMetaToDestinationPorts =
            new HashMap<>();
        final Map<MigrationNodePort, Map<PortType, Pair<Integer, Set<MigrationNodePort>>>> // Forced line break.
            sourcePortToMetaportTypeToDestinationPorts = new LinkedHashMap<>();
        visitWorkflowElements(node -> {
            if (!node.isOriginal()) {
                return true;
            }
            final boolean metanode = node.isOriginalMetanode();
            if (metanode || node.isOriginalComponent()) {
                workflow.setNodeStatus(node, metanode ? MigrationNode.Status.TO_BE_UPDATED_METANODE
                    : MigrationNode.Status.TO_BE_UPDATED_COMPONENT);
                // Input ports
                final Map<MigrationNodePort, Integer> newInputMetaportIndices =
                    migrateInputMetaports(workflow, node, portsToKeep, metaToSourcePort, metaToDestinationPorts,
                        sourceToMetaToDestinationPorts, sourcePortToMetaportTypeToDestinationPorts);
                // Clear the reused containers
                portsToKeep.clear();
                metaToSourcePort.clear();
                metaToDestinationPorts.clear();
                sourceToMetaToDestinationPorts.clear();
                sourcePortToMetaportTypeToDestinationPorts.clear();
                // Output ports
                final Map<MigrationNodePort, Integer> newOutputMetaportIndices =
                    migrateOutputMetaports(workflow, node, portsToKeep, metaToSourcePort, metaToDestinationPorts,
                        sourceToMetaToDestinationPorts, sourcePortToMetaportTypeToDestinationPorts);
                // Clear the reused containers
                portsToKeep.clear();
                metaToSourcePort.clear();
                metaToDestinationPorts.clear();
                sourceToMetaToDestinationPorts.clear();
                sourcePortToMetaportTypeToDestinationPorts.clear();
                // Update the node
                workflow.setNewNode(node, workflow.getOriginalNodeContainer(node), node.isOriginalVirtual());
                final List<MigrationNodePort> newInputPorts = node.getNewInputPorts();
                for (final Map.Entry<MigrationNodePort, Integer> entry : newInputMetaportIndices.entrySet()) {
                    final MigrationNodePort originalPort = entry.getKey();
                    final MigrationNodePort newPort = newInputPorts.get(entry.getValue());
                    workflow.associateOriginalPortWithNew(node, originalPort, newPort);
                }
                final List<MigrationNodePort> newOutputPorts = node.getNewOutputPorts();
                for (final Map.Entry<MigrationNodePort, Integer> entry : newOutputMetaportIndices.entrySet()) {
                    final MigrationNodePort originalPort = entry.getKey();
                    final MigrationNodePort newPort = newOutputPorts.get(entry.getValue());
                    workflow.associateOriginalPortWithNew(node, originalPort, newPort);
                }
            }
            return true;
        }, NOOP_VISITOR, NOOP_VISITOR);
        LOGGER.debugWithFormat("Workflow after metanode migration: %s", workflow);
    }

    private void migrateNodes(final AbstractMigrationWorkflow workflow, final ExecutionMonitor executionMonitor)
        throws MigrationException {
        visitOriginalWorkflowElements(node -> {
            final MigrationNode.Status nodeStatus = node.getStatus();
            if (nodeStatus == MigrationNode.Status.REPLACED || nodeStatus == MigrationNode.Status.REPLACED_WITH_MANY) {
                executionMonitor.setMessage("Migrating node #" + node.getOriginalAbsoluteNodeIdSuffix() + '.');
                final NodeMigrationRule rule = node.getMigrationRule();
                rule.migrate(node.getMatchResult(), workflow);
            }
            return true;
        }, NOOP_VISITOR, NOOP_VISITOR);
        LOGGER.debugWithFormat("Workflow after node migration: %s", workflow);
    }

    private void removeOriginalNodesAndConnections(final AbstractMigrationWorkflow workflow,
        final ExecutionMonitor executionMonitor) throws MigrationException {
        executionMonitor.setMessage("Removing original nodes and connections.");
        visitOriginalWorkflowElements(node -> {
            final MigrationNode.Status nodeStatus = node.getStatus();
            if (nodeStatus == MigrationNode.Status.TO_BE_REPLACED
                || nodeStatus == MigrationNode.Status.TO_BE_REPLACED_WITH_MANY) {
                node.getMigrationWorkflow().getWorkflowManager()
                    .removeNode(node.getOriginalNodeId());
            }
            return true;
        }, NOOP_VISITOR, // Forced line break.
            connection -> {
                if (connection.getStatus() == MigrationNodeConnection.Status.TO_BE_RESTORED) {
                    removeConnection(workflow, connection);
                }
                return true;
            });
        LOGGER.debugWithFormat("Workflow after node and connection removal: %s", workflow);
    }

    private void updateConnectionStatuses(final AbstractMigrationWorkflow workflow,
        final ExecutionMonitor executionMonitor) throws MigrationException {
        executionMonitor.setMessage("Updating original connections.");
        visitOriginalWorkflowElements(NOOP_VISITOR, NOOP_VISITOR, connection -> {
            if (connection.getDestinationPort().getMigrationNode().getStatus() != MigrationNode.Status.ORIGINAL
                || connection.getSourcePort().getMigrationNode().getStatus() != MigrationNode.Status.ORIGINAL) {
                workflow.setConnectionStatus(connection, MigrationNodeConnection.Status.TO_BE_RESTORED);
            }
            return true;
        });
        LOGGER.debugWithFormat("Workflow after connection status update: %s", workflow);
    }

    private void visitOriginalWorkflowElements(final Visitor<? super MigrationNode> nodeVisitor,
        final Visitor<? super MigrationNodePort> portVisitor,
        final Visitor<? super MigrationNodeConnection> connectionVisitor) throws MigrationException {
        final MigrationWorkflow migrationWorkflow = getWorkflow();
        final int nodeCount = migrationWorkflow.getCumulativeCreatedNodeCount();
        final BitSet visitedNodeInputPorts = new BitSet(nodeCount);
        final BitSet visitedNodeOutputPorts = new BitSet(nodeCount);
        final Deque<MigrationNodeConnection> connectionStack = new LinkedList<>();
        final Deque<MigrationNode> sourceNodeStack = new LinkedList<>(migrationWorkflow.getOriginalSourceNodes());
        while (!sourceNodeStack.isEmpty()) {
            final MigrationNode sourceNode = sourceNodeStack.pop();
            assert !visitedNodeInputPorts.get(sourceNode.getId());
            for (MigrationNode nextNode = sourceNode; nextNode != null;) {
                final MigrationNode migrationNode = nextNode; // Fixes null reference evaluation in Eclipse.
                final int nodeId = migrationNode.getId();
                boolean precedingSubNodeNotVisited = false; // Preceding within a sub-workflow.
                if (migrationNode.isOriginalMetanode()) {
                    if (!visitedNodeInputPorts.get(nodeId)) {
                        for (final MigrationNodePort port : migrationNode.getOriginalInputPorts()) {
                            portVisitor.accept(port);
                            connectionStack.addAll(port.getMetaconnections());
                        }
                        sourceNodeStack.addAll(migrationNode.getMigrationSubWorkflow().getOriginalSourceNodes());
                        visitedNodeInputPorts.set(nodeId);
                    }
                    metaOutputPortLoop: for (final MigrationNodePort outputPort : migrationNode
                        .getOriginalOutputPorts()) {
                        for (final MigrationNodeConnection metaconnection : outputPort.getMetaconnections()) {
                            final MigrationNode sourceSubNode = metaconnection.getSourcePort().getMigrationNode();
                            if (sourceSubNode == migrationNode) {
                                assert metaconnection.getType() == ConnectionType.WFMTHROUGH;
                                continue;
                            }
                            if (!visitedNodeOutputPorts.get(sourceSubNode.getId())) {
                                precedingSubNodeNotVisited = true;
                                break metaOutputPortLoop;
                            }
                        }
                    }
                } else if (migrationNode.isOriginalComponent()) {
                    if (!visitedNodeInputPorts.get(nodeId)) {
                        for (final MigrationNodePort port : migrationNode.getOriginalInputPorts()) {
                            portVisitor.accept(port);
                        }
                        final MigrationNode virtualSourceNode = migrationNode.getVirtualSourceNode();
                        if (!nodeVisitor.accept(virtualSourceNode)) {
                            return;
                        }
                        for (final MigrationNodePort port : virtualSourceNode.getOriginalOutputPorts()) {
                            portVisitor.accept(port);
                            connectionStack.addAll(port.getConnections());
                        }
                        sourceNodeStack.addAll(migrationNode.getMigrationSubWorkflow().getOriginalSourceNodes());
                        final int virtualSourceNodeId = virtualSourceNode.getId();
                        visitedNodeInputPorts.set(virtualSourceNodeId);
                        visitedNodeOutputPorts.set(virtualSourceNodeId);
                        visitedNodeInputPorts.set(nodeId);
                    }
                    final MigrationNode virtualDestinationNode = migrationNode.getVirtualDestinationNode();
                    virtualDestinationPortLoop: for (final MigrationNodePort port : virtualDestinationNode
                        .getOriginalInputPorts()) {
                        for (final MigrationNodeConnection connection : port.getConnections()) {
                            if (!visitedNodeOutputPorts.get(connection.getSourcePort().getMigrationNode().getId())) {
                                precedingSubNodeNotVisited = true;
                                break virtualDestinationPortLoop;
                            }
                        }
                    }
                    if (!precedingSubNodeNotVisited) {
                        for (final MigrationNodePort port : virtualDestinationNode.getOriginalInputPorts()) {
                            portVisitor.accept(port);
                        }
                        if (!nodeVisitor.accept(virtualDestinationNode)) {
                            return;
                        }
                        final int virtualDestinationNodeId = virtualDestinationNode.getId();
                        visitedNodeInputPorts.set(virtualDestinationNodeId);
                        visitedNodeOutputPorts.set(virtualDestinationNodeId);
                    }
                } else { // Not a metanode.
                    for (final MigrationNodePort port : migrationNode.getOriginalInputPorts()) {
                        portVisitor.accept(port);
                    }
                    visitedNodeInputPorts.set(nodeId);
                }
                if (!precedingSubNodeNotVisited) { // The metanode will be enlisted again if true.
                    if (!nodeVisitor.accept(migrationNode)) {
                        return;
                    }
                    visitPortsAndPushConnections(migrationNode.getOriginalOutputPorts(), portVisitor, connectionStack);
                    visitedNodeOutputPorts.set(nodeId);
                }
                nextNode = null;
                while (!connectionStack.isEmpty()) {
                    final MigrationNodeConnection connection = connectionStack.pop();
                    connectionVisitor.accept(connection);
                    final MigrationNode destinationNode = connection.getDestinationPort().getMigrationNode();
                    if (!visitedNodeOutputPorts.get(destinationNode.getId())) {
                        boolean precedingNodeNotVisited = false;
                        inputPortLoop: for (final MigrationNodePort inputPort : destinationNode
                            .getOriginalInputPorts()) {
                            for (final MigrationNodeConnection inputConnection : inputPort.getConnections()) {
                                final ConnectionType inputConnectionType = inputConnection.getType();
                                if (!(inputConnectionType == ConnectionType.STD ? visitedNodeOutputPorts
                                    : visitedNodeInputPorts)
                                        .get(inputConnection.getSourcePort().getMigrationNode().getId())) {
                                    // Sanity check: visitedNodeInputPorts should contain the metanode.
                                    assert inputConnectionType == ConnectionType.STD;
                                    precedingNodeNotVisited = true;
                                    break inputPortLoop;
                                }
                            }
                        }
                        if (!precedingNodeNotVisited) {
                            nextNode =
                                destinationNode.isOriginalVirtual() ? destinationNode.getComponent() : destinationNode;
                            break;
                        }
                        // The node will only be visited after all the preceding nodes.
                    }
                }
            }
        }
        assert visitedNodeOutputPorts.cardinality() == nodeCount : "Nodes: " + nodeCount + ", visited: "
            + visitedNodeOutputPorts.cardinality();
    }

    private void visitWorkflowElements(final Visitor<? super MigrationNode> nodeVisitor,
        final Visitor<? super MigrationNodePort> portVisitor,
        final Visitor<? super MigrationNodeConnection> connectionVisitor) throws MigrationException {
        final MigrationWorkflow migrationWorkflow = getWorkflow();
        final int nodeCount = migrationWorkflow.getCumulativeCreatedNodeCount();
        final BitSet visitedNodeInputPorts = new BitSet(nodeCount);
        final BitSet visitedNodeOutputPorts = new BitSet(nodeCount);
        final Deque<MigrationNodeConnection> connectionStack = new LinkedList<>();
        final Deque<MigrationNode> sourceNodeStack = new LinkedList<>(migrationWorkflow.getSourceNodes());
        while (!sourceNodeStack.isEmpty()) {
            final MigrationNode sourceNode = sourceNodeStack.pop();
            assert !visitedNodeInputPorts.get(sourceNode.getId());
            for (MigrationNode nextNode = sourceNode; nextNode != null;) {
                final MigrationNode migrationNode = nextNode; // Fixes null reference evaluation in Eclipse.
                final int nodeId = migrationNode.getId();
                final boolean inputPortsNotVisited = !visitedNodeInputPorts.get(nodeId);
                final boolean isNew = migrationNode.isNew();
                final boolean isOriginal = migrationNode.isOriginal();
                boolean precedingSubNodeNotVisited = false; // Preceding within a sub-workflow.
                if (isOriginal) {
                    if (migrationNode.isOriginalMetanode()) {
                        if (inputPortsNotVisited) {
                            for (final MigrationNodePort port : migrationNode.getOriginalInputPorts()) {
                                portVisitor.accept(port);
                                connectionStack.addAll(port.getMetaconnections());
                            }
                        }
                        metaOutputPortLoop: for (final MigrationNodePort outputPort : migrationNode
                            .getOriginalOutputPorts()) {
                            for (final MigrationNodeConnection metaconnection : outputPort.getMetaconnections()) {
                                final MigrationNode sourceSubNode = metaconnection.getSourcePort().getMigrationNode();
                                if (sourceSubNode == migrationNode) {
                                    assert metaconnection.getType() == ConnectionType.WFMTHROUGH;
                                    continue;
                                }
                                if (!visitedNodeOutputPorts.get(sourceSubNode.getId())) {
                                    precedingSubNodeNotVisited = true;
                                    break metaOutputPortLoop;
                                }
                            }
                        }
                    } else if (migrationNode.isOriginalComponent()) {
                        if (inputPortsNotVisited) {
                            for (final MigrationNodePort port : migrationNode.getOriginalInputPorts()) {
                                portVisitor.accept(port);
                            }
                            final MigrationNode virtualSourceNode = migrationNode.getVirtualSourceNode();
                            nodeVisitor.accept(virtualSourceNode);
                            for (final MigrationNodePort port : virtualSourceNode.getOriginalOutputPorts()) {
                                portVisitor.accept(port);
                                connectionStack.addAll(port.getConnections());
                            }
                            final int virtualSourceNodeId = virtualSourceNode.getId();
                            visitedNodeInputPorts.set(virtualSourceNodeId);
                            visitedNodeOutputPorts.set(virtualSourceNodeId);
                        }
                        final MigrationNode virtualDestinationNode = migrationNode.getVirtualDestinationNode();
                        virtualDestinationPortLoop: for (final MigrationNodePort port : virtualDestinationNode
                            .getOriginalInputPorts()) {
                            for (final MigrationNodeConnection connection : port.getConnections()) {
                                if (!visitedNodeOutputPorts
                                    .get(connection.getSourcePort().getMigrationNode().getId())) {
                                    precedingSubNodeNotVisited = true;
                                    break virtualDestinationPortLoop;
                                }
                            }
                        }
                        if (!precedingSubNodeNotVisited) {
                            for (final MigrationNodePort port : virtualDestinationNode.getOriginalInputPorts()) {
                                portVisitor.accept(port);
                            }
                            nodeVisitor.accept(virtualDestinationNode);
                            final int virtualDestinationNodeId = virtualDestinationNode.getId();
                            visitedNodeInputPorts.set(virtualDestinationNodeId);
                            visitedNodeOutputPorts.set(virtualDestinationNodeId);
                        }
                    } else { // Not a metanode.
                        for (final MigrationNodePort port : migrationNode.getOriginalInputPorts()) {
                            portVisitor.accept(port);
                        }
                    }
                }
                if (isNew) { // New components can only be updated once and are not processed here.
                    if (migrationNode.isNewMetanode()) {
                        if (inputPortsNotVisited) {
                            for (final MigrationNodePort port : migrationNode.getNewInputPorts()) {
                                portVisitor.accept(port);
                                connectionStack.addAll(port.getMetaconnections());
                            }
                        }
                        metaOutputPortLoop: for (final MigrationNodePort outputPort : migrationNode
                            .getNewOutputPorts()) {
                            for (final MigrationNodeConnection metaconnection : outputPort.getMetaconnections()) {
                                final MigrationNode sourceSubNode = metaconnection.getSourcePort().getMigrationNode();
                                if (sourceSubNode == migrationNode) {
                                    assert metaconnection.getType() == ConnectionType.WFMTHROUGH;
                                    continue;
                                }
                                if (!visitedNodeOutputPorts.get(sourceSubNode.getId())) {
                                    precedingSubNodeNotVisited = true;
                                    break metaOutputPortLoop;
                                }
                            }
                        }
                    } else { // Not a metanode.
                        for (final MigrationNodePort port : migrationNode.getNewInputPorts()) {
                            portVisitor.accept(port);
                        }
                    }
                }
                if (inputPortsNotVisited) {
                    if (isOriginal && (migrationNode.isOriginalMetanode() || migrationNode.isOriginalComponent())
                        || isNew && migrationNode.isNewMetanode()) {
                        sourceNodeStack.addAll(migrationNode.getMigrationSubWorkflow().getSourceNodes());
                    }
                    visitedNodeInputPorts.set(nodeId);
                }
                if (!precedingSubNodeNotVisited) { // The metanode will be enlisted again if true.
                    nodeVisitor.accept(migrationNode);
                    if (isOriginal) {
                        visitPortsAndPushConnections(migrationNode.getOriginalOutputPorts(), portVisitor,
                            connectionStack);
                    }
                    if (isNew) {
                        visitPortsAndPushConnections(migrationNode.getNewOutputPorts(), portVisitor, connectionStack);
                    }
                    visitedNodeOutputPorts.set(nodeId);
                }
                nextNode = null;
                while (!connectionStack.isEmpty()) {
                    final MigrationNodeConnection connection = connectionStack.pop();
                    connectionVisitor.accept(connection);
                    if (connection.getStatus() == MigrationNodeConnection.Status.REMOVED) {
                        continue;
                    }
                    final MigrationNode destinationNode = connection.getDestinationPort().getMigrationNode();
                    if (!visitedNodeOutputPorts.get(destinationNode.getId())) {
                        final boolean original = destinationNode.isOriginal();
                        final boolean precedingNodeNotVisited = original // Forced line break.
                            && isPrecedingNodeNotVisited(destinationNode.getOriginalInputPorts(), // Forced line break.
                                visitedNodeInputPorts, visitedNodeOutputPorts)
                            || destinationNode.isNew() // Forced line break.
                                && isPrecedingNodeNotVisited(destinationNode.getNewInputPorts(), // Forced line break.
                                    visitedNodeInputPorts, visitedNodeOutputPorts);
                        if (!precedingNodeNotVisited) {
                            nextNode = original && destinationNode.isOriginalVirtual() ? destinationNode.getComponent()
                                : destinationNode;
                            break;
                        } // The node will only be visited after all the preceding nodes.
                    }
                }
            }
        }
        assert visitedNodeOutputPorts.cardinality() == nodeCount : "Nodes: " + nodeCount + ", visited: "
            + visitedNodeOutputPorts.cardinality();
    }

}
