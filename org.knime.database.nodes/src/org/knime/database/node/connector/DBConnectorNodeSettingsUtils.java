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
 *   May 19, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.connector;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Collectors;

import org.knime.core.webui.node.dialog.defaultdialog.DefaultNodeSettings.DefaultNodeSettingsContext;
import org.knime.core.webui.node.dialog.defaultdialog.widget.choices.StringChoice;
import org.knime.core.webui.node.dialog.defaultdialog.widget.choices.StringChoicesProvider;
import org.knime.database.DBType;
import org.knime.database.agent.DBAgentRegistry;
import org.knime.database.attribute.Attribute;
import org.knime.database.connection.DBConnectionManagerAttributes;
import org.knime.database.dialect.DBSQLDialectRegistry;
import org.knime.database.dialect.impl.SQL92DBSQLDialect;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.node.component.attribute.DisplayedAttributeRepository;
import org.knime.database.node.connector.component.DBConnectorNodeJDBCParameter;
import org.knime.database.util.DerivableProperties;

/**
 * Utility class for creating DB Connector settings.
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 * @since 5.5
 */
@SuppressWarnings("restriction")
public final class DBConnectorNodeSettingsUtils {

    /**
     * Id of the JDBC property.
     */
    public static final String ID_JDBC_PROPERTIES_ATTRIBUTE =
        DBConnectionManagerAttributes.ATTRIBUTE_JDBC_PROPERTIES.getId();

    /**
     * Predicate to filter JDBC properties.
     */
    public static final java.util.function.Predicate<Attribute<?>> PREDICATE_JDBC_PROPERTIES_ATTRIBUTE =
        attribute -> attribute != null && ID_JDBC_PROPERTIES_ATTRIBUTE.equals(attribute.getId());

    /**
     * Get a key-value map from the JDBC property.
     *
     * @param attribute
     * @return key-value map
     */
    public static Map<String, String> getJDBCAttributes(final Attribute<?> attribute) {
        final var map = new HashMap<String, String>();
        if (DerivableProperties.class.isAssignableFrom(attribute.getValueType())) {
            ((DerivableProperties)attribute.getValue()).entrySet().stream()
                .forEach(entry -> map.put(entry.getKey(), entry.getValue().getValue()));
        } else {
            ((Properties)attribute.getValue()).entrySet().forEach(entry -> {
                if (entry.getKey() instanceof String key && entry.getValue() instanceof String value) {
                    map.put(key, value);
                } else {
                    throw new IllegalArgumentException("properties contains non-String key or value.");
                }
            });
        }
        return map;
    }

    /**
     * Get the default JDBC parameters of the driver.
     *
     * @param driver
     * @return JDBC parameters
     */
    public static DBConnectorNodeJDBCParameter[] getDefaultJDBCParameters(final DBDriverWrapper driver) {
        final Optional<Attribute<?>> parameter =
            driver.getAttributes().getEditableAttributes().stream().filter(PREDICATE_JDBC_PROPERTIES_ATTRIBUTE)
                .filter(attribute -> Properties.class.isAssignableFrom(attribute.getValueType())
                    || DerivableProperties.class.isAssignableFrom(attribute.getValueType()))
                .findFirst();
        if (parameter.isPresent()) {
            return getJDBCAttributes(parameter.get()).entrySet().stream()
                .map(entry -> new DBConnectorNodeJDBCParameter(entry.getKey(), entry.getValue()))
                .toArray(DBConnectorNodeJDBCParameter[]::new);
        }
        return new DBConnectorNodeJDBCParameter[0];
    }

    /**
     * Provides dialect choices for the DBType.
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     */
    public abstract static class DBDialectChoicesProvider implements StringChoicesProvider {

        private final DBType m_dbType;

        private final boolean m_filterSQL92;

        /**
         * @param dbType
         */
        protected DBDialectChoicesProvider(final DBType dbType) {
            this(dbType, false);
        }

        /**
         * @param dbType
         * @param filterSQL92 Filter out the {@link SQL92DBSQLDialect}
         */
        protected DBDialectChoicesProvider(final DBType dbType, final boolean filterSQL92) {
            this.m_dbType = dbType;
            this.m_filterSQL92 = filterSQL92;
        }

        @Override
        public void init(final StateProviderInitializer initializer) {
            initializer.computeBeforeOpenDialog();
        }

