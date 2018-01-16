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
import org.knime.core.node.NodeModel;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.port.PortObjectSpec;

/**
 *
 *
 * @author Viktor Buria, KNIME
 */
@SuppressWarnings("javadoc")
public class NodeDialogInvoker extends ObjectInvoker<NodeDialogPane> {

    /**
     * Constructor
     *
     * @param nodeDialog wrapped {@link NodeModel} instance
     */
    public NodeDialogInvoker(final NodeDialogPane nodeDialog) {
        super(nodeDialog);
    }

    public void loadSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] inSpecs) throws Throwable {
        invokeMethod("loadSettingsFrom", new Class[]{NodeSettingsRO.class, PortObjectSpec[].class}, new Object[]{settings, inSpecs});
    }

}
