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

import static java.util.Collections.emptyList;
import static java.util.Collections.emptyMap;
import static java.util.Collections.emptySet;
import static java.util.Collections.unmodifiableList;
import static java.util.Objects.requireNonNull;
import static org.knime.node.workflow.migration.MigrationNodeMatchResult.NO_MATCH;
import static org.knime.node.workflow.migration.util.NodeSettingsMigrationUtilities.addOrGetNodeSettings;
import static org.knime.node.workflow.migration.util.Strings.DEFAULT_INDENT_SIZE;
import static org.knime.node.workflow.migration.util.Strings.addSpace;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.Node;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeModel;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.workflow.ConnectionContainer;
import org.knime.core.node.workflow.ConnectionID;
import org.knime.core.node.workflow.NativeNodeContainer;
import org.knime.core.node.workflow.NodeContainer;
import org.knime.core.node.workflow.NodeID;
import org.knime.core.node.workflow.NodeID.NodeIDSuffix;
import org.knime.core.node.workflow.SubNodeContainer;
import org.knime.core.node.workflow.WorkflowManager;
import org.knime.core.util.Pair;
import org.knime.node.workflow.migration.MigrationException;
import org.knime.node.workflow.migration.MigrationMessage;
import org.knime.node.workflow.migration.MigrationNodeMatchResult;
import org.knime.node.workflow.migration.NodeMigrationRule;

/**
 * A node within a workflow migration model.
 *
 * @author Noemi Balassa
 */
public class MigrationNode {

    /**
     * The possible statuses of a node in a workflow migration model.
     *
     * @author Noemi Balassa
     */
    public enum Status {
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
             * The node is to be replaced with more than one nodes.
             */
            TO_BE_REPLACED_WITH_MANY(ORIGINAL),
            /**
             * The node has been successfully replaced with more than one nodes.
             */
            REPLACED_WITH_MANY(TO_BE_REPLACED_WITH_MANY),
            /**
             * The metanode is to be updated.
             */
            TO_BE_UPDATED_METANODE(ORIGINAL),
            /**
             * The metanode has been successfully updated.
             */
            UPDATED_METANODE(TO_BE_UPDATED_METANODE),
            /**
             * The virtual node is to be updated.
             */
            TO_BE_UPDATED_VIRTUAL_NODE(ORIGINAL),
            /**
             * The virtual node has been successfully updated.
             */
            UPDATED_VIRTUAL_NODE(TO_BE_UPDATED_VIRTUAL_NODE),
            /**
             * The component is to be updated.
             */
            TO_BE_UPDATED_COMPONENT(ORIGINAL),
            /**
             * The component has been successfully updated.
             */
            UPDATED_COMPONENT(TO_BE_UPDATED_COMPONENT),
            /**
             * The node is to be newly added.
             */
            TO_BE_ADDED,
            /**
             * The node has been successfully added.
             */
            ADDED(TO_BE_ADDED);

        private final Status m_previous;

        /**
         * Constructs a {@link Status}.
         */
        Status() {
            m_previous = null;
        }

        /**
         * Constructs a {@link Status} with a required previous status.
         *
         * @param previous a required previous status.
         */
        Status(final Status previous) {
            m_previous = requireNonNull(previous, "previous");
        }

        /**
         * Gets the required previous status of the node.
         *
         * @return the required previous status.
         */
        public Status getPrevious() {
            return m_previous;
        }
    }

    /**
     * Configuration key of the <em>memory policy</em> settings within {@link NodeSettings} objects.
     */
    public static final String CONFIGURATION_KEY_MEMORY_POLICY = "memory_policy";

    /**
     * Configuration key of the <em>miscellaneous</em> settings within {@link NodeSettings} objects.
     */
    public static final String CONFIGURATION_KEY_MISCELLANEOUS = Node.CFG_MISC_SETTINGS;

    /**
     * Configuration key of the <em>model</em> settings within {@link NodeSettings} objects.
     */
    public static final String CONFIGURATION_KEY_MODEL = "model";

    /**
     * Configuration key of the <em>exposed variable</em> settings within {@link NodeSettings} objects.
     */
    public static final String CONFIGURATION_KEY_VARIABLE_EXPOSED = "exposed_variable";

    /**
     * Configuration key of the <em>used variable</em> settings within {@link NodeSettings} objects.
     */
    public static final String CONFIGURATION_KEY_VARIABLE_USED = "used_variable";

