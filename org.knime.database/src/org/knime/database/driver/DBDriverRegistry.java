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
package org.knime.database.driver;

import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Driver;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;

import org.eclipse.core.runtime.FileLocator;
import org.eclipse.core.runtime.IConfigurationElement;
import org.eclipse.core.runtime.Platform;
import org.knime.core.node.NodeLogger;
import org.knime.database.DBType;
import org.knime.database.util.ArchivePaths;
import org.knime.database.util.ExtensionPoints;
import org.osgi.framework.Bundle;
import org.osgi.framework.wiring.BundleWiring;

/**
 * This singleton class contains information about available database drivers. The information will be loaded from -
 * extension point : EXTENSION_POINT_NAME - executable extension : EXECUTABLE_EXTENSION_NAME
 *
 * @author Tamas_Pacsay
 */
public final class DBDriverRegistry {
    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBDriverRegistry.class);

    private static final URL[] EMPTY_URL_ARRAY = new URL[0];

    /**
     * The name of the extension point that is used to read available database drivers.
     */
    private static final String EXTENSION_POINT_ID = "org.knime.database.Driver";

    /**
     * The name of the executable extension (the interface implementation that delivers driver information).
     */
    private static final String EXTENSION_POINT_ATTRIBUTE = "locator";

    private static final int INITIAL_EXTENSION_DRIVER_MAP_CAPACITY = 8;

    private static final DBDriverRegistry INSTANCE = new DBDriverRegistry();

    // FIXME: Add lazy behavior? The driver class lookup may take a while.
    private final Map<DBDriverDefinition, DBDriverWrapper> m_extensionDrivers;

    private volatile Map<DBDriverDefinition, DBDriverWrapper> m_userDrivers = Collections.emptyMap();

    /**
     * Use this function to get the single instance of the {@link DBDriverRegistry}
     *
     * @return the single instance available
     */
    public static DBDriverRegistry getInstance() {
        return INSTANCE;
    }

    /**
     * Constructs a new {@link DBDriverRegistry}.
     */
    private DBDriverRegistry() {
        final Map<DBDriverDefinition, DBDriverWrapper> extensionDrivers =
            new HashMap<>(INITIAL_EXTENSION_DRIVER_MAP_CAPACITY);
        ExtensionPoints.loadExecutableExtensions(EXTENSION_POINT_ID, EXTENSION_POINT_ATTRIBUTE, DBDriverLocator.class,
            (locator, configuration) -> {
                try {
                    final DBDriverWrapper wrapper = createDriverWrapper(locator, configuration);
                    if (wrapper != null) {
                        extensionDrivers.put(wrapper.getDriverDefinition(), wrapper);
                    }
                } catch (final Throwable throwable) {
                    LOGGER.error("Failed to load database driver \"" + locator.getDriverName() + "\" from extension "
                        + configuration.getDeclaringExtension().getNamespaceIdentifier() + '.');
                }
            });
        m_extensionDrivers =
            extensionDrivers.isEmpty() ? Collections.emptyMap() : Collections.unmodifiableMap(extensionDrivers);
    }

    /**
     * Registers a database drivers the {@link DBDriverLocator} instances describe.
     * <p>
     * <strong>IMPORTANT!</strong> The drivers programmatically registered earlier are removed.
     * </p>
     *
     * @param locators the {@link DBDriverLocator} objects to register.
     */
    public void register(final Collection<DBDriverLocator> locators) {
        Objects.requireNonNull(locators, "locators");
        final Map<DBDriverDefinition, DBDriverWrapper> userDrivers = new HashMap<>(locators.size());
        for (final DBDriverLocator locator : locators) {
            try {
                final DBDriverWrapper wrapper = createDriverWrapper(locator, null);
                if (wrapper != null) {
                    userDrivers.put(wrapper.getDriverDefinition(), wrapper);
                }
            } catch (Throwable throwable) {
                LOGGER.error("Failed to register driver \"" + locator.getDriverName() + "\".", throwable);
            }
        }
        m_userDrivers = userDrivers;
    }

    /**
     * Gets the registered driver with the provided name.
     *
     * @param name the name of registered driver.
     * @return the registered {@link DBDriverWrapper} instance or {@linkplain Optional#isPresent() none} if not found.
     */
    public Optional<DBDriverWrapper> getDriver(final String name) {
        Optional<Map.Entry<DBDriverDefinition, DBDriverWrapper>> entry = getDriver(m_userDrivers, name);
        if (!entry.isPresent()) {
            entry = getDriver(m_extensionDrivers, name);
        }
        return entry.map(Map.Entry::getValue);
    }

    /**
     * Searches for a driver following the rules of the driver lookup tree.
     *
     * @param definition the {@link DBDriverDefinition}
     * @return {@link DBDriverWrapper}
     */
    public DBDriverWrapper getDriver(final DBDriverDefinition definition) {
        DBDriverWrapper wrapper = m_userDrivers.get(Objects.requireNonNull(definition, "definition"));
        if (wrapper == null) {
            wrapper = m_extensionDrivers.get(definition);
            if (wrapper == null) {
                // TODO: Implement all the odd logic from DBDriverSearchTree.
            }
        }
        return wrapper;
    }

    /**
     * @param type the {@link DBType}
     * @return all {@link DBDriverDefinition}s that are compatible with the given {@link DBType}
     */
    public List<DBDriverWrapper> getDrivers(final DBType type) {
        return Collections.unmodifiableList(getSortedUniqueDrivers(type));
    }

    /**
     * @param type the {@link DBType}
     * @return the {@link DBDriverDefinition} with the highest version that is compatible with the given {@link DBType}
     */
    public DBDriverWrapper getLatestDriver(final DBType type) {
        final List<DBDriverWrapper> drivers = getSortedUniqueDrivers(type);
        if (drivers.isEmpty()) {
            return null;
        }
        drivers.sort((first, second) -> second.getDriverDefinition().getVersion()
            .compareTo(first.getDriverDefinition().getVersion()));
        return drivers.get(0);
    }

    @SuppressWarnings("resource") // The class loader is retained if the result is not null because it'll be used later.
    private DBDriverWrapper createDriverWrapper(final DBDriverLocator locator,
        final IConfigurationElement configuration)
        throws ClassNotFoundException, IllegalAccessException, InstantiationException, IOException {
        final URLClassLoader classLoader;
        if (configuration != null) {
            final Bundle bundle = Platform.getBundle(configuration.getDeclaringExtension().getNamespaceIdentifier());
            classLoader = URLClassLoader.newInstance(createURLs(locator.getDriverFiles(), configuration),
                bundle.adapt(BundleWiring.class).getClassLoader());
        } else {
            classLoader = URLClassLoader.newInstance(createURLs(locator.getDriverFiles()));
        }
        DBDriverWrapper wrapper = null;
        try {
            wrapper = new DBDriverWrapper(locator, createDriver(locator.getDriverClassName(), classLoader));
        } catch (final Throwable throwable) {
            LOGGER.error("Extension database driver wrapper creation error.", throwable);
        }
        if (wrapper == null) {
            // Something went wrong, the class loader is no longer needed.
            classLoader.close();
        }
        return wrapper;
    }

    private Driver createDriver(final String driverClassName, final ClassLoader classLoader)
        throws ClassNotFoundException, IllegalAccessException, InstantiationException {
        @SuppressWarnings("unchecked")
        final Class<? extends Driver> driverClass = (Class<? extends Driver>)classLoader.loadClass(driverClassName);
        return driverClass.newInstance();
    }

    private URL[] createURLs(final String[] origins) throws MalformedURLException {
        if (origins == null || origins.length == 0) {
            return EMPTY_URL_ARRAY;
        }
        final List<Path> paths = new ArrayList<>();
        for (int length = origins.length, i = 0; i < length; i++) {
            final String origin = origins[i];
            if (origin != null) {
                final Path originPath = Paths.get(origin);
                if (Files.isDirectory(originPath, LinkOption.NOFOLLOW_LINKS)) {
                    try (DirectoryStream<Path> stream = Files.newDirectoryStream(originPath)) {
                        for (final Path path : stream) {
                            // From directories non-archive files are also included,
                            // they might be e.g. native libraries.
                            if (Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) {
                                paths.add(path);
                            }
                        }
                    } catch (final IOException exception) {
                        LOGGER.error(exception.getMessage(), exception);
                    }
                } else if (ArchivePaths.isJarOrZipFilePath(originPath, LinkOption.NOFOLLOW_LINKS)) {
                    paths.add(originPath);
                }
            }
        }
        if (paths.isEmpty()) {
            return EMPTY_URL_ARRAY;
        }
        final int size = paths.size();
        final URL[] urls = new URL[size];
        for (int i = 0; i < size; i++) {
            urls[i] = paths.get(i).toUri().toURL();
        }
        return urls;
    }

    private URL[] createURLs(final String[] paths, final IConfigurationElement configuration) {
        final Bundle bundle = Platform.getBundle(configuration.getDeclaringExtension().getNamespaceIdentifier());
        return paths == null || paths.length == 0 ? EMPTY_URL_ARRAY : Arrays.stream(paths)
            .map(path -> FileLocator.find(bundle, new org.eclipse.core.runtime.Path(path), null)).toArray(URL[]::new);
    }

    private Optional<Map.Entry<DBDriverDefinition, DBDriverWrapper>>
        getDriver(final Map<DBDriverDefinition, DBDriverWrapper> map, final String name) {
        return map.entrySet().stream().filter(entry -> name.equals(entry.getKey().getName())).findFirst();
    }

    private List<DBDriverWrapper> getSortedUniqueDrivers(final DBType type) {
        Objects.requireNonNull(type, "type");
        final Map<DBDriverDefinition, DBDriverWrapper> sortedMap;
        if (DBType.DEFAULT.equals(type)) {
            sortedMap = new TreeMap<>(m_extensionDrivers);
            sortedMap.putAll(m_userDrivers); // Replace extension drivers if needed.
        } else {
            sortedMap = new TreeMap<>();
            m_userDrivers.forEach((definition, wrapper) -> {
                if (type.equals(definition.getDBType())) {
                    sortedMap.put(definition, wrapper);
                }
            });
            m_extensionDrivers.forEach((definition, wrapper) -> {
                if (type.equals(definition.getDBType())) {
                    sortedMap.putIfAbsent(definition, wrapper);
                }
            });
        }
        return new ArrayList<>(sortedMap.values());
    }
}
