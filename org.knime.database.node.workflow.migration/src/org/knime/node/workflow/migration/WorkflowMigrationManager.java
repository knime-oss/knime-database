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
 *   Sep 19, 2018 (Noemi_Balassa): created
 */
package org.knime.node.workflow.migration;

import static java.util.Objects.requireNonNull;
import static org.knime.node.workflow.migration.NodeMatchResult.NO_MATCH;

import java.util.BitSet;
import java.util.Collection;
import java.util.Deque;
import java.util.LinkedList;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.function.Consumer;

import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.workflow.ConnectionContainer;
import org.knime.core.node.workflow.NodeContainer;
import org.knime.core.node.workflow.NodeID;
import org.knime.core.node.workflow.WorkflowManager;
import org.knime.node.workflow.migration.model.Node;
import org.knime.node.workflow.migration.model.NodeConnection;
import org.knime.node.workflow.migration.model.NodePort;
import org.knime.node.workflow.migration.model.Workflow;

/**
 * Container with methods that support the migration of the nodes and connections of a (sub) workflow.
 *
 * @author Noemi Balassa
 */
public class WorkflowMigrationManager {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(WorkflowMigrationManager.class);

    private static final Consumer<Object> NOOP_VISITOR = object -> {
    };

    private static NodeFactory<?> createNodeFactory(final Class<? extends NodeFactory<?>> nodeFactoryClass)
        throws ReflectiveOperationException {
        return nodeFactoryClass.getDeclaredConstructor().newInstance();
    }

    private static WorkflowManager getWorkflowManager(final NodeConnection connection) {
        final Node destinationNode = connection.getDestinationPort().getNode();
        final Workflow destinationWorkflow = destinationNode.getWorkflow();
        final Workflow destinationSubWorkflow = destinationNode.getSubWorkflow();
        if (destinationSubWorkflow == null) {
            return ((AbstractWorkflow)destinationWorkflow).getManager();
        }
        final Node sourceNode = connection.getSourcePort().getNode();
        final Workflow sourceWorkflow = sourceNode.getWorkflow();
        final Workflow sourceSubWorkflow = sourceNode.getSubWorkflow();
        if (sourceSubWorkflow == null || destinationSubWorkflow == sourceWorkflow) {
            return ((AbstractWorkflow)sourceWorkflow).getManager();
        } else if (destinationSubWorkflow == sourceSubWorkflow) {
            return ((AbstractWorkflow)destinationSubWorkflow).getManager();
        } else if (destinationWorkflow == sourceSubWorkflow) {
            return ((AbstractWorkflow)destinationWorkflow).getManager();
        } else {
            throw new IllegalStateException();
        }
    }

    private static <T> Deque<T> pushInReverseOrder(final Deque<T> stack, final List<T> list) {
        requireNonNull(stack, "stack");
        if (requireNonNull(list, "list").isEmpty()) {
            return stack;
        }
        for (final ListIterator<T> iterator = list.listIterator(list.size()); iterator.hasPrevious();) {
            stack.push(iterator.previous());
        }
        return stack;
    }

