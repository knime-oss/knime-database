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
 */

package org.knime.database.driver;

import static java.util.Collections.emptyList;
import static java.util.Collections.emptyMap;
import static java.util.Collections.emptySet;
import static java.util.Collections.unmodifiableList;
import static java.util.Collections.unmodifiableMap;
import static java.util.Collections.unmodifiableSet;
import static java.util.Locale.ENGLISH;
import static java.util.Objects.requireNonNull;
import static org.apache.commons.lang3.StringUtils.isBlank;
import static org.eclipse.core.runtime.FileLocator.find;
import static org.eclipse.core.runtime.FileLocator.resolve;
import static org.eclipse.core.runtime.FileLocator.toFileURL;

import java.io.IOException;
import java.io.Serializable;
import java.lang.reflect.Method;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Driver;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Consumer;

import org.apache.commons.lang3.StringUtils;
import org.eclipse.core.runtime.IConfigurationElement;
import org.eclipse.core.runtime.Platform;
import org.eclipse.core.runtime.preferences.DefaultScope;
import org.eclipse.core.runtime.preferences.InstanceScope;
import org.knime.core.node.NodeLogger;
import org.knime.database.DBType;
import org.knime.database.DBTypeRegistry;
import org.knime.database.attribute.Attributes;
import org.knime.database.driver.DBDriverDefinition.Origin;
import org.knime.database.util.ArchivePaths;
import org.knime.database.util.ExtensionPoints;
import org.osgi.framework.Bundle;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.wiring.BundleWiring;
import org.osgi.service.prefs.BackingStoreException;
import org.osgi.service.prefs.Preferences;

/**
 * This singleton class contains information about available database drivers. The information will be loaded from -
 * extension point : EXTENSION_POINT_NAME - executable extension : EXECUTABLE_EXTENSION_NAME
 *
 * @author Noemi Balassa
 */
public final class DBDriverRegistry {
    private static class DriverClassLoader extends URLClassLoader {
        private static final Method METHOD_FIND_LIBRARY;

        static {
            ClassLoader.registerAsParallelCapable();
            Method findLibraryMethod = null;
            try {
                findLibraryMethod = ClassLoader.class.getDeclaredMethod("findLibrary", String.class);
                findLibraryMethod.setAccessible(true);
            } catch (final ReflectiveOperationException exception) {
                LOGGER.error("Finding native libraries in built-in drivers is not possible.", exception);
            }
            METHOD_FIND_LIBRARY = findLibraryMethod;
        }

        private final boolean m_libraryFromParent;

        DriverClassLoader(final URL... urls) {
            super(urls);
            m_libraryFromParent = false;
        }

        DriverClassLoader(final ClassLoader parent, final URL... urls) {
            super(urls, parent);
            m_libraryFromParent = METHOD_FIND_LIBRARY != null && parent != null;
        }

