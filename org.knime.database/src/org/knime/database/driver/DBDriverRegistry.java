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
import java.io.Serializable;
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
import java.util.NavigableSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Predicate;

import org.apache.commons.lang3.StringUtils;
import org.eclipse.core.runtime.FileLocator;
import org.eclipse.core.runtime.IConfigurationElement;
import org.eclipse.core.runtime.Platform;
import org.eclipse.core.runtime.preferences.InstanceScope;
import org.knime.core.node.NodeLogger;
import org.knime.database.DBType;
import org.knime.database.DBTypeRegistry;
import org.knime.database.attribute.Attributes;
import org.knime.database.driver.DBDriverDefinition.Field;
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
    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBDriverRegistry.class);

    private static final URL[] EMPTY_URL_ARRAY = new URL[0];

    /**
     * Eclipse preference key for the driver database type field.
     */
    public static final String PREFERENCE_KEY_DATABASE_TYPE = "database_type";

    /**
     * Eclipse preference key for the driver name field.
     */
    public static final String PREFERENCE_KEY_NAME = "name";

    /**
     * Eclipse preference key for the driver description field.
     */
    public static final String PREFERENCE_KEY_DESCRIPTION = "description";

    /**
     * Eclipse preference key for the driver class field.
     */
    public static final String PREFERENCE_KEY_DRIVER_CLASS = "driver_class";

    /**
     * Eclipse preference key for the driver URL template field.
     */
    public static final String PREFERENCE_KEY_URL_TEMPLATE = "url_template";

    /**
     * Eclipse preference key for the driver version field.
     */
    public static final String PREFERENCE_KEY_VERSION = "version";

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

    private volatile Map<String, Map<String, Serializable>> m_additionalDriverAttributeValues = Collections.emptyMap();

    // FIXME: Add lazy behavior? The driver class lookup may take a while.
    private final Map<DBDriverDefinition, DBDriverWrapper> m_extensionDrivers;

    private volatile Map<String, Map<String, Set<String>>> m_reservedDriverAttributeEntryKeys;

    private volatile Map<DBDriverDefinition, DBDriverWrapper> m_userDrivers = Collections.emptyMap();

    /**
     * @return the driver node qualifier in the eclipse preferences
     */
    public static String getDriversNodeQualifier() {
        final Bundle bundle = FrameworkUtil.getBundle(DBDriverRegistry.class);
        final String driverNodeQualifier =
            bundle.getSymbolicName().concat(PREFERENCE_NODE_QUALIFIER_SUFFIX_DATABASE_DRIVERS);
        return driverNodeQualifier;
    }

    /**
     * Use this function to get the single instance of the {@link DBDriverRegistry}
     *
     * @return the single instance available
     */
    public static DBDriverRegistry getInstance() {
        return INSTANCE;
    }

    /**
     * Loads the locator of the driver with the specified identifier from an Eclipse preferences node.
     *
     * @param driverNode the Eclipse preferences node of the driver.
     * @return a {@link MutableDriverLocator} object or {@code null} the node does not locate a driver class.
     */
    public static MutableDriverLocator loadDriverLocatorFromPreferences(final Preferences driverNode) {
        final String id = driverNode.name();
        final String driverClass = driverNode.get(PREFERENCE_KEY_DRIVER_CLASS, null);
        if (driverClass == null) {
            return null;
        }
        final String dbTypeId = StringUtils.stripToEmpty(driverNode.get(PREFERENCE_KEY_DATABASE_TYPE, ""));
        final DBType dbType = dbTypeId.isEmpty() ? DBType.DEFAULT
            : DBTypeRegistry.getInstance().getRegisteredOrUnregisteredDBType(dbTypeId);
        final MutableDriverLocator locator = new MutableDriverLocator(id, id,
            driverNode.get(PREFERENCE_KEY_DRIVER_CLASS, ""), dbType, driverNode.get(PREFERENCE_KEY_DESCRIPTION, ""),
            driverNode.get(PREFERENCE_KEY_URL_TEMPLATE, ""), driverNode.get(PREFERENCE_KEY_VERSION, ""));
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
            LOGGER.error("Database driver paths for driver \"" + id + "\" could not be loaded.", exception);
        }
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
        final Map<String, Map<String, Serializable>> result = new HashMap<>();
        final Preferences driversNode = InstanceScope.INSTANCE.getNode(getDriversNodeQualifier());
        if (driversNode != null) {
            try {
                for (final String driverId : driversNode.childrenNames()) {
                    final Preferences driverNode = driversNode.node(driverId);
                    if (!driverNode.nodeExists(PREFERENCE_PATH_ADDITIONAL_ATTRIBUTES)) {
                        continue;
                    }
                    final Map<String, Serializable> attributeValues =
                        Attributes.loadAttributeValues(driverNode.node(PREFERENCE_PATH_ADDITIONAL_ATTRIBUTES));
                    if (!attributeValues.isEmpty()) {
                        result.put(driverId, attributeValues);
                    }
                }
            } catch (final BackingStoreException exception) {
                LOGGER.error(exception.getMessage(), exception);
            }
        }
        return result.isEmpty() ? Collections.emptyMap() : result;
    }

    private static Map<String, Map<String, Set<String>>> collectReservedDriverAttributeEntryKeys() {
        final Map<String, Map<String, Set<String>>> result = new HashMap<>();
        final Preferences driversNode = InstanceScope.INSTANCE.getNode(getDriversNodeQualifier());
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
                        result.put(driverId, attributeEntryKeys);
                    }
                }
            } catch (final BackingStoreException exception) {
                LOGGER.error(exception.getMessage(), exception);
            }
        }
        return result.isEmpty() ? Collections.emptyMap() : result;
    }

    private static Collection<DBDriverLocator> collectUserDriverLocators() {
        Collection<DBDriverLocator> result = Collections.emptyList();
        final Preferences driversNode = InstanceScope.INSTANCE.getNode(getDriversNodeQualifier());
        if (driversNode != null) {
            try {
                final String[] childrenNames = driversNode.childrenNames();
                if (childrenNames.length > 0) {
                    result = new ArrayList<>(childrenNames.length);
                }
                for (final String driverId : childrenNames) {
                    final DBDriverLocator locator = loadDriverLocatorFromPreferences(driversNode.node(driverId));
                    if (locator != null) {
                        result.add(locator);
                    }
                }
            } catch (final BackingStoreException exception) {
                LOGGER.error(exception.getMessage(), exception);
            }
        }
        return result;
    }

    @SuppressWarnings("resource") // The class loader is retained if the result is not null because it'll be used later.
    private static DBDriverWrapper createDriverWrapper(final DBDriverLocator locator,
        final IConfigurationElement configuration)
        throws ClassNotFoundException, IllegalAccessException, InstantiationException, IOException {
        final Origin origin;
        final URLClassLoader classLoader;
        if (configuration != null) {
            origin = Origin.EXTENSION;
            final Bundle bundle = Platform.getBundle(configuration.getDeclaringExtension().getNamespaceIdentifier());
            final URL[] urls = createURLs(locator.getDriverFiles(), configuration);
            if (urls == null || urls.length == 0) {
                LOGGER.debug("No valid file urls found for extension driver ("
                        + locator.getDriverId() + ") \"" + locator.getDriverName() + "\".");
            }
            classLoader = URLClassLoader.newInstance(urls,
                bundle.adapt(BundleWiring.class).getClassLoader());
        } else {
            origin = Origin.USER;
            final URL[] urls = createURLs(locator.getDriverFiles());
            if (urls == null || urls.length == 0) {
                LOGGER.warn("No valid file urls found for user driver ("
                        + locator.getDriverId() + ") \"" + locator.getDriverName() + "\".");
            }
            classLoader = URLClassLoader.newInstance(urls);
        }
        try {
            final Driver driver = createDriver(locator.getDriverClassName(), classLoader);
            final DBDriverWrapper wrapper = new DBDriverWrapper(locator, driver, origin);
            return wrapper;
        } catch (final Throwable throwable) {
            LOGGER.error("Database driver wrapper creation failed for driver ("
                    + locator.getDriverId() + ") \"" + locator.getDriverName() + "\".");
            // Something went wrong, the class loader is no longer needed.
            classLoader.close();
            throw throwable;
        }
    }

    private static Driver createDriver(final String driverClassName, final ClassLoader classLoader)
        throws ClassNotFoundException, IllegalAccessException, InstantiationException {
        @SuppressWarnings("unchecked")
        final Class<? extends Driver> driverClass = (Class<? extends Driver>)classLoader.loadClass(driverClassName);
        return driverClass.newInstance();
    }

    private static URL[] createURLs(final String[] origins) throws MalformedURLException {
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
                } else {
                    LOGGER.info("The following driver path is ignored: " + originPath);
                }
            }
        }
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

    private static URL[] createURLs(final String[] paths, final IConfigurationElement configuration) {
        final Bundle bundle = Platform.getBundle(configuration.getDeclaringExtension().getNamespaceIdentifier());
        return paths == null || paths.length == 0 ? EMPTY_URL_ARRAY : Arrays.stream(paths)
            .map(path -> FileLocator.find(bundle, new org.eclipse.core.runtime.Path(path), null)).toArray(URL[]::new);
    }

    private static Optional<Map.Entry<DBDriverDefinition, DBDriverWrapper>>
        getDriver(final Map<DBDriverDefinition, DBDriverWrapper> map, final String id) {
        return map.entrySet().stream().filter(entry -> id.equals(entry.getKey().getId())).findFirst();
    }

    private static Map<DBDriverDefinition, DBDriverWrapper> loadExtensionDrivers() {
        final Map<DBDriverDefinition, DBDriverWrapper> extensionDrivers =
            new HashMap<>(INITIAL_EXTENSION_DRIVER_MAP_CAPACITY);
        ExtensionPoints.loadExecutableExtensions(EXTENSION_POINT_ID, EXTENSION_POINT_ATTRIBUTE, DBDriverLocator.class,
            (locator, configuration) -> {
                try {
                    LOGGER.debug("Register new database driver for extension "
                            + configuration.getDeclaringExtension().getNamespaceIdentifier() + ": "
                            + "(" + locator.getDriverId() + ") \"" + locator.getDriverName() + "\"");
                    final DBDriverWrapper wrapper = createDriverWrapper(locator, configuration);
                    final DBDriverWrapper old = extensionDrivers.put(wrapper.getDriverDefinition(), wrapper);
                    if (old != null) {
                        LOGGER.info("Extension database driver replaced: " + old.toString());
                    }
                    LOGGER.debug("Successfull registered database driver for extension "
                        + configuration.getDeclaringExtension().getNamespaceIdentifier() + ": "
                        + wrapper.toString());
                } catch (final Throwable throwable) {
                    LOGGER.error("Failed to load database driver (" + locator.getDriverId() + ") \""
                        + locator.getDriverName() + "\" from extension "
                        + configuration.getDeclaringExtension().getNamespaceIdentifier() + '.', throwable);
                }
            });
        return extensionDrivers.isEmpty() ? Collections.emptyMap() : Collections.unmodifiableMap(extensionDrivers);
    }

    /**
     * Constructs a new {@link DBDriverRegistry}.
     *
     * @param empty the indicator of the instance being created for testing purposes and not to load drivers from
     *            extensions.
     */
    private DBDriverRegistry(final boolean empty) {
        if (empty) {
            m_extensionDrivers = Collections.emptyMap();
        } else {
            m_extensionDrivers = loadExtensionDrivers();
            registerUserDrivers();
        }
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
        Optional<Map.Entry<DBDriverDefinition, DBDriverWrapper>> entry = getDriver(m_userDrivers, id);
        if (!entry.isPresent()) {
            entry = getDriver(m_extensionDrivers, id);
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
                wrapper = getClosestVersion(definition);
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
            LOGGER.info("Could not find any driver for DBType: " + type);
            return null;
        }
        drivers.sort((first, second) -> second.getDriverDefinition().getVersion()
            .compareTo(first.getDriverDefinition().getVersion()));
        return drivers.get(0);
    }

    /**
     * Gets the <em>reserved</em> attribute entry keys for the driver with the provided id.
     *
     * @param id the ID of the driver.
     * @return the <em>reserved</em> attribute entry keys or an {@linkplain Map#isEmpty() empty} map.
     */
    public Map<String, Set<String>> getReservedDriverAttributeEntryKeys(final String id) {
        final Map<String, Set<String>> attributeEntryKeys = m_reservedDriverAttributeEntryKeys.get(id);
        return attributeEntryKeys == null ? Collections.emptyMap() : attributeEntryKeys;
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
        Objects.requireNonNull(locators, "locators");
        final Map<DBDriverDefinition, DBDriverWrapper> userDrivers = new HashMap<>(locators.size());
        for (final DBDriverLocator locator : locators) {
            try {
                LOGGER.debug("Register user database driver ("
                        + locator.getDriverId() + ") \"" + locator.getDriverName() + "\"");
                final DBDriverWrapper wrapper = createDriverWrapper(locator, null);
                final DBDriverWrapper old = userDrivers.put(wrapper.getDriverDefinition(), wrapper);
                if (old != null) {
                    LOGGER.info("User database driver replaced: " + old.toString());
                }
                LOGGER.debug("Successfull registered user database driver: " + wrapper.toString());
            } catch (Throwable throwable) {
                LOGGER.error(
                    "Failed to register driver (" + locator.getDriverId() + ") \"" + locator.getDriverName() + "\".",
                    throwable);
            }
        }
        setUserDrivers(userDrivers);
    }

    /**
     * Sets the user drivers, completely replacing the earlier ones. Visible within the package for testing purposes.
     *
     * @param userDrivers the driver {@linkplain DBDriverDefinition definition} to {@linkplain DBDriverWrapper wrapper}
     *            mapping to set.
     */
    void setUserDrivers(final Map<DBDriverDefinition, DBDriverWrapper> userDrivers) {
        m_userDrivers = Objects.requireNonNull(userDrivers, "userDrivers");
    }

    private <T extends Collection<DBDriverDefinition>> T addDefinitions(final T collection,
        final Predicate<? super DBDriverDefinition> predicate) {
        m_extensionDrivers.keySet().stream().filter(predicate).forEach(collection::add);
        // Replace or add.
        m_userDrivers.keySet().stream().filter(predicate).forEach(collection::add);
        return collection;
    }

    /**
     * Gets the {@link DBDriverWrapper} with the closest version definition to the argument's. The database type, driver
     * class, and driver definition ID must be the same. The closest lower version number is only chosen if there is no
     * higher. If no driver fulfilling these requirements is found then the search is attempted again so that only the
     * database type and driver class must be the same.
     * <p>
     * If no driver is found, but other drivers with the same ID are registered, then an error message that lists them
     * is logged.
     * </p>
     *
     * @param definition the {@link DBDriverDefinition} of the driver whose closest to find.
     * @return the found {@link DBDriverWrapper} or {@code null}.
     */
    private DBDriverWrapper getClosestVersion(final DBDriverDefinition definition) {
        Objects.requireNonNull(definition, "definition");
        final NavigableSet<DBDriverDefinition> filteredDefinitions =
            addDefinitions(new TreeSet<>(), d -> definition.equals(d, Field.DB_TYPE, Field.DRIVER_CLASS, Field.ID));
        if (filteredDefinitions.isEmpty()) {
            addDefinitions(filteredDefinitions, d -> definition.equals(d, Field.ID));
            if (!filteredDefinitions.isEmpty()) {
                LOGGER.errorWithFormat("Driver(s) of the same ID but different definition found: %s",
                    filteredDefinitions);
            }
            return getClosestVersionWithDifferentId(definition);
        }
        DBDriverDefinition found = filteredDefinitions.ceiling(definition);
        if (found == null) {
            found = filteredDefinitions.lower(definition);
        }
        LOGGER.warnWithFormat("Driver with closest (preferably higher) version to %s found: %s", definition, found);
        return getWrapper(found);
    }

    private DBDriverWrapper getClosestVersionWithDifferentId(final DBDriverDefinition definition) {
        Objects.requireNonNull(definition, "definition");
        final NavigableSet<DBDriverDefinition> filteredDefinitions =
            addDefinitions(new TreeSet<>(), d -> definition.equals(d, Field.DB_TYPE, Field.DRIVER_CLASS));
        if (filteredDefinitions.isEmpty()) {

            LOGGER.errorWithFormat(
                "No driver registered for the same database type and having the same driver class as %s found."
                    + " The available drivers: %s",
                definition, addDefinitions(new TreeSet<>(), d -> true));
            return null;
        }
        DBDriverDefinition found = filteredDefinitions.ceiling(definition);
        if (found == null) {
            found = filteredDefinitions.lower(definition);
        }
        LOGGER.warnWithFormat(
            definition.getVersion().equals(found.getVersion())
                ? "Driver with a different ID but the same definition as %s found: %s"
                : "Driver with a different ID and version but the same driver class as %s found: %s",
            definition, found);
        return getWrapper(found);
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

    private DBDriverWrapper getWrapper(final DBDriverDefinition definition) {
        final DBDriverWrapper wrapper =
            (definition.getOrigin() == Origin.EXTENSION ? m_extensionDrivers : m_userDrivers).get(definition);
        if (wrapper == null) {
            LOGGER.errorWithFormat("Driver is missing: %s", definition);
        }
        return wrapper;
    }

    private void setAdditionalDriverAttributeValues(final Map<String, Map<String, Serializable>> attributeValues) {
        m_additionalDriverAttributeValues = Objects.requireNonNull(attributeValues, "attributeValues");
        LOGGER.debugWithFormat("Additional driver attributes:%s", m_additionalDriverAttributeValues);
    }

    private void setReservedDriverAttributeEntryKeys(final Map<String, Map<String, Set<String>>> attributeEntryKeys) {
        m_reservedDriverAttributeEntryKeys = Objects.requireNonNull(attributeEntryKeys, "attributeEntryKeys");
        m_reservedDriverAttributeEntryKeys.toString();
        LOGGER.debugWithFormat("Reserved driver attributes:%s", m_reservedDriverAttributeEntryKeys);
    }
}
