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

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.SortedSet;
import java.util.TreeSet;

import org.knime.core.node.NodeLogger;
import org.knime.core.util.Version;
import org.knime.database.api.DBSessionProvider;
import org.knime.database.api.DBType;
import org.knime.database.helper.DBTypeProviderRegistry;

/**
 * Registry for all {@link DBSessionProvider} implementations.
 *
 * @author Tobias Koetter, KNIME
 */
public class DBSessionProviderRegistry extends DBTypeProviderRegistry<DBSessionProvider> {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBSessionProviderRegistry.class);

    private static final String EXT_POINT_ID = "org.knime.database.DBSessionProvider";

    private static volatile DBSessionProviderRegistry instance;

    private final Map<DBType, SortedSet<DBSessionProvider>> m_provider = new HashMap<>();

    private DBSessionProviderRegistry() {
        //avoid object creation
    }

    /**
     * Returns the only instance of this class.
     * @return the only instance
    */
    public synchronized static DBSessionProviderRegistry getInstance() {
        if (instance == null) {
            if (instance == null) {
                instance = new DBSessionProviderRegistry();
                instance.registerExtensions(EXT_POINT_ID);
            }
        }
        return instance;
    }

    /**
     * @param type {@link DBType}
     * @return all {@link DBSessionProvider} for the given {@link DBType}
     */
    public Collection<DBSessionProvider> get(final DBType type) {
        return m_provider.get(type);
    }

    /**
     * @param type {@link DBType}
     * @param version {@link Version}
     * @return the {@link DBSessionProvider} for the given {@link DBType} and {link Version} or if none exists
     * the default provider for the {@link DBType}
     */
    public DBSessionProvider get(final DBType type, final Version version) {
        Collection<DBSessionProvider> providers = get(type);
        for (DBSessionProvider provider : providers) {
            if (provider.getSupportedDBVersion().equals(version)) {
                return provider;
            }
        }
        return getDefault(type);
    }

    /**
     * @param type the {@link DBType} to get the provider for
     * @return the default provider to use
     */
    public DBSessionProvider getDefault(final DBType type) {
        return m_provider.get(type).first();
    }

    /**
     * @return a {@link Collection} of all registered {@link DBType}s
     */
    public Collection<DBType> getRegisteredDBTypes(){
        return new ArrayList<>(m_provider.keySet());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void addProvider(final DBSessionProvider provider) {
        SortedSet<DBSessionProvider> converterCollection = m_provider.get(provider.getDBType());
        if (converterCollection == null) {
            converterCollection = new TreeSet<>(new Comparator<DBSessionProvider>() {
                @Override
                public int compare(final DBSessionProvider o1, final DBSessionProvider o2) {
                    if (o1 == o2) {
                        return 0;
                    }
                    if (o1 == null) {
                        return -1;
                    }
                    if (o2 == null) {
                        return 1;
                    }
                    return o1.getSupportedDBVersion().compareTo(o2.getSupportedDBVersion());
                }
            });
            m_provider.put(provider.getDBType(), converterCollection);
        }
        if (!converterCollection.add(provider)) {
            LOGGER.warn("Duplicate converter factory found. Duplicate entry class: "
                    + provider.getClass().getCanonicalName());
        }
    }
}
