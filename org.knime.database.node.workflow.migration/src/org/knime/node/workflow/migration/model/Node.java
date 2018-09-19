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

import static java.util.Collections.emptyList;
import static java.util.Collections.emptyMap;
import static java.util.Collections.emptySet;
import static java.util.Collections.unmodifiableList;
import static java.util.Objects.requireNonNull;
import static org.knime.node.workflow.migration.NodeMatchResult.NO_MATCH;
import static org.knime.node.workflow.migration.util.Strings.DEFAULT_INDENT_SIZE;
import static org.knime.node.workflow.migration.util.Strings.addSpace;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeModel;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.workflow.ConnectionContainer;
import org.knime.core.node.workflow.ConnectionID;
import org.knime.core.node.workflow.NativeNodeContainer;
import org.knime.core.node.workflow.NodeContainer;
import org.knime.core.node.workflow.NodeID;
import org.knime.core.node.workflow.WorkflowManager;
import org.knime.core.util.Pair;
import org.knime.node.workflow.migration.NodeMatchResult;
import org.knime.node.workflow.migration.NodeMigrationRule;

/**
 * A node within a workflow migration model.
 *
 * @author Noemi Balassa
 */
public class Node {

    /**
     * The possible states of a node in a workflow migration model.
     *
     * @author Noemi Balassa
     */
    public enum State {
            /**
             * The node is not to be changed.
             */
            ORIGINAL,
            /**
             * The node is to be replaced.
             */
            TO_BE_REPLACED(ORIGINAL),
            /**
             * The node has been successfully replaced.
             */
            REPLACED(TO_BE_REPLACED),
            /**
             * The node is to be newly added.
             */
            TO_BE_ADDED,
            /**
             * The node has been successfully added.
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
         * Gets the required previous state of the node.
         *
         * @return the required previous state.
         */
        public State getPrevious() {
            return m_previous;
        }
    }

    private static final NodeLogger LOGGER = NodeLogger.getLogger(Node.class);

    private static void appendPortList(final StringBuilder buffer, final List<NodePort> ports, final int indentSize) {
        if (!ports.isEmpty()) {
            boolean separate = false;
            for (final NodePort port : ports) {
                if (separate) {
                    buffer.append(',');
                } else {
                    separate = true;
                }
                buffer.append('\n').append(port.toString(indentSize));
            }
        }
    }

    private final int m_id;

    private NodeMatchResult m_matchResult = NO_MATCH;

    private NodeMigrationRule m_migrationRule;

    private List<NodePort> m_newInputPorts;

    private NodeContainer m_newNode;

    private List<NodePort> m_newOutputPorts;

    private final List<NodePort> m_originalInputPorts;

    private final boolean m_originalMetanode;

    private final NodeContainer m_originalNode;

    private final List<NodePort> m_originalOutputPorts;

    private Map<NodePort, NodePort> m_originalToNewPortAssociations;

    private State m_state = State.ORIGINAL;

    private final Workflow m_subWorkflow;

    private final Workflow m_workflow;

