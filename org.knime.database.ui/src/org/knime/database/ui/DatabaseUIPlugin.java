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

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

import org.eclipse.core.runtime.preferences.IEclipsePreferences;
import org.eclipse.core.runtime.preferences.InstanceScope;
import org.eclipse.ui.plugin.AbstractUIPlugin;
import org.knime.core.node.NodeLogger;
import org.knime.database.DBType;
import org.knime.database.driver.DBDriverLocator;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.ui.data.MutableDriverLocator;
import org.knime.workbench.core.KNIMECorePlugin;
import org.osgi.framework.BundleContext;
import org.osgi.service.prefs.BackingStoreException;
import org.osgi.service.prefs.Preferences;

/**
 *
 * @author Tobias Koetter, KNIME.com
 */
public class DatabaseUIPlugin extends AbstractUIPlugin {
    private static final NodeLogger LOGGER = NodeLogger.getLogger(AbstractUIPlugin.class);

    // FIXME: Eliminate the code duplication between this class and DatabaseDriverTableEditor.
    private static final String PREFERENCE_KEY_DATABASE_TYPE = "database_type";

    private static final String PREFERENCE_KEY_DESCRIPTION = "description";

    private static final String PREFERENCE_KEY_DRIVER_CLASS = "driver_class";

    private static final String PREFERENCE_KEY_URL_TEMPLATE = "url_template";

    private static final String PREFERENCE_NODE_QUALIFIER_SUFFIX_DATABASE = "/database";

    private static final String PREFERENCE_NODE_QUALIFIER_SUFFIX_DATABASE_DRIVERS =
        PREFERENCE_NODE_QUALIFIER_SUFFIX_DATABASE + "/drivers";

    // The shared instance.
    private static DatabaseUIPlugin plugin;

    private String m_pluginRootPath;

    /**
     * The constructor.
     */
    public DatabaseUIPlugin() {
        plugin = this;
    }

    /**
     * This method is called upon plug-in activation.
     *
     * @param context The bundle context.
     * @throws Exception If cause by super class.
     */
    @Override
    public void start(final BundleContext context) throws Exception {
        DBDriverRegistry.getInstance().register(collectDriverLocators());
    }

    /**
     * Registers the drivers defined on the UI.
     */
    public void registerDrivers() {
        DBDriverRegistry.getInstance().register(collectDriverLocators());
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

    /**
     * Returns the shared instance.
     *
     * @return The shared instance
     */
    public static DatabaseUIPlugin getDefault() {
        return plugin;
    }

    /**
     * @return the absolute root path of this plugin
     */
    public String getPluginRootPath() {
        return m_pluginRootPath;
    }

    private Collection<DBDriverLocator> collectDriverLocators() {
        Collection<DBDriverLocator> result = Collections.emptyList();
        final IEclipsePreferences driversNode = InstanceScope.INSTANCE.getNode(getDriversNodeQualifier());
        if (driversNode != null) {
            try {
                final String[] childrenNames = driversNode.childrenNames();
                if (childrenNames.length > 0) {
                    result = new ArrayList<>(childrenNames.length);
                }
                for (final String driverNodeName : childrenNames) {
                    final Preferences driverNode = driversNode.node(driverNodeName);
                    final MutableDriverLocator locator =
                        new MutableDriverLocator(driverNodeName, driverNode.get(PREFERENCE_KEY_DRIVER_CLASS, ""),
                            new DBType(driverNode.get(PREFERENCE_KEY_DATABASE_TYPE, "")),
                            driverNode.get(PREFERENCE_KEY_DESCRIPTION, ""),
                            driverNode.get(PREFERENCE_KEY_URL_TEMPLATE, ""), null);
                    try {
                        if (driverNode.nodeExists("paths")) {
                            final Preferences driverPathsNode = driverNode.node("paths");
                            final String[] keys = driverPathsNode.keys();
                            if (keys.length > 0) {
                                final Map<Integer, String> paths = new TreeMap<>();
                                for (final String key : keys) {
                                    final Integer index;
                                    try {
                                        index = Integer.valueOf(key);
                                    } catch (final NumberFormatException exception) {
                                        LOGGER.error("Invalid driver path key.", exception);
                                        continue;
                                    }
                                    final String path = driverPathsNode.get(key, "");
                                    if (!path.isEmpty()) {
                                        if (null != paths.putIfAbsent(index, path)) {
                                            LOGGER.error("Multiple values for the same database driver path index."
                                                + " The first value is retained.");
                                        }
                                    }
                                }
                                locator.setDriverPaths(paths.values());
                            }
                        }
                    } catch (final BackingStoreException exception) {
                        LOGGER.error("Database driver paths for driver \"" + driverNodeName + "\" could not be loaded.",
                            exception);
                    }
                    result.add(locator);
                }
            } catch (final BackingStoreException exception) {
                LOGGER.error(exception.getMessage(), exception);
            }
        }
        return result;
    }

    private String getDriversNodeQualifier() {
        return KNIMECorePlugin.getDefault().getBundle().getSymbolicName()
            .concat(PREFERENCE_NODE_QUALIFIER_SUFFIX_DATABASE_DRIVERS);
    }
}
