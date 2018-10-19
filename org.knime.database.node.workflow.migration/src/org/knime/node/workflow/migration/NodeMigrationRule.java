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

import static java.util.Collections.emptySet;
import static java.util.Objects.requireNonNull;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsWO;
import org.knime.node.workflow.migration.model.Node;
import org.knime.node.workflow.migration.model.NodePort;
import org.knime.node.workflow.migration.model.SubWorkflowBuilder;

/**
 * Workflow node migration rule.
 *
 * <p>
 * If a migration rule matches a node, it is required is to perform the follwing operations:
 * </p>
 * <ul>
 * <li>Specify the action to be performed on the node<sup>1</sup>. This is to be done by the {@link #match(Node)}
 * method.</li>
 * <li>Provide the classes of the factories of any new nodes created as a result of replacement actions. This is done by
 * the {@link #getReplacementNodeFactoryClass(Node, NodeMatchResult)} method.</li>
 * <li>If ports removed during migration have known counterparts on the replacement node<sup>1</sup>, declare those
 * correspondences between them. This is done in the {@link #migrate(NodeMatchResult)} or
 * {@link #migrate(Node, NodeMatchResult)} method by calling {@link #associateOriginalPortWithNew(NodePort, NodePort)}.
 * It is possible to associate multiple original ports with a single new port, but not the other way.</li>
 * <li>Using the original settings of one or more nodes, try setting up the new node<sup>1</sup> to contribute to
 * performing the same tasks as the original workflow, when the migrated workflow is executed.</li>
 * </ul>
 * <p>
 * <sup>1</sup>Currently only the replacement of a single node with another single node is allowed for migration rules.
 * </p>
 * <p>
 * <strong>Notes:</strong>
 * </p>
 * <p>
 * The {@link NodeMatchResult} object returned by the {@link #match(Node)} method is given to the other methods called
 * on the same rule instance. For this reason implementations of that interface may carry additional information needed
 * by the rule implementation and may even be mutable. However the result of the
 * {@link NodeMatchResult#getNodeActions()} method is expected not to change.
 * </p>
 * <p>
 * <strong>Examples:</strong>
 * </p>
 * <p>
 * To associate the original and new input flow variable ports:
 * </p>
 *
 * <pre>
 * {@literal @}Override
 * protected void migrate(final Node node, final NodeMatchResult matchResult) {
 *      final NodePort oldVariableInport = node.getOriginalInputPorts().get(0);
 *      final NodePort newVariableInport = node.getNewInputPorts().get(0);
 *      associateOriginalPortWithNew(oldVariableInport, newVariableInport);
 *      ...
 * }
 * </pre>
 * <p>
 * To save only the settings of selected new nodes:
 * </p>
 *
 * <pre>
 * public MyRule() {
 *     super(BehaviorOption.DO_NOT_SAVE_NEW_NODE_SETTINGS);
 * }
 *
 * {@literal @}Override
 * protected void migrate(final Node node, final NodeMatchResult matchResult) {
 *      final Node otherNode;
 *      // Nodes are migrated in the order they can be executed. Only earlier nodes have been migrated.
 *      for (final NodeConnection connection : node.getOriginalInputPorts().get(1).getConnections()) {
 *          ...
 *          otherNode = connection.getSourcePort().getNode();
 *          break;
 *      }
 *      final NodeSettingsWO otherNodeSettings = getNewNodeSettings(otherNode);
 *      boolean otherSettingsChanged = false;
 *      if (...) {
 *          // Something is changed in otherNodeSettings.
 *          otherSettingsChanged = true;
 *      }
 *      if (...) {
 *          // Something is changed in otherNodeSettings.
 *          otherSettingsChanged = true;
 *      }
 *      if (otherSettingsChanged) {
 *          // Otherwise the settings of otherNode won't be saved.
 *          saveNewNodeSettings(otherNode);
 *      }
 *      ....saveSettingsTo(getNewNodeSettings(node));
 *      // If the DO_NOT_SAVE_NEW_NODE_SETTINGS option is not specified, there is no need for this call.
 *      saveNewNodeSettings(node);
 * }
 * </pre>
 *
 * @author Noemi Balassa
 */
public abstract class NodeMigrationRule {

    /**
     * Migration rule option to specify its inherited behavior.
     *
     * @author Noemi Balassa
     */
    public enum BehaviorOption {
            /**
             * Disables the automatic saving of new node settings.
             * <p>
             * The default behavior is to automatically save the new node settings that have been obtained through
             * {@link NodeMigrationRule#getNewNodeModelSettings(Node)} or
             * {@link NodeMigrationRule#getNewNodeVariableSettings(Node)}.
             * </p>
             * <p>
             * If this option is passed to the constructor, for each node whose settings need to be saved, the
             * {@link NodeMigrationRule#saveNewNodeSettings(Node)} method has to be called.
             * </p>
             */
            DO_NOT_SAVE_NEW_NODE_SETTINGS
    }

    private AbstractWorkflow m_workflow;

    private Map<Node, NodeSettings> m_nodeToSettings;