    /**
     * Constructs a {@link Node}.
     *
     * @param workflow the container of the node.
     * @param id the unique ID of the node within the containing workflow.
     * @param originalNode the container of the original node within the workflow.
     * @param inputPortConnections the incoming connections associated with input port indices.
     * @param outputPortConnections the outgoing connections associated with output port indices.
     * @param originalModelConnections the node connections in the containing workflow associated with their original
     *            unique identifiers.
     * @throws NullPointerException if {@code workflow}, {@code originalNode}, {@code inputPortConnections}, or
     *             {@code outputPortConnections} is {@code null}.
     */
    Node(final Workflow workflow, final int id, final NodeContainer originalNode,
        final Map<Integer, Set<ConnectionContainer>> inputPortConnections,
        final Map<Integer, Set<ConnectionContainer>> outputPortConnections,
        final Map<ConnectionID, NodeConnection> originalModelConnections) {
        m_id = id;
        m_workflow = requireNonNull(workflow, "workflow");
        m_originalNode = requireNonNull(originalNode, "originalNode");
        final WorkflowManager subWorkflowManager =
            originalNode instanceof WorkflowManager ? (WorkflowManager)originalNode : null;
        final boolean metanode = subWorkflowManager != null;
        m_originalMetanode = metanode;
        final Pair<Map<NodeID, Map<Integer, Set<ConnectionContainer>>>, // Forced line break.
                Map<NodeID, Map<Integer, Set<ConnectionContainer>>>> subWorkflowNodePortConnections;
        final Map<Integer, Set<ConnectionContainer>> inputPortMetaconnections;
        final Map<Integer, Set<ConnectionContainer>> outputPortMetaconnections;
        final Map<ConnectionID, NodeConnection> originalModelMetaconnections;
        if (metanode) {
            subWorkflowNodePortConnections = Workflow.getNodePortConnections(subWorkflowManager, true);
            final NodeID nodeId = originalNode.getID();
            // The direction of these connections is reversed
            // The input ports, usually destinations, are sources.
            inputPortMetaconnections = subWorkflowNodePortConnections.getSecond().get(nodeId);
            // The output ports, usually sources, are destinations.
            outputPortMetaconnections = subWorkflowNodePortConnections.getFirst().get(nodeId);
            originalModelMetaconnections = new HashMap<>();
        } else {
            subWorkflowNodePortConnections = null;
            inputPortMetaconnections = emptyMap();
            outputPortMetaconnections = emptyMap();
            originalModelMetaconnections = emptyMap();
        }
        // Input ports
        final int inputPortCount = originalNode.getNrInPorts();
        if (inputPortCount == 0) {
            m_originalInputPorts = emptyList();
        } else {
            final List<NodePort> ports = new ArrayList<>(inputPortCount);
            for (int i = 0; i < inputPortCount; ++i) {
                ports.add(new NodePort(this, true, originalNode.getInPort(i),
                    inputPortConnections.getOrDefault(i, emptySet()),
                    inputPortMetaconnections.getOrDefault(i, emptySet()), originalModelConnections,
                    originalModelMetaconnections));
            }
            m_originalInputPorts = unmodifiableList(ports);
        }
        // Output ports
        final int outputPortCount = originalNode.getNrOutPorts();
        if (outputPortCount == 0) {
            m_originalOutputPorts = emptyList();
        } else {
            final List<NodePort> ports = new ArrayList<>(outputPortCount);
            for (int i = 0; i < outputPortCount; ++i) {
                ports.add(new NodePort(this, false, originalNode.getOutPort(i),
                    outputPortConnections.getOrDefault(i, emptySet()),
                    outputPortMetaconnections.getOrDefault(i, emptySet()), originalModelConnections,
                    originalModelMetaconnections));
            }
            m_originalOutputPorts = unmodifiableList(ports);
        }
        // Sub workflow
        m_subWorkflow = metanode
            ? new Workflow(this, subWorkflowManager, subWorkflowNodePortConnections, originalModelMetaconnections)
            : null;
    }

    @Override
    public boolean equals(final Object obj) {
        if (obj == this) {
            return true;
        }
        if (obj == null || obj.getClass() != getClass()) {
            return false;
        }
        final Node other = (Node)obj;
        return m_workflow == other.m_workflow && m_id == other.m_id;
    }

    /**
     * Gets the unique identifier of this node within the containing workflow.
     *
     * @return the unique identifier of this node.
     */
    public int getId() {
        return m_id;
    }

    /**
     * Gets the migration rule matching result of this node.
     *
     * @return a {@link NodeMatchResult} object.
     */
    public NodeMatchResult getMatchResult() {
        return m_matchResult;
    }

    /**
     * Gets the migration rule that has been successfully matched against this node.
     *
     * @return a {@code NodeMigrationRule} or {@code null}.
     */
    public NodeMigrationRule getMigrationRule() {
        return m_migrationRule;
    }

    /**
     * Gets the type of the factory that produced the original node.
     *
     * @return a {@link Class} object, or {@code null} the node doesn't have a single corresponding factory class.
     */
    public Class<?> getOriginalNodeFactoryClass() {
        ensureOriginal();
        final NodeContainer originalNode = m_originalNode;
        if (originalNode instanceof NativeNodeContainer) {
            return ((NativeNodeContainer)originalNode).getNode().getFactory().getClass();
        }
        return null;
    }