        @Override
        public List<StringChoice> computeState(final DefaultNodeSettingsContext context) {
            return DBSQLDialectRegistry.getInstance().getFactoriesFor(m_dbType).stream()
                .filter(d -> !m_filterSQL92 || !SQL92DBSQLDialect.ID.equals(d.getId()))
                .map(factory -> new StringChoice(factory.getId(), factory.getName()))
                .sorted((p1, p2) -> p1.text().compareTo(p2.text())).toList();
        }
    }

    /**
     * Provides driver choices for the DBType.
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     */
    public abstract static class DBDriverChoicesProvider implements StringChoicesProvider {

        private final DBType m_dbType;

        /**
         * @param dbType
         */
        protected DBDriverChoicesProvider(final DBType dbType) {
            this.m_dbType = dbType;
        }

        @Override
        public void init(final StateProviderInitializer initializer) {
            initializer.computeBeforeOpenDialog();
        }

        @Override
        public List<StringChoice> computeState(final DefaultNodeSettingsContext context) {
            return DBDriverRegistry.getInstance().getDrivers(m_dbType).stream()
                .map(driver -> new StringChoice(driver.getDriverDefinition().getId(),
                    driver.getDriverDefinition().getName()))
                .toList();
        }
    }

    /**
     * Gets the default attributes for the provided parameters.
     *
     * @param dbType
     * @param dbDialectStr
     * @param dbDriverStr
     * @param useLatestDriver
     * @return List of attributes
     */
    public static List<Attribute<? extends Serializable>> loadAttributes(final DBType dbType, final String dbDialectStr,
        final String dbDriverStr, final boolean useLatestDriver) {
        final var attributes = loadDefaultAttributes(dbType, dbDialectStr, dbDriverStr, useLatestDriver);
        return attributes.stream()
            .filter(attribute -> attribute != null
                && !DBConnectorNodeSettingsUtils.ID_JDBC_PROPERTIES_ATTRIBUTE.equals(attribute.getId()))
            .collect(Collectors.toList());
    }

    /**
     * @param dbType
     * @param dbDialectStr
     * @param dbDriverStr
     * @param useLatestDriver
     * @return Optional of the DerivableProperties
     */
    public static Optional<DerivableProperties> loadDefaultJDBCParameters(final DBType dbType,
        final String dbDialectStr, final String dbDriverStr, final boolean useLatestDriver) {
        final var attributes = loadDefaultAttributes(dbType, dbDialectStr, dbDriverStr, useLatestDriver);
        return attributes.stream()
            .filter(attribute -> attribute != null
                && DBConnectorNodeSettingsUtils.ID_JDBC_PROPERTIES_ATTRIBUTE.equals(attribute.getId()))
            .map(entry -> (DerivableProperties)entry.getValue()).findFirst();
    }

    private static Set<Attribute<?>> loadDefaultAttributes(final DBType dbType, final String dbDialectStr,
        final String dbDriverStr, final boolean useLatestDriver) {
        final var dbFactories = DBAgentRegistry.getInstance().getFactories(dbType);
        final var dbDialect = DBSQLDialectRegistry.getInstance().getFactory(dbType, dbDialectStr);
        final var dbDriver =
            useLatestDriver ? Optional.ofNullable(DBDriverRegistry.getInstance().getLatestDriver(dbType))
                : DBDriverRegistry.getInstance().getDriver(dbDriverStr == null ? "" : dbDriverStr);
        DisplayedAttributeRepository attributeRepository = new DisplayedAttributeRepository();
        attributeRepository.bind(() -> dbFactories,
            factories -> factories == null ? null
                : factories.entrySet().stream().map(entry -> entry.getValue().getAttributes(entry.getKey()))
                    .collect(Collectors.toCollection(() -> new ArrayList<>(factories.size()))));
        attributeRepository.bind(() -> dbDialect,
            factory -> factory.isEmpty() ? null : Collections.singleton(factory.get().getAttributes()));

        if (dbDriver.isPresent()) {
            attributeRepository.bind(() -> dbDriver.get(), driver -> Collections.singleton(driver.getAttributes()));
        }

        final var attributes = attributeRepository.getAllAttributes().stream().collect(Collectors.toSet());
        attributes
            .addAll(dbType.getDefaultAttributeDefinitionSupplier().getConnectionAttributes().getEditableAttributes());
        return attributes;
    }

    private DBConnectorNodeSettingsUtils() {
        throw new UnsupportedOperationException();
    }
}
