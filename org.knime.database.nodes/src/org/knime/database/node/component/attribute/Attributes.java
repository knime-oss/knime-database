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

package org.knime.database.node.component.attribute;

import static java.util.Objects.requireNonNull;
import static org.knime.database.attribute.Attributes.getCaseInsensitivelyMatchingEntryKeys;

import java.io.Serializable;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.config.ConfigRO;
import org.knime.core.node.config.ConfigWO;
import org.knime.database.DBType;
import org.knime.database.DBTypeRegistry;
import org.knime.database.VariableContext;
import org.knime.database.agent.DBAgentRegistry;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.Attribute.InvalidValueAction;
import org.knime.database.dialect.DBSQLDialectFactory;
import org.knime.database.dialect.DBSQLDialectRegistry;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.util.DerivableProperties;
import org.knime.database.util.DerivableProperties.Value;
import org.knime.database.util.DerivableProperties.ValueType;
import org.knime.database.util.TriConsumer;

/**
 * Static utility methods for managing {@linkplain Attribute attributes}.
 *
 * @author Noemi Balassa
 */
public final class Attributes {
    @FunctionalInterface
    private interface ConfigROFunction<T> {
        T apply(ConfigRO config, String key) throws InvalidSettingsException;
    }

    // Definition of the coding (save) and decoding (load) methods for a Java type stored in configurations.
    private static class TypeCodecDefinition<T extends Serializable> {
        private final ConfigROFunction<? extends T> m_loadMethod;

        private final TriConsumer<ConfigWO, String, ? super T> m_saveMethod;

        private final Class<T> m_type;

        private final String m_typeName;

        TypeCodecDefinition(final Class<T> type, final TriConsumer<ConfigWO, String, ? super T> saveMethod,
            final ConfigROFunction<? extends T> loadMethod) {
            m_type = requireNonNull(type, "type");
            m_typeName = type.getTypeName();
            m_saveMethod = requireNonNull(saveMethod, "saveMethod");
            m_loadMethod = requireNonNull(loadMethod, "loadMethod");
        }

        T load(final ConfigRO config, final String key) throws InvalidSettingsException {
            return m_loadMethod.apply(config, key);
        }

        void save(final ConfigWO config, final String key, final Object value) {
            m_saveMethod.accept(config, key, m_type.cast(value));
        }

        Class<T> getType() {
            return m_type;
        }

        String getTypeName() {
            return m_typeName;
        }
    }

    private static final NodeLogger LOGGER = NodeLogger.getLogger(Attributes.class);

    private static final List<TypeCodecDefinition<?>> TYPE_CODECS =
        Arrays.asList(new TypeCodecDefinition<>(String.class, ConfigWO::addString, ConfigRO::getString),
            new TypeCodecDefinition<>(Boolean.class, ConfigWO::addBoolean, ConfigRO::getBoolean),
            new TypeCodecDefinition<>(Integer.class, ConfigWO::addInt, ConfigRO::getInt),
            new TypeCodecDefinition<>(Properties.class, Attributes::addProperties, Attributes::getProperties),
            new TypeCodecDefinition<>(DerivableProperties.class, Attributes::addDerivableProperties,
                Attributes::getDerivableProperties),
            new TypeCodecDefinition<>(ZoneId.class, Attributes::addTimeZoneId, Attributes::getTimeZoneId));

    /**
     * Extracts the non-default values of the argument {@linkplain Attribute attributes} into a map.
     *
     * @param attributes the {@linkplain Attribute attributes} whose non-default values to extract.
     * @param attributeValues the modifiable {@link Map} to extract the values into.
     */
    public static void extractNonDefaultValues(final Collection<Attribute<?>> attributes,
        final Map<String, Serializable> attributeValues) {
        requireNonNull(attributes, "attributes");
        requireNonNull(attributeValues, "attributeValues");
        if (attributes.isEmpty()) {
            return;
        }
        for (final Attribute<?> attribute : attributes) {
            if (attribute.isDefaultValueDifferent()) {
                attributeValues.put(attribute.getId(), attribute.getValue());
            }
        }
    }

