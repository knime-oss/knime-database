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
 *   Oct 4, 2017 (Tobias): created
 */
package org.knime.database.agent;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import org.apache.commons.lang3.StringUtils;
import org.eclipse.core.runtime.IConfigurationElement;
import org.eclipse.core.runtime.Platform;
import org.knime.core.node.NodeLogger;
import org.knime.database.DBType;
import org.knime.database.DBTypes;
import org.knime.database.util.ExtensionPoints;
import org.osgi.framework.wiring.BundleWiring;

/**
 * Registry for all agent implementations.
 *
 * @author Noemi Balassa
 */
public final class DBAgentRegistry {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBAgentRegistry.class);

    private static final String EXTENSION_POINT_ID = "org.knime.database.Agent";

    private static final String EXTENSION_POINT_ATTRIBUTE_FACTORY = "factory";

    private static final String EXTENSION_POINT_ATTRIBUTE_INTERFACE = "interface";

    private static final DBAgentRegistry INSTANCE = new DBAgentRegistry();

    private final Map<DBType, Map<Class<?>, DBAgentFactory>> m_factories = new HashMap<>();

    /**
     * Returns the only instance of this class.
     *
     * @return the only instance
     */
    public static DBAgentRegistry getInstance() {
        return INSTANCE;
    }

    private DBAgentRegistry() {
        ExtensionPoints.loadExecutableExtensions(EXTENSION_POINT_ID, EXTENSION_POINT_ATTRIBUTE_FACTORY,
            DBAgentFactory.class, this::registerFactory);
    }

    /**
     * Gets the default {@linkplain DBAgentFactory agent factory} that produces instances of the specified agent type.
     * The default factory is the one registered for the {@linkplain DBType#DEFAULT default database type}.
     *
     * @param agentType the agent type to be produced by the factory.
     * @return the registered default factory or {@code null} if no default factory is registered.
     */
    public DBAgentFactory getDefaultFactory(final Class<?> agentType) {
        final Map<Class<?>, DBAgentFactory> typeFactories =
            m_factories.getOrDefault(DBType.DEFAULT, Collections.emptyMap());
        return typeFactories.get(agentType);
    }

    /**
     * Gets the {@link DBAgentFactory} objects registered for the argument database type.
     *
     * @param dbType the database type to get the registered {@link DBAgentFactory} objects for.
     * @return the mapping of agent interfaces to the factories that can produce the implementations.
     */
    public Map<Class<?>, DBAgentFactory> getFactories(final DBType dbType) {
        final Map<Class<?>, DBAgentFactory> exactFactories =
            m_factories.getOrDefault(Objects.requireNonNull(dbType, "dbType"), Collections.emptyMap());
        final Map<Class<?>, DBAgentFactory> defaultFactories =
            m_factories.getOrDefault(DBType.DEFAULT, Collections.emptyMap());
        final Map<Class<?>, DBAgentFactory> result =
            new HashMap<>(Math.max(exactFactories.size(), defaultFactories.size()));
        result.putAll(exactFactories);
        defaultFactories.forEach(result::putIfAbsent);
        return Collections.unmodifiableMap(result);
    }

    /**
     * Gets the {@linkplain DBAgentFactory agent factory} for the database type that produces instances of the specified
     * agent type. If no factory is found for the exact database and agent type combination then the method tries
     * finding the default factory (registered for the {@linkplain DBType#DEFAULT default database type}) that can
     * produce instances of the agent type.
     *
     * @param dbType the database type to get the factory for.
     * @param agentType the agent type to be produced by the factory.
     * @return a registered factory, or {@code null} if neither a factory for the specified database type nor a default
     *         factory that would produce the requested agent type is registered.
     */
    public DBAgentFactory getFactory(final DBType dbType, final Class<?> agentType) {
        final Map<Class<?>, DBAgentFactory> typeFactories = m_factories.getOrDefault(dbType, Collections.emptyMap());
        DBAgentFactory factory = typeFactories.get(agentType);
        return factory == null ? getDefaultFactory(agentType) : factory;
    }

    /**
     * Provide a {@link Collection} of all registered {@link DBType}s.
     *
     * @return the {@link Collection} of all registered {@link DBType}s.
     */
    public Collection<DBType> getRegisteredDBTypes() {
        return Collections.unmodifiableCollection(m_factories.keySet());
    }

    /**
     * Finds a registered {@link DBType} by name.
     *
     * @param name the name of {@link DBType} to find
     * @return the {@link DBType} for the given name and return empty value otherwise
     */
    public Optional<DBType> getRegisteredDBType(final String name) {
        Objects.requireNonNull(name, "DBType name");
        return getRegisteredDBTypes().stream().filter(dbType -> name.equals(dbType.getName())).findFirst();
    }

    private void registerFactory(final DBAgentFactory factory, final IConfigurationElement configuration) {
        final String extensionNamespace = configuration.getDeclaringExtension().getNamespaceIdentifier();
        String interfaceValue = configuration.getAttribute(EXTENSION_POINT_ATTRIBUTE_INTERFACE);
        if (StringUtils.isBlank(interfaceValue)) {
            LOGGER.warnWithFormat("The value of the \"%s\" attribute must not be blank. Extension: %s",
                EXTENSION_POINT_ATTRIBUTE_INTERFACE, extensionNamespace);
            return;
        }
        interfaceValue = interfaceValue.trim();
        final ClassLoader bundleClassLoader =
            Platform.getBundle(extensionNamespace).adapt(BundleWiring.class).getClassLoader();
        final Class<?> type;
        try {
            type = bundleClassLoader.loadClass(interfaceValue);
        } catch (ClassNotFoundException | NoClassDefFoundError error) {
            LOGGER.warn("Class cannot be loaded from the \"" + EXTENSION_POINT_ATTRIBUTE_INTERFACE
                + "\" attribute. Extension: " + extensionNamespace, error);
            return;
        }
        if (!type.isInterface()) {
            LOGGER.warnWithFormat(
                "The type specified in the \"%s\" attribute must be an interface."
                    + " The speicified type is %s. Extension: %s",
                EXTENSION_POINT_ATTRIBUTE_INTERFACE, type.getTypeName(), extensionNamespace);
            return;
        }
        registerFactory(DBTypes.parseDBTypesAttribute(configuration), type, factory, extensionNamespace);
    }

    private void registerFactory(final Set<DBType> dbTypes, final Class<?> agentType, final DBAgentFactory factory,
        final String extensionNamespace) {
        for (final DBType dbType : dbTypes) {
            registerFactory(dbType, agentType, factory, extensionNamespace);
        }
    }

    private void registerFactory(final DBType dbType, final Class<?> agentType, final DBAgentFactory factory,
        final String extensionNamespace) {
        Objects.requireNonNull(dbType, "dbType");
        Objects.requireNonNull(agentType, "agentType");
        Objects.requireNonNull(factory, "factory");
        final Map<Class<?>, DBAgentFactory> typeFactories =
            m_factories.computeIfAbsent(dbType, type -> new HashMap<>());
        if (typeFactories.putIfAbsent(agentType, factory) != null) {
            LOGGER.warnWithFormat(
                "Duplicate agent factory for %s and %s. The factory %s is not registered. Extension: %s", dbType,
                agentType, factory.getClass(), extensionNamespace);
        }
    }
}