        @Override
        protected String findLibrary(final String libname) {
            try {
                if (m_libraryFromParent) {
                    LOGGER.debugWithFormat("Looking for the library \"%s\" using the parent class loader.", libname);
                    return (String)METHOD_FIND_LIBRARY.invoke(getParent(), libname);
                } else {
                    LOGGER.debugWithFormat("Looking for the library \"%s\" in the custom driver classpath.", libname);
                    final String mappedName = System.mapLibraryName(libname);
                    LOGGER.debugWithFormat("Looking for the mapped library \"%s\" in the custom driver classpath.",
                        mappedName);
                    final URL resourceURL = getResource(mappedName);
                    LOGGER.debugWithFormat("Mapped library (%s) resource URL: %s", mappedName, resourceURL);
                    if (resourceURL != null && "file".equals(resourceURL.getProtocol())) {
                        final String path = Paths.get(resourceURL.toURI()).toAbsolutePath().toString();
                        LOGGER.debugWithFormat("Mapped library (%s) path: %s", mappedName, path);
                        return path;
                    }
                }
            } catch (final Throwable throwable) {
                LOGGER.error("An error occurred while looking for the library:" + libname, throwable);
            }
            return null;
        }
    }

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBDriverRegistry.class);

    private static final String DEPRECATED_DATABASE_FEATURE_NAME = "KNIME Database Drivers (deprecated)";

    private static final String DEPRECATED_SNOWFLAKE_FEATURE_NAME = "KNIME Snowflake Drivers (deprecated)";

    private static final String DEPRECATED_DATABRICKS_FEATURE_NAME = "KNIME Databricks Drivers (deprecated)";

    private static final DeprecatedDriverInfo[] DEPRECATED_DRIVERS = new DeprecatedDriverInfo[] {
        // knime-database (KNIME Database Drivers (deprecated))
        new DeprecatedDriverInfo("H2", DEPRECATED_DATABASE_FEATURE_NAME),
        new DeprecatedDriverInfo("built-in-h2-2.1.212", DEPRECATED_DATABASE_FEATURE_NAME),
        new DeprecatedDriverInfo("msaccess", DEPRECATED_DATABASE_FEATURE_NAME),
        new DeprecatedDriverInfo("jTDS for Microsoft SQL Server", DEPRECATED_DATABASE_FEATURE_NAME),
//        new DeprecatedDriverInfo("Official Driver for Microsoft SQL Server",
//            "KNIME Microsoft SQL Server Drivers (deprecated)"),
        new DeprecatedDriverInfo("MySQL 5", DEPRECATED_DATABASE_FEATURE_NAME),
        new DeprecatedDriverInfo("MySQL 8", DEPRECATED_DATABASE_FEATURE_NAME),
        new DeprecatedDriverInfo("PostgreSQL", DEPRECATED_DATABASE_FEATURE_NAME),
        new DeprecatedDriverInfo("built-in-postgres-42.3.5", DEPRECATED_DATABASE_FEATURE_NAME),
//        new DeprecatedDriverInfo("Redshift", "KNIME Amazon Redshift Driver (deprecated)"),
//        new DeprecatedDriverInfo("built-in-redshift-2.1.0.3", "KNIME Amazon Redshift Driver (deprecated)"),
        new DeprecatedDriverInfo("SQLite", DEPRECATED_DATABASE_FEATURE_NAME),
        new DeprecatedDriverInfo("built-in-sqlite-3.36.0.3", DEPRECATED_DATABASE_FEATURE_NAME),

        // knime-bigdata (KNIME Databricks Drivers (deprecated))
        new DeprecatedDriverInfo("built-in-databricks-2.6.34", DEPRECATED_DATABRICKS_FEATURE_NAME),
        new DeprecatedDriverInfo("built-in-databricks-2.7.3", DEPRECATED_DATABRICKS_FEATURE_NAME),
//        new DeprecatedDriverInfo("impalaHive", "KNIME Big Data Drivers (deprecated)"),

        // knime-snowflake (KNIME Snowflake Drivers (deprecated))
        new DeprecatedDriverInfo("built-in-snowflake-3.13.4", DEPRECATED_SNOWFLAKE_FEATURE_NAME),
        new DeprecatedDriverInfo("built-in-snowflake-3.13.24", DEPRECATED_SNOWFLAKE_FEATURE_NAME),
        new DeprecatedDriverInfo("built-in-snowflake-3.14.1", DEPRECATED_SNOWFLAKE_FEATURE_NAME),
        new DeprecatedDriverInfo("built-in-snowflake-3.20.0", DEPRECATED_SNOWFLAKE_FEATURE_NAME)
    };

    private static final URL[] EMPTY_URL_ARRAY = {};

    /**
     * Eclipse preference key for the driver database type field.
     */
    public static final String PREFERENCE_KEY_DATABASE_TYPE = "database_type";

    /**
     * Eclipse preference key for the driver description field.
     */
    public static final String PREFERENCE_KEY_DESCRIPTION = "description";

    /**
     * Eclipse preference key for the driver class field.
     */
    public static final String PREFERENCE_KEY_DRIVER_CLASS = "driver_class";

    /**
     * Eclipse preference key for the driver name field.
     */
    public static final String PREFERENCE_KEY_NAME = "name";

    /**
     * Eclipse preference key for the driver URL template field.
     */
    public static final String PREFERENCE_KEY_URL_TEMPLATE = "url_template";

    /**
     * Eclipse preference key for the driver version field.
     */
    public static final String PREFERENCE_KEY_VERSION = "version";

    /**
     * Eclipse preference node name for the paths node.
     */
    public static final String PREFERENCE_NODE_PATHS = "paths";

    /**
     * The name of the extension point that is used to read available database drivers.
     */
    private static final String EXTENSION_POINT_ID = "org.knime.database.Driver";

    /**
     * The name of the executable extension (the interface implementation that delivers driver information).
     */
    private static final String EXTENSION_POINT_ATTRIBUTE = "locator";

    private static final int INITIAL_EXTENSION_DRIVER_MAP_CAPACITY = 8;

    private static final DBDriverRegistry INSTANCE = new DBDriverRegistry(false);

    /**
     * Eclipse preference key for the driver entries.
     */
    private static final String PREFERENCE_NODE_QUALIFIER_SUFFIX_DATABASE_DRIVERS = "/drivers";

    private static final String PREFERENCE_PATH_ADDITIONAL_ATTRIBUTES = "attributes/additional";

    private static final String PREFERENCE_PATH_RESERVED_ATTRIBUTES = "attributes/reserved";

    private volatile Map<String, Map<String, Serializable>> m_additionalDriverAttributeValues = emptyMap();

    private final Map<String, DBDriverWrapper> m_extensionDrivers;

    private volatile Map<String, Map<String, Set<String>>> m_reservedDriverAttributeEntryKeys;

    private volatile Map<String, Map<String, Set<String>>> m_lowerCaseReservedDriverAttributeEntryKeys;

    private volatile Map<String, DBDriverWrapper> m_userDrivers = emptyMap();

    private final Map<String, DeprecatedDriverInfo> m_missingDeprecatedDrivers;

    /**
     * Gets the driver node qualifier in the eclipse preferences.
     *
     * @return a non-{@code null} {@link String}.
     */
    public static String getDriversNodeQualifier() {
        final Bundle bundle = FrameworkUtil.getBundle(DBDriverRegistry.class);
        final String driverNodeQualifier =
            bundle.getSymbolicName().concat(PREFERENCE_NODE_QUALIFIER_SUFFIX_DATABASE_DRIVERS);
        return driverNodeQualifier;
    }

    /**
     * Gets the singleton {@link DBDriverRegistry} instance.
     *
     * @return the only {@link DBDriverRegistry} instance.
     */
    public static DBDriverRegistry getInstance() {
        return INSTANCE;
    }

    /**
     * Loads the locator of the driver with the specified identifier from an Eclipse preferences node.
     *
     * @param driverNode the Eclipse preferences node of the driver.
     * @param origin the {@linkplain Origin origin} of the driver.
     * @return a {@link UserDriverLocator} object or {@code null} if the node does not locate a driver class.
     * @throws IllegalArgumentException if {@code origin} is not either {@link Origin#USER USER} or
     *             {@link Origin#USER_DEFAULT USER_DEFAULT}.
     * @throws NullPointerException if {@code driverNode} or {@code origin} is {@code null}.
     */
    public static UserDriverLocator loadDriverLocatorFromPreferences(final Preferences driverNode,
        final Origin origin) {
        final String id = requireNonNull(driverNode, "driverNode").name();
        final String driverClass = driverNode.get(PREFERENCE_KEY_DRIVER_CLASS, null);
        if (driverClass == null) {
            return null;
        }
        final String dbTypeId = StringUtils.stripToEmpty(driverNode.get(PREFERENCE_KEY_DATABASE_TYPE, ""));
        final DBType dbType = dbTypeId.isEmpty() ? DBType.DEFAULT
            : DBTypeRegistry.getInstance().getRegisteredOrUnregisteredDBType(dbTypeId);
        Map<Integer, String> paths = null;
        try {
            if (driverNode.nodeExists(PREFERENCE_NODE_PATHS)) {
                final Preferences driverPathsNode = driverNode.node(PREFERENCE_NODE_PATHS);
                final String[] keys = driverPathsNode.keys();
                if (keys.length > 0) {
                    paths = new TreeMap<>();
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
                }
            }
        } catch (final BackingStoreException exception) {
            LOGGER.error("Database driver paths for driver \"" + id + "\" could not be loaded.", exception);
        }
        final UserDriverLocator locator = new UserDriverLocator(id, driverNode.get(PREFERENCE_KEY_NAME, id),
            paths == null ? emptySet() : paths.values(), driverNode.get(PREFERENCE_KEY_DRIVER_CLASS, ""), dbType,
            driverNode.get(PREFERENCE_KEY_DESCRIPTION, ""), driverNode.get(PREFERENCE_KEY_URL_TEMPLATE, ""),
            driverNode.get(PREFERENCE_KEY_VERSION, ""), origin);
        return locator;
    }

    /**
     * Allows isolated testing of the user driver lookup logics.
     *
     * @return a {@link DBDriverRegistry} without any drivers registered.
     */
    static DBDriverRegistry getEmptyInstance() {
        return new DBDriverRegistry(true);
    }

    private static Map<String, Map<String, Serializable>> collectAdditionalDriverAttributeValues() {
        final Map<String, Map<String, Serializable>> driverAttributeValues = new HashMap<>();
        final String driversNodeQualifier = getDriversNodeQualifier();
        collectAdditionalDriverAttributeValues(DefaultScope.INSTANCE.getNode(driversNodeQualifier),
            driverAttributeValues);
        // Instance driver preferences either remove or replace all the default additional attribute values.
        // Drivers not defined in the instance scope keep their additional attribute values from the default scope.
        collectAdditionalDriverAttributeValues(InstanceScope.INSTANCE.getNode(driversNodeQualifier),
            driverAttributeValues);
        return driverAttributeValues.isEmpty() ? emptyMap() : unmodifiableMap(driverAttributeValues);
    }

    private static void collectAdditionalDriverAttributeValues(final Preferences driversNode,
        final Map<String, Map<String, Serializable>> driverAttributeValues) {
        if (driversNode != null) {
            try {
                for (final String driverId : driversNode.childrenNames()) {
                    final Preferences driverNode = driversNode.node(driverId);
                    boolean remove = !driverNode.nodeExists(PREFERENCE_PATH_ADDITIONAL_ATTRIBUTES);
                    if (!remove) {
                        final Map<String, Serializable> attributeValues =
                            Attributes.loadAttributeValues(driverNode.node(PREFERENCE_PATH_ADDITIONAL_ATTRIBUTES));
                        remove = attributeValues.isEmpty();
                        if (!remove) {
                            driverAttributeValues.put(driverId, attributeValues);
                        }
                    }
                    if (remove) {
                        driverAttributeValues.remove(driverId);
                    }
                }
            } catch (final BackingStoreException exception) {
                LOGGER.error(exception.getMessage(), exception);
            }
        }
    }

    private static Map<String, Map<String, Set<String>>> collectReservedDriverAttributeEntryKeys() {
        final Map<String, Map<String, Set<String>>> driverAttributeEntryKeys = new HashMap<>();
        final String driversNodeQualifier = getDriversNodeQualifier();
        collectReservedDriverAttributeEntryKeys(DefaultScope.INSTANCE.getNode(driversNodeQualifier),
            driverAttributeEntryKeys);
        // Instance driver preferences can only add reserved keys.
        collectReservedDriverAttributeEntryKeys(InstanceScope.INSTANCE.getNode(driversNodeQualifier),
            driverAttributeEntryKeys);
        return driverAttributeEntryKeys.isEmpty() ? emptyMap() : unmodifiableMap(driverAttributeEntryKeys);
    }

    private static void collectReservedDriverAttributeEntryKeys(final Preferences driversNode,
        final Map<String, Map<String, Set<String>>> driverAttributeEntryKeys) {
        if (driversNode != null) {
            try {
                for (final String driverId : driversNode.childrenNames()) {
                    final Preferences driverNode = driversNode.node(driverId);
                    if (!driverNode.nodeExists(PREFERENCE_PATH_RESERVED_ATTRIBUTES)) {
                        continue;
                    }
                    final Map<String, Set<String>> attributeEntryKeys =
                        Attributes.loadAttributeEntryKeys(driverNode.node(PREFERENCE_PATH_RESERVED_ATTRIBUTES));
                    if (!attributeEntryKeys.isEmpty()) {
                        driverAttributeEntryKeys.merge(driverId, attributeEntryKeys,
                            DBDriverRegistry::mergeAttributeEntryKeys);
                    }
                }
            } catch (final BackingStoreException exception) {
                LOGGER.error(exception.getMessage(), exception);
            }
        }
    }

    private static Collection<DBDriverLocator> collectUserDriverLocators() {
        final Collection<DBDriverLocator> locators = new LinkedList<>();
        final Set<String> driverIds = new HashSet<>();
        final String driversNodeQualifier = getDriversNodeQualifier();
        collectUserDriverLocators(InstanceScope.INSTANCE.getNode(driversNodeQualifier), Origin.USER, locators,
            driverIds);
        collectUserDriverLocators(DefaultScope.INSTANCE.getNode(driversNodeQualifier), Origin.USER_DEFAULT, locators,
            driverIds);
        return locators;
    }

    private static void collectUserDriverLocators(final Preferences driversNode, final Origin origin,
        final Collection<DBDriverLocator> locators, final Set<String> driverIds) {
        if (driversNode != null) {
            try {
                for (final String driverId : driversNode.childrenNames()) {
                    if (!driverIds.contains(driverId)) {
                        final DBDriverLocator locator =
                            loadDriverLocatorFromPreferences(driversNode.node(driverId), origin);
                        if (locator != null) {
                            driverIds.add(driverId);
                            locators.add(locator);
                        }
                    }
                }
            } catch (final BackingStoreException exception) {
                LOGGER.error(exception.getMessage(), exception);
            }
        }
    }

    private static Driver createDriver(final String driverClassName, final ClassLoader classLoader) throws Throwable {
        @SuppressWarnings("unchecked")
        final Class<? extends Driver> driverClass = (Class<? extends Driver>)classLoader.loadClass(driverClassName);
        return driverClass.getDeclaredConstructor().newInstance();
    }

    @SuppressWarnings("resource") // The class loader is retained if the result is not null because it'll be used later.
    private static DBDriverWrapper createDriverWrapper(final DBDriverLocator locator,
        final IConfigurationElement configuration) throws Throwable {
        try {
            final List<Path> driverFiles;
            final URLClassLoader classLoader;
            if (configuration != null) {
                final Bundle bundle =
                    Platform.getBundle(configuration.getDeclaringExtension().getNamespaceIdentifier());
                final URL[] urls = createURLs(locator.getDriverPaths(), configuration);
                if (urls.length == 0) {
                    LOGGER.debug("No valid file urls found for extension driver (" + locator.getDriverId() + ") \""
                        + locator.getDriverName() + "\". Loading driver with class loader of bundle "
                        + bundle.getSymbolicName() + ".");
                }
                classLoader = new DriverClassLoader(bundle.adapt(BundleWiring.class).getClassLoader(), urls);
                driverFiles = createPaths(urls);
            } else {
                driverFiles = createPaths(locator.getDriverPaths());
                final URL[] urls = createURLs(driverFiles);
                if (urls.length == 0) {
                    LOGGER.warn("No valid file urls found for user driver (" + locator.getDriverId() + ") \""
                        + locator.getDriverName() + "\".");
                }
                classLoader = new DriverClassLoader(urls);
            }
            try {
                final Driver driver = createDriver(locator.getDriverClassName(), classLoader);
                final DBDriverWrapper wrapper = new DBDriverWrapper(locator, driverFiles, driver);
                return wrapper;
            } catch (final Throwable throwable) {
                // Something went wrong, the class loader is no longer needed.
                classLoader.close();
                throw throwable;
            }
        } catch (final Throwable throwable) {
            LOGGER.error("Database driver wrapper creation failed for driver (" + locator.getDriverId() + ") \""
                + locator.getDriverName() + "\".");
            throw throwable;
        }
    }

    private static List<Path> createPaths(final Collection<String> origins) throws MalformedURLException {
        if (origins == null || origins.isEmpty()) {
            return emptyList();
        }
        final List<Path> paths = new ArrayList<>();
        for (final String origin : origins) {
            if (origin != null) {
                final Path originPath = Paths.get(origin);
                if (Files.isDirectory(originPath, LinkOption.NOFOLLOW_LINKS)) {
                    try (DirectoryStream<Path> stream = Files.newDirectoryStream(originPath)) {
                        for (final Path path : stream) {
                            if (ArchivePaths.isJarOrZipFilePath(path, LinkOption.NOFOLLOW_LINKS)) {
                                paths.add(path);
                            }
                        }
                    } catch (final IOException exception) {
                        LOGGER.error(exception.getMessage(), exception);
                    }
                    //add the directory also to the class path to include native libraries
                    paths.add(originPath);
                } else if (ArchivePaths.isJarOrZipFilePath(originPath, LinkOption.NOFOLLOW_LINKS)) {
                    paths.add(originPath);
                } else {
                    LOGGER.info("The following driver path is ignored: " + originPath);
                }
            }
        }
        return paths.isEmpty() ? emptyList() : unmodifiableList(paths);
    }

    private static List<Path> createPaths(final URL[] urls) throws IOException, URISyntaxException {
        if (urls == null || urls.length == 0) {
            return emptyList();
        }
        final List<Path> paths = new ArrayList<>(urls.length);
        for (final URL url : urls) {
            // Use resolve() instead of toFileURL(): for exploded bundles, resolve() returns the actual
            // file:// URL directly without any filesystem extraction. toFileURL() would extract
            // JAR-embedded resources to /tmp/jar_cache*.tmp files, which keeps those fds open and
            // blocks CRaC checkpointing with the warp engine (see AP-25900).
            URL fileUrl = resolve(url);
            if (!"file".equals(fileUrl.getProtocol())) {
                LOGGER.errorWithFormat("""
                        Driver resource "%s" resolved to "%s" (not a file:// URL). The contributing bundle is still \
                        packaged as a JAR rather than an exploded directory. Falling back to JAR extraction, which \
                        creates temporary files and may block CRaC checkpointing. Ensure the bundle declares \
                        'Eclipse-BundleShape: dir' in its MANIFEST.MF (see AP-25900).""", url, fileUrl);
                fileUrl = toFileURL(url);
            }
            LOGGER.debugWithFormat("Driver file URL: \"%s\"", fileUrl);
            String urlFile = fileUrl.getFile();
            if (urlFile.startsWith("//")) {
                urlFile = "//".concat(urlFile);
            }
            final URI fileUri = new URI(fileUrl.getProtocol(), null, urlFile, null);
            LOGGER.debugWithFormat("Encoded driver file URI: \"%s\"", fileUri);
            paths.add(Paths.get(fileUri));
        }
        assert !paths.isEmpty();
        return unmodifiableList(paths);
    }

    private static URL[] createURLs(final Collection<String> paths, final IConfigurationElement configuration) {
        final Bundle bundle = Platform.getBundle(configuration.getDeclaringExtension().getNamespaceIdentifier());
        return paths == null || paths.isEmpty() ? EMPTY_URL_ARRAY : paths.stream()
            .map(path -> find(bundle, new org.eclipse.core.runtime.Path(path), null))
            // FileLocator.find() returns a bundleentry:// URL even when the bundle is deployed as an
            // exploded directory. Try to resolve it to a file:// URL eagerly so the DriverClassLoader
            // receives real filesystem URLs and avoids any implicit JAR extraction by the OSGi runtime.
            .map(url -> {
                if (url == null) {
                    return url;
                }
                try {
                    final URL resolved = resolve(url);
                    if ("file".equals(resolved.getProtocol())) {
                        return resolved;
                    }
                } catch (final IOException e) {
                    LOGGER.debugWithFormat("Could not resolve bundle URL \"%s\" to a file:// URL: %s", url,
                        e.getMessage());
                }
                return url;
            })
            .toArray(URL[]::new);
    }

    private static URL[] createURLs(final List<Path> paths) throws MalformedURLException {
        if (paths.isEmpty()) {
            return EMPTY_URL_ARRAY;
        }
        final int size = paths.size();
        final URL[] urls = new URL[size];
        for (int i = 0; i < size; i++) {
            final Path path = paths.get(i);
            urls[i] = path.toUri().toURL();
        }
        return urls;
    }

    private static Map<String, DBDriverWrapper> loadExtensionDrivers() {
        LOGGER.debug("Register built-in drivers");
        final Map<String, DBDriverWrapper> extensionDrivers = new HashMap<>(INITIAL_EXTENSION_DRIVER_MAP_CAPACITY);
        ExtensionPoints.loadExecutableExtensions(EXTENSION_POINT_ID, EXTENSION_POINT_ATTRIBUTE, DBDriverLocator.class,
            (locator, configuration) -> {
                LOGGER.debug("Register built-in driver: " + locator.toString());
                final String driverId = locator.getDriverId();
                final String extensionNamespace = configuration.getDeclaringExtension().getNamespaceIdentifier();
                if (isBlank(driverId)) {
                    LOGGER.errorWithFormat("Built-in driver with blank ID (%s) cannot be registered. Extension: %s",
                        driverId, extensionNamespace);
                    return;
                }
                try {
                    LOGGER.debug("Registering database driver for extension " + extensionNamespace + ": " + "("
                        + driverId + ") \"" + locator.getDriverName() + "\"");
                    final DBDriverWrapper wrapper = createDriverWrapper(locator, configuration);
                    assert driverId.equals(wrapper.getDriverDefinition().getId());
                    if (extensionDrivers.putIfAbsent(driverId, wrapper) != null) {
                        LOGGER.errorWithFormat(
                            "Duplicate built-in database driver with the ID %s."
                                + " The driver %s is not registered. Extension: %s",
                            driverId, wrapper, extensionNamespace);
                    }
                    LOGGER.debug("Successfull registered database driver for extension " + extensionNamespace + ": "
                        + wrapper.toString());
                } catch (final Throwable throwable) {
                    LOGGER.error("Failed to load built-in database driver (" + driverId + ") \""
                        + locator.getDriverName() + "\" from extension " + extensionNamespace + '.', throwable);
                }
            });
        LOGGER.debug("Built-in drivers registered");
        return extensionDrivers.isEmpty() ? emptyMap() : unmodifiableMap(extensionDrivers);
    }

    private static Map<String, Set<String>> mergeAttributeEntryKeys(
        final Map<String, Set<String>> existingAttributeEntryKeys,
        final Map<String, Set<String>> additionalAttributeEntryKeys) {
        additionalAttributeEntryKeys.forEach((attributeId, entryKeys) -> existingAttributeEntryKeys.merge(attributeId,
            entryKeys, (existingEntryKeys, additionalEntryKeys) -> {
                final Set<String> mergedSet = new HashSet<>(existingEntryKeys);
                mergedSet.addAll(additionalEntryKeys);
                return mergedSet;
            }));
        return existingAttributeEntryKeys;
    }

    /**
     * Constructs a new {@link DBDriverRegistry}.
     *
     * @param empty the indicator of the instance being created for testing purposes and not to load drivers from
     *            extensions.
     */
    private DBDriverRegistry(final boolean empty) {
        if (empty) {
            m_extensionDrivers = emptyMap();
        } else {
            m_extensionDrivers = loadExtensionDrivers();
            registerUserDrivers();
        }
        //call last since it check if a deprecated driver is present and only adds it to the map if it is missing
        m_missingDeprecatedDrivers = loadMissingDeprecatedDrivers();
    }

    private Map<String, DeprecatedDriverInfo> loadMissingDeprecatedDrivers() {
        final Map<String, DeprecatedDriverInfo> map = new HashMap<>();
        for (DeprecatedDriverInfo driver : DEPRECATED_DRIVERS) {
            //add the deprecated driver info only if the driver is not available
            if (getDriver(driver.id()).isEmpty()) {
                map.put(driver.id(), driver);
            }
        }
        return map;
    }

    /**
     * Gets the <em>additional</em> attribute values for the driver with the provided id.
     *
     * @param id the ID of the driver.
     * @return the <em>additional</em> attribute values or {@linkplain Optional#empty() empty}.
     */
    public Optional<Map<String, Serializable>> getAdditionalDriverAttributeValues(final String id) {
        return Optional.ofNullable(m_additionalDriverAttributeValues.get(id));
    }

    /**
     * Gets the registered driver with the provided id.
     *
     * @param id the ID of the registered driver.
     * @return the registered {@link DBDriverWrapper} instance or {@linkplain Optional#isPresent() none} if not found.
     */
    public Optional<DBDriverWrapper> getDriver(final String id) {
        DBDriverWrapper driverWrapper = m_extensionDrivers.get(id);
        if (driverWrapper == null) {
            driverWrapper = m_userDrivers.get(id);
        }
        return Optional.ofNullable(driverWrapper);
    }


    /**
     * Gets the deprecated driver information for the provided id. This method can be used if the
     * {@link #getDriver(String)} method does not return a driver to check if it is a build in driver that is
     * deprecated and thus moved to a deprecated driver feature that needs to be installed separately.
     *
     * @param id the ID of the registered driver.
     * @return the{@link DeprecatedDriverInfo} instance or {@linkplain Optional#isPresent() none} if not found.
     * @since 5.4
     */
    public Optional<DeprecatedDriverInfo> getMissingDeprecatedDriverInfo(final String id) {
        return Optional.ofNullable(m_missingDeprecatedDrivers.get(id));
    }

    /**
     * Gets all the available drivers for the given database type.
     *
     * @param type the database type to get the drivers for.
     * @return the list of {@link DBDriverWrapper} objects compatible with the given database type.
     */
    public List<DBDriverWrapper> getDrivers(final DBType type) {
        return unmodifiableList(getSortedUniqueDrivers(type));
    }

    /**
     * Gets the IDs of the registered extension drivers.
     *
     * @return the set of registered extension driver identifiers.
     */
    public Set<String> getExtensionDriverIds() {
        return m_extensionDrivers.keySet();
    }

    /**
     * Gets the names of the registered extension drivers.
     *
     * @return the set of registered extension driver names.
     */
    public Set<String> getExtensionDriverNames() {
        final Map<String, DBDriverWrapper> extensionDrivers = m_extensionDrivers;
        if (extensionDrivers.isEmpty()) {
            return emptySet();
        }
        final Set<String> names = new HashSet<>(extensionDrivers.size());
        for (final DBDriverWrapper driver : extensionDrivers.values()) {
            names.add(driver.getDriverDefinition().getName());
        }
        return names.isEmpty() ? emptySet() : unmodifiableSet(names);
    }

    /**
     * Gets the latest (according to semantic version) driver available for the given database type.
     *
     * @param type the database type to get the latest driver for.
     * @return the {@link DBDriverWrapper} with the highest version that is compatible with the given database type.
     */
    public DBDriverWrapper getLatestDriver(final DBType type) {
        final List<DBDriverWrapper> drivers = getSortedUniqueDrivers(type);
        if (drivers.isEmpty()) {
            LOGGER.info("Could not find any driver for DBType: " + type);
            return null;
        }
        return drivers.get(0);
    }

    /**
     * Gets the <em>reserved</em> attribute entry keys, converted to lower case using the {@linkplain Locale#ENGLISH
     * English locale}, for the driver with the provided id.
     *
     * @param id the ID of the driver.
     * @return the lower case <em>reserved</em> attribute entry keys or an {@linkplain Map#isEmpty() empty} map.
     */
    public Map<String, Set<String>> getLowerCaseReservedDriverAttributeEntryKeys(final String id) {
        final Map<String, Set<String>> attributeEntryKeys = m_lowerCaseReservedDriverAttributeEntryKeys.get(id);
        return attributeEntryKeys == null ? emptyMap() : attributeEntryKeys;
    }

    /**
     * Gets the <em>reserved</em> attribute entry keys for the driver with the provided id.
     *
     * @param id the ID of the driver.
     * @return the <em>reserved</em> attribute entry keys or an {@linkplain Map#isEmpty() empty} map.
     */
    public Map<String, Set<String>> getReservedDriverAttributeEntryKeys(final String id) {
        final Map<String, Set<String>> attributeEntryKeys = m_reservedDriverAttributeEntryKeys.get(id);
        return attributeEntryKeys == null ? emptyMap() : attributeEntryKeys;
    }

    /**
     * Registers the database drivers from the Eclipse preferences.
     * <p>
     * <strong>IMPORTANT!</strong> The earlier registered drivers are removed.
     * </p>
     */
    public void registerUserDrivers() {
        registerUserDrivers(collectUserDriverLocators());
        setAdditionalDriverAttributeValues(collectAdditionalDriverAttributeValues());
        setReservedDriverAttributeEntryKeys(collectReservedDriverAttributeEntryKeys());
    }

    /**
     * Registers the database drivers the {@link DBDriverLocator} instances describe.
     * <p>
     * <strong>IMPORTANT!</strong> The drivers programmatically registered earlier are removed.
     * </p>
     *
     * @param locators the {@link DBDriverLocator} objects to register.
     */
    public void registerUserDrivers(final Collection<DBDriverLocator> locators) {
        LOGGER.debug("Register user drivers");
        requireNonNull(locators, "locators");
        final Map<String, DBDriverWrapper> userDrivers = new HashMap<>(locators.size());
        final Set<String> extensionDriverIds = m_extensionDrivers.keySet();
        for (final DBDriverLocator locator : locators) {
            LOGGER.debug("Register user driver: " + locator.toString());
            final String driverId = locator.getDriverId();
            if (isBlank(driverId)) {
                LOGGER.errorWithFormat("User driver with blank ID (%s) cannot be registered.", driverId);
                continue;
            }
            if (extensionDriverIds.contains(driverId)) {
                LOGGER.errorWithFormat("The user database driver with the ID %s is not registered because a built-in"
                    + " driver with the same ID has already been registered.", driverId);
                continue;
            }
            try {
                LOGGER.debug("Registering user database driver (" + driverId + ") \"" + locator.getDriverName() + "\"");
                final DBDriverWrapper wrapper = createDriverWrapper(locator, null);
                assert driverId.equals(wrapper.getDriverDefinition().getId());
                final DBDriverWrapper old = userDrivers.putIfAbsent(driverId, wrapper);
                if (old != null) {
                    LOGGER.errorWithFormat(
                        "Duplicate user database driver with the ID %s."
                            + " The driver %s is not registered. The already registered driver: %s",
                        driverId, wrapper, old);
                } else {
                    LOGGER.debug("Successfully registered the user database driver: " + wrapper.toString());
                }
            } catch (Throwable throwable) {
                LOGGER.error("Failed to register driver (" + driverId + ") \"" + locator.getDriverName() + "\".",
                    throwable);
            }
        }
        LOGGER.debug("User drivers registered");
        setUserDrivers(userDrivers);
    }

    /**
     * Sets the user drivers, completely replacing the earlier ones. Visible within the package for testing purposes.
     *
     * @param userDrivers the driver {@linkplain DBDriverDefinition definition} to {@linkplain DBDriverWrapper wrapper}
     *            mapping to set.
     */
    void setUserDrivers(final Map<String, DBDriverWrapper> userDrivers) {
        m_userDrivers = requireNonNull(userDrivers, "userDrivers");
    }

    /**
     * The order of the driver is from most recent driver that should be used by default to the oldest
     * potentially deprecated driver.
     *
     * @param type the {@link DBType} to retrieve the drivers for
     * @return the drivers for the given DB type ordered from most recent driver to oldest driver
     */
    private List<DBDriverWrapper> getSortedUniqueDrivers(final DBType type) {
        requireNonNull(type, "type");
        final Set<String> driverIds = new HashSet<>();
        final Map<DBDriverDefinition, DBDriverWrapper> sortedMap = new TreeMap<>();
        final Consumer<DBDriverWrapper> consumer = DBType.DEFAULT.equals(type) ? wrapper -> {
            final DBDriverDefinition definition = wrapper.getDriverDefinition();
            final String id = definition.getId();
            if (!driverIds.contains(id)) {
                sortedMap.put(definition, wrapper);
                driverIds.add(id);
            }
        } : wrapper -> {
            final DBDriverDefinition definition = wrapper.getDriverDefinition();
            if (type.equals(definition.getDBType())) {
                final String id = definition.getId();
                if (!driverIds.contains(id)) {
                    sortedMap.put(definition, wrapper);
                    driverIds.add(id);
                }
            }
        };
        m_extensionDrivers.values().forEach(consumer);
        m_userDrivers.values().forEach(consumer);
        return new ArrayList<>(sortedMap.values());
    }

    private void setAdditionalDriverAttributeValues(final Map<String, Map<String, Serializable>> attributeValues) {
        m_additionalDriverAttributeValues = requireNonNull(attributeValues, "attributeValues");
        LOGGER.debugWithFormat("Additional driver attributes:%s", m_additionalDriverAttributeValues);
    }

    private void
        setReservedDriverAttributeEntryKeys(final Map<String, Map<String, Set<String>>> driverAttributeEntryKeys) {
        m_reservedDriverAttributeEntryKeys = requireNonNull(driverAttributeEntryKeys, "driverAttributeEntryKeys");
        if (driverAttributeEntryKeys.isEmpty()) {
            m_lowerCaseReservedDriverAttributeEntryKeys = emptyMap();
        } else {
            final Map<String, Map<String, Set<String>>> lowerCaseDriverAttributeEntryKeys =
                new HashMap<>(driverAttributeEntryKeys.size());
            driverAttributeEntryKeys.forEach((driverId, attributeEntryKeys) -> {
                final Map<String, Set<String>> lowerCaseAttributeEntryKeys = new HashMap<>(attributeEntryKeys.size());
                attributeEntryKeys.forEach((attributeId, entryKeys) -> {
                    final Set<String> lowerCaseEntryKeys = new HashSet<>(entryKeys.size());
                    for (final String entryKey : entryKeys) {
                        lowerCaseEntryKeys.add(entryKey == null ? null : entryKey.toLowerCase(ENGLISH));
                    }
                    lowerCaseAttributeEntryKeys.put(attributeId, unmodifiableSet(lowerCaseEntryKeys));
                });
                lowerCaseDriverAttributeEntryKeys.put(driverId, unmodifiableMap(lowerCaseAttributeEntryKeys));
            });
            m_lowerCaseReservedDriverAttributeEntryKeys = unmodifiableMap(lowerCaseDriverAttributeEntryKeys);
        }
        LOGGER.debugWithFormat("Reserved driver attributes:%s", m_reservedDriverAttributeEntryKeys);
    }
}
