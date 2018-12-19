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
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.port.PortObjectSpec;

/**
 * Wrapper for the {@link NodeDialogPane} class to extend an accessibility of the node dialog API.
 *
 * @author Viktor Buria
 */
public class NodeDialogInvoker extends ObjectInvoker<NodeDialogPane> {

    /**
     * Creates a {@link NodeDialogInvoker} object.
     *
     * @param nodeDialog the {@link NodeDialogPane} object to wrap
     */
    public NodeDialogInvoker(final NodeDialogPane nodeDialog) {
        super(nodeDialog);
    }

    /**
     * Calls the <em>loadSettingsFrom()</em> method.
     * 
     * @param settings the {@link NodeSettingsRO} object
     * @param inSpecs an array of the {@link PortObjectSpec} object
     * @throws Throwable if any exception has occurred
     */
    public void loadSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] inSpecs) throws Throwable {
        invokeMethod("loadSettingsFrom", new Class[]{NodeSettingsRO.class, PortObjectSpec[].class},
            new Object[]{settings, inSpecs});
    }

}
