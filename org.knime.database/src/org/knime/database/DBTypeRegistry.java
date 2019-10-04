/*
 * ------------------------------------------------------------------------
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
 * ------------------------------------------------------------------------
 */

package org.knime.database;

import static java.util.Objects.requireNonNull;
import static org.apache.commons.lang3.StringUtils.strip;
import static org.apache.commons.lang3.StringUtils.stripToNull;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.knime.core.node.NodeLogger;
import org.knime.core.util.Pair;
import org.knime.database.util.ExtensionPoints;

/**
 * {@link DBType} extension registry.
 *
 * @author Noemi Balassa
 */
public final class DBTypeRegistry {
    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBTypeRegistry.class);

    private static final String DB_TYPE_ID_DEFAULT = DBType.DEFAULT.getId();

    private static final String EXTENSION_POINT_ID = "org.knime.database.DBType";

    private static final String EXTENSION_POINT_ATTRIBUTE_DEFAULT_ATTRIBUTE_DEFINITION_SUPPLIER =
        "defaultAttributeDefinitionSupplier";

    private static final String EXTENSION_POINT_ATTRIBUTE_DESCRIPTION = "description";

    private static final String EXTENSION_POINT_ATTRIBUTE_ID = "id";

    private static final String EXTENSION_POINT_ATTRIBUTE_NAME = "name";

    private static final String EXTENSION_POINT_ATTRIBUTE_URL_TEMPLATE_VALIDATOR = "urlTemplateValidator";

    private static final DBTypeRegistry INSTANCE = new DBTypeRegistry();

    /**
     * Gets the singleton {@link DBTypeRegistry} instance.
     *
     * @return the only {@link DBTypeRegistry} instance.
     */
    public static DBTypeRegistry getInstance() {
        return INSTANCE;
    }

    private final Map<String, Optional<DBType>> m_idToDBTypeMapping;

    private final Set<DBType> m_dbTypes;

    private DBTypeRegistry() {
        final Set<DBType> dbTypes = new HashSet<>();
        final Map<String, Pair<DBType, String>> idToTypeAndExtensionMapping = new HashMap<>();
        final Map<String, Optional<DBType>> idToDBTypeMapping = new HashMap<>();
        // The reserved "default" type is always registered.
        dbTypes.add(DBType.DEFAULT);
        idToTypeAndExtensionMapping.put(DB_TYPE_ID_DEFAULT,
            new Pair<DBType, String>(DBType.DEFAULT, DatabasePlugin.getInstance().getBundle().getSymbolicName()));
        idToDBTypeMapping.put(DB_TYPE_ID_DEFAULT, Optional.of(DBType.DEFAULT));
        ExtensionPoints.loadExtensions(EXTENSION_POINT_ID, configuration -> {
            final String extensionNamespace = configuration.getDeclaringExtension().getNamespaceIdentifier();
            final String id = stripToNull(configuration.getAttribute(EXTENSION_POINT_ATTRIBUTE_ID));
            if (id == null) {
                LOGGER.warnWithFormat("Blank database type ID in extension: %s", extensionNamespace);
                return;
            }
            if (DB_TYPE_ID_DEFAULT.equals(id)) {
                LOGGER.warnWithFormat("Reserved database type ID \"%s\" in extension: %s", id, extensionNamespace);
                return;
            }
            final String name = stripToNull(configuration.getAttribute(EXTENSION_POINT_ATTRIBUTE_NAME));
            if (name == null) {
                LOGGER.warnWithFormat("Blank name for database type of ID %s in extension: %s", id, extensionNamespace);
                return;
            }
            final String description = stripToNull(configuration.getAttribute(EXTENSION_POINT_ATTRIBUTE_DESCRIPTION));
            final DatabaseAttributeCollectionSupplier defaultAttributeDefinitionSupplier;
            if (configuration.getAttribute(EXTENSION_POINT_ATTRIBUTE_DEFAULT_ATTRIBUTE_DEFINITION_SUPPLIER) == null) {
                defaultAttributeDefinitionSupplier = null;
            } else {
                final Object rawDefaultAttributeDefinitionSupplier;
                try {
                    rawDefaultAttributeDefinitionSupplier = configuration
                        .createExecutableExtension(EXTENSION_POINT_ATTRIBUTE_DEFAULT_ATTRIBUTE_DEFINITION_SUPPLIER);
                } catch (final Throwable throwable) {
                    LOGGER.warn("Uninstantiable default attribute definition supplier for the database type of ID " + id
                        + " in extension:" + extensionNamespace, throwable);
                    return;
                }
                if (rawDefaultAttributeDefinitionSupplier instanceof DatabaseAttributeCollectionSupplier) {
                    defaultAttributeDefinitionSupplier =
                        (DatabaseAttributeCollectionSupplier)rawDefaultAttributeDefinitionSupplier;
                } else {
                    LOGGER.warnWithFormat(
                        "The default attribute definition supplier for the database type of ID %s is of the invalid"
                            + " type %s in extension: %s",
                        id, rawDefaultAttributeDefinitionSupplier.getClass().getTypeName(), extensionNamespace);
                    return;
                }
            }
            final UrlTemplateValidator urlTemplateValidator;
            if (configuration.getAttribute(EXTENSION_POINT_ATTRIBUTE_URL_TEMPLATE_VALIDATOR) == null) {
                urlTemplateValidator = null;
            } else {
                final Object rawUrlTemplateValidator;
                try {
                    rawUrlTemplateValidator =
                        configuration.createExecutableExtension(EXTENSION_POINT_ATTRIBUTE_URL_TEMPLATE_VALIDATOR);
                } catch (final Throwable throwable) {
                    LOGGER.warn("Uninstantiable URL template validator for the database type of ID " + id
                        + " in extension:" + extensionNamespace, throwable);
                    return;
                }
                if (rawUrlTemplateValidator instanceof UrlTemplateValidator) {
                    urlTemplateValidator = (UrlTemplateValidator)rawUrlTemplateValidator;
                } else {
                    LOGGER.warnWithFormat(
                        "The URL template validator for the database type of ID %s is of the invalid type %s in"
                            + " extension: %s",
                        id, rawUrlTemplateValidator.getClass().getTypeName(), extensionNamespace);
                    return;
                }
            }
            // The instance is always created because it greatly simplifies logging even if it won't be registered.
            final DBType dbType =
                new DBType(id, name, description, urlTemplateValidator, defaultAttributeDefinitionSupplier);
            final Pair<DBType, String> registered = idToTypeAndExtensionMapping.get(id);
            if (registered != null) {
                if (extensionNamespace.equals(registered.getSecond())) {
                    LOGGER.warnWithFormat("Duplicate database type (registered: %s, duplicate: %s) in extension: %s",
                        registered.getFirst(), dbType, extensionNamespace);
                } else {
                    LOGGER.warnWithFormat(
                        "%s has already been registere from extension %s."
                            + " %s with the same ID is not registered from extension %s.",
                        registered.getFirst(), registered.getSecond(), dbType, extensionNamespace);
                }
                return;
            }
            LOGGER.debug("Register database type: " + dbType);
            dbTypes.add(dbType);
            idToTypeAndExtensionMapping.put(id, new Pair<DBType, String>(dbType, extensionNamespace));
            idToDBTypeMapping.put(id, Optional.of(dbType));
        });
        m_dbTypes = Collections.unmodifiableSet(dbTypes);
        m_idToDBTypeMapping = Collections.unmodifiableMap(idToDBTypeMapping);
    }

    /**
     * Gets the {@linkplain DBType database type} with the specified ID if it has been registered.
     *
     * @param id the ID of the {@link DBType} object to retrieve.
     * @return {@linkplain Optional optionally} the registered {@link DBType} or {@linkplain Optional#empty() empty}.
     */
    public Optional<DBType> getRegisteredDBType(final String id) {
        return m_idToDBTypeMapping.getOrDefault(id, Optional.empty());
    }

    /**
     * Gets the registered {@linkplain DBType database types}.
     *
     * @return a {@link Collection} of the registered {@link DBType} objects.
     */
    public Collection<DBType> getRegisteredDBTypes() {
        return m_dbTypes;
    }

    /**
     * Gets the {@linkplain DBType database type} with the specified ID if it has been registered, otherwise gets or
     * creates an unregistered {@link DBType} object.
     * <p>
     * This method is useful when a registered database type is expected, but an unregistered ID is not to be rejected
     * either. Such a situation may arise e.g. after the plug-in that registered the database type is removed but some
     * data referencing it can still be safely processed.
     * </p>
     *
     * @param id the ID of the {@link DBType} object to retrieve or create.
     * @return a {@link DBType} object.
     * @throws IllegalArgumentException if {@code id} is empty, whitespace only, or identifies a registered database
     *             type.
     * @throws NullPointerException if {@code id} is {@code null}.
     */
    public DBType getRegisteredOrUnregisteredDBType(final String id) {
        final String strippedId = strip(requireNonNull(id, "id"));
        if (strippedId.isEmpty()) {
            throw new IllegalArgumentException("id must not be " + (id.isEmpty() ? "empty." : "whitespace only."));
        }
        return getRegisteredDBType(strippedId).orElseGet(() -> getUnregisteredDBType(strippedId));
    }

    /**
     * Gets, if necessary creates, an unregistered {@link DBType} object.
     * <p>
     * This method is intended for testing purposes when a database type known not to be registered is required.
     * </p>
     *
     * @param id the ID of the database type.
     * @return a {@link DBType} object.
     * @throws IllegalArgumentException if {@code id} is empty, whitespace only, or identifies a registered database
     *             type.
     * @throws NullPointerException if {@code id} is {@code null}.
     */
    DBType getUnregisteredDBType(final String id) {
        final String strippedId = strip(requireNonNull(id, "id"));
        if (strippedId.isEmpty()) {
            throw new IllegalArgumentException("id must not be " + (id.isEmpty() ? "empty." : "whitespace only."));
        }
        if (m_idToDBTypeMapping.containsKey(strippedId)) {
            throw new IllegalArgumentException(
                "id has already been registered. Use getRegisteredDBType to acquire the corresponding DBType object: "
                    + strippedId);
        }
        return new DBType(strippedId, strippedId, null, null, null);
    }
}