    private volatile Workflow m_workflow;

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
     * Gets the migration model of the workflow.
     *
     * @return a {@link Workflow} object.
     */
    public Workflow getWorkflow() {
        Workflow workflow = m_workflow;
        if (workflow == null) {
            synchronized (this) {
                workflow = m_workflow;
                if (workflow == null) {
                    workflow = new Workflow(m_workflowManager);
                    m_workflow = workflow;
                }
            }
        }
        return workflow;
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
     * Migrates the managed workflow.
     */
    public void migrate() {
        final Collection<NodeMigrationRule> rules = NodeMigrationRuleRegistry.getInstance().getRules();
        LOGGER.info("Workflow migration rules: " + rules);
        if (rules.isEmpty()) {
            return;
        }
        final Workflow workflow = getWorkflow();
        LOGGER.info("Initial workflow: " + workflow);
        m_workflowManager.resetAndConfigureAll();
        // Makes the protected methods visible without casting each time.
        final AbstractWorkflow abstractWorkflow = workflow;
        // Match rules against the nodes
        visitOriginalWorkflowElements(node -> {
            LOGGER.info("Visiting node: " + node.getId());
            for (final NodeMigrationRule rule : rules) {
                final NodeMatchResult matchResult = rule.match(node);
                if (matchResult != NO_MATCH && !matchResult.getNodeActions().isEmpty()) {
                    final Map<Node, NodeMigrationAction> actions = matchResult.getNodeActions();
                    // These restrictions may be alleviated in the future.
                    if (actions.size() > 1) {
                        throw new UnsupportedOperationException(
                            "Rules are currently only allowed to match a single node.");
                    } else if (!actions.containsKey(node)) {
                        throw new UnsupportedOperationException("The rule must affect the matched node.");
                    }
                    for (final Map.Entry<Node, NodeMigrationAction> actionEntry : actions.entrySet()) {
                        switch (actionEntry.getValue()) {
                            case REPLACE:
                                abstractWorkflow.setNodeMatchResult(node, rule, matchResult);
                                abstractWorkflow.setNodeState(node, Node.State.TO_BE_REPLACED);
                                break;
                            default:
                                throw new IllegalStateException(
                                    "Unhandled node migration action: " + actionEntry.getValue());
                        }
                    }
                }
            }
        }, port -> LOGGER.info("Visiting port: " + port.getId()),
            connection -> LOGGER.info("Visiting connection: " + connection.getId()));
        LOGGER.info("Workflow after rule matching: " + workflow);
        // Update connection states
        visitOriginalWorkflowElements(NOOP_VISITOR, NOOP_VISITOR, connection -> {
            if (connection.getDestinationPort().getNode().getState() != Node.State.ORIGINAL
                || connection.getSourcePort().getNode().getState() != Node.State.ORIGINAL) {
                abstractWorkflow.setConnectionState(connection, NodeConnection.State.TO_BE_RESTORED);
            }
        });
        LOGGER.info("Workflow after connection state update: " + workflow);
        // Remove nodes and connections
        visitOriginalWorkflowElements(node -> {
            if (node.getState() == Node.State.TO_BE_REPLACED) {
                ((AbstractWorkflow)node.getWorkflow()).getManager().removeNode(node.getOriginalNodeId());
            }
        }, NOOP_VISITOR, // Forced line break.
            connection -> {
                if (connection.getState() == NodeConnection.State.TO_BE_RESTORED) {
                    final WorkflowManager workflowManager = getWorkflowManager(connection);
                    workflowManager.removeConnection(abstractWorkflow.getConnectionContainer(connection));
                }
            });
        LOGGER.info("Workflow after node and connection removal: " + workflow);
        // Add nodes
        visitOriginalWorkflowElements(node -> {
            if (node.getState() == Node.State.TO_BE_REPLACED) {
                try {
                    final NodeFactory<?> factory = createNodeFactory(
                        node.getMigrationRule().getReplacementNodeFactoryClass(node, node.getMatchResult()));
                    final WorkflowManager workflowManager = ((AbstractWorkflow)node.getWorkflow()).getManager();
                    final NodeID nodeId = workflowManager.createAndAddNode(factory);
                    final NodeContainer newNode = workflowManager.getNodeContainer(nodeId);
                    newNode.setUIInformation(abstractWorkflow.getOriginalNodeContainer(node).getUIInformation());
                    abstractWorkflow.setNewNode(node, newNode);
                    abstractWorkflow.setNodeState(node, Node.State.REPLACED);
                } catch (final ReflectiveOperationException exception) {
                    LOGGER.error(exception.getMessage(), exception);
                }
            }
        }, NOOP_VISITOR, NOOP_VISITOR);
        // Migrate nodes
        visitOriginalWorkflowElements(node -> {
            if (node.getState() == Node.State.REPLACED) {
                try {
                    final NodeMigrationRule rule = node.getMigrationRule();
                    rule.setAbstractWorkflow(abstractWorkflow);
                    try {
                        rule.migrate(node.getMatchResult());
                    } finally {
                        rule.setAbstractWorkflow(null);
                    }
                } catch (Error | RuntimeException error) {
                    LOGGER.error(error.getMessage(), error);
                }
            }
        }, NOOP_VISITOR, NOOP_VISITOR);
        LOGGER.info("Workflow after new node addition: " + workflow);
        visitOriginalWorkflowElements(NOOP_VISITOR, NOOP_VISITOR, connection -> {
            if (connection.getState() == NodeConnection.State.TO_BE_RESTORED) {
                NodePort sourcePort = connection.getSourcePort();
                final Node sourceNode = sourcePort.getNode();
                final NodeID sourceNodeId;
                if (sourceNode.getState() == Node.State.ORIGINAL) {
                    sourceNodeId = sourceNode.getOriginalNodeId();
                } else {
                    sourcePort = sourceNode.getNewPortAssociatedWith(sourcePort);
                    sourceNodeId = sourceNode.getNewNodeId();
                }
                if (sourcePort == null) {
                    LOGGER.warn("Its not possible to restore connection " + connection.getId()
                        + " because no new source port is available.");
                    return;
                }
                NodePort destinationPort = connection.getDestinationPort();
                final Node destinationNode = destinationPort.getNode();
                final NodeID destinationNodeId;
                if (destinationNode.getState() == Node.State.ORIGINAL) {
                    destinationNodeId = destinationNode.getOriginalNodeId();
                } else {
                    destinationPort = destinationNode.getNewPortAssociatedWith(destinationPort);
                    destinationNodeId = destinationNode.getNewNodeId();
                }
                if (destinationPort == null) {
                    LOGGER.warn("Its not possible to restore connection " + connection.getId()
                        + " because no new destination port is available.");
                    return;
                }
                try {
                    final WorkflowManager workflowManager = getWorkflowManager(connection);
                    workflowManager.addConnection(sourceNodeId, sourcePort.getIndex(), destinationNodeId,
                        destinationPort.getIndex());
                } catch (final IllegalArgumentException exception) {
                    LOGGER.warn("Connection " + connection.getId() + " could not be restored.", exception);

                }
            }
        });
        LOGGER.info("Workflow after new connection addition: " + workflow);
    }

    private void visitOriginalWorkflowElements(final Consumer<? super Node> nodeVisitor,
        final Consumer<? super NodePort> portVisitor, final Consumer<? super NodeConnection> connectionVisitor) {
        final Workflow workflow = getWorkflow();
        final int nodeCount = workflow.getCumulativeCreatedNodeCount();
        final BitSet visitedNodes = new BitSet(nodeCount);
        final Deque<NodeConnection> connectionStack = new LinkedList<>();
        final Deque<Node> sourceNodeStack = new LinkedList<>(workflow.getOriginalSourceNodes());
        while (!sourceNodeStack.isEmpty()) {
            final Node sourceNode = sourceNodeStack.pop();
            assert !visitedNodes.get(sourceNode.getId());
            nodeLoop: for (Node node = sourceNode; node != null;) {
                nodeVisitor.accept(node);
                for (final NodePort port : node.getOriginalOutputPorts()) {
                    portVisitor.accept(port);
                    connectionStack.addAll(port.getConnections());
                }
                if (node.isOriginalMetanode()) {
                    for (final NodePort port : node.getOriginalInputPorts()) {
                        portVisitor.accept(port);
                        connectionStack.addAll(port.getMetaconnections());
                    }
                    sourceNodeStack.addAll(node.getSubWorkflow().getOriginalSourceNodes());
                }
                final Workflow subWorkflow = node.getSubWorkflow();
                if (subWorkflow != null) {
                    LOGGER.info("Sub-workflow: " + subWorkflow);
                }
                visitedNodes.set(node.getId());
                node = null;
                while (!connectionStack.isEmpty()) {
                    final NodeConnection connection = connectionStack.pop();
                    connectionVisitor.accept(connection);
                    final Node connectedNode = connection.getDestinationPort().getNode();
                    if (!visitedNodes.get(connectedNode.getId())) {
                        node = connectedNode;
                        continue nodeLoop;
                    }
                }
            }
        }
        //assert visitedNodes.cardinality() == visitedNodes.length();
        assert visitedNodes.cardinality() == nodeCount : "Nodes: " + nodeCount + ", visited: "
            + visitedNodes.cardinality();
    }

}
