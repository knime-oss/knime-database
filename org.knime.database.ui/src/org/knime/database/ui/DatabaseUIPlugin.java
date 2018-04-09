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
 *
 * History
 *   Created on 29.05.2015 by koetter
 */
package org.knime.database.ui;

import org.eclipse.ui.plugin.AbstractUIPlugin;
import org.osgi.framework.BundleContext;

/**
 * Database UI plug-in.
 *
 * @author Tobias Koetter, KNIME.com
 */
public class DatabaseUIPlugin extends AbstractUIPlugin {
    // The shared instance.
    private static DatabaseUIPlugin plugin;

    /**
     * Gets the shared instance.
     *
     * @return the shared instance.
     */
    public static DatabaseUIPlugin getInstance() {
        return plugin;
    }

    private static void setInstance(final DatabaseUIPlugin instance) {
        plugin = instance;
    }

    /**
     * The constructor.
     */
    public DatabaseUIPlugin() {
        setInstance(this);
    }

    /**
     * This method is called when the plug-in is stopped.
     *
     * @param context The bundle context.
     * @throws Exception If cause by super class.
     */
    @Override
    public void stop(final BundleContext context) throws Exception {
        plugin = null;
        super.stop(context);
    }
}
