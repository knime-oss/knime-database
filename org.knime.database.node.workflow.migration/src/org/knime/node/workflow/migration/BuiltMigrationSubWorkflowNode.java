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

import java.util.List;

import org.knime.core.node.NodeFactory;
import org.knime.node.workflow.migration.model.BuiltMigrationSubNode;
import org.knime.node.workflow.migration.model.MigrationNode;
import org.knime.node.workflow.migration.model.MigrationNodePort;
import org.knime.node.workflow.migration.model.MigrationSubWorkflowBuilder;
import org.knime.node.workflow.migration.model.MigrationWorkflowBuilder;

/**
 * A node built by a {@link MigrationSubWorkflowBuilder}.
 *
 * @param <B> the type of the workflow builder that built the node.
 * @author Noemi Balassa
 */
class BuiltMigrationSubWorkflowNode<B extends AbstractMigrationSubWorkflowBuilder> extends BuiltMigrationWorkflowNode<B>
    implements BuiltMigrationSubNode {

    /**
     * Constructs a {@link BuiltMigrationSubWorkflowNode}.
     *
     * @param migrationNode the {@link MigrationNode} that has been created by {@code workflowBuilder}.
     * @param workflowBuilder the {@link MigrationWorkflowBuilder} that created {@code migrationNode}.
     * @throws NullPointerException if {@code migrationNode} or {@code workflowBuilder} is {@code null}.
     */
    BuiltMigrationSubWorkflowNode(final MigrationNode migrationNode, final B workflowBuilder) {
        super(migrationNode, workflowBuilder);
    }

    /**
     * {@inheritDoc}
     *
     * @throws IllegalArgumentException {@inheritDoc}
     * @throws UnsupportedOperationException {@inheritDoc}
     */
    @Override
    public MigrationSubWorkflowBuilder connect(final int sourceNodeIndex, final int sourcePortIndex,
        final int destinationNodeIndex, final int destinationPortIndex) throws MigrationException {
        return getWorkflowBuilder().connect(sourceNodeIndex, sourcePortIndex, destinationNodeIndex,
            destinationPortIndex);
    }

    /**
     * {@inheritDoc}
     *
     * @throws NullPointerException {@inheritDoc}
     * @throws UnsupportedOperationException {@inheritDoc}
     */
    @Override
    public MigrationSubWorkflowBuilder connect(final MigrationNodePort sourcePort,
        final MigrationNodePort destinationPort) throws MigrationException {
        return getWorkflowBuilder().connect(sourcePort, destinationPort);
    }

    /**
     * {@inheritDoc}
     *
     * @throws NullPointerException {@inheritDoc}
     * @throws UnsupportedOperationException {@inheritDoc}
     */
    @Override
    public BuiltMigrationSubNode addNode(final Class<? extends NodeFactory<?>> factory, final int x, final int y)
        throws MigrationException {
        return getWorkflowBuilder().addNode(factory, x, y);
    }

    /**
     * {@inheritDoc}
     *
     * @throws NullPointerException {@inheritDoc}
     * @throws IllegalArgumentException {@inheritDoc}
     * @throws UnsupportedOperationException {@inheritDoc}
     */
    @Override
    public MigrationSubWorkflowBuilder setIndexedMetaports(final List<IndexPair> destinationPortIndexPairs,
        final List<IndexPair> sourcePortIndexPairs) throws MigrationException {
        return getWorkflowBuilder().setIndexedMetaports(destinationPortIndexPairs, sourcePortIndexPairs);
    }

    /**
     * {@inheritDoc}
     *
     * @throws NullPointerException {@inheritDoc}
     * @throws IllegalArgumentException {@inheritDoc}
     * @throws UnsupportedOperationException {@inheritDoc}
     */
    @Override
    public MigrationSubWorkflowBuilder setMetaports(final List<MigrationNodePort> destinationPorts,
        final List<MigrationNodePort> sourcePorts) throws MigrationException {
        return getWorkflowBuilder().setMetaports(destinationPorts, sourcePorts);
    }

}
