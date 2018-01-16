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
import org.knime.core.node.NodeModel;

/**
 *
 *
 * @author Viktor Buria, KNIME
 */
@SuppressWarnings("javadoc")
public class NodeFactoryInvoker extends ObjectInvoker<NodeFactory<?>> {

    /**
     * Constructor
     *
     * @param nodeFactory wrapped {@link NodeModel} instance
     */
    public NodeFactoryInvoker(final NodeFactory<?> nodeFactory) {
        super(nodeFactory);
    }

    @SuppressWarnings("boxing")
    public boolean hasDialog() throws Throwable {
        return (boolean)invokeMethod("hasDialog", NO_PARAMETER_TYPES, NO_PARAMETERS);
    }

    public NodeDialogPane createNodeDialogPane() throws Throwable {
        return (NodeDialogPane)invokeMethod("createNodeDialogPane", NO_PARAMETER_TYPES, NO_PARAMETERS);
    }

}