    /**
     * Injects the values from the map into the {@linkplain Attribute#isEditable() editable} {@linkplain Attribute
     * attributes} if the types are compatible. The {@linkplain Attribute attributes} not in the map are reset to their
     * {@linkplain Attribute#getDefaultValue() default values}.
     *
     * @param attributeValues the {@link Map} of values to inject.
     * @param attributes the {@linkplain Attribute attributes} to inject values into.
     */
    public static void injectEditableValues(final Map<String, Serializable> attributeValues,
        final Collection<Attribute<?>> attributes) {
        requireNonNull(attributeValues, "attributeValues");
        requireNonNull(attributes, "attributes");
        if (!attributes.isEmpty()) {
            for (final Attribute<?> attribute : attributes) {
                injectEditableValue(attribute, attributeValues);
            }
        }
    }

    /**
     * Loads a mapping from {@link Attribute} {@linkplain Attribute#getId() IDs} to values from a configuration object.
     *
     * @param attributeValues the holder of attribute values to load into.
     * @param config the read-only configuration to load from.
     * @throws NullPointerException if {@code attributeValues} or {@code config} is {@code null}.
     * @throws InvalidSettingsException if a value for a key is not available.
     */
    public static void loadAttributeValues(final Map<String, Serializable> attributeValues, final ConfigRO config)
        throws InvalidSettingsException {
        requireNonNull(attributeValues, "attributeValues");
        requireNonNull(config, "config");
        attributeValues.clear();
        keyLoop: for (final String key : config) {
            for (final TypeCodecDefinition<?> typeCodec : TYPE_CODECS) {
                if (typeCodec.getTypeName().equals(key)) {
                    final ConfigRO typedConfig = config.getConfig(key);
                    for (final String attributeId : typedConfig) {
                        attributeValues.put(attributeId, typeCodec.load(typedConfig, attributeId));
                    }
                    continue keyLoop;
                }
            }
            LOGGER.warnWithFormat("No type codec found for loading attribute value type from configuration: %s", key);
        }
    }

    /**
     * Saves a mapping from {@link Attribute} {@linkplain Attribute#getId() IDs} to values into a configuration object.
     *
     * @param attributeValues the attribute values to save.
     * @param config the write-only configuration to save into.
     * @throws NullPointerException if {@code attributeValues} or {@code config} is {@code null}.
     */
    public static void saveAttributeValues(final Map<String, ? extends Serializable> attributeValues,
        final ConfigWO config) {
        requireNonNull(attributeValues, "attributeValues");
        requireNonNull(config, "config");
        final Map<String, ConfigWO> typedConfigs = new HashMap<>(TYPE_CODECS.size());
        attributeValues.forEach((id, value) -> {
            for (final TypeCodecDefinition<?> typeCodec : TYPE_CODECS) {
                if (typeCodec.getType().isInstance(value)) {
                    final String typeName = typeCodec.getTypeName();
                    final ConfigWO typedConfig = typedConfigs.computeIfAbsent(typeName, config::addConfig);
                    typeCodec.save(typedConfig, id, value);
                    return;
                }
            }
            throw new IllegalArgumentException(
                "Unhandled attribute value type: " + (value == null ? null : value.getClass().getTypeName()));
        });
    }

    /**
     * Validates raw attribute values without taking the definitions into account.
     *
     * @param attributeValues the holder of the attribute values to validate.
     * @param variableContext the provider of the currently available variables.
     * @param dbTypeId the ID of the database type.
     * @param driverId the ID of the driver.
     * @param dialectId the ID of the dialect.
     * @throws InvalidSettingsException if a required value is not available.
     */
    public static void validate(final Map<String, Serializable> attributeValues, final VariableContext variableContext,
        final String dbTypeId, final String driverId, final String dialectId) throws InvalidSettingsException {
        validate(attributeValues, variableContext, true, dbTypeId, driverId, dialectId);
    }

    /**
     * Validates raw attribute values without access to external resources or taking the definitions into account.
     *
     * @param attributeValues the holder of the attribute values to validate.
     * @param dbTypeId the ID of the database type.
     * @param driverId the ID of the driver.
     * @param dialectId the ID of the dialect.
     * @throws InvalidSettingsException if a required value is not available.
     */
    public static void validateWithoutExternalResources(final Map<String, Serializable> attributeValues,
        final String dbTypeId, final String driverId, final String dialectId) throws InvalidSettingsException {
        validate(attributeValues, null, false, dbTypeId, driverId, dialectId);
    }

