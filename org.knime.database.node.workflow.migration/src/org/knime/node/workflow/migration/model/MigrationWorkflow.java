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

import static java.util.Collections.emptyMap;
import static java.util.Collections.emptySet;
import static java.util.Collections.unmodifiableMap;
import static java.util.Collections.unmodifiableSet;
import static java.util.Objects.requireNonNull;
import static org.knime.node.workflow.migration.util.Strings.DEFAULT_INDENT_SIZE;
import static org.knime.node.workflow.migration.util.Strings.addSpace;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.workflow.ConnectionContainer;
import org.knime.core.node.workflow.ConnectionID;
import org.knime.core.node.workflow.NodeContainer;
import org.knime.core.node.workflow.NodeID;
import org.knime.core.node.workflow.NodeUIInformation;
import org.knime.core.node.workflow.WorkflowManager;
import org.knime.core.util.Pair;
import org.knime.node.workflow.migration.AbstractMigrationWorkflow;
import org.knime.node.workflow.migration.MigrationException;
import org.knime.node.workflow.migration.MigrationNodeMatchResult;
import org.knime.node.workflow.migration.NodeMigrationRule;

/**
 * A workflow to be migrated.
 *
 * @author Noemi Balassa
 */
public class MigrationWorkflow extends AbstractMigrationWorkflow {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(MigrationWorkflow.class);

    private static final int MAXIMUM_EXPECTED_PORT_COUNT_PER_DIRECTION = 4;

    /**
     * Creates two <em>node ID</em> to <em>port number</em> to <em>connection set</em> mappings. The first mapping is
     * based on node ports the connections end in, the second on which node ports the connections start from.
     *
     * @param workflowManager the container of workflow nodes and connections.
     * @param meta indicates whether the workflow is also a metanode. If {@code true}, then connections may exist
     *            between the contained nodes and an additional metanode that is the workflow.
     * @return a pair of <em>node ID</em> to <em>port number</em> to <em>connection set</em> mappings.
     */
    static
        Pair<Map<NodeID, Map<Integer, Set<ConnectionContainer>>>, Map<NodeID, Map<Integer, Set<ConnectionContainer>>>>
        getNodePortConnections(final WorkflowManager workflowManager, final boolean meta) {
        final int nodeCount = workflowManager.getNodeContainers().size() + (meta ? 1 : 0);
        final Map<NodeID, Map<Integer, Set<ConnectionContainer>>> nodeInputPortConnections = new HashMap<>(nodeCount);
        final Map<NodeID, Map<Integer, Set<ConnectionContainer>>> nodeOutputPortConnections = new HashMap<>(nodeCount);
        for (final ConnectionContainer connection : workflowManager.getConnectionContainers()) {
            // Input (destination)
            final Map<Integer, Set<ConnectionContainer>> inputPortConnections = nodeInputPortConnections
                .computeIfAbsent(connection.getDest(), key -> new HashMap<>(MAXIMUM_EXPECTED_PORT_COUNT_PER_DIRECTION));
            inputPortConnections.computeIfAbsent(connection.getDestPort(), key -> new HashSet<>()).add(connection);
            // Output (source)
            final Map<Integer, Set<ConnectionContainer>> outputPortConnections =
                nodeOutputPortConnections.computeIfAbsent(connection.getSource(),
                    key -> new HashMap<>(MAXIMUM_EXPECTED_PORT_COUNT_PER_DIRECTION));
            outputPortConnections.computeIfAbsent(connection.getSourcePort(), key -> new HashSet<>()).add(connection);
        }
        assert nodeInputPortConnections.size() <= nodeCount;
        assert nodeOutputPortConnections.size() <= nodeCount;
        return new Pair<>(nodeInputPortConnections, nodeOutputPortConnections);
    }

    private int m_cumulativeNodeCount;

    private final WorkflowManager m_manager;

    private final MigrationNode m_metanode;

    private final Set<MigrationNode> m_migrationNodes;

    private int m_nodeCount;

    private final Lock m_nodeCountLock = new ReentrantLock();

    private final Map<NodeID, MigrationNode> m_originalNodeIdsToNode;

    private final Set<MigrationNode> m_originalSourceNodes;

    /**
     * Constructs a {@link MigrationWorkflow}.
     *
     * @param workflowManager the container of workflow nodes and connections.
     * @throws NullPointerException if {@code workflowMigrationManager} is {@code null}.
     */
    public MigrationWorkflow(final WorkflowManager workflowManager) {
        this(workflowManager, getNodePortConnections(workflowManager, false), new HashMap<>(), emptySet());
    }