    /**
     * Gets the new input ports of this node.
     *
     * @return a list of ports.
     */
    public List<NodePort> getNewInputPorts() {
        ensureNew();
        return m_newInputPorts;
    }

    /**
     * Gets the new node's unique identifier.
     *
     * @return a {@link NodeID} object.
     */
    public NodeID getNewNodeId() {
        ensureNew();
        return m_newNode.getID();
    }

    /**
     * Gets the new output ports of this node.
     *
     * @return a list of ports.
     */
    public List<NodePort> getNewOutputPorts() {
        ensureNew();
        return m_newOutputPorts;
    }

    /**
     * Gets the new port associated with an original port.
     *
     * @param originalPort the original port whose associated new port to get.
     * @return a {@link NodePort} object or {@code null} if no new port is associated with {@code originalPort}.
     * @throws NullPointerException if {@code originalPort} is {@code null}.
     * @throws IllegalArgumentException if {@code originalPort} is not an original port of this node.
     */
    public NodePort getNewPortAssociatedWith(final NodePort originalPort) {
        if (requireNonNull(originalPort, "originalPort").getNode() != this) {
            throw new IllegalArgumentException("originalPort is not this node's port.");
        }
        if (originalPort.isInputPort()) {
            final List<NodePort> originalInputPorts = m_originalInputPorts;
            if (originalInputPorts == null || !originalInputPorts.contains(originalPort)) {
                throw new IllegalArgumentException("originalPort is not an original input port of this node.");
            }
        } else {
            final List<NodePort> originalOutputPorts = m_originalOutputPorts;
            if (originalOutputPorts == null || !originalOutputPorts.contains(originalPort)) {
                throw new IllegalArgumentException("originalPort is not an original output port of this node.");
            }
        }
        final Map<NodePort, NodePort> originalToNewPortAssociations = m_originalToNewPortAssociations;
        return originalToNewPortAssociations == null ? null : originalToNewPortAssociations.get(originalPort);
    }

    /**
     * Gets the original input ports of this node.
     *
     * @return a list of ports.
     */
    public List<NodePort> getOriginalInputPorts() {
        ensureOriginal();
        return m_originalInputPorts;
    }

    /**
     * Gets the original node's unique identifier.
     *
     * @return a {@link NodeID} object.
     */
    public NodeID getOriginalNodeId() {
        ensureOriginal();
        return m_originalNode.getID();
    }

    /**
     * Gets the settings of the original node for reading only.
     *
     * @return a {@link NodeSettingsRO} object.
     */
    public NodeSettingsRO getOriginalNodeSettings() {
        ensureOriginal();
        return m_originalNode.getNodeSettings();
    }

    /**
     * Gets the original output ports of this node.
     *
     * @return a list of ports.
     */
    public List<NodePort> getOriginalOutputPorts() {
        ensureOriginal();
        return m_originalOutputPorts;
    }

    /**
     * Gets the state of this node.
     *
     * @return the state of this node.
     */
    public State getState() {
        return m_state;
    }

    /**
     * Gets the sub-workflow within this node.
     *
     * @return a {@link Workflow} object or {@code null}.
     */
    public Workflow getSubWorkflow() {
        return m_subWorkflow;
    }

    /**
     * Gets the workflow of this node.
     *
     * @return a {@link Workflow} object.
     */
    public Workflow getWorkflow() {
        return m_workflow;
    }

    @Override
    public int hashCode() {
        return m_id;
    }

    /**
     * Gets whether this node has a new container created during the migration process. If the result is {@code false},
     * all the other {@code ...New...} methods throw {@link UnsupportedOperationException}.
     *
     * @return {@code true} iff <em>new</em> node data is available for this node.
     */
    public boolean isNew() {
        return m_newNode != null;
    }

    /**
     * Gets whether this node has been existing since the start of the migration process. If the result is
     * {@code false}, all the other {@code ...Original...} methods throw {@link UnsupportedOperationException}.
     *
     * @return {@code true} iff <em>original</em> node data getters are supported by this node.
     */
    public boolean isOriginal() {
        return m_originalNode != null;
    }