    private Map<Node, SubWorkflowBuilder> m_nodeToSubWorkflowBuilder;

    private final Set<BehaviorOption> m_behaviorOptions;

    /**
     * Constructs a {@link NodeMigrationRule} with the default behavior.
     */
    protected NodeMigrationRule() {
        m_behaviorOptions = emptySet();
    }

    /**
     * Constructs a {@link NodeMigrationRule} with the specified behavior changes.
     *
     * @param behaviorOption the first option controlling how to change the inherited behavior.
     * @param behaviorOptions additional options controlling how to change the inherited behavior.
     * @throws NullPointerException if {@code behaviorOption}, {@code behaviorOptions}, or an element of
     *             {@code behaviorOptions} is {@code null}.
     */
    protected NodeMigrationRule(final BehaviorOption behaviorOption, final BehaviorOption... behaviorOptions) {
        m_behaviorOptions = EnumSet.of(requireNonNull(behaviorOption, "behaviorOption"), behaviorOptions);
    }

    /**
     * Associates an original port with a new port.
     *
     * @param originalPort the original port to be associated with {@code newPort}.
     * @param newPort the new port to be associated with {@code originalPort}.
     * @throws IllegalArgumentException if
     *             <ul>
     *             <li>{@code originalPort} is not an original port,</li>
     *             <li>{@code newPort} is not a new port,</li>
     *             <li>{@code originalPort} and {@code newPort} do not belong to the same node in the migration model,
     *             or</li>
     *             <li>{@code originalPort} and {@code newPort} are not both input or output ports.</li>
     *             </ul>
     * @throws NullPointerException if {@code originalPort} or {@code newPort} is {@code null}.
     * @throws UnsupportedOperationException if not called within one of the {@code migrate} methods.
     * @see #migrate(NodeMatchResult)
     * @see #migrate(Node, NodeMatchResult)
     */
    protected void associateOriginalPortWithNew(final NodePort originalPort, final NodePort newPort) {
        ensureModificationPermission();
        m_workflow.associateOriginalPortWithNew(requireNonNull(originalPort, "originalPort").getNode(), originalPort,
            newPort);
    }

    /**
     * Gets the new model settings of the node.
     *
     * @param node the node whose new settings to get.
     * @return a {@link NodeSettingsWO} object.
     * @throws MigrationException if an error occurs during the operation.
     * @throws NullPointerException if {@code node} is {@code null}.
     * @throws UnsupportedOperationException if not called within one of the {@code migrate} methods or {@code node}
     *             does not have a new container within the workflow.
     * @see #migrate(NodeMatchResult)
     * @see #migrate(Node, NodeMatchResult)
     * @see Node#isNew()
     */
    protected final NodeSettingsWO getNewNodeModelSettings(final Node node) throws MigrationException {
        final NodeSettings nodeSettings = getNodeSettings(node);
        for (final String key : nodeSettings) {
            if (Node.CONFIGURATION_KEY_MODEL.equals(key)) {
                try {
                    return nodeSettings.getNodeSettings(key);
                } catch (final InvalidSettingsException settingsException) {
                    throw new MigrationException(settingsException);
                }
            }
        }
        return nodeSettings.addNodeSettings(Node.CONFIGURATION_KEY_MODEL);
    }

    /**
     * Gets the new variable settings of the node.
     *
     * @param node the node whose new settings to get.
     * @return a {@link NodeSettingsWO} object.
     * @throws MigrationException if an error occurs during the operation.
     * @throws NullPointerException if {@code node} is {@code null}.
     * @throws UnsupportedOperationException if not called within one of the {@code migrate} methods or {@code node}
     *             does not have a new container within the workflow.
     * @see #migrate(NodeMatchResult)
     * @see #migrate(Node, NodeMatchResult)
     * @see Node#isNew()
     */
    protected final NodeSettingsWO getNewNodeVariableSettings(final Node node) throws MigrationException {
        final NodeSettings nodeSettings = getNodeSettings(node);
        for (final String key : nodeSettings) {
            if (Node.CONFIGURATION_KEY_VARIABLES.equals(key)) {
                try {
                    return nodeSettings.getNodeSettings(key);
                } catch (final InvalidSettingsException settingsException) {
                    throw new MigrationException(settingsException);
                }
            }
        }
        return nodeSettings.addNodeSettings(Node.CONFIGURATION_KEY_VARIABLES);
    }

    /**
     * Gets the factory of the node that is to replace the original.
     *
     * @param node the model of both the original and replacement node within the migration workflow.
     * @param matchResult the result of the earlier {@link #match(Node)} call on this rule.
     * @return a {@link NodeFactory} object.
     */
    protected abstract Class<? extends NodeFactory<?>> getReplacementNodeFactoryClass(Node node,
        NodeMatchResult matchResult);