    /**
     * Constructs a {@link MigrationWorkflow}.
     *
     * @param metanode the (wrapped) metanode that contains the workflow within another workflow.
     * @param workflowManager the container of workflow nodes and connections.
     * @param nodePortConnections two <em>node ID</em> to <em>port number</em> to <em>connection set</em> mappings, one
     *            for destination ports, the other for source ports.
     * @param originalModelConnections a mapping that is used for tracking the associations between the identifiers of
     *            original connection containers and migration model connections.
     * @param virtualNodeIds the identifiers of the virtual node containers within the workflow. Not empty if
     *            {@code metanode} is a wrapped metanode.
     * @throws NullPointerException if {@code metanode}, {@code workflowManager}, {@code nodePortConnections},
     *             {@code originalModelConnections}, or {@code virtualNodeIds} is {@code null}.
     */
    MigrationWorkflow(final MigrationNode metanode, final WorkflowManager workflowManager,
        final Pair<Map<NodeID, Map<Integer, Set<ConnectionContainer>>>, // Forced line break.
                Map<NodeID, Map<Integer, Set<ConnectionContainer>>>> nodePortConnections,
        final Map<ConnectionID, MigrationNodeConnection> originalModelConnections, final Set<NodeID> virtualNodeIds) {
        this(requireNonNull(metanode, "metanode"), workflowManager,
            requireNonNull(nodePortConnections, "nodePortConnections").getFirst(), nodePortConnections.getSecond(),
            originalModelConnections, virtualNodeIds);
    }

    /**
     * Constructs a {@link MigrationWorkflow}.
     *
     * @param metanode the metanode that contains the workflow within another workflow.
     * @param workflowManager the container of workflow nodes and connections.
     * @throws NullPointerException if {@code metanode} or {@code workflowManager} is {@code null}.
     * @throws IllegalArgumentException if {@code metanode} has not been newly created during migration process.
     */
    MigrationWorkflow(final MigrationNode metanode, final WorkflowManager workflowManager) {
        m_metanode = requireNonNull(metanode, "metanode");
        if (!metanode.isNew()) {
            throw new IllegalArgumentException("metanode is not new.");
        }
        m_manager = requireNonNull(workflowManager, "workflowManager");
        final NodeContainer newNode = metanode.getNewNodeContainer();
        if (newNode != workflowManager) {
            throw new IllegalArgumentException("metanode does not contain the expected sub-workflow.");
        }
        if (workflowManager.getNrInPorts() != 0) {
            throw new IllegalArgumentException("The new metanode already has input ports.");
        }
        if (workflowManager.getNrOutPorts() != 0) {
            throw new IllegalArgumentException("The new metanode already has output ports.");
        }
        if (!workflowManager.getNodeContainers().isEmpty()) {
            throw new IllegalArgumentException("There already is a node within the new metanode.");
        }
        if (!workflowManager.getConnectionContainers().isEmpty()) {
            throw new IllegalArgumentException("There already is a connection within the new metanode.");
        }
        m_migrationNodes = new HashSet<>();
        m_originalNodeIdsToNode = emptyMap();
        m_originalSourceNodes = emptySet();
    }

    private MigrationWorkflow(final WorkflowManager workflowManager,
        final Pair<Map<NodeID, Map<Integer, Set<ConnectionContainer>>>, // Forced line break.
                Map<NodeID, Map<Integer, Set<ConnectionContainer>>>> nodePortConnections,
        final Map<ConnectionID, MigrationNodeConnection> originalModelConnections, final Set<NodeID> virtualNodeIds) {
        this(null, workflowManager, requireNonNull(nodePortConnections, "nodePortConnections").getFirst(),
            nodePortConnections.getSecond(), originalModelConnections, virtualNodeIds);
    }