    /**
     * Gets whether this node is <em>originally</em> a metanode.
     *
     * @return {@code true} iff this node, as it was at the start of the migration process, is a metanode that contains
     *         a sub-workflow.
     */
    public boolean isOriginalMetanode() {
        return m_originalMetanode;
    }

    /**
     * Gets whether this node is <em>originally</em> a source node.
     *
     * @return {@code true} iff this node, as it was at the start of the migration process, has no predecessors.
     */
    public boolean isOriginalSource() {
        ensureOriginal();
        for (final NodePort port : m_originalInputPorts) {
            if (!port.getConnections().isEmpty()) {
                // The states of the connections don't affect the result.
                return false;
            }
        }
        return true;
    }

    @Override
    public String toString() {
        return toString(0);
    }

    /**
     * Returns an indented string representation of this node.
     *
     * @param indentSize the size of the indent before every line.
     * @return an indented string representation of this node.
     */
    public String toString(final int indentSize) {
        final int childIndentSize = indentSize + DEFAULT_INDENT_SIZE;
        final StringBuilder buffer = new StringBuilder();
        addSpace(buffer, indentSize).append("Node(id=").append(m_id).append(", state=").append(m_state)
            .append(", original=").append(m_originalNode.getDisplayLabel()).append(", original input ports=[");
        appendPortList(buffer, m_originalInputPorts, childIndentSize);
        appendPortList(buffer.append("], original output ports=["), m_originalOutputPorts, childIndentSize);
        return addSpace(buffer.append('\n'), indentSize).append("])").toString();
    }

    /**
     * Associates an original port with a new port.
     *
     * @param originalPort the original port to be associated with {@code newPort}.
     * @param newPort the new port to be associated with {@code originalPort}.
     * @throws IllegalArgumentException if
     *             <ul>
     *             <li>{@code originalPort} is not an original port of this node,</li>
     *             <li>{@code newPort} is not a new port of this node, or</li>
     *             <li>{@code originalPort} and {@code newPort} are not both input or output ports.</li>
     *             </ul>
     * @throws NullPointerException if {@code originalPort} or {@code newPort} is {@code null}.
     */
    void associateOriginalPortWithNew(final NodePort originalPort, final NodePort newPort) {
        // Argument checks
        if (requireNonNull(originalPort, "originalPort").getNode() != this) {
            throw new IllegalArgumentException("originalPort is not this node's port.");
        }
        if (requireNonNull(newPort, "newPort").getNode() != this) {
            throw new IllegalArgumentException("newPort is not this node's port.");
        }
        final boolean input = originalPort.isInputPort();
        if (input != newPort.isInputPort()) {
            throw new IllegalArgumentException("Input and output ports cannot be associated.");
        }
        if (input) {
            if (!getOriginalInputPorts().contains(originalPort)) {
                throw new IllegalArgumentException("originalPort is not an original input port of this node.");
            }
            if (!getNewInputPorts().contains(newPort)) {
                throw new IllegalArgumentException("newPort is not a new input port of this node.");
            }
        } else {
            if (!getOriginalOutputPorts().contains(originalPort)) {
                throw new IllegalArgumentException("originalPort is not an original output port of this node.");
            }
            if (!getNewOutputPorts().contains(newPort)) {
                throw new IllegalArgumentException("newPort is not a new output port of this node.");
            }
        }
        Map<NodePort, NodePort> originalToNewPortAssociations = m_originalToNewPortAssociations;
        if (originalToNewPortAssociations == null) {
            originalToNewPortAssociations =
                new HashMap<>(getOriginalInputPorts().size() + getOriginalOutputPorts().size());
            m_originalToNewPortAssociations = originalToNewPortAssociations;
        } else if (originalToNewPortAssociations.containsKey(originalPort)) {
            throw new IllegalArgumentException("originalPort is already associated with a new port.");
        }
        // Associate the ports
        originalToNewPortAssociations.put(originalPort, newPort);
    }

