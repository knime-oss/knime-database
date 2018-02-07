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
 *   Sep 28, 2017 (Tamas_Pacsay): created
 */
package org.knime.database.driver.impl;

import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLClassLoader;
import java.sql.Driver;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.FileLocator;
import org.eclipse.core.runtime.IConfigurationElement;
import org.eclipse.core.runtime.IExtension;
import org.eclipse.core.runtime.IExtensionPoint;
import org.eclipse.core.runtime.IExtensionRegistry;
import org.eclipse.core.runtime.Path;
import org.eclipse.core.runtime.Platform;
import org.knime.core.node.NodeLogger;
import org.knime.core.util.Version;
import org.knime.database.DBType;
import org.knime.database.KNIMEDBProperties;
import org.knime.database.connection.JdbcProperties;
import org.knime.database.driver.DBDriverDefinition;
import org.knime.database.driver.DBDriverLocator;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.driver.URLTemplates;
import org.osgi.framework.Bundle;
import org.osgi.framework.wiring.BundleWiring;

/**
 * This singleton class contains information about available database drivers. The information will be loaded from -
 * extension point : EXTENSION_POINT_NAME - executable extension : EXECUTABLE_EXTENSION_NAME
 *
 * @author Tamas_Pacsay
 */
public final class DefaultDBDriverRegistry implements DBDriverRegistry {

    /**
     * The name of the extension point that is used to read available database drivers.
     */
    public static final String EXTENSION_POINT_NAME = "org.knime.database.Driver";

