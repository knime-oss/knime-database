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

package org.knime.database.node.testing.framework;

import static org.junit.Assert.assertTrue;

import org.junit.BeforeClass;
import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeModel;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.workflow.NodeContainer;
import org.knime.core.node.workflow.NodeContext;
import org.knime.database.node.testing.framework.invoker.NodeDialogInvoker;
import org.knime.database.node.testing.framework.invoker.NodeFactoryInvoker;
import org.mockito.Mockito;

/**
 * Base class for a Node Dialog testing
 *
 * @author Viktor Buria, KNIME
 */
public abstract class NodeDialogTest<D extends NodeDialogPane, M extends NodeModel> extends NodeTest<M> {

    protected final D m_nodeDialog;

    private final NodeDialogInvoker m_nodeDialogInvoker;

    @BeforeClass
    public static void setUpContainer() {
        final NodeContainer nodeContainer = Mockito.mock(NodeContainer.class);
        NodeContext.pushContext(nodeContainer);
    }

    /**
     * Constructor
     */
    @SuppressWarnings("unchecked")
    protected NodeDialogTest() {
        final NodeFactoryInvoker nodeFactoryInvoker = new NodeFactoryInvoker(createNodeFactory());
        try {
            assertTrue(nodeFactoryInvoker.hasDialog());
            m_nodeDialog = (D)nodeFactoryInvoker.createNodeDialogPane();
            m_nodeDialogInvoker = new NodeDialogInvoker(m_nodeDialog);
        } catch (final Throwable e) {
            throw new IllegalStateException(e);
        }
    }

    /*************************** DSL ***************************/

    protected void openDialogPane(final NodeSettingsRO settings, final PortObjectSpec[] specs) throws Throwable {
        m_nodeDialogInvoker.loadSettingsFrom(settings, specs);
    }

}
