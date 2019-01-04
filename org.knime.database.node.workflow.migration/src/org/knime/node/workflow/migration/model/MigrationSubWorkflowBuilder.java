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
package org.knime.node.workflow.migration.model;

import java.util.List;

import org.knime.core.node.NodeFactory;
import org.knime.node.workflow.migration.IndexPair;
import org.knime.node.workflow.migration.MigrationException;
import org.knime.node.workflow.migration.NodeMigrationRule;

/**
 * A builder of a sub-workflow.
 *
 * @author Noemi Balassa
 */
public interface MigrationSubWorkflowBuilder extends MigrationWorkflowBuilder {

    @Override
    BuiltMigrationSubNode addNode(Class<? extends NodeFactory<?>> factoryClass, int x, int y) throws MigrationException;

    /**
     * {@inheritDoc}
     *
     * @throws IllegalArgumentException {@inheritDoc}
     * @throws UnsupportedOperationException {@inheritDoc}
     */
    @Override
    MigrationSubWorkflowBuilder connect(int sourceNodeIndex, int sourcePortIndex, int destinationNodeIndex,
        int destinationPortIndex) throws MigrationException;

    /**
     * {@inheritDoc}
     *
     * @throws NullPointerException {@inheritDoc}
     * @throws IllegalArgumentException {@inheritDoc}
     * @throws UnsupportedOperationException {@inheritDoc}
     */
    @Override
    MigrationSubWorkflowBuilder connect(MigrationNodePort sourcePort, MigrationNodePort destinationPort)
        throws MigrationException;

    /**
     * Sets the input and output ports of the metanode that contains the sub-workflow being built. The new ports have
     * the same types in the same order as the elements in the two lists and a connection is automatically created
     * between each argument port and the corresponding new metaport created.
     *
     * @param destinationPortIndexPairs the index pairs (node and port) of the destination ports to expose.
     * @param sourcePortIndexPairs the index pairs (node and port) of the source ports to expose.
     * @return this workflow builder.
     * @throws NullPointerException if {@code destinationPortIndexPairs}, {@code sourcePortIndexPairs}, or any of their
     *             elements is {@code null}.
     * @throws IllegalArgumentException if any of the indicies is invalid, any of the ports is repeated, not a
     *             destination port, or invalid for some other reason.
     * @throws MigrationException if an error occurs during the operation, e.g. the ports cannot be connected.
     * @throws UnsupportedOperationException if not called within one of the {@code migrate} methods of
     *             {@link NodeMigrationRule}.
     */
    MigrationSubWorkflowBuilder setIndexedMetaports(List<IndexPair> destinationPortIndexPairs,
        List<IndexPair> sourcePortIndexPairs) throws MigrationException;

    /**
     * Sets the input and output ports of the metanode that contains the sub-workflow being built. The new ports have
     * the same types in the same order as the elements in the two lists and a connection is automatically created
     * between each argument port and the corresponding new metaport created.
     *
     * @param destinationPorts the destination ports to expose.
     * @param sourcePorts the source ports to expose.
     * @return this workflow builder.
     * @throws NullPointerException if {@code destinationPorts}, {@code sourcePorts}, or any of their elements is
     *             {@code null}.
     * @throws IllegalArgumentException if any of the ports is repeated or invalid for some other reason.
     * @throws MigrationException if an error occurs during the operation, e.g. the ports cannot be connected.
     * @throws UnsupportedOperationException if not called within one of the {@code migrate} methods of
     *             {@link NodeMigrationRule}.
     */
    MigrationSubWorkflowBuilder setMetaports(List<MigrationNodePort> destinationPorts,
        List<MigrationNodePort> sourcePorts) throws MigrationException;

}
