/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME GmbH, Konstanz, Germany
 *  Website: http://www.knime.org; Email: contact@knime.org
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
 *  KNIME and ECLIPSE being a combined program, KNIME GMBH herewith grants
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
package org.knime.database.drivers;

import java.net.URL;
import java.net.URLClassLoader;
import java.sql.Driver;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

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
import org.knime.database.api.DBType;
import org.osgi.framework.Bundle;
import org.osgi.framework.wiring.BundleWiring;

/**
 * This class contains information about available database drivers. The information will be loaded from - extension
 * point : EXTENSION_POINT_NAME - executable extension : EXECUTABLE_EXTENSION_NAME
 *
 * @author Tamas_Pacsay
 */
public final class DefaultDriverRegistry implements DriverRegistry {

    public static final String EXTENSION_POINT_NAME = "org.knime.database.DBDriverLocatorExtensionPoint";

    public static final String EXECUTABLE_EXTENSION_NAME = "driverLocator";

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DefaultDriverRegistry.class);

    private final Map<DriverDefinition, DBDriverWrapper> m_driverWrapperMap = new HashMap<>();

    /**
     * For testability reasons IExtensionRegistry registry <- Platform.getExtensionRegistry(); On the other hand after
     * installing a new plugin with DB driver, Eclipse must be restarted. So reading of the drivers' information is
     * enough to fetch once in a session.
     */
    public DefaultDriverRegistry() {
        final IExtensionRegistry extentionRegistry = Platform.getExtensionRegistry();
        loadDriversFromExtensionPoint(extentionRegistry);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void registerDriver(final DriverDefinition definition) {
        //TODO: Implement me!
        throw new UnsupportedOperationException();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBDriverWrapper getDriver(final DriverDefinition definition) {
        //TODO: Implement search Tree!
        return m_driverWrapperMap.get(definition);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<DBDriverWrapper> getDriver(final DBType type) {
        final List<DBDriverWrapper> drivers =
            m_driverWrapperMap.entrySet().stream().filter(entry -> type.equals(entry.getKey().getDBType()))
                .map(entry -> entry.getValue()).collect(Collectors.toList());
        return drivers;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBDriverWrapper getLatestDriver(final DBType type) {
        final DBDriverWrapper driver =
            m_driverWrapperMap.entrySet().stream().filter(entry -> type.equals(entry.getKey().getDBType()))
                .map(entry -> entry.getValue()).sorted(getLatestDriverFirst()).findFirst().get();
        return driver;
    }

    private Comparator<? super DBDriverWrapper> getLatestDriverFirst() {
        return (driver1, driver2) -> -driver1.getDriverDefinition().getVersion()
            .compareTo(driver2.getDriverDefinition().getVersion());
    }

    private void loadDriversFromExtensionPoint(final IExtensionRegistry extentionRegistry) {
        LOGGER.warn("SampleHandler::loadDriversFromExtensionPoint() ------------------------------------------------");

        IExtensionPoint point = extentionRegistry.getExtensionPoint(EXTENSION_POINT_NAME);

        if (point == null) {
            throw new IllegalStateException("Invalid extension point id:" + EXTENSION_POINT_NAME);
        }

        for (IExtension ext : point.getExtensions()) {
            IConfigurationElement[] elements = ext.getConfigurationElements();

            try {
                for (IConfigurationElement configurationElement : elements) {
                    Object dBDriverLocatorObject =
                        configurationElement.createExecutableExtension(EXECUTABLE_EXTENSION_NAME);

                    if (dBDriverLocatorObject != null) {
                        LOGGER.warn(
                            "::loadDriversFromExtensionPoint() o != null ------------------------------------------------");
                        if (dBDriverLocatorObject instanceof DBDriverLocator) {
                            LOGGER.warn(
                                "::loadDriversFromExtensionPoint() o instanceof DBDriverLocator ------------------------------------------------");

                            DBDriverLocator dBDriverLocator = (DBDriverLocator)dBDriverLocatorObject;

                            LOGGER.warn("::loadDriversFromExtensionPoint() dBDriverLocator =  getDriverName="
                                + dBDriverLocator.getDriverName() + " getDriverFileURLs="
                                + Arrays.toString(dBDriverLocator.getDriverFiles()) + " getDriverClassName="
                                + dBDriverLocator.getDriverClassName());

                            //ClassLoader bundleClassLoader = getBundleClassLoader( configurationElement);

                            final Bundle bundle = findBundle(configurationElement);
                            try {
                                DBDriverWrapper dBDriverWrapper = loadDBDriverWrapper(dBDriverLocator, bundle);
                                m_driverWrapperMap.merge(dBDriverWrapper.getDriverDefinition(), dBDriverWrapper,
                                    (oldValue, newValue) -> {
                                        LOGGER.warn(
                                            "::loadDriversFromExtensionPoint() registry already contains driver definition : "
                                                + dBDriverWrapper.getDriverDefinition()
                                                + " skipped ------------------------------------------------");
                                        return oldValue;
                                    });
                            } catch (ClassNotFoundException | IllegalAccessException
                                    | InstantiationException classNotFoundException) {
                                LOGGER.error(
                                    "::loadDriversFromExtensionPoint() o NOT instanceof DBDriverLocator ------------------------------------------------");
                            }
                        } else {
                            LOGGER.warn(
                                "::loadDriversFromExtensionPoint() o NOT instanceof DBDriverLocator ------------------------------------------------");
                        }
                    } else {
                        LOGGER.warn(
                            "::loadDriversFromExtensionPoint() o != null ------------------------------------------------");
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
    private DBDriverWrapper loadDBDriverWrapper(final DBDriverLocator dBDriverLocator, final Bundle bundle)
        throws ClassNotFoundException, IllegalAccessException, InstantiationException {

        String name = dBDriverLocator.getDriverName();
        String driverClassName = dBDriverLocator.getDriverClassName();
        DBType dbType = dBDriverLocator.getDBType();
        URL[] dbDriverURLs = createDriverURLs(dBDriverLocator, bundle);

        URLClassLoader classLoader = URLClassLoader.newInstance(dbDriverURLs, getBundleClassLoader(bundle));

        Class<?> driverClass = classLoader.loadClass(driverClassName);
        Driver driver = (Driver)driverClass.newInstance();
        Version version = new Version(driver.getMajorVersion(), driver.getMinorVersion(), 0);

        DriverDefinition driverDefinition = new DriverDefinition(name, version, driverClassName, dbType);
        DBDriverWrapper dBDriverWrapper = new DBDriverWrapper(driverDefinition, driver);

        return dBDriverWrapper;
    }

    private URL[] createDriverURLs(final DBDriverLocator dBDriverLocator, final Bundle bundle) {
        final String[] driverFiles = dBDriverLocator.getDriverFiles();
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

}
