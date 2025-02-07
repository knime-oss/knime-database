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

package org.knime.database.testing.framework;

import static java.util.Collections.emptyMap;
import static java.util.Collections.unmodifiableMap;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

import org.knime.core.node.NodeLogger;
import org.knime.database.DBType;
import org.knime.database.testing.framework.Database.ID;
import org.knime.database.util.ExtensionPoints;

/**
 * Registry of the {@link DatabaseBuilderFactory}s.
 *
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 */
public final class DatabaseBuilderRegistry {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DatabaseBuilderRegistry.class);

    /**
     * The name of the extension point that is used to read available database drivers.
     */
    private static final String EXTENSION_POINT_ID = "org.knime.database.tests.collector.Database";

    /**
     * The name of the executable extension (the interface implementation that delivers driver information).
     */
    private static final String EXTENSION_POINT_ATTRIBUTE = "builder";


    private static final DatabaseBuilderRegistry INSTANCE = new DatabaseBuilderRegistry();

    private final Map<ID, DatabaseBuilderFactory> m_builder;

    /**
     * Gets the singleton {@link DatabaseBuilderRegistry} instance.
     *
     * @return the only {@link DatabaseBuilderRegistry} instance.
     */
    public static DatabaseBuilderRegistry getInstance() {
        return INSTANCE;
    }

    private static Map<ID, DatabaseBuilderFactory> loadBuilders() {
        LOGGER.debug("Register built-in drivers");
        final Map<ID, DatabaseBuilderFactory> databases = new HashMap<>();
        ExtensionPoints.loadExecutableExtensions(EXTENSION_POINT_ID, EXTENSION_POINT_ATTRIBUTE,
            DatabaseBuilderFactory.class, (builder, configuration) -> {
                LOGGER.debug("Register test databases: " + builder.toString());
                final ID id = builder.getID();
                final String extensionNamespace = configuration.getDeclaringExtension().getNamespaceIdentifier();
                if (id == null) {
                    LOGGER.errorWithFormat("Test database with missing DBType cannot be registered. Extension: %s",
                        extensionNamespace);
                    return;
                }
                databases.put(id, builder);
            });
        LOGGER.debug("Built-in drivers registered");
        return databases.isEmpty() ? emptyMap() : unmodifiableMap(databases);
    }


    /**
     * Constructs a new {@link DatabaseBuilderRegistry}.
     */
    private DatabaseBuilderRegistry() {
        m_builder = loadBuilders();
    }

    /**
     * Returns a collection of {@link DatabaseBuilderFactory}s for the given {@link DBType}.
     *
     * @param type {@link DBType}
     * @return the {@link DatabaseBuilderFactory}
     */
    public Collection<DatabaseBuilderFactory> getBuilder(final DBType type) {
        return m_builder.entrySet().stream()
                .filter(e -> e.getKey().getType().equals(type)).map(e -> e.getValue()).collect(Collectors.toList());
    }
}
