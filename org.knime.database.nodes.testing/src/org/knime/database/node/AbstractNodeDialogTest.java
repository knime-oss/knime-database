/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME.com, Zurich, Switzerland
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

import org.junit.BeforeClass;
import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.workflow.NodeContainer;
import org.knime.core.node.workflow.NodeContext;
import org.mockito.Mockito;

@SuppressWarnings("javadoc")
public abstract class AbstractNodeDialogTest<D extends NodeDialogPane> {

	@BeforeClass
	public static void setUpContainer() {
		final NodeContainer nodeContainer = Mockito.mock(NodeContainer.class);
		NodeContext.pushContext(nodeContainer);
	}

	abstract public D createNodeDialog();
}
