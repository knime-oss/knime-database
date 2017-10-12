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
 *   Oct 4, 2017 (Tobias): created
 */
package org.knime.database.session;

import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.SortedSet;
import java.util.TreeSet;

import org.knime.core.node.NodeLogger;
import org.knime.core.util.Version;
import org.knime.database.api.DBSessionProvider;
import org.knime.database.api.DBSessionProviderFactory;
import org.knime.database.api.DBType;
import org.knime.database.common.session.DefaultDBSessionProviderFactory;
import org.knime.database.helper.DBTypeProviderRegistry;

/**
 * Registry for all {@link DBSessionProvider} implementations.
 *
 * @author Tobias Koetter, KNIME
 */
public class DBSessionProviderRegistry extends DBTypeProviderRegistry<DBSessionProviderFactory> {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBSessionProviderRegistry.class);

    private static final String EXT_POINT_ID = "org.knime.database.DBSessionProvider";

    private static final DefaultDBSessionProviderFactory DEFAULT_PROVIDER = new DefaultDBSessionProviderFactory();

    private static class LazyHolder {
        public static final DBSessionProviderRegistry INSTANCE = new DBSessionProviderRegistry();
        static {
            // Initialize registry
            INSTANCE.addProvider(DEFAULT_PROVIDER);
            INSTANCE.registerExtensions(EXT_POINT_ID);
        }
    }

    private final Map<DBType, SortedSet<DBSessionProviderFactory>> m_provider = new HashMap<>();

    DBSessionProviderRegistry() {
        //avoid object creation
    }

    /**
     * Returns the only instance of this class.
     *
     * @return the only instance
     */
    public synchronized static DBSessionProviderRegistry getInstance() {
        return LazyHolder.INSTANCE;
    }

    /**
     * @param dbType {@link DBType}
     * @return all {@link DBSessionProviderFactory} for the given {@link DBType}
     */
    public Collection<DBSessionProviderFactory> getProviders(final DBType dbType) {
        return m_provider.getOrDefault(dbType, Collections.emptySortedSet());
    }

    /**
     * @param type {@link DBType}
     * @param version {@link Version}
     * @return the {@link DBSessionProvider} for the given {@link DBType} and {link Version} or if none exists the
     *         default provider for the {@link DBType}
     */
    public DBSessionProviderFactory getProvider(final DBType type, final Version version) {
        Collection<DBSessionProviderFactory> providers = getProviders(type);
        for (DBSessionProviderFactory provider : providers) {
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
    public DBSessionProviderFactory getDefaultProvider(final DBType type) {
        final SortedSet<DBSessionProviderFactory> providers =
            m_provider.getOrDefault(type, Collections.emptySortedSet());
        return providers.isEmpty() ? DEFAULT_PROVIDER : providers.first();
    }

    /**
     * @return a {@link Collection} of all registered {@link DBType}s
     */
    public Collection<DBType> getRegisteredDBTypes() {
        return Collections.unmodifiableCollection(m_provider.keySet());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void addProvider(final DBSessionProviderFactory providerFactory) {
        Objects.requireNonNull(providerFactory, DBSessionProviderFactory.class.getSimpleName() + " must not be null");

        final SortedSet<DBSessionProviderFactory> converterCollection =
            m_provider.computeIfAbsent(providerFactory.getDBType(),
                (k) -> new TreeSet<>(Comparator.comparing(DBSessionProviderFactory::getSupportedDBVersion)));
        if (!converterCollection.add(providerFactory)) {
            LOGGER.warn("Duplicate converter factory found. Duplicate entry class: "
                + providerFactory.getClass().getCanonicalName());
        }
    }
}