    private static void validate(final Map<String, Serializable> attributeValues, final VariableContext variableContext,
        final boolean includingExternalResources, final String dbTypeId, final String driverId, final String dialectId)
        throws InvalidSettingsException {
        requireNonNull(attributeValues, "attributeValues");
        if (includingExternalResources) {
            requireNonNull(variableContext, "variableContext");
        }
        final Map<String, Set<String>> matchingEntryKeys = getCaseInsensitivelyMatchingEntryKeys(attributeValues,
            DBDriverRegistry.getInstance().getLowerCaseReservedDriverAttributeEntryKeys(driverId));
        if (!matchingEntryKeys.isEmpty()) {
            final Map<String, Attribute<?>> attributeIdToAttribute = gatherAttributes(dbTypeId, driverId, dialectId);
            final StringBuilder messageBuilder =
                new StringBuilder(matchingEntryKeys.size() == 1 ? "An attribute contains" : "Attributes contain")
                    .append(" reserved entry keys:");
            for (final Map.Entry<String, Set<String>> entry : matchingEntryKeys.entrySet()) {
                final String attributeId = entry.getKey();
                final Attribute<?> attribute = attributeIdToAttribute.get(attributeId);
                final String attributeLabel = attribute == null ? "(ID: " + attributeId + ')' : attribute.getLabel();
                messageBuilder.append('\n').append(attributeLabel).append(": ").append(entry.getValue());
            }
            throw new InvalidSettingsException(messageBuilder.toString());
        }
        for (final Serializable value : attributeValues.values()) {
            if (value instanceof DerivableProperties) {
                try {
                    if (includingExternalResources) {
                        ((DerivableProperties)value).validate(variableContext);
                    } else {
                        ((DerivableProperties)value).validateWithoutExternalResources();
                    }
                } catch (final IllegalStateException exception) {
                    throw new InvalidSettingsException(exception.getMessage(), exception);
                }
            }
        }
    }

    private static void addDerivableProperties(final ConfigWO config, final String key,
        final DerivableProperties value) {
        final ConfigWO propertiesConfig = config.addConfig(key);
        final ConfigWO valueConfig = propertiesConfig.addConfig("values");
        final ConfigWO typeConfig = propertiesConfig.addConfig("types");
        for (final Map.Entry<String, Value> entry : value.entrySet()) {
            final String propertyKey = entry.getKey();
            final Value derivableValue = entry.getValue();
            valueConfig.addString(propertyKey, derivableValue.getValue());
            typeConfig.addString(propertyKey, derivableValue.getType().name());
        }
    }

    private static DerivableProperties getDerivableProperties(final ConfigRO config, final String key)
        throws InvalidSettingsException {
        final ConfigRO propertiesConfig = config.getConfig(key);
        final ConfigRO valueConfig = propertiesConfig.getConfig("values");
        final ConfigRO typeConfig = propertiesConfig.getConfig("types");
        final DerivableProperties properties = new DerivableProperties();
        for (final String propertyKey : valueConfig.keySet()) {
            final ValueType type;
            if (typeConfig.containsKey(propertyKey)) {
                final String typeString = typeConfig.getString(propertyKey);
                ValueType typeValue;
                try {
                    typeValue = ValueType.valueOf(typeString);
                } catch (final IllegalArgumentException exception) {
                    typeValue = ValueType.LITERAL;
                }
                type = typeValue;
            } else {
                type = ValueType.LITERAL;
            }
            properties.setDerivableProperty(propertyKey, type, valueConfig.getString(propertyKey));
        }
        return properties;
    }

    @SuppressWarnings({"rawtypes", "unchecked"}) // The Properties argument is known to be Map<String, String>.
    private static void addProperties(final ConfigWO config, final String key, final Properties value) {
        final ConfigWO propertiesConfig = config.addConfig(key);
        ((Map<String, String>)(Map)value).forEach(propertiesConfig::addString);
    }

