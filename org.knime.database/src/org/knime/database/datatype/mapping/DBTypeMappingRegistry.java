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
 *   May 03, 2018 (Noemi_Balassa): created
 */
package org.knime.database.datatype.mapping;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.node.NodeLogger;
import org.knime.database.DBType;
import org.knime.database.DBTypeRegistry;
import org.knime.database.util.ExtensionPoints;

/**
 * {@link DBTypeMappingProvider} extension registry.
 *
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 */
public final class DBTypeMappingRegistry {
    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBTypeMappingRegistry.class);

    private static final DBTypeMappingProvider<DBSource, DBDestination> DEFAULT_PROVIDER =
            DefaultDBTypeMappingProvider.getInstance();

    private static final String EXTENSION_POINT_ID = "org.knime.database.DBTypeMappingProvider";

    private static final String EXTENSION_POINT_DB_TYPE = "dbTypeId";

    private static final String EXTENSION_POINT_SUPPLIER_NAME = "supplier";

    private static final DBTypeMappingRegistry INSTANCE = new DBTypeMappingRegistry();

    /**
     * Gets the singleton {@link DBTypeMappingRegistry} instance.
     *
     * @return the only {@link DBTypeMappingRegistry} instance.
     */
    public static DBTypeMappingRegistry getInstance() {
        return INSTANCE;
    }

    /**
     * Returns the default {@link DBTypeMappingProvider}.
     * @return the default {@link DBTypeMappingProvider}
     */
    public static DBTypeMappingProvider<DBSource, DBDestination> getDefault() {
        return DEFAULT_PROVIDER;
    }

    private final Map<DBType, DBTypeMappingProvider<?, ?>> m_idToDBTypeMapping;

    private DBTypeMappingRegistry() {
        final Map<DBType, DBTypeMappingProvider<?, ?>> idToDBTypeMapping = new HashMap<>();
        ExtensionPoints.loadExecutableExtensions(EXTENSION_POINT_ID, EXTENSION_POINT_SUPPLIER_NAME,
            DBTypeMappingProviderSupplier.class, (supplier, configuration) -> {
                final String extensionNamespace = configuration.getDeclaringExtension().getNamespaceIdentifier();
                final String dbTypeId = StringUtils.stripToNull(configuration.getAttribute(EXTENSION_POINT_DB_TYPE));
                if (dbTypeId == null) {
                    LOGGER.warnWithFormat("Blank database type ID used in extension: %s", extensionNamespace);
                    return;
                }
                final Optional<DBType> optionalDBType = DBTypeRegistry.getInstance().getRegisteredDBType(dbTypeId);
                if (!optionalDBType.isPresent()) {
                    LOGGER.warnWithFormat("DBType: %s not available but provided by extension: %s", dbTypeId,
                        extensionNamespace);
                    return;
                }
                final DBType dbType = optionalDBType.get();
                final DBTypeMappingProvider<?, ?> provider = (DBTypeMappingProvider<?, ?>)supplier.get();
                final DBTypeMappingProvider<?, ?> registered = idToDBTypeMapping.put(dbType, provider);
                if (registered != null) {
                    LOGGER.warnWithFormat(
                        "DBTypeMappingProvider has already been registere for DBType %s not only on extension %s.",
                        dbType, extensionNamespace);
                    return;
                }
                LOGGER.debugWithFormat("Register DBTypeProvider for database type %s in extension ", dbType,
                    extensionNamespace);
            });
        m_idToDBTypeMapping = Collections.unmodifiableMap(idToDBTypeMapping);
    }

    /**
     * Gets the {@linkplain DBType database type} with the specified ID if it has been registered.
     *
     * @param id the ID of the {@link DBType} object to retrieve.
     * @return {@linkplain Optional optionally} the registered {@link DBType} or {@linkplain Optional#empty() empty}.
     */
    public DBTypeMappingProvider<?, ?> getDBTypeMapping(final DBType id) {
        return m_idToDBTypeMapping.getOrDefault(id, getDefault());
    }
}
