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
import org.mockito.Mockito;

@SuppressWarnings("javadoc")
public abstract class AbstractNodeModelTest<M extends NodeModel> {

	protected final NodeFactory<M> m_nodeFactory;
	protected M m_nodeModel;
	protected NodeModelInvoker m_nodeModelInvoker;
	protected ExecutionContext m_context;

	abstract protected NodeFactory<M> createNodeFactory();

	protected AbstractNodeModelTest() {
		m_nodeFactory = createNodeFactory();
	}

	@After
	public void tearDownNode() throws Throwable {
		if (m_nodeModelInvoker != null) {
			m_nodeModelInvoker.onDispose();
		}
	}

	/*************************** DSL for testing ***************************/

	/**
	 * Drop previous NodeModel and create new one
	 *
	 * @throws Throwable
	 */
	protected void restartKNIME() throws Throwable {
		tearDownNode();
		registerNodeModel();
	}

	protected PortObjectSpec[] createNodeNoInputPorts() throws Throwable {
		registerNodeModel();
		return m_nodeModelInvoker.configureModel(new PortObjectSpec[0]);
	}

	protected void createNodeWithInputPorts() throws Throwable {
		registerNodeModel();
	}

	protected PortObjectSpec[] connectToInPort(final PortObjectSpec[] portSpecs) throws Throwable {
		return m_nodeModelInvoker.configureModel(portSpecs);
	}

	protected void removeInPort() throws Throwable {
		m_nodeModelInvoker.resetModel();
	}

	protected void openConfigureDialog(final NodeSettingsWO settings) throws Throwable {
		m_nodeModelInvoker.saveSettingsTo(settings);
	}

	protected PortObjectSpec[] applyConfiureDialog(final NodeSettingsRO settings, final PortObjectSpec[] portObjectSpecs) throws Throwable {
		m_nodeModelInvoker.resetModel();
		m_nodeModelInvoker.loadSettingsFrom(settings);
		return m_nodeModelInvoker.configureModel(portObjectSpecs);
	}

	protected PortObject[] executeNode(final PortObject[] portObjects) throws Throwable {
		// add NULL as a first element(required)
		final PortObject[] fixedPOs = new PortObject[portObjects.length + 1];
		fixedPOs[0] = null;
		System.arraycopy(portObjects, 0, fixedPOs, 1, portObjects.length);

		// execute Node
		final PortObject[] result = m_nodeModelInvoker.executeModel(fixedPOs, m_context);

		//remove first element from the result (VariableConstants port)
		return Arrays.copyOfRange(result, 1, result.length);
	}

	protected void saveNodeInternals(final File nodeInternDir) throws Throwable {
		m_nodeModelInvoker.saveInternals(nodeInternDir, m_context);
	}

	protected void loadNodeInternals(final File nodeInternDir) throws Throwable {
		m_nodeModelInvoker.loadInternals(nodeInternDir, m_context);
	}

	protected PortObjectSpec[] resetNode(final PortObjectSpec[] portObjectSpecs) throws Throwable {
		m_nodeModelInvoker.resetModel();
		return m_nodeModelInvoker.configureModel(portObjectSpecs);
	}

	protected void deleteNode() throws Throwable {
		m_nodeModelInvoker.onDispose();
	}

	/*************************** private methods ***************************/

	private void registerNodeModel() {
		m_nodeModel = m_nodeFactory.createNodeModel();
		m_nodeModelInvoker = new NodeModelInvoker(m_nodeModel);
		m_context = spyExecutionContext();
	}

	@SuppressWarnings({ "unchecked", "rawtypes", "deprecation" })
	private ExecutionContext spyExecutionContext() {
		final NodeProgressMonitor progMon = Mockito.mock(NodeProgressMonitor.class);
		final Node node = new Node((NodeFactory) m_nodeFactory);
		final ExecutionContext executionContext = new ExecutionContext(progMon, node);
		return Mockito.spy(executionContext);
	}

	/*private ExecutionMonitor mockExecutionMonitor() {
		final ExecutionMonitor executionMonitor = Mockito.mock(ExecutionMonitor.class);
		return executionMonitor;
	}*/

}
