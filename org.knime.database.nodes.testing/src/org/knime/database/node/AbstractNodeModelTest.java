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

package org.knime.database.node;

import java.io.File;

import org.junit.After;
import org.junit.Before;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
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

	protected NodeFactory<M> m_nodeFactory;
	protected M m_nodeModel;
	protected NodeModelInvoker m_nodeModelInvoker;

	abstract protected NodeFactory<M> createNodeFactory();

	@Before
	public void setUpNodeModel() {
		m_nodeFactory = createNodeFactory();
		m_nodeModel = m_nodeFactory.createNodeModel();
		m_nodeModelInvoker = new NodeModelInvoker(m_nodeModel);
	}

	@After
	public void tearDownNodeModel() throws Throwable {
		m_nodeModelInvoker.onDispose();
	}

	/**
	 * Drop previous NodeModel and create new one
	 *
	 * @throws Throwable
	 */
	protected void restartKNIME() throws Throwable {
		tearDownNodeModel();
		setUpNodeModel();
	}

	protected PortObjectSpec[] createNode() throws Throwable {
		final PortObjectSpec[] portSpecs = new PortObjectSpec[0];
		return m_nodeModelInvoker.configureModel(portSpecs);
	}

	protected void openConfigureDialog(final NodeSettingsWO settings) throws Throwable {
		m_nodeModelInvoker.saveSettingsTo(settings);
	}

	protected PortObjectSpec[] applyConfiureDialog(final NodeSettingsRO settings,
			final PortObjectSpec[] portObjectSpecs) throws Throwable {
		m_nodeModelInvoker.resetModel();
		m_nodeModelInvoker.loadSettingsFrom(settings);
		return m_nodeModelInvoker.configureModel(portObjectSpecs);
	}

	protected PortObject[] executeNode(final PortObject[] portObjects) throws Throwable {
		return m_nodeModelInvoker.executeModel(portObjects, mockExecutionContext());
	}

	protected void saveNodeInternals(final File nodeInternDir) throws Throwable {
		m_nodeModelInvoker.saveInternals(nodeInternDir, mockExecutionMonitor());
	}

	protected void loadNodeInternals(final File nodeInternDir) throws Throwable {
		m_nodeModelInvoker.loadInternals(nodeInternDir, mockExecutionMonitor());
	}

	protected PortObjectSpec[] resetNode(final PortObjectSpec[] portObjectSpecs) throws Throwable {
		m_nodeModelInvoker.resetModel();
		return m_nodeModelInvoker.configureModel(portObjectSpecs);
	}

	protected void deleteNode() throws Throwable {
		m_nodeModelInvoker.onDispose();
	}

	@SuppressWarnings({ "unchecked", "rawtypes", "deprecation" })
	private ExecutionContext mockExecutionContext() {
		final NodeProgressMonitor progMon = Mockito.mock(NodeProgressMonitor.class);
		final Node node = new Node((NodeFactory) m_nodeFactory);
		final ExecutionContext executionContext = new ExecutionContext(progMon, node);
		return executionContext;
	}

	private ExecutionMonitor mockExecutionMonitor() {
		final ExecutionMonitor executionMonitor = Mockito.mock(ExecutionMonitor.class);
		return executionMonitor;
	}

}
