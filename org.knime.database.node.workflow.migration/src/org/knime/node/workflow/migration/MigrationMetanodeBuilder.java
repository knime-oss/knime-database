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

import static java.util.Collections.emptyList;
import static java.util.Objects.requireNonNull;

import java.util.ArrayList;
import java.util.List;

import org.knime.core.node.NodeLogger;
import org.knime.core.node.port.MetaPortInfo;
import org.knime.core.node.workflow.ConnectionContainer;
import org.knime.core.node.workflow.ConnectionContainer.ConnectionType;
import org.knime.core.node.workflow.NodeID;
import org.knime.core.node.workflow.WorkflowManager;
import org.knime.node.workflow.migration.model.MigrationNode;
import org.knime.node.workflow.migration.model.MigrationNodeConnection;
import org.knime.node.workflow.migration.model.MigrationNodePort;
import org.knime.node.workflow.migration.model.MigrationSubWorkflowBuilder;

/**
 * A {@link MigrationSubWorkflowBuilder} implementation that can build a workflow within a metanode.
 *
 * @author Noemi Balassa
 */
class MigrationMetanodeBuilder extends AbstractMigrationSubWorkflowBuilder {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(MigrationMetanodeBuilder.class);

    /**
     * Constructs a {@link MigrationMetanodeBuilder}.
     *
     * @param rule the node migration rule creating this builder.
     * @param metanode the metanode whose sub-workflow to build.
     * @throws NullPointerException if {@code rule} or {@code metanode} is {@code null}.
     * @throws IllegalArgumentException if {@code metanode} is not a metanode newly created during the workflow
     *             migration process.
     */
    MigrationMetanodeBuilder(final NodeMigrationRule rule, final MigrationNode metanode) {
        super(rule, metanode);
        if (!metanode.isNew() || !metanode.isNewMetanode()) {
            throw new IllegalArgumentException("metanode is not a new metanode.");
        }
    }

    /**
     * {@inheritDoc}
     *
     * @throws IllegalArgumentException {@inheritDoc}
     */
    @Override
    public MigrationMetanodeBuilder connect(final int sourceNodeIndex, final int sourcePortIndex,
        final int destinationNodeIndex, final int destinationPortIndex) throws MigrationException {
        ensureModificationPermission();
        final MigrationNode metanode = getMetanode();
        final MigrationNode sourceNode = getNode(sourceNodeIndex);
        final MigrationNodePort sourcePort;
        try {
            sourcePort = (sourceNode == metanode ? sourceNode.getNewInputPorts() : sourceNode.getNewOutputPorts())
                .get(sourcePortIndex);
        } catch (final IndexOutOfBoundsException exception) {
            throw new IllegalArgumentException(
                "sourcePortIndex is invalid: " + sourcePortIndex + ". Source node: " + sourceNode, exception);
        }
        final MigrationNode destinationNode = getNode(destinationNodeIndex);
        final MigrationNodePort destinationPort;
        try {
            destinationPort =
                (destinationNode == metanode ? destinationNode.getNewOutputPorts() : destinationNode.getNewInputPorts())
                    .get(destinationPortIndex);
        } catch (final IndexOutOfBoundsException exception) {
            throw new IllegalArgumentException(
                "destinationPortIndex is invalid: " + destinationPortIndex + ". Destination node: " + destinationNode,
                exception);
        }
        return connect(sourcePort, destinationPort);
    }