    /**
     * The name of the executable extension (the interface implementation that delivers driver information).
     */
    public static final String EXECUTABLE_EXTENSION_NAME = "locator";

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DefaultDBDriverRegistry.class);

    private final DBDriverSearchTree m_dbDriverSearchTree;

    private static DefaultDBDriverRegistry defaultDriverRegistry;

    /**
     * For testability reasons IExtensionRegistry registry <- Platform.getExtensionRegistry(); On the other hand after
     * installing a new plugin with DB driver, Eclipse must be restarted. So reading of the drivers' information is
     * enough to fetch once in a session.
     */
    private DefaultDBDriverRegistry() {
        m_dbDriverSearchTree = new DBDriverSearchTree();
        final IExtensionRegistry extentionRegistry = Platform.getExtensionRegistry();
        loadDriversFromExtensionPoint(extentionRegistry);
    }

    /**
     * Use this function to get the single instance of the {@DefaultDBDriverRegistry}
     *
     * @return the single instance available
     */
    public static DefaultDBDriverRegistry getInstance() {
        if (defaultDriverRegistry == null) {
            defaultDriverRegistry = new DefaultDBDriverRegistry();
        }

        return defaultDriverRegistry;
    }

    /**
     * {@inheritDoc}
     *
     */
    @Override
    public void registerDriver(final DBDriverLocator driverLocator) {
        try {
            final List<URL> urls = new ArrayList<>();
            for (String file : driverLocator.getDriverFiles()) {
                urls.add(new URL("jar:file:" + file + "!/"));
            }
            try (final URLClassLoader classLoader = URLClassLoader.newInstance(urls.toArray(new URL[urls.size()]))) {
                final DBDriverWrapper driverWrapper = createDriverWrapper(driverLocator, classLoader);
                m_dbDriverSearchTree.addDriver(driverWrapper);
            } catch (IOException e) {
                LOGGER.error("::problem while closing class loader " + driverLocator.getDriverName(), e);
            }

        } catch (ClassNotFoundException | InstantiationException | IllegalAccessException | MalformedURLException e) {
            LOGGER.error("::registerDriver() unable to register " + driverLocator.getDriverName(), e);
        }
    }

    private DBDriverWrapper createDriverWrapper(final DBDriverLocator driverLocator, final URLClassLoader classLoader)
        throws ClassNotFoundException, InstantiationException, IllegalAccessException {
        final String name = driverLocator.getDriverName();
        final String driverClassName = driverLocator.getDriverClassName();
        final DBType dbType = driverLocator.getDBType();
        final KNIMEDBProperties knimedbProperties = driverLocator.getKNIMEDBProperties();
        final JdbcProperties jdbcProperties = driverLocator.getJdbcProperties();
        final URLTemplates urlTemplates = driverLocator.getURLTemplates();

        Class<?> driverClass = classLoader.loadClass(driverClassName);
        Driver driver = (Driver)driverClass.newInstance();
        Version version = new Version(driver.getMajorVersion(), driver.getMinorVersion(), 0);

        DBDriverDefinition driverDefinition = new DBDriverDefinition(name, version, driverClassName, dbType, "");
        DBDriverWrapper dBDriverWrapper =
            new DBDriverWrapper(driverDefinition, driver, knimedbProperties, jdbcProperties, urlTemplates);
        return dBDriverWrapper;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBDriverWrapper getDriver(final String driverName) {
        return m_dbDriverSearchTree.getDriverByName(driverName);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBDriverWrapper getDriver(final DBDriverDefinition definition) {
        return m_dbDriverSearchTree.getDriver(definition);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<DBDriverWrapper> getDrivers(final DBType type) {
        return m_dbDriverSearchTree.getDrivers(type);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBDriverWrapper getLatestDriver(final DBType type) {
        return m_dbDriverSearchTree.getLatestDriver(type);
    }

    private void loadDriversFromExtensionPoint(final IExtensionRegistry extentionRegistry) {

        LOGGER.debug("::loadDriversFromExtensionPoint()");

        final IExtensionPoint point = extentionRegistry.getExtensionPoint(EXTENSION_POINT_NAME);

        if (point == null) {
            throw new IllegalStateException("Invalid extension point id:" + EXTENSION_POINT_NAME);
        }

        for (IExtension ext : point.getExtensions()) {
            final IConfigurationElement[] elements = ext.getConfigurationElements();

            try {
                for (IConfigurationElement configurationElement : elements) {
                    final Object dBDriverLocatorObject =
                        configurationElement.createExecutableExtension(EXECUTABLE_EXTENSION_NAME);

                    if (dBDriverLocatorObject != null) {
                        LOGGER.debug("::loadDriversFromExtensionPoint() dBDriverLocatorObject != null");
                        if (dBDriverLocatorObject instanceof DBDriverLocator) {
                            LOGGER.debug(
                                "::loadDriversFromExtensionPoint() dBDriverLocatorObject instanceof DBDriverLocator");

                            final DBDriverLocator driverLocator = (DBDriverLocator)dBDriverLocatorObject;

                            LOGGER.debug("::loadDriversFromExtensionPoint() dBDriverLocator =  getDriverName="
                                + driverLocator.getDriverName() + " getDriverFileURLs="
                                + Arrays.toString(driverLocator.getDriverFiles()) + " getDriverClassName="
                                + driverLocator.getDriverClassName());

                            final Bundle bundle = findBundle(configurationElement);
                            try {
                                final DBDriverWrapper driverWrapper = loadDBDriverWrapper(driverLocator, bundle);
                                m_dbDriverSearchTree.addDriver(driverWrapper);

                            } catch (ClassNotFoundException | IllegalAccessException | InstantiationException e) {
                                LOGGER.error("::loadDriversFromExtensionPoint() dBDriverLocatorObject"
                                    + " NOT instanceof DBDriverLocator", e);
                            }
                        } else {
                            LOGGER.warn("::loadDriversFromExtensionPoint() dBDriverLocatorObject"
                                + " NOT instanceof DBDriverLocator");
                        }
                    } else {
                        LOGGER.warn("::loadDriversFromExtensionPoint() dBDriverLocatorObject == null");
                    }
                }
            } catch (CoreException coreException) {
                LOGGER.error("CoreException ...", coreException);
            }
        }
    }

    private Bundle findBundle(final IConfigurationElement configurationElement) {
        final String bundleId = configurationElement.getDeclaringExtension().getNamespaceIdentifier();
        final Bundle bundle = Platform.getBundle(bundleId);
        return bundle;
    }

    @SuppressWarnings("resource")
    private DBDriverWrapper loadDBDriverWrapper(final DBDriverLocator driverLocator, final Bundle bundle)
        throws ClassNotFoundException, IllegalAccessException, InstantiationException {

        final URL[] driverURLs = createDriverURLs(driverLocator.getDriverFiles(), bundle);

        URLClassLoader classLoader = URLClassLoader.newInstance(driverURLs, getBundleClassLoader(bundle));

        return createDriverWrapper(driverLocator, classLoader);
    }

    private URL[] createDriverURLs(final String[] driverFiles, final Bundle bundle) {
        if (driverFiles == null) {
            return new URL[0];
        } else {
            return Arrays.stream(driverFiles).map(path -> FileLocator.find(bundle, new Path(path), null))
                .toArray(size -> new URL[size]);
        }
    }

    private ClassLoader getBundleClassLoader(final Bundle bundle) {
        return bundle.adapt(BundleWiring.class).getClassLoader();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<DBType> getRegisteredDBTypes() {

        return m_dbDriverSearchTree.getDBTypes();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBType getRegisteredDBTypeBy(final String name) {
        Objects.requireNonNull(name, "name must not be null");
        return getRegisteredDBTypes().stream().filter(dbType -> name.equals(dbType.getName())).findFirst().orElse(null);
    }

}
