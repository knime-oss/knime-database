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
 *   Oct 24, 2018 (Noemi_Balassa): created
 */
package org.knime.node.workflow.migration;

import static java.util.Objects.requireNonNull;

import org.knime.core.node.NodeFactory;
import org.knime.node.workflow.migration.model.BuiltMigrationSubNode;
import org.knime.node.workflow.migration.model.MigrationNode;
import org.knime.node.workflow.migration.model.MigrationSubWorkflowBuilder;

/**
 * Abstract {@link MigrationSubWorkflowBuilder} with additional methods that have limited visibility.
 *
 * @author Noemi Balassa
 */
abstract class AbstractMigrationSubWorkflowBuilder extends AbstractMigrationWorkflowBuilder
    implements MigrationSubWorkflowBuilder {

    private final MigrationNode m_metanode;

    private boolean m_metaportConfigurationDone;

    /**
     * Constructs an {@link AbstractMigrationSubWorkflowBuilder}.
     *
     * @param rule the node migration rule creating this builder.
     * @param metanode the metanode whose sub-workflow to build.
     * @throws NullPointerException if {@code rule} or {@code metanode} is {@code null}.
     */
    AbstractMigrationSubWorkflowBuilder(final NodeMigrationRule rule, final MigrationNode metanode) {
        super(requireNonNull(rule, "rule"), requireNonNull(
            requireNonNull(metanode, "metanode").getMigrationSubWorkflow(), "metanode.migrationSubWorkflow"));
        m_metanode = metanode;
        addNode(metanode);
    }

    @Override
    public BuiltMigrationSubNode addNode(final Class<? extends NodeFactory<?>> factoryClass, final int x, final int y)
        throws MigrationException {
        ensureModificationPermission();
        final MigrationNode migrationNode = getMigrationWorkflow().addNode(factoryClass, x, y);
        addNode(migrationNode);
        return new BuiltMigrationSubWorkflowNode<>(migrationNode, this);
    }

    /**
     * Ensures that the ports of the metanode that contains the sub-workflow being built have not been configured yet.
     *
     * @throws UnsupportedOperationException if the ports of the metanode have already been configured.
     */
    void ensureMetaportConfigurationNotDone() {
        if (m_metaportConfigurationDone) {
            throw new UnsupportedOperationException("The ports of a metanode can only be configured once.");
        }
    }

    /**
     * Gets the metanode of this sub-workflow builder.
     *
     * @return a {@link MigrationNode} object.
     */
    MigrationNode getMetanode() {
        return m_metanode;
    }

    /**
     * Marks the metaport configuration as done.
     *
     * @throws UnsupportedOperationException if the ports of the metanode have already been configured.
     */
    void markMetaportConfigurationDone() {
        ensureMetaportConfigurationNotDone();
        m_metaportConfigurationDone = true;
    }

}