    private MigrationWorkflow(final MigrationNode metanode, final WorkflowManager workflowManager,
        final Map<NodeID, Map<Integer, Set<ConnectionContainer>>> nodeInputPortConnections,
        final Map<NodeID, Map<Integer, Set<ConnectionContainer>>> nodeOutputPortConnections,
        final Map<ConnectionID, MigrationNodeConnection> originalModelConnections, final Set<NodeID> virtualNodeIds) {
        m_manager = requireNonNull(workflowManager, "workflowManager");
        m_metanode = metanode;
        final Collection<NodeContainer> originalNodes = workflowManager.getNodeContainers();
        if (originalNodes.isEmpty()) {
            m_migrationNodes = emptySet();
            m_originalNodeIdsToNode = emptyMap();
            m_originalSourceNodes = emptySet();
            return;
        }
        final Set<MigrationNode> migrationNodes = new HashSet<>(originalNodes.size());
        final Map<NodeID, MigrationNode> originalNodeIdsToNode = new HashMap<>(originalNodes.size());
        final List<MigrationNode> originalSourceNodes = new LinkedList<>();
        for (final NodeContainer originalNode : originalNodes) {
            final NodeID nodeId = originalNode.getID();
            final Map<Integer, Set<ConnectionContainer>> inputPortConnections =
                nodeInputPortConnections.getOrDefault(nodeId, emptyMap());
            final Map<Integer, Set<ConnectionContainer>> outputPortConnections =
                nodeOutputPortConnections.getOrDefault(nodeId, emptyMap());
            final MigrationNode migrationNode = new MigrationNode(this, getAndIncrementNodeCount(true), originalNode,
                inputPortConnections, outputPortConnections, originalModelConnections, virtualNodeIds.contains(nodeId));
            migrationNodes.add(migrationNode);
            originalNodeIdsToNode.put(nodeId, migrationNode);
            if (migrationNode.isOriginalSource()) {
                originalSourceNodes.add(migrationNode);
            }
        }
        m_migrationNodes = migrationNodes;
        m_originalNodeIdsToNode = unmodifiableMap(originalNodeIdsToNode);
        m_originalSourceNodes = unmodifiableSet(new HashSet<>(originalSourceNodes));
    }

    /**
     * Gets the number of nodes created in this workflow.
     *
     * @return a non-negative integer value.
     */
    public int getCreatedNodeCount() {
        return m_nodeCount;
    }

    /**
     * Gets the number of nodes created in this workflow and its sub-workflows.
     *
     * @return a non-negative integer value.
     */
    public int getCumulativeCreatedNodeCount() {
        return m_cumulativeNodeCount;
    }

    /**
     * Gets the {@linkplain MigrationNode#isSource() source} nodes.
     *
     * @return a set of {@link MigrationNode} objects.
     */
    public Set<MigrationNode> getSourceNodes() {
        final Set<MigrationNode> sourceNodes = new HashSet<>();
        for (final MigrationNode migrationNode : m_migrationNodes) {
            if (migrationNode.isSource()) {
                sourceNodes.add(migrationNode);
            }
        }
        return sourceNodes.isEmpty() ? emptySet() : unmodifiableSet(sourceNodes);
    }

    /**
     * Gets the <em>original</em> node with the speicified ID.
     *
     * @param nodeId the identifier of the original node's container.
     * @return an {@link Optional} object containing a {@link MigrationNode} object if found, otherwise the
     *         {@linkplain Optional#empty() empty} instance.
     */
    public Optional<MigrationNode> getOriginalNode(final NodeID nodeId) {
        return Optional.ofNullable(m_originalNodeIdsToNode.get(nodeId));
    }

    /**
     * Gets the <em>original</em> {@linkplain MigrationNode#isOriginalSource() source} nodes.
     *
     * @return a set of {@link MigrationNode} objects.
     */
    public Set<MigrationNode> getOriginalSourceNodes() {
        return m_originalSourceNodes;
    }

    @Override
    public String toString() {
        return toString(0);
    }

    /**
     * Returns an indented string representation of this workflow.
     *
     * @param indentSize the size of the indent before every line.
     * @return an indented string representation of this workflow.
     */
    public String toString(final int indentSize) {
        final StringBuilder buffer = new StringBuilder("MigrationWorkflow(nodeCount=").append(m_nodeCount)
            .append(", cumulativeNodeCount=").append(m_cumulativeNodeCount).append(", nodes=[");
        final Set<MigrationNode> migrationNodes = m_migrationNodes;
        if (!migrationNodes.isEmpty()) {
            final int childIndentSize = indentSize + DEFAULT_INDENT_SIZE;
            boolean separate = false;
            for (final MigrationNode migrationNode : m_migrationNodes) {
                if (separate) {
                    buffer.append(',');
                } else {
                    separate = true;
                }
                buffer.append('\n').append(migrationNode.toString(childIndentSize));
            }
            addSpace(buffer.append('\n'), indentSize);
        }
        return buffer.append("])").toString();
    }

