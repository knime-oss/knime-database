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

package org.knime.node.datatype.mapping;

import static java.util.Objects.requireNonNull;
import static org.apache.commons.lang3.StringUtils.isBlank;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.knime.core.data.DataType;
import org.knime.core.data.convert.map.ConsumerRegistry;
import org.knime.core.data.convert.map.ConsumptionPath;
import org.knime.core.data.convert.map.ProducerRegistry;
import org.knime.core.data.convert.map.ProductionPath;
import org.knime.core.data.convert.util.SerializeUtil;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.config.ConfigRO;
import org.knime.core.node.config.ConfigWO;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.datatype.mapping.DataTypeMappingService;

/**
 * Raw data of a {@link DataTypeMappingConfiguration}. Instances of this type are immutable.
 *
 * @author Noemi Balassa
 */
public final class DataTypeMappingConfigurationData {

    private static final DataTypeMappingConfigurationData EMPTY = new DataTypeMappingConfigurationData();

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DataTypeMappingConfigurationData.class);

    private static final String SETTINGS_KEY_CONSUMPTION_PATH = "consumption_path";

    private static final String SETTINGS_KEY_EXTERNAL_TYPE = "external_type";

    private static final String SETTINGS_KEY_INTERMEDIATE_TYPE = "intermediate_type";

    private static final String SETTINGS_KEY_NAME = "name";

    private static final String SETTINGS_KEY_NAME_TO_TYPE_MAPPING_RULE = "name_to_type_mapping_rule_";

    private static final String SETTINGS_KEY_NAME_TO_TYPE_MAPPING_RULES = "name_to_type_mapping_rules";

    private static final String SETTINGS_KEY_PRODUCTION_PATH = "production_path";

    private static final String SETTINGS_KEY_REGEX = "regex";

    private static final String SETTINGS_KEY_ROOT = "data_type_mapping";

    private static final String SETTINGS_KEY_TYPE = "type";

    private static final String SETTINGS_KEY_TYPE_TO_TYPE_MAPPING_RULE = "type_to_type_mapping_rule_";

    private static final String SETTINGS_KEY_TYPE_TO_TYPE_MAPPING_RULES = "type_to_type_mapping_rules";

    /**
     * Gets an empty {@link DataTypeMappingConfigurationData}.
     *
     * @return a {@link DataTypeMappingConfigurationData} object.
     */
    public static DataTypeMappingConfigurationData empty() {
        return EMPTY;
    }

    /**
     * Creates a {@link DataTypeMappingConfigurationData} from a {@link DataTypeMappingConfiguration}.
     *
     * @param <X> the type whose instances describe the external data types the configuration contains mappings to or
     *            from.
     * @param configuration the data type mapping configuration whose data to extract.
     * @return a {@link DataTypeMappingConfigurationData} object.
     */
    public static <X> DataTypeMappingConfigurationData from(final DataTypeMappingConfiguration<X> configuration) {
        return new DataTypeMappingConfigurationData(configuration);
    }

    /**
     * Creates a {@link DataTypeMappingConfigurationData} from a node settings data object.
     *
     * @param settings the node setting to get the type mapping data from.
     * @return a {@link DataTypeMappingConfigurationData} object.
     */
    public static DataTypeMappingConfigurationData from(final NodeSettingsRO settings) {
        return new DataTypeMappingConfigurationData(settings);
    }

    private static String loadColumnName(final ConfigRO ruleSettings, final Collection<String> errorMessages) {
        String columnName = null;
        try {
            columnName = ruleSettings.getString(SETTINGS_KEY_NAME);
            if (isBlank(columnName)) {
                columnName = null;
                final String message = "The column name is blank.";
                errorMessages.add(message);
                LOGGER.warn(message);
            }
        } catch (final InvalidSettingsException exception) {
            final String message = "The column name is missing.";
            errorMessages.add(message);
            LOGGER.warn(message, exception);
        }
        return columnName;
    }

    private static ConsumptionPath loadConsumptionPath(final ConfigRO ruleSettings,
        final ConsumerRegistry<?, ?> consumerRegistry, final Collection<String> errorMessages) {
        ConsumptionPath consumptionPath = null;
        try {
            final Optional<ConsumptionPath> loadedPath =
                SerializeUtil.loadConsumptionPath(ruleSettings, consumerRegistry, SETTINGS_KEY_CONSUMPTION_PATH);
            if (loadedPath.isPresent()) {
                consumptionPath = loadedPath.get();
            } else {
                final String message = "The consumption path is not available.";
                errorMessages.add(message);
                LOGGER.warn(message);
            }
        } catch (final Throwable throwable) {
            final String message = "The consumption path could not be resolved.";
            errorMessages.add(message);
            LOGGER.warn(message, throwable);
        }
        return consumptionPath;
    }

    private static <X> X loadExternalType(final ConfigRO ruleSettings,
        final DataTypeMappingService<X, ?, ?> mappingService, final Collection<String> errorMessages) {
        X externalType = null;
        try {
            final String externalTypeString = ruleSettings.getString(SETTINGS_KEY_EXTERNAL_TYPE);
            try {
                externalType = mappingService.convertStringToExternalType(externalTypeString);
            } catch (final Throwable throwable) {
                errorMessages.add("The external type could not be resolved.");
                LOGGER.warn("The external type could not be resolved: \"" + externalTypeString + '"', throwable);
            }
        } catch (final InvalidSettingsException exception) {
            final String message = "The external type is missing.";
            errorMessages.add(message);
            LOGGER.warn(message, exception);
        }
        return externalType;
    }

    private static Class<?> loadIntermediateType(final ConfigRO ruleSettings, final Collection<String> errorMessages) {
        Class<?> intermediateType = null;
        try {
            final String intermediateTypeClassName = ruleSettings.getString(SETTINGS_KEY_INTERMEDIATE_TYPE);
            try {
                intermediateType = Class.forName(intermediateTypeClassName, false,
                    DataTypeMappingConfigurationData.class.getClassLoader());
            } catch (final Throwable throwable) {
                errorMessages.add("The intermediate type could not be resolved.");
                LOGGER.warn(
                    "The intermediate type could not be resolved: "
                        + (intermediateTypeClassName == null ? null : '"' + intermediateTypeClassName + '"'),
                    throwable);
            }
        } catch (final InvalidSettingsException exception) {
            final String message = "The intermediate type is missing.";
            errorMessages.add(message);
            LOGGER.warn(message, exception);
        }
        return intermediateType;
    }

    private static DataType loadKnimeType(final ConfigRO ruleSettings, final Collection<String> errorMessages) {
        DataType knimeType = null;
        try {
            knimeType = DataType.load(ruleSettings.getConfig(SETTINGS_KEY_TYPE));
        } catch (final Throwable throwable) {
            final String message = "The KNIME type could not be resolved.";
            errorMessages.add(message);
            LOGGER.warn(message, throwable);
        }
        return knimeType;
    }

    private static <X> void loadNameRules(final ConfigRO settings, final DataTypeMappingConfiguration<X> configuration,
        final boolean externalToKnime) throws InvalidSettingsException {
        if (settings.containsKey(SETTINGS_KEY_NAME_TO_TYPE_MAPPING_RULES)) {
            final DataTypeMappingService<X, ?, ?> mappingService = configuration.getMappingService();
            final ConfigRO nameRuleSettings = settings.getConfig(SETTINGS_KEY_NAME_TO_TYPE_MAPPING_RULES);
            final Collection<String> errorMessages = new ArrayList<>();
            if (externalToKnime) {
                final ProducerRegistry<X, ?> producerRegistry = mappingService.getProducerRegistry();
                for (final String key : nameRuleSettings) {
                    errorMessages.clear();
                    final ConfigRO ruleSettings = nameRuleSettings.getConfig(key);
                    final String columnName = loadColumnName(ruleSettings, errorMessages);
                    final boolean regex = loadRegex(ruleSettings, errorMessages);
                    final ProductionPath productionPath =
                        loadProductionPath(ruleSettings, producerRegistry, errorMessages);
                    if (errorMessages.isEmpty()) {
                        configuration.addRule(columnName, regex, productionPath);
                    } else {
                        configuration.addInvalidRule(columnName, regex,
                            loadExternalType(ruleSettings, mappingService, errorMessages),
                            loadIntermediateType(ruleSettings, errorMessages),
                            loadKnimeType(ruleSettings, errorMessages), // Forced line break.
                            errorMessages);
                    }
                }
            } else {
                final ConsumerRegistry<X, ?> consumerRegistry = mappingService.getConsumerRegistry();
                for (final String key : nameRuleSettings) {
                    errorMessages.clear();
                    final ConfigRO ruleSettings = nameRuleSettings.getConfig(key);
                    final String columnName = loadColumnName(ruleSettings, errorMessages);
                    final boolean regex = loadRegex(ruleSettings, errorMessages);
                    final ConsumptionPath consumptionPath =
                        loadConsumptionPath(ruleSettings, consumerRegistry, errorMessages);
                    final DataType knimeType = loadKnimeType(ruleSettings, errorMessages);
                    if (errorMessages.isEmpty()) {
                        configuration.addRule(columnName, regex, knimeType, consumptionPath);
                    } else {
                        configuration.addInvalidRule(columnName, regex, knimeType,
                            loadIntermediateType(ruleSettings, errorMessages),
                            loadExternalType(ruleSettings, mappingService, errorMessages), // Forced line break.
                            errorMessages);
                    }
                }
            }
        }
    }

    private static ProductionPath loadProductionPath(final ConfigRO ruleSettings,
        final ProducerRegistry<?, ?> producerRegistry, final Collection<String> errorMessages) {
        ProductionPath productionPath = null;
        try {
            final Optional<ProductionPath> loadedPath =
                SerializeUtil.loadProductionPath(ruleSettings, producerRegistry, SETTINGS_KEY_PRODUCTION_PATH);
            if (loadedPath.isPresent()) {
                productionPath = loadedPath.get();
            } else {
                final String message = "The production path is not available.";
                errorMessages.add(message);
                LOGGER.warn(message);
            }
        } catch (final Throwable throwable) {
            final String message = "The production path could not be resolved.";
            errorMessages.add(message);
            LOGGER.warn(message, throwable);
        }
        return productionPath;
    }

    private static boolean loadRegex(final ConfigRO ruleSettings, final Collection<String> errorMessages) {
        boolean regex = false;
        try {
            regex = ruleSettings.getBoolean(SETTINGS_KEY_REGEX);
        } catch (final InvalidSettingsException exception) {
            final String message = "The regular expression flag is missing.";
            errorMessages.add(message);
            LOGGER.warn(message, exception);
        }
        return regex;
    }

    private static <X> void loadTypeRules(final ConfigRO settings, final DataTypeMappingConfiguration<X> configuration,
        final boolean externalToKnime) throws InvalidSettingsException {
        if (settings.containsKey(SETTINGS_KEY_TYPE_TO_TYPE_MAPPING_RULES)) {
            final DataTypeMappingService<X, ?, ?> mappingService = configuration.getMappingService();
            final ConfigRO typeRuleSettings = settings.getConfig(SETTINGS_KEY_TYPE_TO_TYPE_MAPPING_RULES);
            final Collection<String> errorMessages = new ArrayList<>();
            if (externalToKnime) {
                final ProducerRegistry<X, ?> producerRegistry = mappingService.getProducerRegistry();
                for (final String key : typeRuleSettings) {
                    errorMessages.clear();
                    final ConfigRO ruleSettings = typeRuleSettings.getConfig(key);
                    final ProductionPath productionPath =
                        loadProductionPath(ruleSettings, producerRegistry, errorMessages);
                    if (errorMessages.isEmpty()) {
                        configuration.addRule(productionPath);
                    } else {
                        configuration.addInvalidRule(loadExternalType(ruleSettings, mappingService, errorMessages),
                            loadIntermediateType(ruleSettings, errorMessages),
                            loadKnimeType(ruleSettings, errorMessages), // Forced line break.
                            errorMessages);
                    }
                }
            } else {
                final ConsumerRegistry<X, ?> consumerRegistry = mappingService.getConsumerRegistry();
                for (final String key : typeRuleSettings) {
                    errorMessages.clear();
                    final ConfigRO ruleSettings = typeRuleSettings.getConfig(key);
                    final ConsumptionPath consumptionPath =
                        loadConsumptionPath(ruleSettings, consumerRegistry, errorMessages);
                    final DataType knimeType = loadKnimeType(ruleSettings, errorMessages);
                    if (errorMessages.isEmpty()) {
                        configuration.addRule(knimeType, consumptionPath);
                    } else {
                        configuration.addInvalidRule(knimeType, // Forced line break.
                            loadIntermediateType(ruleSettings, errorMessages),
                            loadExternalType(ruleSettings, mappingService, errorMessages), // Forced line break.
                            errorMessages);
                    }
                }
            }
        }
    }

    private static void saveConsumptionPath(final ConfigWO ruleSettings,
        final DataTypeMappingConfiguration<?>.Rule rule) {
        final ConsumptionPath consumptionPath = rule.getConsumptionPath();
        if (consumptionPath != null) {
            SerializeUtil.storeConsumptionPath(consumptionPath, ruleSettings, SETTINGS_KEY_CONSUMPTION_PATH);
        }
    }

    private static <X> void saveExternalType(final ConfigWO ruleSettings,
        final DataTypeMappingConfiguration<X>.Rule rule, final DataTypeMappingService<X, ?, ?> mappingService) {
        final X externalType = rule.getExternalType();
        if (externalType != null) {
            ruleSettings.addString(SETTINGS_KEY_EXTERNAL_TYPE,
                mappingService.convertExternalTypeToString(externalType));
        }
    }

    private static void saveIntermediateType(final ConfigWO ruleSettings,
        final DataTypeMappingConfiguration<?>.Rule rule) {
        final Class<?> intermediateType = rule.getIntermediateType();
        if (intermediateType != null) {
            ruleSettings.addString(SETTINGS_KEY_INTERMEDIATE_TYPE, intermediateType.getName());
        }
    }

    private static void saveKnimeType(final ConfigWO ruleSettings, final DataTypeMappingConfiguration<?>.Rule rule) {
        final DataType knimeType = rule.getKnimeType();
        if (knimeType != null) {
            knimeType.save(ruleSettings.addConfig(SETTINGS_KEY_TYPE));
        }
    }

    private static <X> void saveNameRules(final ConfigWO settings, final DataTypeMappingConfiguration<X> configuration,
        final boolean externalToKnime) {
        final List<DataTypeMappingConfiguration<X>.Rule> rules = configuration.getNameRules();
        if (!rules.isEmpty()) {
            final DataTypeMappingService<X, ?, ?> mappingService = configuration.getMappingService();
            final ConfigWO nameRuleSettings = settings.addConfig(SETTINGS_KEY_NAME_TO_TYPE_MAPPING_RULES);
            int i = 0;
            if (externalToKnime) {
                for (final DataTypeMappingConfiguration<X>.Rule rule : rules) {
                    final ConfigWO ruleSettings =
                        nameRuleSettings.addConfig(SETTINGS_KEY_NAME_TO_TYPE_MAPPING_RULE + i++);
                    // Column name
                    ruleSettings.addString(SETTINGS_KEY_NAME, rule.getColumnName());
                    // Regular expression flag
                    ruleSettings.addBoolean(SETTINGS_KEY_REGEX, rule.isRegex());
                    saveExternalType(ruleSettings, rule, mappingService);
                    saveIntermediateType(ruleSettings, rule);
                    saveKnimeType(ruleSettings, rule);
                    saveProductionPath(ruleSettings, rule);
                }
            } else {
                for (final DataTypeMappingConfiguration<X>.Rule rule : rules) {
                    final ConfigWO ruleSettings =
                        nameRuleSettings.addConfig(SETTINGS_KEY_NAME_TO_TYPE_MAPPING_RULE + i++);
                    // Column name
                    ruleSettings.addString(SETTINGS_KEY_NAME, rule.getColumnName());
                    // Regular expression flag
                    ruleSettings.addBoolean(SETTINGS_KEY_REGEX, rule.isRegex());
                    saveKnimeType(ruleSettings, rule);
                    saveIntermediateType(ruleSettings, rule);
                    saveExternalType(ruleSettings, rule, mappingService);
                    saveConsumptionPath(ruleSettings, rule);
                }
            }
        }
    }

    private static void saveProductionPath(final ConfigWO ruleSettings,
        final DataTypeMappingConfiguration<?>.Rule rule) {
        final ProductionPath productionPath = rule.getProductionPath();
        if (productionPath != null) {
            SerializeUtil.storeProductionPath(productionPath, ruleSettings, SETTINGS_KEY_PRODUCTION_PATH);
        }
    }

    private static <X> void saveTypeRules(final ConfigWO settings, final DataTypeMappingConfiguration<X> configuration,
        final boolean externalToKnime) {
        final List<DataTypeMappingConfiguration<X>.Rule> rules = configuration.getTypeRules();
        if (!rules.isEmpty()) {
            final DataTypeMappingService<X, ?, ?> mappingService = configuration.getMappingService();
            final ConfigWO typeRuleSettings = settings.addConfig(SETTINGS_KEY_TYPE_TO_TYPE_MAPPING_RULES);
            int i = 0;
            if (externalToKnime) {
                for (final DataTypeMappingConfiguration<X>.Rule rule : rules) {
                    final ConfigWO ruleSettings =
                        typeRuleSettings.addConfig(SETTINGS_KEY_TYPE_TO_TYPE_MAPPING_RULE + i++);
                    saveExternalType(ruleSettings, rule, mappingService);
                    saveIntermediateType(ruleSettings, rule);
                    saveKnimeType(ruleSettings, rule);
                    saveProductionPath(ruleSettings, rule);
                }
            } else {
                for (final DataTypeMappingConfiguration<X>.Rule rule : rules) {
                    final ConfigWO ruleSettings =
                        typeRuleSettings.addConfig(SETTINGS_KEY_TYPE_TO_TYPE_MAPPING_RULE + i++);
                    saveKnimeType(ruleSettings, rule);
                    saveIntermediateType(ruleSettings, rule);
                    saveExternalType(ruleSettings, rule, mappingService);
                    saveConsumptionPath(ruleSettings, rule);
                }
            }
        }
    }

    private final NodeSettings m_data;

    private DataTypeMappingConfigurationData() {
        m_data = null;
    }

    private <X> DataTypeMappingConfigurationData(final DataTypeMappingConfiguration<X> configuration) {
        final boolean externalToKnime =
            requireNonNull(configuration, "configuration").getDirection() == DataTypeMappingDirection.EXTERNAL_TO_KNIME;
        final NodeSettings data = new NodeSettings(SETTINGS_KEY_ROOT);
        m_data = data;
        saveNameRules(data, configuration, externalToKnime);
        saveTypeRules(data, configuration, externalToKnime);
    }

    private DataTypeMappingConfigurationData(final NodeSettingsRO settings) {
        requireNonNull(settings, "settings");
        final NodeSettings data = new NodeSettings(SETTINGS_KEY_ROOT);
        m_data = data;
        try {
            if (settings.containsKey(SETTINGS_KEY_NAME_TO_TYPE_MAPPING_RULES)) {
                settings.getConfig(SETTINGS_KEY_NAME_TO_TYPE_MAPPING_RULES)
                    .copyTo(data.addConfig(SETTINGS_KEY_NAME_TO_TYPE_MAPPING_RULES));
            }
            if (settings.containsKey(SETTINGS_KEY_TYPE_TO_TYPE_MAPPING_RULES)) {
                settings.getConfig(SETTINGS_KEY_TYPE_TO_TYPE_MAPPING_RULES)
                    .copyTo(data.addConfig(SETTINGS_KEY_TYPE_TO_TYPE_MAPPING_RULES));
            }
        } catch (final InvalidSettingsException exception) {
            LOGGER.coding(exception.getMessage(), exception);
        }
    }

    /**
     * Creates a resolved data type mapping configuration from this configuration data.
     *
     * @param <X> the type whose instances describe the external data types the configuration contains mappings to or
     *            from.
     * @param mappingService the data type mapping service to use for creating and resolving the mapping configuration.
     * @param mappingDirection the direction of the data type mapping.
     * @return a {@link DataTypeMappingConfiguration} object.
     * @throws InvalidSettingsException if this data cannot be loaded.
     */
    public <X> DataTypeMappingConfiguration<X> resolve(final DataTypeMappingService<X, ?, ?> mappingService,
        final DataTypeMappingDirection mappingDirection) throws InvalidSettingsException {
        final DataTypeMappingConfiguration<X> dataTypeMappingConfiguration =
            requireNonNull(mappingService, "mappingService").createMappingConfiguration(mappingDirection);
        final boolean externalToKnime = mappingDirection == DataTypeMappingDirection.EXTERNAL_TO_KNIME;
        final NodeSettings data = m_data;
        if (data != null) {
            loadNameRules(data, dataTypeMappingConfiguration, externalToKnime);
            loadTypeRules(data, dataTypeMappingConfiguration, externalToKnime);
        }
        return dataTypeMappingConfiguration;
    }

    /**
     * Copies this data type mapping configuration data into a node setting data object.
     *
     * @param settings the node setting to copy the type mapping data into.
     */
    public void copyTo(final NodeSettingsWO settings) {
        final NodeSettings data = m_data;
        if (data != null) {
            m_data.copyTo(settings);
        }
    }

}
