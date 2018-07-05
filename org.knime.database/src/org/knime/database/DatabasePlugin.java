/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME AG, Zurich, Switzerland
 *  Website: http://www.knime.com; Email: contact@knime.com
 *
 *  This program is free software; you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License, Version 3, as
 *  published by the Free Software Foundation.
 *
 *  This program is distributed in the hope that it will be useful, but
 *  WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with this program; if not, see <http://www.gnu.org/licenses>.
 *
 *  Additional permission under GNU GPL version 3 section 7:
 *
 *  KNIME interoperates with ECLIPSE solely via ECLIPSE's plug-in APIs.
 *  Hence, KNIME and ECLIPSE are both independent programs and are not
 *  derived from each other. Should, however, the interpretation of the
 *  GNU GPL Version 3 ("License") under any applicable laws result in
 *  KNIME and ECLIPSE being a combined program, KNIME AG herewith grants
 *  you the additional permission to use and propagate KNIME together with
 *  ECLIPSE with only the license terms in place for ECLIPSE applying to
 *  ECLIPSE and the GNU GPL Version 3 applying for KNIME, provided the
 *  license terms of ECLIPSE themselves allow for the respective use and
 *  propagation of ECLIPSE together with KNIME.
 *
 *  Additional permission relating to nodes for KNIME that extend the Node
 *  Extension (and in particular that are based on subclasses of NodeModel,
 *  NodeDialog, and NodeView) and that only interoperate with KNIME through
 *  standard APIs ("Nodes"):
 *  Nodes are deemed to be separate and independent programs and to not be
 *  covered works.  Notwithstanding anything to the contrary in the
 *  License, the License does not apply to Nodes, you are not required to
 *  license Nodes under the License, and you are granted a license to
 *  prepare and propagate Nodes, in each case even if such Nodes are
 *  propagated with or for interoperation with KNIME.  The owner of a Node
 *  may freely choose the license terms applicable to such Node, including
 *  when such Node is propagated with or for interoperation with KNIME.
 * ---------------------------------------------------------------------
 *
 * History
 *   Mar 28, 2018 (Noemi_Balassa): created
 */
package org.knime.database;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

import org.apache.commons.lang3.StringUtils;
import org.eclipse.core.runtime.Plugin;
import org.eclipse.core.runtime.preferences.IEclipsePreferences;
import org.eclipse.core.runtime.preferences.InstanceScope;
import org.knime.core.node.NodeLogger;
import org.knime.database.driver.DBDriverLocator;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.driver.MutableDriverLocator;
import org.osgi.framework.BundleContext;
import org.osgi.service.prefs.BackingStoreException;
import org.osgi.service.prefs.Preferences;

/**
 * KNIME Database plug-in.
 *
 * @author Noemi Balassa
 */
public class DatabasePlugin extends Plugin {
    private static final NodeLogger LOGGER = NodeLogger.getLogger(DatabasePlugin.class);

    // FIXME: Eliminate the code duplication between this class and DatabaseDriverTableEditor.
    private static final String PREFERENCE_KEY_DATABASE_TYPE = "database_type";

    private static final String PREFERENCE_KEY_DESCRIPTION = "description";

    private static final String PREFERENCE_KEY_DRIVER_CLASS = "driver_class";

    private static final String PREFERENCE_KEY_NAME = "name";

    private static final String PREFERENCE_KEY_URL_TEMPLATE = "url_template";

    private static final String PREFERENCE_KEY_VERSION = "version";

    private static final String PREFERENCE_NODE_QUALIFIER_SUFFIX_DATABASE_DRIVERS = "/drivers";

    private static DatabasePlugin plugin;

    /**
     * Gets the shared instance.
     *
     * @return the shared instance.
     */
    public static DatabasePlugin getInstance() {
        return plugin;
    }

    private static void setInstance(final DatabasePlugin instance) {
        plugin = instance;
    }

    /**
     * Constructs a {@link DatabasePlugin} object.
     */
    public DatabasePlugin() {
        setInstance(this);
    }

    /**
     * Registers the drivers defined on the UI.
     */
    public void registerDrivers() {
        DBDriverRegistry.getInstance().register(collectDriverLocators());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void start(final BundleContext context) throws Exception {
        registerDrivers();
    }

    @Override
    public void stop(final BundleContext context) throws Exception {
        plugin = null;
        // This plug-in does not extend AbstractUIPlugin, thus the preferences need to be explicitly saved.
        try {
            InstanceScope.INSTANCE.getNode(getBundle().getSymbolicName()).flush();
        } catch (final BackingStoreException exception) {
            // The message is inspired by the built-in Eclipse message.
            LOGGER.error("Problems saving the database plug-in preferences.", exception);
        } finally {
            super.stop(context);
        }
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
                    final String dbTypeId = StringUtils.stripToEmpty(driverNode.get(PREFERENCE_KEY_DATABASE_TYPE, ""));
                    final DBType dbType = dbTypeId.isEmpty() ? DBType.DEFAULT
                        : DBTypeRegistry.getInstance().getRegisteredOrUnregisteredDBType(dbTypeId);
                    final MutableDriverLocator locator = new MutableDriverLocator(driverNodeName, // ID
                        driverNode.get(PREFERENCE_KEY_NAME, driverNodeName), // The ID if the name is missing.
                        driverNode.get(PREFERENCE_KEY_DRIVER_CLASS, ""), dbType,
                        driverNode.get(PREFERENCE_KEY_DESCRIPTION, ""), driverNode.get(PREFERENCE_KEY_URL_TEMPLATE, ""),
                        driverNode.get(PREFERENCE_KEY_VERSION, ""));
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
        return getBundle().getSymbolicName().concat(PREFERENCE_NODE_QUALIFIER_SUFFIX_DATABASE_DRIVERS);
    }
}
