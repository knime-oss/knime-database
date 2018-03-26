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
package org.knime.database.agent.impl;

import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.SortedSet;
import java.util.TreeSet;

import org.knime.core.node.NodeLogger;
import org.knime.core.util.Version;
import org.knime.database.DBType;
import org.knime.database.agent.DBAgent;
import org.knime.database.agent.DBAgentFactory;
import org.knime.database.util.ExtensionPoints;

/**
 * Registry for all {@link DBAgent} implementations.
 *
 * @author Tobias Koetter, KNIME
 */
public final class DBAgentRegistry {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBAgentRegistry.class);

    private static final String EXTENSION_POINT_ID = "org.knime.database.Agent";

    private static final String EXTENSION_POINT_ATTRIBUTE = "factory";

    private static final DefaultDBAgentFactory DEFAULT_FACTORY = new DefaultDBAgentFactory();

    private static final DBAgentRegistry INSTANCE = new DBAgentRegistry();

    static {
        // Initialize registry
        INSTANCE.registerFactory(DEFAULT_FACTORY);
        ExtensionPoints.loadExecutableExtensions(EXTENSION_POINT_ID, EXTENSION_POINT_ATTRIBUTE, DBAgentFactory.class,
            (factory, configuration) -> INSTANCE.registerFactory(factory));
    }

    private final Collection<String> m_dbTypeNames = new HashSet<>();

    private final Collection<String> m_unmodifiableDBTypeNames = Collections.unmodifiableCollection(m_dbTypeNames);

    private final Map<DBType, SortedSet<DBAgentFactory>> m_factories = new HashMap<>();

    /**
     * Returns the only instance of this class.
     *
     * @return the only instance
     */
    public static DBAgentRegistry getInstance() {
        return INSTANCE;
    }

    private DBAgentRegistry() {
        // Avoid object creation.
    }

    /**
     * Gets the {@link DBType} {@linkplain DBType#getName() names} agents are registered for.
     *
     * @return a {@link Collection} of the registered agents' {@linkplain DBType database types'}
     *         {@linkplain DBType#getName() names}.
     */
    public Collection<String> getDBTypeNames() {
        return m_unmodifiableDBTypeNames;
    }

    /**
     * @param dbType {@link DBType}
     * @return all {@link DBAgentFactory} for the given {@link DBType}
     */
    public Collection<DBAgentFactory> getProviders(final DBType dbType) {
        return m_factories.getOrDefault(dbType, Collections.emptySortedSet());
    }

    /**
     * @param type {@link DBType}
     * @param version {@link Version}
     * @return the {@link DBAgent} for the given {@link DBType} and {link Version} or if none exists the default
     *         provider for the {@link DBType}
     */
    public DBAgentFactory getProvider(final DBType type, final Version version) {
        Collection<DBAgentFactory> providers = getProviders(type);
        for (DBAgentFactory provider : providers) {
            if (provider.getSupportedDBVersion().equals(version)) {
                return provider;
            }
        }
        return getDefaultProvider(type);
    }

    /**
     * @param type the {@link DBType} to get the provider for
     * @return the default provider to use
     */
    public DBAgentFactory getDefaultProvider(final DBType type) {
        final SortedSet<DBAgentFactory> factories = m_factories.getOrDefault(type, Collections.emptySortedSet());
        return factories.isEmpty() ? DEFAULT_FACTORY : factories.first();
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

    /**
     * Registers a {@link DBAgentFactory} instance.
     *
     * @param factory the {@link DBAgentFactory} instance to register.
     */
    void registerFactory(final DBAgentFactory factory) {
        Objects.requireNonNull(factory, "factory");
        final SortedSet<DBAgentFactory> factories = m_factories.computeIfAbsent(factory.getDBType(), (dbType) -> {
            m_dbTypeNames.add(dbType.getName());
            return new TreeSet<>(Comparator.comparing(DBAgentFactory::getSupportedDBVersion));
        });
        if (!factories.add(factory)) {
            LOGGER.warn("Duplicate agent factory found. Duplicate entry class: " + factory.getClass().getTypeName());
        }
    }
}
