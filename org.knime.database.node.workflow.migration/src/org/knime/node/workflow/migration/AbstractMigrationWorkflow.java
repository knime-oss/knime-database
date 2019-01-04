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
 *   Sep 24, 2018 (Noemi_Balassa): created
 */
package org.knime.node.workflow.migration;

import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.workflow.ConnectionContainer;
import org.knime.core.node.workflow.NodeContainer;
import org.knime.core.node.workflow.WorkflowManager;
import org.knime.node.workflow.migration.model.MigrationNode;
import org.knime.node.workflow.migration.model.MigrationNodeConnection;
import org.knime.node.workflow.migration.model.MigrationNodePort;

/**
 * Abstract base class for the model of workflows to be migrated.
 *
 * @author Noemi Balassa
 */
public abstract class AbstractMigrationWorkflow {

    /**
     * Creates a new node at the given coordinates, snapped to the grid.
     *
     * @param factoryClass the class of the factory to use for producing the node.
     * @param x the horizontal coordinate of the created node.
     * @param y the vertical coordinate of the created node.
     * @return a {@link MigrationNode} object.
     * @throws MigrationException if an error occurs during the operation.
     * @throws NullPointerException if {@code factory} is {@code null}.
     */
    protected abstract MigrationNode addNode(Class<? extends NodeFactory<?>> factoryClass, int x, int y)
        throws MigrationException;

    /**
     * Associates an original port with a new port.
     *
     * @param migrationNode the node whose original and new ports to associate with each other.
     * @param originalPort the original port to be associated with {@code newPort}.
     * @param newPort the new port to be associated with {@code originalPort}.
     * @throws IllegalArgumentException if
     *             <ul>
     *             <li>{@code originalPort} is not an original port of {@code migrationNode},</li>
     *             <li>{@code newPort} is not a new port of {@code migrationNode}, or</li>
     *             <li>{@code originalPort} and {@code newPort} are not both input or output ports.</li>
     *             </ul>
     * @throws NullPointerException if {@code migrationNode}, {@code originalPort}, or {@code newPort} is {@code null}.
     */
    protected abstract void associateOriginalPortWithNew(MigrationNode migrationNode, MigrationNodePort originalPort,
        MigrationNodePort newPort);

    /**
     * Creates a new {@link MigrationNodeConnection}.
     *
     * @param connection the container of the connection within the workflow.
     * @param sourcePort the source port.
     * @param destinationPort the destination port.
     * @return a {@link MigrationNodeConnection} object.
     * @throws NullPointerException if {@code connection}, {@code sourcePort}, or {@code destinationPort} is
     *             {@code null}.
     */
    protected abstract MigrationNodeConnection createConnection(ConnectionContainer connection,
        MigrationNodePort sourcePort, MigrationNodePort destinationPort);

    /**
     * Gets the container of the connection.
     *
     * @param connection the node connection whose container to get.
     * @return a {@link ConnectionContainer} object.
     * @throws NullPointerException if {@code connection} is {@code null}.
     */
    protected abstract ConnectionContainer getConnectionContainer(MigrationNodeConnection connection);

    /**
     * Gets the new settings of the node.
     *
     * @param migrationNode the node whose new settings to get.
     * @return a {@link NodeSettings} object.
     * @throws MigrationException if an error occurs during the operation.
     * @throws NullPointerException if {@code migrationNode} is {@code null}.
     */
    protected abstract NodeSettings getNewNodeSettings(MigrationNode migrationNode) throws MigrationException;

    /**
     * Gets the original container of the node.
     *
     * @param migrationNode the node whose original container to get.
     * @return a {@link NodeContainer} object.
     * @throws NullPointerException if {@code migrationNode} is {@code null}.
     */
    protected abstract NodeContainer getOriginalNodeContainer(MigrationNode migrationNode);

    /**
     * Gets the manager of this workflow.
     *
     * @return a {@link WorkflowManager} object.
     */
    protected abstract WorkflowManager getWorkflowManager();

    /**
     * Saves the settings a new node.
     *
     * @param migrationNode the node whose new settings to save.
     * @param settings the settings to save.
     * @throws MigrationException if an error occurs during the operation.
     * @throws NullPointerException if {@code migrationNode} is {@code null}.
     */
    protected abstract void saveNewNodeSettings(MigrationNode migrationNode, NodeSettings settings)
        throws MigrationException;

    /**
     * Sets the state of a connection.
     *
     * @param connection the connection whose state to set.
     * @param state the new state of the connection.
     * @throws IllegalStateException of the current state of the connection is not the
     *             {@linkplain org.knime.node.workflow.migration.model.MigrationNodeConnection.State#getPrevious()
     *             required previous state} of the new state.
     * @throws NullPointerException if {@code connection} or {@code state} is {@code null}.
     */
    protected abstract void setConnectionState(MigrationNodeConnection connection, MigrationNodeConnection.State state);

    /**
     * Sets the new container of the node within the workflow.
     *
     * @param migrationNode the node whose new container to set.
     * @param newNode the container of the new node within the workflow.
     * @param virtual indicates whether the node is a virtual node of a wrapped metanode.
     * @throws NullPointerException if {@code migrationNode} or {@code newNode} is {@code null}.
     */
    protected abstract void setNewNode(MigrationNode migrationNode, NodeContainer newNode, boolean virtual);

    /**
     * Sets the matching migration rule and the match result for the node.
     *
     * @param migrationNode the node whose properties to set.
     * @param migrationRule the rule that has been successfully matched against the node.
     * @param matchResult the result of matching {@code rule} against the node.
     * @throws NullPointerException if {@code rule} or {@code matchResult} is {@code null}.
     */
    protected abstract void setNodeMatchResult(MigrationNode migrationNode, NodeMigrationRule migrationRule,
        MigrationNodeMatchResult matchResult);

    /**
     * Sets the state of a node.
     *
     * @param migrationNode the node whose state to set.
     * @param state the new state of the node.
     * @throws IllegalStateException of the current state of the node is not the
     *             {@linkplain org.knime.node.workflow.migration.model.MigrationNode.State#getPrevious() required
     *             previous state} of the new state.
     * @throws NullPointerException if {@code migrationNode} or {@code state} is {@code null}.
     */
    protected abstract void setNodeState(MigrationNode migrationNode, MigrationNode.State state);

    /**
     * Updates the new ports of the node.
     *
     * @param migrationNode the node whose new ports to update.
     * @throws NullPointerException if {@code migrationNode} is {@code null}.
     */
    protected abstract void updateNewPorts(MigrationNode migrationNode);

}
