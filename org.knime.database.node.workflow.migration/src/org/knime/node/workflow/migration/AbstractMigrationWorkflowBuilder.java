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
 *   Oct 19, 2018 (Noemi_Balassa): created
 */
package org.knime.node.workflow.migration;

import static java.util.Objects.requireNonNull;

import java.util.ArrayList;
import java.util.List;

import org.knime.node.workflow.migration.model.MigrationNode;
import org.knime.node.workflow.migration.model.MigrationWorkflowBuilder;

/**
 * Abstract {@link MigrationWorkflowBuilder} with additional methods that have limited visibility.
 *
 * @author Noemi Balassa
 */
abstract class AbstractMigrationWorkflowBuilder implements MigrationWorkflowBuilder {

    private final List<MigrationNode> m_migrationNodes = new ArrayList<>();

    private final AbstractMigrationWorkflow m_migrationWorkflow;

    private final NodeMigrationRule m_rule;

    /**
     * Constructs an {@link AbstractMigrationWorkflowBuilder}.
     *
     * @param rule the node migration rule creating this builder.
     * @param migrationWorkflow the workflow to build.
     * @throws NullPointerException if {@code rule} or {@code workflow} is {@code null}.
     */
    AbstractMigrationWorkflowBuilder(final NodeMigrationRule rule, final AbstractMigrationWorkflow migrationWorkflow) {
        m_rule = requireNonNull(rule, "rule");
        m_migrationWorkflow = requireNonNull(migrationWorkflow, "migrationWorkflow");
    }

    /**
     * Adds a node to the list in this builder.
     *
     * @param migrationNode the node to add.
     * @throws NullPointerException if {@code migrationNode} is {@code null}.
     */
    void addNode(final MigrationNode migrationNode) {
        m_migrationNodes.add(requireNonNull(migrationNode, "migrationNode"));
    }

    /**
     * Ensures that workflow modifications are permitted within the calling methods.
     *
     * @throws UnsupportedOperationException if modifications are not permitted.
     */
    void ensureModificationPermission() {
        m_rule.ensureModificationPermission();
    }

    /**
     * Gets the node that was added to the list of this builder with the specified index.
     *
     * @param index the index (ordinal) of the node within this builder.
     * @return a {@link MigrationNode} object.
     * @throws IllegalArgumentException if {@code index} is not valid.
     */
    MigrationNode getNode(final int index) {
        try {
            return m_migrationNodes.get(index);
        } catch (final IndexOutOfBoundsException exception) {
            throw new IllegalArgumentException("index does not have an associated node: " + index, exception);
        }
    }

    /**
     * Gets the workflow being built.
     *
     * @return an {@link AbstractMigrationWorkflow} object.
     */
    AbstractMigrationWorkflow getMigrationWorkflow() {
        return m_migrationWorkflow;
    }

}