    /**
     * Configuration key of the <em>variable</em> settings within {@link NodeSettings} objects.
     */
    public static final String CONFIGURATION_KEY_VARIABLES = "variables";

    private static final NodeLogger LOGGER = NodeLogger.getLogger(MigrationNode.class);

    private static void appendPortList(final StringBuilder buffer, final List<MigrationNodePort> ports,
        final int indentSize) {
        if (!ports.isEmpty()) {
            boolean separate = false;
            for (final MigrationNodePort port : ports) {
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

    private MigrationNodeMatchResult m_matchResult = NO_MATCH;

    private List<MigrationMessage<MigrationNode>> m_messages = emptyList();

    private NodeMigrationRule m_migrationRule;

    private MigrationWorkflow m_migrationSubWorkflow;

    private final MigrationWorkflow m_migrationWorkflow;

    private List<MigrationNodePort> m_newInputPorts;

    private boolean m_newMetanode;

    private NodeContainer m_newNode;

    private List<MigrationNodePort> m_newOutputPorts;

    private final List<MigrationNodePort> m_originalInputPorts;

    private final boolean m_originalMetanode;

    private final NodeContainer m_originalNode;

    private final List<MigrationNodePort> m_originalOutputPorts;

    private Map<MigrationNodePort, MigrationNodePort> m_originalToNewPortAssociations;

    private final boolean m_originalVirtual;

    private final boolean m_originalComponent;

    private Status m_status = Status.ORIGINAL;

    private List<MigrationMessage<MigrationNode>> m_unmodifiableMessages = emptyList();

    private final MigrationNode m_virtualDestinationNode;

    private final MigrationNode m_virtualSourceNode;

    /**
     * Constructs a {@link MigrationNode}.
     *
     * @param migrationWorkflow the container of the node.
     * @param id the unique ID of the node within the containing workflow.
     * @param newNode the container of the new node within the workflow.
     * @param virtual indicates whether the node is a virtual node of a component.
     * @throws NullPointerException if {@code workflow} or {@code newNode} is {@code null}.
     */
    MigrationNode(final MigrationWorkflow migrationWorkflow, final int id, final NodeContainer newNode,
        final boolean virtual) {
        m_id = id;
        m_migrationWorkflow = requireNonNull(migrationWorkflow, "migrationWorkflow");
        setNewNode(newNode, virtual);
        m_originalInputPorts = emptyList();
        m_originalMetanode = false;
        m_originalNode = null;
        m_originalOutputPorts = emptyList();
        m_originalVirtual = false;
        m_originalComponent = false;
        // New components are not supported.
        m_virtualDestinationNode = null;
        m_virtualSourceNode = null;
    }

    /**
     * Constructs a {@link MigrationNode}.
     *
     * @param migrationWorkflow the container of the node.
     * @param id the unique ID of the node within the containing workflow.
     * @param originalNode the container of the original node within the workflow.
     * @param inputPortConnections the incoming connections associated with input port indices.
     * @param outputPortConnections the outgoing connections associated with output port indices.
     * @param originalModelConnections the node connections in the containing workflow associated with their original
     *            unique identifiers.
     * @param virtual indicates whether the node is a virtual node of a component.
     * @throws NullPointerException if {@code workflow}, {@code originalNode}, {@code inputPortConnections}, or
     *             {@code outputPortConnections} is {@code null}.
     */
    MigrationNode(final MigrationWorkflow migrationWorkflow, final int id, final NodeContainer originalNode,
        final Map<Integer, Set<ConnectionContainer>> inputPortConnections,
        final Map<Integer, Set<ConnectionContainer>> outputPortConnections,
        final Map<ConnectionID, MigrationNodeConnection> originalModelConnections, final boolean virtual) {
        m_id = id;
        m_migrationWorkflow = requireNonNull(migrationWorkflow, "migrationWorkflow");
        m_originalNode = requireNonNull(originalNode, "originalNode");
        WorkflowManager subWorkflowManager =
            originalNode instanceof WorkflowManager ? (WorkflowManager)originalNode : null;
        final boolean metanode = subWorkflowManager != null;
        m_originalMetanode = metanode;
        final Pair<Map<NodeID, Map<Integer, Set<ConnectionContainer>>>, // Forced line break.
                Map<NodeID, Map<Integer, Set<ConnectionContainer>>>> subWorkflowNodePortConnections;
        final Map<Integer, Set<ConnectionContainer>> inputPortMetaconnections;
        final Map<Integer, Set<ConnectionContainer>> outputPortMetaconnections;
        final Map<ConnectionID, MigrationNodeConnection> originalModelMetaconnections;
        final boolean component;
        final Set<NodeID> virtualNodeIds;
        if (metanode) {
            subWorkflowNodePortConnections = MigrationWorkflow.getNodePortConnections(subWorkflowManager, true);
            final NodeID nodeId = originalNode.getID();
            // The direction of these connections is reversed
            // The input ports, usually destinations, are sources.
            inputPortMetaconnections = subWorkflowNodePortConnections.getSecond().getOrDefault(nodeId, emptyMap());
            // The output ports, usually sources, are destinations.
            outputPortMetaconnections = subWorkflowNodePortConnections.getFirst().getOrDefault(nodeId, emptyMap());
            originalModelMetaconnections = new HashMap<>();
            component = false;
            virtualNodeIds = emptySet();
        } else {
            component = originalNode instanceof SubNodeContainer;
            if (component) {
                final SubNodeContainer subNodeContainer = (SubNodeContainer)originalNode;
                subWorkflowManager = subNodeContainer.getWorkflowManager();
                subWorkflowNodePortConnections = MigrationWorkflow.getNodePortConnections(subWorkflowManager, false);
                originalModelMetaconnections = new HashMap<>();
                virtualNodeIds = new HashSet<>(2);
                virtualNodeIds.add(subNodeContainer.getVirtualInNodeID());
                virtualNodeIds.add(subNodeContainer.getVirtualOutNodeID());
            } else {
                originalModelMetaconnections = emptyMap();
                subWorkflowNodePortConnections = null;
                virtualNodeIds = emptySet();
            }
            inputPortMetaconnections = emptyMap();
            outputPortMetaconnections = emptyMap();
        }
        m_originalComponent = component;
        // Input ports
        final int inputPortCount = originalNode.getNrInPorts();
        if (inputPortCount == 0) {
            m_originalInputPorts = emptyList();
        } else {
            final List<MigrationNodePort> ports = new ArrayList<>(inputPortCount);
            for (int i = 0; i < inputPortCount; ++i) {
                ports.add(new MigrationNodePort(this, true, originalNode.getInPort(i),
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
            final List<MigrationNodePort> ports = new ArrayList<>(outputPortCount);
            for (int i = 0; i < outputPortCount; ++i) {
                ports.add(new MigrationNodePort(this, false, originalNode.getOutPort(i),
                    outputPortConnections.getOrDefault(i, emptySet()),
                    outputPortMetaconnections.getOrDefault(i, emptySet()), originalModelConnections,
                    originalModelMetaconnections));
            }
            m_originalOutputPorts = unmodifiableList(ports);
        }
        // Sub workflow
        if (subWorkflowManager == null) {
            // m_migrationSubWorkflow is already null.
            m_virtualDestinationNode = null;
            m_virtualSourceNode = null;
        } else {
            final MigrationWorkflow subWorkflow = new MigrationWorkflow(this, subWorkflowManager,
                subWorkflowNodePortConnections, originalModelMetaconnections, virtualNodeIds);
            m_migrationSubWorkflow = subWorkflow;
            if (component) {
                final SubNodeContainer subNodeContainer = (SubNodeContainer)originalNode;
                m_virtualDestinationNode = subWorkflow.getOriginalNode(subNodeContainer.getVirtualOutNodeID())
                    .orElseThrow(() -> new IllegalArgumentException(
                        "The workflow of originalNode does not contain the virtual destination node."));
                m_virtualSourceNode = subWorkflow.getOriginalNode(subNodeContainer.getVirtualInNodeID())
                    .orElseThrow(() -> new IllegalArgumentException(
                        "The workflow of originalNode does not contain the virtual source node."));
            } else {
                m_virtualDestinationNode = null;
                m_virtualSourceNode = null;
            }
        }
        assert !virtual || !metanode && !component;
        m_originalVirtual = virtual;
    }

    /**
     * Adds a message to this node as the first in the list of messages.
     *
     * @param message the message to add.
     * @throws NullPointerException if {@code message} is {@code null}.
     */
    public void addFirstMessage(final MigrationMessage<MigrationNode> message) {
        requireNonNull(message, "message");
        getInitializedMessageList().add(0, message);
    }

    /**
     * Adds a message to this node as the first in the list of messages.
     *
     * @param severity the severity of the message.
     * @param text the text of the message.
     * @throws IllegalArgumentException if {@code text} is blank.
     * @throws NullPointerException if {@code severity} or {@code text} is {@code null}.
     */
    public void addFirstMessage(final MigrationMessage.Severity severity, final String text) {
        getInitializedMessageList().add(0, new MigrationMessage<>(this, severity, text));
    }

    /**
     * Adds a message to this node.
     *
     * @param message the message to add.
     * @throws NullPointerException if {@code message} is {@code null}.
     */
    public void addMessage(final MigrationMessage<MigrationNode> message) {
        requireNonNull(message, "message");
        getInitializedMessageList().add(message);
    }

    /**
     * Adds a message to this node.
     *
     * @param severity the severity of the message.
     * @param text the text of the message.
     * @throws IllegalArgumentException if {@code text} is blank.
     * @throws NullPointerException if {@code severity} or {@code text} is {@code null}.
     */
    public void addMessage(final MigrationMessage.Severity severity, final String text) {
        getInitializedMessageList().add(new MigrationMessage<>(this, severity, text));
    }

    @Override
    public boolean equals(final Object obj) {
        if (obj == this) {
            return true;
        }
        if (obj == null || obj.getClass() != getClass()) {
            return false;
        }
        final MigrationNode other = (MigrationNode)obj;
        return m_migrationWorkflow == other.m_migrationWorkflow && m_id == other.m_id;
    }

    /**
     * Gets the component that contains the workflow of this node within another workflow.
     *
     * @return a {@link MigrationNode} object.
     * @throws UnsupportedOperationException if this node is not virtual.
     * @see #isOriginalVirtual()
     */
    public MigrationNode getComponent() {
        if (!m_originalVirtual) {
            throw new UnsupportedOperationException("The node is not a virtual node of a component.");
        }
        return m_migrationWorkflow.getMetanode();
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
     * @return a {@link MigrationNodeMatchResult} object.
     */
    public MigrationNodeMatchResult getMatchResult() {
        return m_matchResult;
    }

    /**
     * Gets the messages of this node.
     *
     * @return an unmodifiable list of {@link MigrationMessage} objects.
     */
    public List<MigrationMessage<MigrationNode>> getMessages() {
        return m_unmodifiableMessages;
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
     * Gets the sub-workflow within this node.
     *
     * @return a {@link MigrationWorkflow} object or {@code null}.
     */
    public MigrationWorkflow getMigrationSubWorkflow() {
        return m_migrationSubWorkflow;
    }

    /**
     * Gets the workflow of this node.
     *
     * @return a {@link MigrationWorkflow} object.
     */
    public MigrationWorkflow getMigrationWorkflow() {
        return m_migrationWorkflow;
    }

    /**
     * Gets the new node's unique hierarchical identifier without the <strong>root</strong> workflow's identifier.
     *
     * @return a {@link NodeIDSuffix} object.
     */
    public NodeIDSuffix getNewAbsoluteNodeIdSuffix() {
        ensureNew();
        return NodeIDSuffix.create(m_migrationWorkflow.getWorkflowManager().getProjectWFM().getID(), m_newNode.getID());
    }

    /**
     * Gets the new node's unique hierarchical identifier without the <strong>directly containing</strong> workflow's
     * identifier.
     *
     * @return a {@link NodeIDSuffix} object.
     */
    public NodeIDSuffix getNewDirectNodeIdSuffix() {
        ensureNew();
        return NodeIDSuffix.create(m_migrationWorkflow.getWorkflowManager().getID(), m_newNode.getID());
    }

    /**
     * Gets the new input ports of this node.
     *
     * @return a list of ports.
     */
    public List<MigrationNodePort> getNewInputPorts() {
        ensureNew();
        return m_newInputPorts;
    }

    /**
     * Gets the new node's unique hierarchical identifier.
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
    public List<MigrationNodePort> getNewOutputPorts() {
        ensureNew();
        return m_newOutputPorts;
    }

    /**
     * Gets the new port associated with an original port.
     *
     * @param originalPort the original port whose associated new port to get.
     * @return a {@link MigrationNodePort} object or {@code null} if no new port is associated with
     *         {@code originalPort}.
     * @throws NullPointerException if {@code originalPort} is {@code null}.
     * @throws IllegalArgumentException if {@code originalPort} is not an original port of this node.
     */
    public MigrationNodePort getNewPortAssociatedWith(final MigrationNodePort originalPort) {
        if (requireNonNull(originalPort, "originalPort").getMigrationNode() != this) {
            throw new IllegalArgumentException("originalPort is not this node's port.");
        }
        if (originalPort.isInputPort()) {
            final List<MigrationNodePort> originalInputPorts = m_originalInputPorts;
            if (originalInputPorts == null || !originalInputPorts.contains(originalPort)) {
                throw new IllegalArgumentException("originalPort is not an original input port of this node.");
            }
        } else {
            final List<MigrationNodePort> originalOutputPorts = m_originalOutputPorts;
            if (originalOutputPorts == null || !originalOutputPorts.contains(originalPort)) {
                throw new IllegalArgumentException("originalPort is not an original output port of this node.");
            }
        }
        final Map<MigrationNodePort, MigrationNodePort> originalToNewPortAssociations = m_originalToNewPortAssociations;
        return originalToNewPortAssociations == null ? null : originalToNewPortAssociations.get(originalPort);
    }

    /**
     * Gets the original node's unique hierarchical identifier without the <strong>root</strong> workflow's identifier.
     *
     * @return a {@link NodeIDSuffix} object.
     */
    public NodeIDSuffix getOriginalAbsoluteNodeIdSuffix() {
        ensureOriginal();
        return NodeIDSuffix.create(m_migrationWorkflow.getWorkflowManager().getProjectWFM().getID(),
            m_originalNode.getID());
    }

    /**
     * Gets the original node's unique hierarchical identifier without the <strong>directly containing</strong>
     * workflow's identifier.
     *
     * @return a {@link NodeIDSuffix} object.
     */
    public NodeIDSuffix getOriginalDirectNodeIdSuffix() {
        ensureOriginal();
        return NodeIDSuffix.create(m_migrationWorkflow.getWorkflowManager().getID(), m_originalNode.getID());
    }

    /**
     * Gets the original input ports of this node.
     *
     * @return a list of ports.
     */
    public List<MigrationNodePort> getOriginalInputPorts() {
        ensureOriginal();
        return m_originalInputPorts;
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
     * Gets the name of the type of the factory that produced the original node.
     *
     * @return the name of the factory class, or {@code null} the node doesn't have a single corresponding factory
     *         class.
     */
    public String getOriginalNodeFactoryClassName() {
        final Class<?> factoryClass = getOriginalNodeFactoryClass();
        return factoryClass == null ? null : factoryClass.getName();
    }

    /**
     * Gets the original node's unique hierarchical identifier.
     *
     * @return a {@link NodeID} object.
     */
    public NodeID getOriginalNodeId() {
        ensureOriginal();
        return m_originalNode.getID();
    }

    /**
     * Gets the miscellaneous settings of the original node for reading only.
     *
     * @return a {@link NodeSettingsRO} object.
     * @throws MigrationException if an error occurs during the operation.
     */
    public NodeSettingsRO getOriginalNodeMiscellaneousSettings() throws MigrationException {
        ensureOriginal();
        return addOrGetNodeSettings(m_originalNode.getNodeSettings(), CONFIGURATION_KEY_MISCELLANEOUS);
    }

    /**
     * Gets the model settings of the original node for reading only.
     *
     * @return a {@link NodeSettingsRO} object.
     * @throws MigrationException if an error occurs during the operation.
     */
    public NodeSettingsRO getOriginalNodeModelSettings() throws MigrationException {
        ensureOriginal();
        return addOrGetNodeSettings(m_originalNode.getNodeSettings(), CONFIGURATION_KEY_MODEL);
    }

    /**
     * Gets the name of the original node.
     *
     * @return the name of the original node.
     */
    public String getOriginalNodeName() {
        ensureOriginal();
        return m_originalNode.getName();
    }

    /**
     * Gets the variable settings of the original node for reading only.
     *
     * @return a {@link NodeSettingsRO} object.
     * @throws MigrationException if an error occurs during the operation.
     */
    public NodeSettingsRO getOriginalNodeVariableSettings() throws MigrationException {
        ensureOriginal();
        return addOrGetNodeSettings(m_originalNode.getNodeSettings(), CONFIGURATION_KEY_VARIABLES);
    }

    /**
     * Gets the original output ports of this node.
     *
     * @return a list of ports.
     */
    public List<MigrationNodePort> getOriginalOutputPorts() {
        ensureOriginal();
        return m_originalOutputPorts;
    }

    /**
     * Gets the status of this node.
     *
     * @return the status of this node.
     */
    public Status getStatus() {
        return m_status;
    }

    /**
     * Gets the virtual destionation node associated with this component.
     *
     * @return a {@link MigrationNode} object.
     * @throws UnsupportedOperationException if this node is not a component.
     * @see #isOriginalComponent()
     */
    public MigrationNode getVirtualDestinationNode() {
        ensureOriginalComponent();
        return m_virtualDestinationNode;
    }

    /**
     * Gets the virtual source node associated with this component.
     *
     * @return a {@link MigrationNode} object.
     * @throws UnsupportedOperationException if this node is not a component.
     * @see #isOriginalComponent()
     */
    public MigrationNode getVirtualSourceNode() {
        ensureOriginalComponent();
        return m_virtualSourceNode;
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
     * Gets whether this node is <em>newly</em> a metanode.
     *
     * @return {@code true} iff this node, as it has been created during the migration process, is a metanode that
     *         contains a sub-workflow.
     */
    public boolean isNewMetanode() {
        ensureNew();
        return m_newMetanode;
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
     * Gets whether this node is <em>originally</em> a component.
     *
     * @return {@code true} iff this node, as it was at the start of the migration process, is a component that contains
     *         a sub-workflow and has 2 <em>virtual</em> counterparts at both ends of that workflow.
     */
    public boolean isOriginalComponent() {
        ensureOriginal();
        return m_originalComponent;
    }

    /**
     * Gets whether this node is <em>originally</em> a metanode.
     *
     * @return {@code true} iff this node, as it was at the start of the migration process, is a metanode that contains
     *         a sub-workflow.
     */
    public boolean isOriginalMetanode() {
        ensureOriginal();
        return m_originalMetanode;
    }

    /**
     * Gets whether this node is <em>originally</em> a virtual node of a component.
     *
     * @return {@code true} iff this node, as it was at the start of the migration process, is a virtual node of a
     *         component.
     */
    public boolean isOriginalVirtual() {
        ensureOriginal();
        return m_originalVirtual;
    }

    /**
     * Gets whether this node is <em>originally</em> a source node.
     *
     * @return {@code true} iff this node, as it was at the start of the migration process, has no predecessors.
     */
    public boolean isOriginalSource() {
        ensureOriginal();
        if (m_originalVirtual) {
            return false;
        }
        for (final MigrationNodePort port : m_originalInputPorts) {
            if (!port.getConnections().isEmpty()) {
                // The statuses of the connections don't affect the result.
                return false;
            }
        }
        return true;
    }

    /**
     * Gets whether this node is a source node.
     *
     * @return {@code true} iff this node, in its current state, has no predecessors.
     */
    public boolean isSource() {
        if (m_originalVirtual) {
            return false;
        }
        if (m_originalNode != null) {
            for (final MigrationNodePort port : m_originalInputPorts) {
                if (port.isConnected()) {
                    return false;
                }
            }
        }
        if (m_newNode != null) {
            for (final MigrationNodePort port : m_newInputPorts) {
                if (port.isConnected()) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Returns a short string representation of this node.
     *
     * @return a short string representation of this node.
     */
    public String toShortString() {
        return "MigrationNode(id=" + m_id + ", status=" + m_status + ", original="
            + (m_originalNode == null ? null : m_originalNode.getDisplayLabel()) + ", new="
            + (m_newNode == null ? null : m_newNode.getDisplayLabel()) + ')';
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
        addSpace(buffer, indentSize).append("MigrationNode(id=").append(m_id).append(", status=").append(m_status)
            .append(", original=").append(m_originalNode == null ? null : m_originalNode.getDisplayLabel())
            .append(", original virtual=").append(m_originalVirtual).append(", original input ports=[");
        appendPortList(buffer, m_originalInputPorts, childIndentSize);
        appendPortList(buffer.append("], original output ports=["), m_originalOutputPorts, childIndentSize);
        return addSpace(buffer.append('\n'), indentSize).append("], sub-workflow=")
            .append(m_migrationSubWorkflow == null ? null : m_migrationSubWorkflow.toString(childIndentSize))
            .append(')').toString();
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
    void associateOriginalPortWithNew(final MigrationNodePort originalPort, final MigrationNodePort newPort) {
        // Argument checks
        if (requireNonNull(originalPort, "originalPort").getMigrationNode() != this) {
            throw new IllegalArgumentException("originalPort is not this node's port.");
        }
        if (requireNonNull(newPort, "newPort").getMigrationNode() != this) {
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
        Map<MigrationNodePort, MigrationNodePort> originalToNewPortAssociations = m_originalToNewPortAssociations;
        if (originalToNewPortAssociations == null) {
            originalToNewPortAssociations =
                new HashMap<>(getOriginalInputPorts().size() + getOriginalOutputPorts().size());
            m_originalToNewPortAssociations = originalToNewPortAssociations;
        } else if (originalToNewPortAssociations.containsKey(originalPort)) {
            throw new IllegalArgumentException("originalPort is already associated with a new port.");
        }
        // Associate the ports
        originalToNewPortAssociations.put(originalPort, newPort);
        // Associate virtual ports
        if (m_originalComponent) {
            final MigrationNode virtualNode;
            final List<MigrationNodePort> originalVirtualPorts;
            final List<MigrationNodePort> newVirtualPorts;
            if (input) {
                virtualNode = m_virtualSourceNode;
                originalVirtualPorts = virtualNode.getOriginalOutputPorts();
                newVirtualPorts = virtualNode.getNewOutputPorts();
            } else {
                virtualNode = m_virtualDestinationNode;
                originalVirtualPorts = virtualNode.getOriginalInputPorts();
                newVirtualPorts = virtualNode.getNewInputPorts();
            }
            virtualNode.associateOriginalPortWithNew(originalVirtualPorts.get(originalPort.getIndex()),
                newVirtualPorts.get(newPort.getIndex()));
        }
    }

    /**
     * Gets the new container of this node.
     *
     * @return a {@link NodeContainer} object.
     */
    NodeContainer getNewNodeContainer() {
        ensureNew();
        return m_newNode;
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
     * @return a {@link NodeSettings} object.
     */
    NodeSettings getNewNodeSettings() {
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
     * @throws MigrationException if an error occurs during the operation.
     */
    void loadNewModelSettings(final NodeSettingsRO settings) throws MigrationException {
        ensureNew();
        try {
            m_migrationWorkflow.getWorkflowManager().loadNodeSettings(m_newNode.getID(), settings);
        } catch (final InvalidSettingsException settingsException) {
            LOGGER.error("The new settings of the node could not be loaded: " + this, settingsException);
            throw new MigrationException(settingsException);
        }
    }

    /**
     * Sets the matching migration rule and the match result for this node.
     *
     * @param migrationRule the rule that has been successfully matched against this node.
     * @param matchResult the result of matching {@code rule} against this node.
     * @throws NullPointerException if {@code rule} or {@code matchResult} is {@code null}.
     */
    void setMatchResult(final NodeMigrationRule migrationRule, final MigrationNodeMatchResult matchResult) {
        m_migrationRule = requireNonNull(migrationRule, "migrationRule");
        m_matchResult = requireNonNull(matchResult, "matchResult");
    }

    /**
     * Sets the new container of this node within the workflow.
     *
     * @param newNode the container of the new node within the workflow.
     * @param virtual indicates whether the node is a virtual node of a component.
     * @throws NullPointerException if {@code newNode} is {@code null}.
     */
    void setNewNode(final NodeContainer newNode, final boolean virtual) {
        if (m_newNode != null) {
            throw new IllegalStateException("The new node container has already been set!");
        }
        final boolean newMetanode = requireNonNull(newNode, "newNode") instanceof WorkflowManager;
        m_newMetanode = newMetanode;
        final boolean metanodeUpdate = newMetanode && m_originalMetanode;
        if (metanodeUpdate) {
            if (newNode != m_originalNode) {
                throw new IllegalArgumentException("An original metanode cannot be replaced by another metanode.");
            }
            if (m_status != Status.TO_BE_UPDATED_METANODE) {
                throw new IllegalStateException("Invalid status for updating a metanode: " + m_status);
            }
        }
        final boolean componentUpdate = !metanodeUpdate && newNode instanceof SubNodeContainer && m_originalComponent;
        if (componentUpdate) {
            if (newNode != m_originalNode) {
                throw new IllegalArgumentException("An original component cannot be replaced by another component.");
            }
            if (m_status != Status.TO_BE_UPDATED_COMPONENT) {
                throw new IllegalStateException("Invalid status for updating a component: " + m_status);
            }
        }
        final boolean virtualNodeUpdate = !metanodeUpdate && !componentUpdate && m_originalVirtual;
        if (virtualNodeUpdate) {
            if (m_status != Status.TO_BE_UPDATED_VIRTUAL_NODE) {
                throw new IllegalStateException("Invalid status for updating a virtual node: " + m_status);
            }
        }
        m_newNode = newNode;
        updateNewPorts();
        if (metanodeUpdate) {
            setStatus(Status.UPDATED_METANODE);
        } else if (componentUpdate) {
            final SubNodeContainer subNodeContainer = (SubNodeContainer)newNode;
            final WorkflowManager subWorkflowManager = m_migrationSubWorkflow.getWorkflowManager();
            m_virtualSourceNode.setNewNode(subWorkflowManager.getNodeContainer(subNodeContainer.getVirtualInNodeID()),
                true);
            m_virtualDestinationNode
                .setNewNode(subWorkflowManager.getNodeContainer(subNodeContainer.getVirtualOutNodeID()), true);
            setStatus(Status.UPDATED_COMPONENT);
        } else if (virtualNodeUpdate) {
            setStatus(Status.UPDATED_VIRTUAL_NODE);
        } else if (newMetanode) {
            if (m_migrationSubWorkflow != null) {
                throw new IllegalStateException("Sub-workflow is not null when the node is not originally a metanode.");
            }
            final WorkflowManager subWorkflowManager = (WorkflowManager)newNode;
            m_migrationSubWorkflow = new MigrationWorkflow(this, subWorkflowManager);
        }
    }

    /**
     * Sets the status of this node.
     *
     * @param status the new status of the node.
     * @throws IllegalStateException of the current status of this node is not the {@linkplain Status#getPrevious()
     *             required previous status} of the new status.
     * @throws NullPointerException if {@code status} is {@code null}.
     */
    void setStatus(final Status status) {
        if (requireNonNull(status, "status").getPrevious() != m_status) {
            throw new IllegalStateException(
                "Migration node status cannot be changed from " + m_status + " to " + status + '.');
        }
        m_status = status;
        if (m_originalComponent && status == Status.TO_BE_UPDATED_COMPONENT) {
            m_virtualSourceNode.setStatus(Status.TO_BE_UPDATED_VIRTUAL_NODE);
            m_virtualDestinationNode.setStatus(Status.TO_BE_UPDATED_VIRTUAL_NODE);
        }
    }

    /**
     * Updates the new ports of this node.
     */
    void updateNewPorts() {
        ensureNew();
        final NodeContainer newNode = m_newNode;
        // Input ports
        final int inputPortCount = newNode.getNrInPorts();
        if (inputPortCount == 0) {
            m_newInputPorts = emptyList();
        } else {
            final List<MigrationNodePort> ports = new ArrayList<>(inputPortCount);
            for (int i = 0; i < inputPortCount; ++i) {
                ports.add(new MigrationNodePort(this, true, newNode.getInPort(i)));
            }
            m_newInputPorts = unmodifiableList(ports);
        }
        // Output ports
        final int outputPortCount = newNode.getNrOutPorts();
        if (outputPortCount == 0) {
            m_newOutputPorts = emptyList();
        } else {
            final List<MigrationNodePort> ports = new ArrayList<>(outputPortCount);
            for (int i = 0; i < outputPortCount; ++i) {
                ports.add(new MigrationNodePort(this, false, newNode.getOutPort(i)));
            }
            m_newOutputPorts = unmodifiableList(ports);
        }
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

    private void ensureOriginalComponent() {
        if (!m_originalComponent) {
            throw new UnsupportedOperationException("The node is not an original component.");
        }
    }

    private List<MigrationMessage<MigrationNode>> getInitializedMessageList() {
        List<MigrationMessage<MigrationNode>> messages = m_messages;
        if (messages.isEmpty()) {
            messages = new ArrayList<>();
            m_messages = messages;
            m_unmodifiableMessages = unmodifiableList(messages);
        }
        return messages;
    }

}