    /**
     * Gets a sub-workflow builder for a node.
     *
     * @param node the node for which to get a sub-workflow builder. Only <em>new</em> metanodes are supported.
     * @return a {@link SubWorkflowBuilder} object.
     * @throws NullPointerException if {@code node} is {@code null}.
     * @throws IllegalArgumentException if {@code node} is not a {@linkplain Node#isNewMetanode() new metanode} that
     *             {@linkplain Node#isOriginal() has not existed since the start of the migration process}.
     * @throws UnsupportedOperationException if not called within one of the {@code migrate} methods.
     * @see #migrate(NodeMatchResult)
     * @see #migrate(Node, NodeMatchResult)
     * @see Node#isNew()
     * @see Node#isOriginal()
     */
    protected final SubWorkflowBuilder getSubWorkflowBuilder(final Node node) {
        ensureModificationPermission();
        if (!requireNonNull(node, "node").isNew() || !node.isNewMetanode()
            || node.isOriginal() && node.isOriginalMetanode()) {
            throw new IllegalArgumentException(
                "Sub-workflow builders are only available for new metanodes. node: " + node);
        }
        final Map<Node, SubWorkflowBuilder> nodeToSubWorkflowBuilder = m_nodeToSubWorkflowBuilder;
        SubWorkflowBuilder builder = nodeToSubWorkflowBuilder.get(node);
        if (builder == null) {
            builder = new MetanodeBuilder(this, node);
            nodeToSubWorkflowBuilder.put(node, builder);
        }
        return builder;
    }

    /**
     * Matches a node against this rule.
     *
     * @param node the node to match.
     * @return a {@link NodeMatchResult} object describing the result of the operation.
     */
    protected abstract NodeMatchResult match(Node node);

    /**
     * Performs the migration of all the nodes this rule has successfully matched.
     *
     * @param matchResult the result of the earlier {@link #match(Node)} call on this rule.
     * @throws MigrationException if an error occurs during the operation.
     */
    protected void migrate(final NodeMatchResult matchResult) throws MigrationException {
        for (final Node node : matchResult.getNodeActions().keySet()) {
            migrate(node, matchResult);
        }
    }

    /**
     * Performs the migration of a node this rule has successfully matched.
     *
     * @param node the node to migrate.
     * @param matchResult the result of the earlier {@link #match(Node)} call on this rule.
     * @throws MigrationException if an error occurs during the operation.
     */
    protected abstract void migrate(Node node, NodeMatchResult matchResult) throws MigrationException;

    /**
     * Saves the settings of a new node. Usable only with nodes whose settings were obtained via
     * {@link #getNewNodeModelSettings(Node)} or {@link #getNewNodeVariableSettings(Node)}.
     *
     * @param node the node whose new settings to save.
     * @throws IllegalArgumentException if the settings of {@code node} have not been obtained through
     *             {@link #getNewNodeModelSettings(Node)} or {@link #getNewNodeVariableSettings(Node)} before the call.
     * @throws MigrationException if an error occurs during the operation.
     * @throws NullPointerException if {@code node} is {@code null}.
     */
    protected final void saveNewNodeSettings(final Node node) throws MigrationException {
        final NodeSettings settings = m_nodeToSettings.get(requireNonNull(node, "node"));
        if (settings == null) {
            throw new IllegalArgumentException(
                "The settings of node have not been obtained by calling getNewNodeSettings.");
        }
        m_workflow.saveNewNodeSettings(node, settings);
    }

    /**
     * Ensures that modifications are permitted.
     *
     * @throws UnsupportedOperationException if not called within one of the {@code migrate} methods.
     */
    void ensureModificationPermission() {
        if (m_workflow == null) {
            throw new UnsupportedOperationException("Modifications are not permitted in this method.");
        }
    }

    /**
     * Performs the migration of all the nodes this rule has successfully matched.
     *
     * @param matchResult the result of the earlier {@link #match(Node)} call on this rule.
     * @param workflow the workflow to use for modifications.
     * @throws MigrationException if an error occurs during the operation.
     */
    void migrate(final NodeMatchResult matchResult, final AbstractWorkflow workflow) throws MigrationException {
        m_workflow = requireNonNull(workflow, "workflow");
        try {
            final Map<Node, NodeSettings> nodeToSettings = new HashMap<>();
            m_nodeToSettings = nodeToSettings;
            m_nodeToSubWorkflowBuilder = new HashMap<>();
            migrate(matchResult);
            if (!m_behaviorOptions.contains(BehaviorOption.DO_NOT_SAVE_NEW_NODE_SETTINGS)) {
                for (final Map.Entry<Node, NodeSettings> entry : nodeToSettings.entrySet()) {
                    m_workflow.saveNewNodeSettings(entry.getKey(), entry.getValue());
                }
            }
        } finally {
            m_workflow = null;
            m_nodeToSettings = null;
            m_nodeToSubWorkflowBuilder = null;
        }
    }

    private NodeSettings getNodeSettings(final Node node) throws MigrationException {
        ensureModificationPermission();
        final Map<Node, NodeSettings> nodeToSettings = m_nodeToSettings;
        NodeSettings settings = nodeToSettings.get(requireNonNull(node, "node"));
        if (settings == null) {
            settings = m_workflow.getNewNodeSettings(node);
            nodeToSettings.put(node, settings);
        }
        return settings;
    }

}
