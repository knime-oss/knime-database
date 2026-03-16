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

import static java.util.Collections.emptySet;
import static java.util.Objects.requireNonNull;
import static org.knime.workflow.migration.util.NodeSettingsMigrationUtilities.addOrGetNodeSettings;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.context.ModifiableNodeCreationConfiguration;
import org.knime.workflow.migration.model.MigrationNode;
import org.knime.workflow.migration.model.MigrationNodePort;
import org.knime.workflow.migration.model.MigrationSubWorkflowBuilder;

/**
 * Workflow node migration rule.
 *
 * <p>
 * If a migration rule matches a node, it is required is to perform the follwing operations:
 * </p>
 * <ul>
 * <li>Specify the action to be performed on the node<sup>1</sup>. This is to be done by the
 * {@link #match(MigrationNode)} method.</li>
 * <li>Provide the classes of the factories of any new nodes created as a result of replacement actions. This is done by
 * the {@link #getReplacementNodeFactoryClass(MigrationNode, MigrationNodeMatchResult)} method.</li>
 * <li>If ports removed during migration have known counterparts on the replacement node<sup>1</sup>, declare those
 * correspondences between them. This is done in the {@link #migrate(MigrationNodeMatchResult)} or
 * {@link #migrate(MigrationNode, MigrationNodeMatchResult)} method by calling
 * {@link #associateOriginalPortWithNew(MigrationNodePort, MigrationNodePort)}. It is possible to associate multiple
 * original ports with a single new port, but not the other way.</li>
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
 * The {@link MigrationNodeMatchResult} object returned by the {@link #match(MigrationNode)} method is given to the
 * other methods called on the same rule instance. For this reason implementations of that interface may carry
 * additional information needed by the rule implementation and may even be mutable. However the result of the
 * {@link MigrationNodeMatchResult#getNodeActions()} method is expected not to change.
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
 * protected void migrate(final MigrationNode migrationNode, final MigrationNodeMatchResult matchResult) {
 *      final MigrationNodePort oldVariableInport = migrationNode.getOriginalInputPorts().get(0);
 *      final MigrationNodePort newVariableInport = migrationNode.getNewInputPorts().get(0);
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
 * protected void migrate(final MigrationNode migrationNode, final MigrationNodeMatchResult matchResult) {
 *      final MigrationNode otherNode;
 *      // Nodes are migrated in the order they can be executed. Only earlier nodes have been migrated.
 *      for (final MigrationNodeConnection connection : migrationNode.getOriginalInputPorts().get(1).getConnections()) {
 *          ...
 *          otherNode = connection.getSourcePort().getMigrationNode();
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
 *      ....saveSettingsTo(getNewNodeSettings(migrationNode));
 *      // If the DO_NOT_SAVE_NEW_NODE_SETTINGS option is not specified, there is no need for this call.
 *      saveNewNodeSettings(migrationNode);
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
             * {@link NodeMigrationRule#getNewNodeModelSettings(MigrationNode)} or
             * {@link NodeMigrationRule#getNewNodeVariableSettings(MigrationNode)}.
             * </p>
             * <p>
             * If this option is passed to the constructor, for each node whose settings need to be saved, the
             * {@link NodeMigrationRule#saveNewNodeSettings(MigrationNode)} method has to be called.
             * </p>
             */
            DO_NOT_SAVE_NEW_NODE_SETTINGS
    }

    private AbstractMigrationWorkflow m_workflow;

    private Map<MigrationNode, NodeSettings> m_nodeToSettings;

    private Map<MigrationNode, MigrationSubWorkflowBuilder> m_nodeToSubWorkflowBuilder;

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
     * Associates every original input and output port with a new port at the same index.
     *
     * @param migrationNode the migration workflow node that contains both the original and new nodes.
     * @throws IllegalArgumentException if the original and new nodes do not have an equal number of
     *             input or output ports.
     * @throws NullPointerException if {@code migrationNode} is {@code null}.
     * @throws UnsupportedOperationException if not called within one of the {@code migrate} methods.
     * @see #migrate(MigrationNodeMatchResult)
     * @see #migrate(MigrationNode, MigrationNodeMatchResult)
     */
    protected final void associateEveryOriginalPortWithNew(final MigrationNode migrationNode) {
        associateOriginalInputPortsWithNew(migrationNode);
        associateOriginalOutputPortsWithNew(migrationNode);
    }

    /**
     * Associates each original input port with a new port at the same index.
     *
     * @param migrationNode the migration workflow node that contains both the original and new nodes.
     * @param portIndices the indices of both the original and new ports. If there is no index specified, it's attempted
     *            to associate every original input port with the new port at the same index.
     * @throws IllegalArgumentException if
     *             <ul>
     *             <li>there is no original or new input port with any of the specified indices, or</li>
     *             <li>no indices have been specified and the original and new nodes do not have an equal number of
     *             input ports.</li>
     *             </ul>
     * @throws NullPointerException if {@code migrationNode} is {@code null}.
     * @throws UnsupportedOperationException if not called within one of the {@code migrate} methods.
     * @see #migrate(MigrationNodeMatchResult)
     * @see #migrate(MigrationNode, MigrationNodeMatchResult)
     */
    protected final void associateOriginalInputPortsWithNew(final MigrationNode migrationNode,
        final int... portIndices) {
        final List<MigrationNodePort> originalPorts =
            requireNonNull(migrationNode, "migrationNode").getOriginalInputPorts();
        final int indexCount = requireNonNull(portIndices, "portIndices").length;
        final List<MigrationNodePort> newPorts = migrationNode.getNewInputPorts();
        if (indexCount == 0) {
            if (originalPorts.size() != newPorts.size()) {
                throw new IllegalArgumentException("The original and new nodes have a different number of input ports: "
                    + originalPorts.size() + " original, " + newPorts.size() + "new.");
            }
            int i = 0;
            for (final MigrationNodePort originalPort : originalPorts) {
                associateOriginalPortWithNew(originalPort, newPorts.get(i++));
            }
        } else {
            for (int portIndex : portIndices) {
                associateOriginalPortWithNew(originalPorts.get(portIndex), newPorts.get(portIndex));
            }
        }
    }

    /**
     * Associates an original input port with a new port.
     *
     * @param migrationNode the migration workflow node that contains both the original and new nodes.
     * @param originalPortIndex the index of the original port.
     * @param newPortIndex the index of the new port.
     * @throws IllegalArgumentException if
     *             <ul>
     *             <li>there is no original input port with the specified index, or</li>
     *             <li>there is no new input port with the specified index.</li>
     *             </ul>
     * @throws NullPointerException if {@code migrationNode} is {@code null}.
     * @throws UnsupportedOperationException if not called within one of the {@code migrate} methods.
     * @see #migrate(MigrationNodeMatchResult)
     * @see #migrate(MigrationNode, MigrationNodeMatchResult)
     */
    protected final void associateOriginalInputPortWithNew(final MigrationNode migrationNode,
        final int originalPortIndex, final int newPortIndex) {
        associateOriginalPortWithNew(
            requireNonNull(migrationNode, "migrationNode").getOriginalInputPorts().get(originalPortIndex),
            migrationNode.getNewInputPorts().get(newPortIndex));
    }

    /**
     * Associates each original output port with a new port at the same index.
     *
     * @param migrationNode the migration workflow node that contains both the original and new nodes.
     * @param portIndices the indices of both the original and new ports. If there is no index specified, it's attempted
     *            to associate every original output port with the new port at the same index.
     * @throws IllegalArgumentException if
     *             <ul>
     *             <li>there is no original or new output port with any of the specified indices, or</li>
     *             <li>no indices have been specified and the original and new nodes do not have an equal number of
     *             output ports.</li>
     *             </ul>
     * @throws NullPointerException if {@code migrationNode} is {@code null}.
     * @throws UnsupportedOperationException if not called within one of the {@code migrate} methods.
     * @see #migrate(MigrationNodeMatchResult)
     * @see #migrate(MigrationNode, MigrationNodeMatchResult)
     */
    protected final void associateOriginalOutputPortsWithNew(final MigrationNode migrationNode,
        final int... portIndices) {
        final List<MigrationNodePort> originalPorts =
            requireNonNull(migrationNode, "migrationNode").getOriginalOutputPorts();
        final int indexCount = requireNonNull(portIndices, "portIndices").length;
        final List<MigrationNodePort> newPorts = migrationNode.getNewOutputPorts();
        if (indexCount == 0) {
            if (originalPorts.size() != newPorts.size()) {
                throw new IllegalArgumentException(
                    "The original and new nodes have a different number of output ports: " + originalPorts.size()
                        + " original, " + newPorts.size() + "new.");
            }
            int i = 0;
            for (final MigrationNodePort originalPort : originalPorts) {
                associateOriginalPortWithNew(originalPort, newPorts.get(i++));
            }
        } else {
            for (int portIndex : portIndices) {
                associateOriginalPortWithNew(originalPorts.get(portIndex), newPorts.get(portIndex));
            }
        }
    }

    /**
     * Associates an original output port with a new port.
     *
     * @param migrationNode the migration workflow node that contains both the original and new nodes.
     * @param originalPortIndex the index of the original port.
     * @param newPortIndex the index of the new port.
     * @throws IllegalArgumentException if
     *             <ul>
     *             <li>there is no original output port with the specified index, or</li>
     *             <li>there is no new output port with the specified index.</li>
     *             </ul>
     * @throws NullPointerException if {@code migrationNode} is {@code null}.
     * @throws UnsupportedOperationException if not called within one of the {@code migrate} methods.
     * @see #migrate(MigrationNodeMatchResult)
     * @see #migrate(MigrationNode, MigrationNodeMatchResult)
     */
    protected final void associateOriginalOutputPortWithNew(final MigrationNode migrationNode,
        final int originalPortIndex, final int newPortIndex) {
        associateOriginalPortWithNew(
            requireNonNull(migrationNode, "migrationNode").getOriginalOutputPorts().get(originalPortIndex),
            migrationNode.getNewOutputPorts().get(newPortIndex));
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
     * @see #migrate(MigrationNodeMatchResult)
     * @see #migrate(MigrationNode, MigrationNodeMatchResult)
     */
    protected final void associateOriginalPortWithNew(final MigrationNodePort originalPort,
        final MigrationNodePort newPort) {
        ensureModificationPermission();
        m_workflow.associateOriginalPortWithNew(requireNonNull(originalPort, "originalPort").getMigrationNode(),
            originalPort, newPort);
    }

    /**
     * Creates a manager of settings migration between the original and new nodes of the same migration workflow node.
     *
     * @param migrationNode the migration workflow node that contains both the original and new nodes.
     * @return a {@link NodeSettingsMigrationManager} object.
     * @throws MigrationException if an error occurs during the operation.
     * @throws NullPointerException if {@code migrationNode} is {@code null}.
     * @throws UnsupportedOperationException if not called within one of the {@code migrate} methods.
     * @see #migrate(MigrationNodeMatchResult)
     * @see #migrate(MigrationNode, MigrationNodeMatchResult)
     */
    protected final NodeSettingsMigrationManager createSettingsManager(final MigrationNode migrationNode)
        throws MigrationException {
        return new NodeSettingsMigrationManager(requireNonNull(migrationNode, "migrationNode"), migrationNode, this);
    }

    /**
     * Creates a manager of settings migration between the original and new nodes of two migration workflow nodes.
     *
     * @param originalMigrationNode the migration workflow node that contains the node to migrate settings from.
     * @param newMigrationNode the migration workflow node that contains the node to migrate settings to.
     * @return a {@link NodeSettingsMigrationManager} object.
     * @throws MigrationException if an error occurs during the operation.
     * @throws NullPointerException if {@code originalMigrationNode} or {@code newMigrationNode} is {@code null}.
     * @throws UnsupportedOperationException if not called within one of the {@code migrate} methods.
     * @see #migrate(MigrationNodeMatchResult)
     * @see #migrate(MigrationNode, MigrationNodeMatchResult)
     */
    protected final NodeSettingsMigrationManager createSettingsManager(final MigrationNode originalMigrationNode,
        final MigrationNode newMigrationNode) throws MigrationException {
        return new NodeSettingsMigrationManager(requireNonNull(originalMigrationNode, "originalMigrationNode"),
            requireNonNull(newMigrationNode, "newMigrationNode"), this);
    }

    /**
     * Gets the new miscellaneous settings of the node.
     *
     * @param migrationNode the node whose new settings to get.
     * @return a {@link NodeSettingsWO} object.
     * @throws MigrationException if an error occurs during the operation.
     * @throws NullPointerException if {@code migrationNode} is {@code null}.
     * @throws UnsupportedOperationException if not called within one of the {@code migrate} methods or
     *             {@code migrationNode} does not have a new container within the workflow.
     * @see #migrate(MigrationNodeMatchResult)
     * @see #migrate(MigrationNode, MigrationNodeMatchResult)
     * @see MigrationNode#isNew()
     */
    protected final NodeSettingsWO getNewNodeMiscellaneousSettings(final MigrationNode migrationNode)
        throws MigrationException {
        return addOrGetNodeSettings(getNodeSettings(migrationNode), MigrationNode.CONFIGURATION_KEY_MISCELLANEOUS);
    }

    /**
     * Gets the new model settings of the node.
     *
     * @param migrationNode the node whose new settings to get.
     * @return a {@link NodeSettingsWO} object.
     * @throws MigrationException if an error occurs during the operation.
     * @throws NullPointerException if {@code migrationNode} is {@code null}.
     * @throws UnsupportedOperationException if not called within one of the {@code migrate} methods or
     *             {@code migrationNode} does not have a new container within the workflow.
     * @see #migrate(MigrationNodeMatchResult)
     * @see #migrate(MigrationNode, MigrationNodeMatchResult)
     * @see MigrationNode#isNew()
     */
    protected final NodeSettingsWO getNewNodeModelSettings(final MigrationNode migrationNode)
        throws MigrationException {
        return addOrGetNodeSettings(getNodeSettings(migrationNode), MigrationNode.CONFIGURATION_KEY_MODEL);
    }

    /**
     * Gets the new variable settings of the node.
     *
     * @param migrationNode the node whose new settings to get.
     * @return a {@link NodeSettingsWO} object.
     * @throws MigrationException if an error occurs during the operation.
     * @throws NullPointerException if {@code migrationNode} is {@code null}.
     * @throws UnsupportedOperationException if not called within one of the {@code migrate} methods or
     *             {@code migrationNode} does not have a new container within the workflow.
     * @see #migrate(MigrationNodeMatchResult)
     * @see #migrate(MigrationNode, MigrationNodeMatchResult)
     * @see MigrationNode#isNew()
     */
    protected final NodeSettingsWO getNewNodeVariableSettings(final MigrationNode migrationNode)
        throws MigrationException {
        return addOrGetNodeSettings(getNodeSettings(migrationNode), MigrationNode.CONFIGURATION_KEY_VARIABLES);
    }

    /**
     * Gets the factory of the node that is to replace the original.
     *
     * @param migrationNode the model of both the original and replacement node within the migration workflow.
     * @param matchResult the result of the earlier {@link #match(MigrationNode)} call on this rule.
     * @return a {@link NodeFactory} object.
     */
    protected abstract Class<? extends NodeFactory<?>> getReplacementNodeFactoryClass(MigrationNode migrationNode,
        MigrationNodeMatchResult matchResult);

    /**
     * Gets the node creation configuration to use when creating the replacement node. Override this method to supply a
     * custom {@link ModifiableNodeCreationConfiguration}, e.g. to add optional ports based on the connectivity of the
     * original node. By default, returns {@code null}, which causes the factory's default creation configuration to be
     * used (i.e. all optional ports absent).
     *
     * @param migrationNode the model of both the original and replacement node within the migration workflow.
     * @param matchResult the result of the earlier {@link #match(MigrationNode)} call on this rule.
     * @return a {@link ModifiableNodeCreationConfiguration}, or {@code null} to use the factory default.
     * @since 5.12
     */
    protected ModifiableNodeCreationConfiguration getReplacementNodeCreationConfig(final MigrationNode migrationNode,
        final MigrationNodeMatchResult matchResult) {
        return null;
    }

    /**
     * Gets a sub-workflow builder for a node.
     *
     * @param migrationNode the node for which to get a sub-workflow builder. Only <em>new</em> metanodes are supported.
     * @return a {@link MigrationSubWorkflowBuilder} object.
     * @throws NullPointerException if {@code migrationNode} is {@code null}.
     * @throws IllegalArgumentException if {@code migrationNode} is not a {@linkplain MigrationNode#isNewMetanode() new
     *             metanode} that {@linkplain MigrationNode#isOriginal() has not existed since the start of the
     *             migration process}.
     * @throws UnsupportedOperationException if not called within one of the {@code migrate} methods.
     * @see #migrate(MigrationNodeMatchResult)
     * @see #migrate(MigrationNode, MigrationNodeMatchResult)
     * @see MigrationNode#isNew()
     * @see MigrationNode#isOriginal()
     */
    protected final MigrationSubWorkflowBuilder getSubWorkflowBuilder(final MigrationNode migrationNode) {
        ensureModificationPermission();
        if (!requireNonNull(migrationNode, "migrationNode").isNew() || !migrationNode.isNewMetanode()
            || migrationNode.isOriginal() && migrationNode.isOriginalMetanode()) {
            throw new IllegalArgumentException(
                "Sub-workflow builders are only available for new metanodes. migrationNode: " + migrationNode);
        }
        final Map<MigrationNode, MigrationSubWorkflowBuilder> nodeToSubWorkflowBuilder = m_nodeToSubWorkflowBuilder;
        MigrationSubWorkflowBuilder builder = nodeToSubWorkflowBuilder.get(migrationNode);
        if (builder == null) {
            builder = new MigrationMetanodeBuilder(this, migrationNode);
            nodeToSubWorkflowBuilder.put(migrationNode, builder);
        }
        return builder;
    }

    /**
     * Matches a node against this rule.
     *
     * @param migrationNode the node to match.
     * @return a {@link MigrationNodeMatchResult} object describing the result of the operation.
     */
    protected abstract MigrationNodeMatchResult match(MigrationNode migrationNode);

    /**
     * Performs the migration of all the nodes this rule has successfully matched.
     *
     * @param matchResult the result of the earlier {@link #match(MigrationNode)} call on this rule.
     * @throws MigrationException if an error occurs during the operation.
     */
    protected void migrate(final MigrationNodeMatchResult matchResult) throws MigrationException {
        for (final MigrationNode migrationNode : matchResult.getNodeActions().keySet()) {
            migrate(migrationNode, matchResult);
        }
    }

    /**
     * Performs the migration of a node this rule has successfully matched.
     *
     * @param migrationNode the node to migrate.
     * @param matchResult the result of the earlier {@link #match(MigrationNode)} call on this rule.
     * @throws MigrationException if an error occurs during the operation.
     */
    protected abstract void migrate(MigrationNode migrationNode, MigrationNodeMatchResult matchResult)
        throws MigrationException;

    /**
     * Saves the settings of a new node. Usable only with nodes whose settings were obtained via
     * {@link #getNewNodeModelSettings(MigrationNode)} or {@link #getNewNodeVariableSettings(MigrationNode)}.
     *
     * @param migrationNode the node whose new settings to save.
     * @throws IllegalArgumentException if the settings of {@code migrationNode} have not been obtained through
     *             {@link #getNewNodeModelSettings(MigrationNode)} or {@link #getNewNodeVariableSettings(MigrationNode)}
     *             before the call.
     * @throws MigrationException if an error occurs during the operation.
     * @throws NullPointerException if {@code migrationNode} is {@code null}.
     */
    protected final void saveNewNodeSettings(final MigrationNode migrationNode) throws MigrationException {
        final NodeSettings settings = m_nodeToSettings.get(requireNonNull(migrationNode, "migrationNode"));
        if (settings == null) {
            throw new IllegalArgumentException(
                "The settings of node have not been obtained by calling getNewNodeSettings.");
        }
        m_workflow.saveNewNodeSettings(migrationNode, settings);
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
     * @param matchResult the result of the earlier {@link #match(MigrationNode)} call on this rule.
     * @param workflow the workflow to use for modifications.
     * @throws MigrationException if an error occurs during the operation.
     */
    void migrate(final MigrationNodeMatchResult matchResult, final AbstractMigrationWorkflow workflow)
        throws MigrationException {
        m_workflow = requireNonNull(workflow, "workflow");
        try {
            final Map<MigrationNode, NodeSettings> nodeToSettings = new HashMap<>();
            m_nodeToSettings = nodeToSettings;
            m_nodeToSubWorkflowBuilder = new HashMap<>();
            migrate(matchResult);
            if (!m_behaviorOptions.contains(BehaviorOption.DO_NOT_SAVE_NEW_NODE_SETTINGS)) {
                for (final Map.Entry<MigrationNode, NodeSettings> entry : nodeToSettings.entrySet()) {
                    m_workflow.saveNewNodeSettings(entry.getKey(), entry.getValue());
                }
            }
        } finally {
            m_workflow = null;
            m_nodeToSettings = null;
            m_nodeToSubWorkflowBuilder = null;
        }
    }

    private NodeSettings getNodeSettings(final MigrationNode migrationNode) throws MigrationException {
        ensureModificationPermission();
        final Map<MigrationNode, NodeSettings> nodeToSettings = m_nodeToSettings;
        NodeSettings settings = nodeToSettings.get(requireNonNull(migrationNode, "migrationNode"));
        if (settings == null) {
            settings = m_workflow.getNewNodeSettings(migrationNode);
            nodeToSettings.put(migrationNode, settings);
        }
        return settings;
    }

}
