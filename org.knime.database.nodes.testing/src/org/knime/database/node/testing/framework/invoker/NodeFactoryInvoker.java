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

package org.knime.database.node.testing.framework.invoker;

import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeFactory;

/**
 * Wrapper for the {@link NodeFactory} class to extend an accessibility of the node factory API.
 *
 * @author Viktor Buria
 */
public class NodeFactoryInvoker extends ObjectInvoker<NodeFactory<?>> {

    /**
     * Creates a {@link NodeFactoryInvoker} object.
     *
     * @param nodeFactory the {@link NodeFactory} object to wrap
     */
    public NodeFactoryInvoker(final NodeFactory<?> nodeFactory) {
        super(nodeFactory);
    }

    /**
     * Calls the <em>hasDialog()</em> method.
     * 
     * @return a result of the <em>hasDialog()</em> method call
     * @throws Throwable if any exception has occurred
     */
    public boolean hasDialog() throws Throwable {
        return (boolean)invokeMethod("hasDialog", NO_PARAMETER_TYPES, NO_PARAMETERS);
    }

    /**
     * Calls the <em>createNodeDialogPane()</em> method.
     * 
     * @return a result of the <em>createNodeDialogPane()</em> method call
     * @throws Throwable if any exception has occurred
     */
    public NodeDialogPane createNodeDialogPane() throws Throwable {
        return (NodeDialogPane)invokeMethod("createNodeDialogPane", NO_PARAMETER_TYPES, NO_PARAMETERS);
    }

}