    private static void addTimeZoneId(final ConfigWO config, final String key, final ZoneId value) {
        config.addString(key, value.getId());
    }

    private static Map<String, Attribute<?>> gatherAttributes(final DBType dbType, final DBDriverWrapper driverWrapper,
        final DBSQLDialectFactory dialectFactory) {
        final Map<String, Attribute<?>> result = new HashMap<>();
        if (dbType != null) {
            DBAgentRegistry.getInstance().getFactories(dbType)
                .forEach((agentType, factory) -> factory.getAttributes(agentType).getReadOnlyAndEditableAttributes()
                    .forEach(attribute -> result.put(attribute.getId(), attribute)));
        }
        if (dialectFactory != null) {
            dialectFactory.getAttributes().getReadOnlyAndEditableAttributes()
                .forEach(attribute -> result.put(attribute.getId(), attribute));
        }
        if (driverWrapper != null) {
            driverWrapper.getAttributes().getReadOnlyAndEditableAttributes()
                .forEach(attribute -> result.put(attribute.getId(), attribute));
        }
        return result.isEmpty() ? Collections.emptyMap() : Collections.unmodifiableMap(result);
    }

    /**
     * Gathers all the available editable and read-only attributes available for the given IDs. (Hidden attributes are
     * not included.)
     *
     * @param dbTypeId the ID of the database type.
     * @param driverId the ID of the driver.
     * @param dialectId the ID of the dialect.
     * @return a mapping of attribute IDs to attributes.
     */
    private static Map<String, Attribute<?>> gatherAttributes(final String dbTypeId, final String driverId,
        final String dialectId) {
        final DBType dbType =
            dbTypeId == null ? null : DBTypeRegistry.getInstance().getRegisteredDBType(dbTypeId).orElse(null);
        final DBDriverWrapper driverWrapper =
            driverId == null ? null : DBDriverRegistry.getInstance().getDriver(driverId).orElse(null);
        final DBSQLDialectFactory dialectFactory = dbType == null || dialectId == null ? null
            : DBSQLDialectRegistry.getInstance().getFactory(dbType, dialectId).orElse(null);
        return gatherAttributes(dbType, driverWrapper, dialectFactory);
    }

    private static Properties getProperties(final ConfigRO config, final String key) throws InvalidSettingsException {
        final ConfigRO propertiesConfig = config.getConfig(key);
        final Properties properties = new Properties();
        for (final String propertyKey : propertiesConfig.keySet()) {
            properties.setProperty(propertyKey, propertiesConfig.getString(propertyKey));
        }
        return properties;
    }

    private static ZoneId getTimeZoneId(final ConfigRO config, final String key) throws InvalidSettingsException {
        return ZoneId.of(config.getString(key));
    }

    private static <T extends Serializable> void injectEditableValue(final Attribute<T> attribute,
        final Map<String, Serializable> attributeValues) {
        if (attribute.isEditable()) {
            final String attributeId = attribute.getId();
            final Object value = attributeValues.get(attributeId);
            boolean hasBeenSet = false;
            if (value != null || attributeValues.containsKey(attributeId)) {
                final Class<T> valueType = attribute.getValueType();
                if (value == null || valueType.isInstance(value)) {
                    attribute.setValue(valueType.cast(value), InvalidValueAction.SET_DEFAULT);
                    hasBeenSet = true;
                } else if (value instanceof String) {
                    attribute.setValueFromString((String)value, InvalidValueAction.SET_DEFAULT);
                    hasBeenSet = true;
                } else if (valueType == DerivableProperties.class && value instanceof Properties) {
                    attribute.setValue(valueType.cast(new DerivableProperties((Properties)value)),
                        InvalidValueAction.SET_DEFAULT);
                    hasBeenSet = true;
                } else if (LOGGER.isDebugEnabled()) {
                    LOGGER.debug("Could not inject the value of attribute " + attribute.getId() + " of type "
                        + valueType.getTypeName() + ". Received value type: " + value.getClass().getTypeName());
                }
            }
            if (!hasBeenSet) {
                attribute.setValue(attribute.getDefaultValue(), InvalidValueAction.SET_DEFAULT);
            }
        }
    }

    private Attributes() {
        throw new UnsupportedOperationException();
    }
}
