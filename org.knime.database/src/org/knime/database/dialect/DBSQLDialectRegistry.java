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
 *   Feb 1, 2018 (Noemi_Balassa): created
 */
package org.knime.database.dialect;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.knime.core.node.NodeLogger;
import org.knime.database.DBType;
import org.knime.database.dialect.impl.SQL92DBSQLDialect;
import org.knime.database.util.ExtensionPoints;

/**
 * {@link DBSQLDialect} extension registry.
 *
 * @author Noemi Balassa
 */
public final class DBSQLDialectRegistry {
    private static final String EXTENSION_POINT_ID = "org.knime.database.SQLDialect";

    private static final String EXTENSION_POINT_ATTRIBUTE = "implementation";

    private static final DBSQLDialectRegistry INSTANCE = new DBSQLDialectRegistry();

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBSQLDialectRegistry.class);

    /**
     * Gets the singleton {@link DBSQLDialectRegistry} instance.
     *
     * @return the only {@link DBSQLDialectRegistry} instance.
     */
    public static DBSQLDialectRegistry getInstance() {
        return INSTANCE;
    }

    private final DBSQLDialect m_fallback = SQL92DBSQLDialect.getInstance();

    private final Map<String, DBSQLDialect> m_dialects;

    private DBSQLDialectRegistry() {
        final Map<String, DBSQLDialect> dialects = new HashMap<>(1);
        dialects.put(m_fallback.getName(), m_fallback);
        ExtensionPoints.loadExecutableExtensions(EXTENSION_POINT_ID, EXTENSION_POINT_ATTRIBUTE,
            DBSQLDialect.class, (dialect, configuration) -> {
                final DBSQLDialect registered = dialects.put(dialect.getName(), dialect);
                if (registered != null && LOGGER.isDebugEnabled()) {
                    LOGGER.debugWithFormat(
                        "The registered dialect implementation for \"%s\" has been replaced: %s -> %s",
                        dialect.getName(), registered.getClass().getTypeName(), dialect.getClass().getTypeName());
                }
            });
        m_dialects = Collections.unmodifiableMap(dialects);
    }

    /**
     * Gets all registered {@linkplain DBSQLDialect dialects}.
     *
     * @return a {@link Collection} of the registered {@link DBSQLDialect} instances.
     */
    public Collection<DBSQLDialect> getAllDialects() {
        return m_dialects.values();
    }

    /**
     * Gets the default registered {@link DBSQLDialect} that claims compatibility with a {@linkplain DBType database
     * type}.
     *
     * @param databaseType the {@linkplain DBType database type} to retrieve default compatible {@link DBSQLDialect}
     *            for.
     * @return the default {@link DBSQLDialect} instance compatible with {@code databaseType} found. Never {@code null}.
     */
    public DBSQLDialect getDefaultDialectFor(final DBType databaseType) {
        return m_dialects.values().stream().filter(dialect -> dialect != m_fallback && dialect.supports(databaseType))
            .findFirst().orElse(m_fallback);
    }

    /**
     * Get all registered {@linkplain DBSQLDialect dialects} that claim compatibility with a {@linkplain DBType database
     * type}.
     *
     * @param databaseType the {@linkplain DBType database type} to retrieve compatible {@linkplain DBSQLDialect
     *            dialects} for.
     * @return a {@link Collection} of the registered compatible {@link DBSQLDialect} instances.
     */
    public Collection<DBSQLDialect> getDialectsFor(final DBType databaseType) {
        return Collections.unmodifiableCollection(
            m_dialects.values().stream().filter(dialect -> dialect.supports(databaseType)).collect(Collectors.toSet()));
    }

    /**
     * Gets the registered {@link DBSQLDialect} {@linkplain DBSQLDialect#getName() with the specified name}.
     *
     * @param name the name of the {@link DBSQLDialect} to get.
     * @return an {@link Optional} either containing the {@link DBSQLDialect} {@linkplain DBSQLDialect#getName()
     *         identified by} {@code name} or being {@linkplain Optional#empty() empty} when no such instance is
     *         registered.
     */
    public Optional<DBSQLDialect> getDialect(final String name) {
        return Optional.ofNullable(m_dialects.get(name));
    }
}