    @Override
    protected MigrationNode addNode(final Class<? extends NodeFactory<?>> factoryClass, final int x, final int y)
        throws MigrationException {
        final NodeContainer newNode;
        try {
            final NodeFactory<?> factory = factoryClass.getDeclaredConstructor().newInstance();
            final WorkflowManager manager = m_manager;
            final NodeID newNodeId = manager.createAndAddNode(factory);
            newNode = manager.getNodeContainer(newNodeId);
            newNode.setUIInformation(NodeUIInformation.builder().setNodeLocation(x, y, -1, -1).build());
        } catch (final ReflectiveOperationException exception) {
            throw new MigrationException(exception);
        }
        final MigrationNode migrationNode = new MigrationNode(this, getAndIncrementNodeCount(true), newNode, false);
        m_migrationNodes.add(migrationNode);
        return migrationNode;
    }

    @Override
    protected void associateOriginalPortWithNew(final MigrationNode migrationNode, final MigrationNodePort originalPort,
        final MigrationNodePort newPort) {
        requireNonNull(migrationNode, "migrationNode").associateOriginalPortWithNew(originalPort, newPort);
    }

    @Override
    protected MigrationNodeConnection createConnection(final ConnectionContainer connection,
        final MigrationNodePort sourcePort, final MigrationNodePort destinationPort) {
        return new MigrationNodeConnection(connection, sourcePort, destinationPort);
    }

    @Override
    protected ConnectionContainer getConnectionContainer(final MigrationNodeConnection connection) {
        return requireNonNull(connection, "connection").getConnectionContainer();
    }

    @Override
    protected NodeSettings getNewNodeSettings(final MigrationNode migrationNode) throws MigrationException {
        return requireNonNull(migrationNode, "migrationNode").getNewNodeSettings();
    }

    @Override
    protected NodeContainer getOriginalNodeContainer(final MigrationNode migrationNode) {
        return requireNonNull(migrationNode, "migrationNode").getOriginalNodeContainer();
    }

    @Override
    protected WorkflowManager getWorkflowManager() {
        return m_manager;
    }

    @Override
    protected void saveNewNodeSettings(final MigrationNode migrationNode, final NodeSettings settings)
        throws MigrationException {
        requireNonNull(migrationNode, "migrationNode").loadNewModelSettings(settings);
    }

    @Override
    protected void setConnectionState(final MigrationNodeConnection connection,
        final MigrationNodeConnection.State state) {
        requireNonNull(connection, "connection").setState(state);
    }

    @Override
    protected void setNewNode(final MigrationNode migrationNode, final NodeContainer newNode, final boolean virtual) {
        requireNonNull(migrationNode, "migrationNode").setNewNode(newNode, virtual);
    }

    @Override
    protected void setNodeMatchResult(final MigrationNode migrationNode, final NodeMigrationRule migrationRule,
        final MigrationNodeMatchResult matchResult) {
        requireNonNull(migrationNode, "migrationNode").setMatchResult(migrationRule, matchResult);
    }

    @Override
    protected void setNodeState(final MigrationNode migrationNode, final MigrationNode.State state) {
        requireNonNull(migrationNode, "migrationNode").setState(state);
    }

    @Override
    protected void updateNewPorts(final MigrationNode migrationNode) {
        requireNonNull(migrationNode, "migrationNode").updateNewPorts();
    }

    /**
     * Gets the (wrapped) metanode that contains this workflow within another workflow.
     *
     * @return a {@link MigrationNode} object.
     */
    MigrationNode getMetanode() {
        return m_metanode;
    }

    /**
     * Recursively increments the node counts and returns the greatest cumulative value.
     *
     * @param incrementOwn indicates to increment not only the cumulative node count.
     * @return an {@code int} value.
     */
    private int getAndIncrementNodeCount(final boolean incrementOwn) {
        final Lock nodeCountLock = m_nodeCountLock;
        nodeCountLock.lock();
        try {
            final int cumulativeNodeCount;
            final MigrationNode metanode = m_metanode;
            if (metanode == null) {
                cumulativeNodeCount = m_cumulativeNodeCount;
                if (cumulativeNodeCount == Integer.MAX_VALUE) {
                    throw new ArithmeticException("cumulativeNodeCount overflow");
                }
                m_cumulativeNodeCount = cumulativeNodeCount + 1;
            } else {
                cumulativeNodeCount = metanode.getMigrationWorkflow().getAndIncrementNodeCount(false);
                ++m_cumulativeNodeCount;
            }
            if (incrementOwn) {
                ++m_nodeCount;
            }
            return cumulativeNodeCount;
        } finally {
            nodeCountLock.unlock();
        }
    }

}
