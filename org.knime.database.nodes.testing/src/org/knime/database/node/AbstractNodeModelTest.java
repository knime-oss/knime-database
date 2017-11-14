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

import org.junit.After;
import org.junit.Before;
import org.knime.core.node.NodeModel;

@SuppressWarnings("javadoc")
public abstract class AbstractNodeModelTest<M extends NodeModel> {

	protected M m_nodeModel;
	protected NodeModelInvoker m_nodeModelInvoker;

	abstract protected M createNodeModel();

	@Before
	public void setUpNodeModel() {
		m_nodeModel = createNodeModel();
		m_nodeModelInvoker = new NodeModelInvoker(m_nodeModel);
	}

	@After
	public void tearDownNodeModel() throws Throwable {
		m_nodeModelInvoker.onDispose();
	}

}