    /**
     * Gets the model of the new node.
     *
     * @return a {@link NodeModel} object, or {@code null} the node doesn't have a new container or a single model in
     *         it.
     */
    NodeModel getNewNodeModel() {
        ensureNew();
        final NodeContainer newNode = m_newNode;
        if (newNode instanceof NativeNodeContainer) {
            return ((NativeNodeContainer)newNode).getNode().getNodeModel();
        }
        return null;
    }

    /**
     * Gets the settings of the new node for writing only.
     *
     * @return a {@link NodeSettingsWO} object.
     */
    NodeSettingsWO getNewNodeSettings() {
        ensureNew();
        return m_newNode.getNodeSettings();
    }

    /**
     * Gets the original container of this node.
     *
     * @return a {@link NodeContainer} object.
     */
    NodeContainer getOriginalNodeContainer() {
        ensureOriginal();
        return m_originalNode;
    }

    /**
     * Loads the new settings.
     *
     * @param settings the new settings to load.
     */
    void loadNewModelSettings(final NodeSettingsRO settings) {
        ensureNew();
        final NodeContainer newNode = m_newNode;
        if (newNode instanceof NativeNodeContainer) {
            try {
                ((NativeNodeContainer)newNode).getNode().loadSettingsFrom(settings);
            } catch (final InvalidSettingsException settingsException) {
                LOGGER.error(settingsException.getMessage(), settingsException);
            }
        }
    }

    /**
     * Sets the matching migration rule and the match result for this node.
     *
     * @param migrationRule the rule that has been successfully matched against this node.
     * @param matchResult the result of matching {@code rule} against this node.
     * @throws NullPointerException if {@code rule} or {@code matchResult} is {@code null}.
     */
    void setMatchResult(final NodeMigrationRule migrationRule, final NodeMatchResult matchResult) {
        m_migrationRule = requireNonNull(migrationRule, "migrationRule");
        m_matchResult = requireNonNull(matchResult, "matchResult");
    }

    /**
     * Sets the new container of this node within the workflow.
     *
     * @param newNode the container of the new node within the workflow.
     * @throws NullPointerException if {@code newNode} is {@code null}.
     */
    void setNewNode(final NodeContainer newNode) {
        if (m_newNode != null) {
            throw new IllegalStateException("The new node container has already been set!");
        }
        m_newNode = requireNonNull(newNode, "newNode");
        // Input ports
        final int inputPortCount = newNode.getNrInPorts();
        if (inputPortCount == 0) {
            m_newInputPorts = emptyList();
        } else {
            final List<NodePort> ports = new ArrayList<>(inputPortCount);
            for (int i = 0; i < inputPortCount; ++i) {
                ports.add(new NodePort(this, true, newNode.getInPort(i)));
            }
            m_newInputPorts = unmodifiableList(ports);
        }
        // Output ports
        final int outputPortCount = newNode.getNrOutPorts();
        if (outputPortCount == 0) {
            m_newOutputPorts = emptyList();
        } else {
            final List<NodePort> ports = new ArrayList<>(outputPortCount);
            for (int i = 0; i < outputPortCount; ++i) {
                ports.add(new NodePort(this, false, newNode.getOutPort(i)));
            }
            m_newOutputPorts = unmodifiableList(ports);
        }
    }

    /**
     * Sets the state of this node.
     *
     * @param state the new state of the node.
     * @throws IllegalStateException of the current state of this node is not the {@linkplain State#getPrevious()
     *             required previous state} of the new state.
     * @throws NullPointerException if {@code state} is {@code null}.
     */
    void setState(final State state) {
        if (requireNonNull(state, "state").getPrevious() != m_state) {
            throw new IllegalStateException(
                "Node migration state transition is not possible from " + m_state + " to " + state + '.');
        }
        m_state = state;
    }

    private void ensureNew() {
        if (m_newNode == null) {
            throw new UnsupportedOperationException("There is no associated new node container in the workflow.");
        }
    }

    private void ensureOriginal() {
        if (m_originalNode == null) {
            throw new UnsupportedOperationException("There is no associated original node container in the workflow.");
        }
    }

}
