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

package org.knime.database.dialect;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;

import org.knime.core.node.NodeLogger;
import org.knime.database.DBType;
import org.knime.database.DBTypes;
import org.knime.database.dialect.impl.SQL92DBSQLDialect;
import org.knime.database.util.ExtensionPoints;

/**
 * {@link DBSQLDialect} extension registry.
 *
 * @author Noemi Balassa
 */
public final class DBSQLDialectRegistry {
    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBSQLDialectRegistry.class);

    private static final String EXTENSION_POINT_ID = "org.knime.database.SQLDialect";

    private static final String EXTENSION_POINT_ATTRIBUTE_FACTORY = "factory";

    private static final DBSQLDialectRegistry INSTANCE = new DBSQLDialectRegistry();

    /**
     * Gets the singleton {@link DBSQLDialectRegistry} instance.
     *
     * @return the only {@link DBSQLDialectRegistry} instance.
     */
    public static DBSQLDialectRegistry getInstance() {
        return INSTANCE;
    }

    private final DBSQLDialectFactory m_fallbackFactory = new SQL92DBSQLDialect.Factory();

    private final Map<String, DBSQLDialectFactory> m_fallbackFactoryOnly =
        Collections.singletonMap(m_fallbackFactory.getId(), m_fallbackFactory);

    private final Map<DBType, Map<String, DBSQLDialectFactory>> m_factories;

    private DBSQLDialectRegistry() {
        final Map<DBType, Map<String, DBSQLDialectFactory>> dbTypeToFactories = new HashMap<>(8);
        // Register the extensions
        final DBSQLDialectFactory fallbackFactory = m_fallbackFactory;
        final String fallbackFactoryId = fallbackFactory.getId();
        ExtensionPoints.loadExecutableExtensions(EXTENSION_POINT_ID, EXTENSION_POINT_ATTRIBUTE_FACTORY,
            DBSQLDialectFactory.class, (factory, configuration) -> {
                for (final DBType dbType : DBTypes.parseDBTypesAttribute(configuration)) {
                    final Map<String, DBSQLDialectFactory> factories =
                        dbTypeToFactories.computeIfAbsent(dbType, type -> {
                            // Sorted map so that the default factory remains the same
                            // as long as extensions do not change.
                            final Map<String, DBSQLDialectFactory> map = new TreeMap<>();
                            map.put(fallbackFactoryId, fallbackFactory);
                            return map;
                        });
                    final String id = factory.getId();
                    if (fallbackFactoryId.equals(id) || factories.putIfAbsent(id, factory) != null) {
                        LOGGER.warnWithFormat(
                            "Duplicate dialect with ID \"%s\" for %s. The factory %s is not registered. Extension: %s",
                            id, dbType, factory.getClass(),
                            configuration.getDeclaringExtension().getNamespaceIdentifier());
                    }
                }
            });
        // Register the default
        final Map<String, DBSQLDialectFactory> defaultFactories = new TreeMap<>();
        dbTypeToFactories.forEach((dbType, map) -> map.forEach(defaultFactories::putIfAbsent));

        dbTypeToFactories.put(DBType.DEFAULT, defaultFactories);
        m_factories = Collections.unmodifiableMap(dbTypeToFactories);
    }

    /**
     * Gets the default registered {@link DBSQLDialectFactory} for a {@linkplain DBType database type}.
     *
     * @param databaseType the {@linkplain DBType database type} to retrieve the default {@link DBSQLDialectFactory}
     *            for.
     * @return the default {@link DBSQLDialectFactory} instance for {@code databaseType}. Never {@code null}.
     */
    public DBSQLDialectFactory getDefaultFactoryFor(final DBType databaseType) {
        Objects.requireNonNull(databaseType, "databaseType");

        if (databaseType == DBType.DEFAULT) {
            return m_fallbackFactory;
        }
        return m_factories.getOrDefault(databaseType, Collections.emptyMap()).values().stream()
                .filter(factory -> factory != m_fallbackFactory).findFirst().orElse(m_fallbackFactory);
    }

    /**
     * Get all registered {@linkplain DBSQLDialectFactory dialect factories} for a {@linkplain DBType database type}.
     *
     * @param databaseType the {@linkplain DBType database type} to retrieve {@linkplain DBSQLDialectFactory dialect
     *            factories} for.
     * @return a {@link Collection} of registered {@link DBSQLDialectFactory} instances. Never {@code null} or
     *         {@linkplain Collection#isEmpty() empty}.
     */
    public Collection<DBSQLDialectFactory> getFactoriesFor(final DBType databaseType) {
        return Collections.unmodifiableCollection(m_factories
            .getOrDefault(Objects.requireNonNull(databaseType, "databaseType"), m_fallbackFactoryOnly).values());
    }

    /**
     * Gets the registered {@link DBSQLDialect} for a database type {@linkplain DBSQLDialect#getId() with the
     * specified ID}.
     *
     * @param databaseType the {@linkplain DBType database type} to retrieve the {@linkplain DBSQLDialectFactory dialect
     *            factory} for.
     * @param id the ID of the {@link DBSQLDialect} to get.
     * @return an {@link Optional} that either contains the {@link DBSQLDialectFactory}
     *         {@linkplain DBSQLDialectFactory#getId() identified by} {@code id} or is {@linkplain Optional#empty()
     *         empty} when no such instance is registered for {@code databaseType}.
     */
    public Optional<DBSQLDialectFactory> getFactory(final DBType databaseType, final String id) {
        return Optional.ofNullable(m_factories
            .getOrDefault(Objects.requireNonNull(databaseType, "databaseType"), m_fallbackFactoryOnly).get(id));
    }
}