    /**
     * {@inheritDoc}
     *
     * @throws NullPointerException {@inheritDoc}
     * @throws IllegalArgumentException {@inheritDoc}
     */
    @Override
    public MigrationMetanodeBuilder connect(final MigrationNodePort sourcePort, final MigrationNodePort destinationPort)
        throws MigrationException {
        ensureModificationPermission();
        requireNonNull(sourcePort, "sourcePort");
        requireNonNull(destinationPort, "destinationPort");
        final AbstractMigrationWorkflow workflow = getMigrationWorkflow();
        final WorkflowManager workflowManager = workflow.getWorkflowManager();
        final MigrationNode metanode = getMetanode();
        final MigrationNode sourceNode = sourcePort.getMigrationNode();
        final MigrationNode destinationNode = destinationPort.getMigrationNode();
        final ConnectionType connectionType = sourceNode == metanode // Forced line break.
            ? destinationNode == metanode ? ConnectionType.WFMTHROUGH : ConnectionType.WFMIN
            : destinationNode == metanode ? ConnectionType.WFMOUT : ConnectionType.STD;
        if (sourceNode == destinationNode && connectionType != ConnectionType.WFMTHROUGH) {
            // Only the metanode could be connected to itself.
            throw new IllegalArgumentException(
                "Two ports of the same node cannot be connected: " + sourcePort + ", " + destinationPort);
        }
        if (WorkflowMigrationManager.getWorkflowManager(sourcePort, destinationPort,
            connectionType) != workflowManager) {
            throw new IllegalArgumentException(
                "No connection can be created between the two ports within the workflow of this builder: " + sourcePort
                    + ", " + destinationPort);
        }
        if (!WorkflowMigrationManager.connectable(sourcePort.getType(), destinationPort.getType())) {
            throw new IllegalArgumentException("sourcePort and destinationPort are not compatible with each other: "
                + sourcePort + ", " + destinationPort);
        }
        final ConnectionContainer connectionContainer;
        try {
            connectionContainer = workflowManager.addConnection(sourceNode.getNewNodeId(), sourcePort.getIndex(),
                destinationNode.getNewNodeId(), destinationPort.getIndex());
        } catch (Error | RuntimeException error) {
            throw new MigrationException(error);
        }
        final MigrationNodeConnection connection =
            workflow.createConnection(connectionContainer, sourcePort, destinationPort);
        LOGGER.debugWithFormat("A new connection has been created: %s", connection);
        return this;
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
        ensureModificationPermission();
        ensureMetaportConfigurationNotDone();
        final List<MigrationNodePort> destinationPorts =
            requireNonNull(destinationPortIndexPairs, "destinationPortIndexPairs").isEmpty() ? emptyList()
                : new ArrayList<>(destinationPortIndexPairs.size());
        final List<MigrationNodePort> sourcePorts =
            requireNonNull(sourcePortIndexPairs, "sourcePortIndexPairs").isEmpty() ? emptyList()
                : new ArrayList<>(sourcePortIndexPairs.size());
        int index = 0;
        for (final IndexPair pair : destinationPortIndexPairs) {
            if (pair == null) {
                throw new NullPointerException("destinationPortIndexPairs[" + index + ']');
            }
            destinationPorts.add(getNonMetanodePort(pair, true));
        }
        index = 0;
        for (final IndexPair pair : sourcePortIndexPairs) {
            if (pair == null) {
                throw new NullPointerException("sourcePortIndexPairs[" + index + ']');
            }
            sourcePorts.add(getNonMetanodePort(pair, false));
        }
        return setMetaports(destinationPorts, sourcePorts);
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
        ensureModificationPermission();
        ensureMetaportConfigurationNotDone();
        final MetaPortInfo[] inputMetaportInfo = createMetaportInfo(destinationPorts, "destinationPorts", true);
        final MetaPortInfo[] outputMetaportInfo = createMetaportInfo(sourcePorts, "sourcePorts", false);
        final MigrationNode metanode = getMetanode();
        final AbstractMigrationWorkflow workflow = metanode.getMigrationWorkflow();
        final WorkflowManager workflowManager = workflow.getWorkflowManager();
        final NodeID metanodeId = metanode.getNewNodeId();
        workflowManager.changeMetaNodeInputPorts(metanodeId, inputMetaportInfo);
        workflowManager.changeMetaNodeOutputPorts(metanodeId, outputMetaportInfo);
        workflow.updateNewPorts(metanode);
        final List<MigrationNodePort> inputMetaports = metanode.getNewInputPorts();
        int index = 0;
        for (final MigrationNodePort port : destinationPorts) {
            connect(inputMetaports.get(index++), port);
        }
        final List<MigrationNodePort> outputMetaports = metanode.getNewOutputPorts();
        index = 0;
        for (final MigrationNodePort port : sourcePorts) {
            connect(port, outputMetaports.get(index++));
        }
        markMetaportConfigurationDone();
        return this;
    }

    private MetaPortInfo[] createMetaportInfo(final List<MigrationNodePort> ports, final String variableName,
        final boolean input) {
        final MetaPortInfo[] metaportInfo = new MetaPortInfo[requireNonNull(ports, variableName).size()];
        final AbstractMigrationWorkflow migrationWorkflow = getMigrationWorkflow();
        int index = 0;
        for (final MigrationNodePort port : ports) {
            if (port == null) {
                throw new NullPointerException(variableName + '[' + index + ']');
            }
            if (input ^ port.isInputPort()) {
                throw new IllegalArgumentException(variableName + '[' + index + "] is not an "
                    + (input ? "input" : "output") + " port: " + port + " (" + port.getMigrationNode() + ')');
            }
            if (port.getMigrationNode().getMigrationWorkflow() != migrationWorkflow) {
                throw new IllegalArgumentException(
                    variableName + '[' + index + "] is not a port of a node within the sub-workflow being built: "
                        + port + " (" + port.getMigrationNode() + ')');
            }
            metaportInfo[index] = MetaPortInfo.builder().setPortType(port.getType()).setNewIndex(index++).build();
        }
        return metaportInfo;
    }

    private MigrationNodePort getNonMetanodePort(final IndexPair portIndexPair, final boolean input) {
        final int nodeIndex = requireNonNull(portIndexPair, "portIndexPair").getFirstIndex();
        if (nodeIndex == 0) {
            throw new IllegalArgumentException("The node index must not be be 0, which is the index of the metanode.");
        }
        final MigrationNode migrationNode = getNode(nodeIndex);
        final int portIndex = portIndexPair.getSecondIndex();
        try {
            return (input ? migrationNode.getNewInputPorts() : migrationNode.getNewOutputPorts()).get(portIndex);
        } catch (final IndexOutOfBoundsException exception) {
            throw new IllegalArgumentException("The " + (input ? "input" : "output") + "port index is invalid: "
                + portIndex + ". Node: " + migrationNode, exception);
        }
    }

}
