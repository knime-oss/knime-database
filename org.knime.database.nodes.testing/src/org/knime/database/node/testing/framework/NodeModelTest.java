/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME AG, Zurich, Switzerland
 *
 * You may not modify, publish, transmit, transfer or sell, reproduce,
 * create derivative works from, distribute, perform, display, or in
 * any way exploit any of the content, in whole or in part, except as
 * otherwise expressly permitted in writing by the copyright owner or
 * as specified in the license file distributed with this product.
 *
 * If you have any questions please contact the copyright holder:
 * website: www.knime.com
 * email: contact@knime.com
 * ---------------------------------------------------------------------
 */

package org.knime.database.node.testing.framework;

import java.io.File;
import java.util.Arrays;
import java.util.Collections;
import java.util.Map;

import org.junit.After;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.Node;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeModel;
import org.knime.core.node.NodeProgressMonitor;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.workflow.FlowObjectStack;
import org.knime.core.node.workflow.FlowVariable;
import org.knime.core.node.workflow.NodeID;
import org.knime.database.node.testing.framework.invoker.NodeModelInvoker;
import org.mockito.Mockito;

/**
 * Base class for a <em>Node Model</em> testing
 *
 * @author Viktor Buria, KNIME
 * @param <M> {@link NodeModel}
 */
public abstract class NodeModelTest<M extends NodeModel> {

    private final NodeFactory<M> m_nodeFactory = createNodeFactory();

    private NodeModelInvoker m_nodeModelInvoker;

    private M m_nodeModel;

    private ExecutionContext m_context;

    /**
     * @return {@link NodeFactory}
     */
    protected abstract NodeFactory<M> createNodeFactory();

    /**
     * @throws Throwable
     */
    @After
    public void tearDownNode() throws Throwable {
        if (m_nodeModelInvoker != null) {
            m_nodeModelInvoker.onDispose();
        }
    }

    /**
     * @return the execution context
     */
    protected ExecutionContext getContext() {
        return m_context;
    }

    /*************************** NodeModel DSL ***************************/

    /**
     * Drop previous NodeModel and create new one
     *
     * @throws Throwable
     */
    protected void restartKNIME() throws Throwable {
        tearDownNode();
        registerNodeModel();
    }

    /**
     * @param flowVariables
     * @return {@link PortObjectSpec}
     * @throws Throwable
     */
    protected PortObjectSpec[] createNodeWithoutInputPorts(final FlowVariable... flowVariables) throws Throwable {
        registerNodeModel(flowVariables);
        return m_nodeModelInvoker.configureModel(new PortObjectSpec[0]);
    }

    /**
     * @param flowVariables
     * @throws Throwable
     */
    protected void createNodeWithInputPorts(final FlowVariable... flowVariables) throws Throwable {
        registerNodeModel(flowVariables);
    }

    /**
     * @param portSpecs
     * @return {@link PortObjectSpec}
     * @throws Throwable
     */
    protected PortObjectSpec[] connectToInPorts(final PortObjectSpec[] portSpecs) throws Throwable {
        return m_nodeModelInvoker.configureModel(portSpecs);
    }

    /**
     * @throws Throwable
     */
    protected void removeInPorts() throws Throwable {
        m_nodeModelInvoker.resetModel();
    }

    /**
     * @param settings
     * @throws Throwable
     */
    protected void openConfigureDialog(final NodeSettingsWO settings) throws Throwable {
        m_nodeModelInvoker.saveSettingsTo(settings);
    }

    /**
     * @param settings
     * @throws Throwable
     */
    protected void validateConfigureDialog(final NodeSettingsRO settings) throws Throwable {
        m_nodeModelInvoker.validateSettings(settings);
    }

    /**
     * @param settings
     * @param portObjectSpecs
     * @return {@link PortObjectSpec}
     * @throws Throwable
     */
    protected PortObjectSpec[] closeConfigureDialog(final NodeSettingsRO settings,
        final PortObjectSpec[] portObjectSpecs) throws Throwable {
        validateConfigureDialog(settings);
        m_nodeModelInvoker.resetModel();
        m_nodeModelInvoker.loadSettingsFrom(settings);
        return m_nodeModelInvoker.configureModel(portObjectSpecs);
    }

    /**
     * @param portObjects
     * @return {@link PortObject}
     * @throws Throwable
     */
    protected PortObject[] executeNode(final PortObject[] portObjects) throws Throwable {
        final PortObject[] fixedPortObjects = new PortObject[portObjects.length + 1];
        // Adds NULL as a first element; it is required for the node processing framework.
        System.arraycopy(portObjects, 0, fixedPortObjects, 1, portObjects.length);

        // execute Node
        final PortObject[] result = m_nodeModelInvoker.executeModel(fixedPortObjects, m_context);

        // remove first element from the result (VariableConstants port)
        return Arrays.copyOfRange(result, 1, result.length);
    }

    /**
     * @param nodeInternDir
     * @throws Throwable
     */
    protected void saveNodeInternals(final File nodeInternDir) throws Throwable {
        m_nodeModelInvoker.saveInternals(nodeInternDir, m_context);
    }

    /**
     * @param nodeInternDir
     * @throws Throwable
     */
    protected void loadNodeInternals(final File nodeInternDir) throws Throwable {
        m_nodeModelInvoker.loadInternals(nodeInternDir, m_context);
    }

    /**
     * @param portObjectSpecs
     * @return {@link PortObjectSpec}
     * @throws Throwable
     */
    protected PortObjectSpec[] resetNode(final PortObjectSpec[] portObjectSpecs) throws Throwable {
        m_nodeModelInvoker.resetModel();
        return m_nodeModelInvoker.configureModel(portObjectSpecs);
    }

    /**
     * @throws Throwable
     */
    protected void deleteNode() throws Throwable {
        m_nodeModelInvoker.onDispose();
    }

    /**
     * @return warning
     * @throws Throwable
     */
    protected String getWarningMessage() throws Throwable {
        return m_nodeModelInvoker.getWarningMessage();
    }

    /**
     * @return flow variable map
     */
    protected Map<String, FlowVariable> getAvailableFlowVariables() {
        return m_nodeModel.getAvailableFlowVariables();
    }

    /*************************** private methods ***************************/

    private void registerNodeModel(final FlowVariable... flowVariables) throws Throwable {
        m_nodeModel = m_nodeFactory.createNodeModel();
        m_nodeModelInvoker = new NodeModelInvoker(m_nodeModel);

        // Flow Variables
        final NodeID nodeID = new NodeID(1);
        final FlowObjectStack incomingStack =
            FlowObjectStack.createFromFlowVariableList(Arrays.asList(flowVariables), nodeID);
        final FlowObjectStack outgoingStack =
            FlowObjectStack.createFromFlowVariableList(Collections.emptyList(), nodeID);
        m_nodeModelInvoker.setFlowObjectStack(incomingStack, outgoingStack);

        m_context = spyExecutionContext(m_nodeFactory);
    }

    @SuppressWarnings({"unchecked", "rawtypes", "deprecation"})
    private ExecutionContext spyExecutionContext(final NodeFactory<M> nodeFactory) {
        final NodeProgressMonitor progMon = Mockito.mock(NodeProgressMonitor.class);
        final Node node = new Node((NodeFactory)nodeFactory);
        final ExecutionContext executionContext = new ExecutionContext(progMon, node);
        return Mockito.spy(executionContext);
    }

}
