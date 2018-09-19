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

import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettingsWO;
import org.knime.node.workflow.migration.model.Node;
import org.knime.node.workflow.migration.model.NodePort;

/**
 * Workflow node migration rule.
 *
 * @author Noemi Balassa
 */
public abstract class NodeMigrationRule {

    private AbstractWorkflow m_abstractWorkflow;

    /**
     * Gets the factory of the node that is to replace the original.
     *
     * @param node the model of both the original and replacement node within the migration workflow.
     * @param matchResult the result of the earlier {@link #match(Node)} call on this rule.
     * @return a {@link NodeFactory} object.
     */
    public abstract Class<? extends NodeFactory<?>> getReplacementNodeFactoryClass(Node node,
        NodeMatchResult matchResult);

    /**
     * Matches a node against this rule.
     *
     * @param node the node to match.
     * @return a {@link NodeMatchResult} object describing the result of the operation.
     */
    public abstract NodeMatchResult match(Node node);

    /**
     * Performs the migration of all the nodes this rule has successfully matched.
     *
     * @param matchResult the result of the earlier {@link #match(Node)} call on this rule.
     */
    public void migrate(final NodeMatchResult matchResult) {
        for (final Node node : matchResult.getNodeActions().keySet()) {
            migrate(node, matchResult);
        }
    }

    /**
     * Performs the migration of a node this rule has successfully matched.
     *
     * @param node the node to migrate.
     * @param matchResult the result of the earlier {@link #match(Node)} call on this rule.
     */
    public abstract void migrate(Node node, NodeMatchResult matchResult);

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
        m_abstractWorkflow.associateOriginalPortWithNew(requireNonNull(originalPort, "originalPort").getNode(),
            originalPort, newPort);
    }

    /**
     * Gets the new settings of the node.
     *
     * @param node node the node whose new settings to get.
     * @return a {@link NodeSettingsWO} object.
     * @throws NullPointerException if {@code node} is {@code null}.
     * @throws UnsupportedOperationException if not called within one of the {@code migrate} methods or {@code node}
     *             does not have a new container within the workflow.
     * @see #migrate(NodeMatchResult)
     * @see #migrate(Node, NodeMatchResult)
     * @see Node#isNew()
     */
    protected NodeSettingsWO getNewNodeSettings(final Node node) {
        ensureModificationPermission();
        return m_abstractWorkflow.getNewNodeSettings(node);
    }

    /**
     * Saves the settings a new node.
     *
     * @param node the node whose new settings to save.
     * @param settings the settings to save.
     */
    protected void saveNewNodeSettings(final Node node, final NodeSettingsWO settings) {
        m_abstractWorkflow.saveNewNodeSettings(node, settings);
    }

    /**
     * Set the workflow instance that can used for modification operations.
     *
     * @param abstractWorkflow the workflow implementation to use or {@code null} to deny modifications.
     */
    void setAbstractWorkflow(final AbstractWorkflow abstractWorkflow) {
        m_abstractWorkflow = abstractWorkflow;
    }

    private void ensureModificationPermission() {
        if (m_abstractWorkflow == null) {
            throw new UnsupportedOperationException("Modifications are not permitted in this method.");
        }
    }

}
