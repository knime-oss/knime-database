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
 *   May 25, 2018 (Noemi_Balassa): created
 */
package org.knime.node.datatype.mapping;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.data.DataType;
import org.knime.core.data.convert.datacell.JavaToDataCellConverterFactory;
import org.knime.core.data.convert.map.CellValueConsumerFactory;
import org.knime.core.data.convert.map.ConsumerRegistry;
import org.knime.core.data.convert.map.ConsumptionPath;
import org.knime.core.data.convert.map.Destination;
import org.knime.core.data.convert.map.ProducerRegistry;
import org.knime.core.data.convert.map.ProductionPath;
import org.knime.core.data.convert.util.SerializeUtil;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.config.Config;
import org.knime.core.node.config.ConfigRO;
import org.knime.core.node.config.ConfigWO;
import org.knime.core.node.defaultnodesettings.SettingsModel;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.datatype.mapping.DataTypeMappingService;

/**
 * Model for data type mapping settings.
 *
 * @param <X> the type whose instances describe the external data types.
 * @author Noemi Balassa
 */
public abstract class SettingsModelDataTypeMapping<X> extends SettingsModel {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(SettingsModelDataTypeMapping.class);

    private static final String SETTINGS_KEY_CONSUMPTION_PATH = "consumption_path";

    private static final String SETTINGS_KEY_EXTERNAL_TYPE = "external_type";

    private static final String SETTINGS_KEY_INTERMEDIATE_TYPE = "intermediate_type";

    private static final String SETTINGS_KEY_NAME = "name";

    private static final String SETTINGS_KEY_NAME_TO_TYPE_MAPPING_RULE = "name_to_type_mapping_rule_";

    private static final String SETTINGS_KEY_NAME_TO_TYPE_MAPPING_RULES = "name_to_type_mapping_rules";

    private static final String SETTINGS_KEY_MAPPING_PATH_END = "mapping_path_end";

    private static final String SETTINGS_KEY_PRODUCTION_PATH = "production_path";

    private static final String SETTINGS_KEY_REGEX = "regex";

    private static final String SETTINGS_KEY_TYPE = "type";

    private static final String SETTINGS_KEY_TYPE_TO_TYPE_MAPPING_RULE = "type_to_type_mapping_rule_";

    private static final String SETTINGS_KEY_TYPE_TO_TYPE_MAPPING_RULES = "type_to_type_mapping_rules";

    private final String m_configName;

    private final String m_externalTypeColumnName;

    private final DataTypeMappingDirection m_mappingDirection;

    private DataTypeMappingConfiguration<X> m_dataTypeMappingConfiguration;

    private boolean m_typemappingNode;

    /**
     * Constructs a {@link SettingsModelDataTypeMapping}.
     *
     * @param configName the identifier of the model's {@link Config} in node settings objects.
     * @param externalTypeColumnName the name of the column that contains the external types.
     * @param mappingDirection the direction of the data type mapping.
     */
    protected SettingsModelDataTypeMapping(final String configName, final String externalTypeColumnName,
        final DataTypeMappingDirection mappingDirection) {
        if (StringUtils.isBlank(Objects.requireNonNull(configName, "configName"))) {
            throw new IllegalArgumentException("configName must not be blank.");
        }
        m_configName = configName;
        if (StringUtils.isBlank(Objects.requireNonNull(externalTypeColumnName, "externalTypeColumnName"))) {
            throw new IllegalArgumentException("externalTypeColumnName must not be blank.");
        }
        m_externalTypeColumnName = externalTypeColumnName;
        m_mappingDirection = Objects.requireNonNull(mappingDirection, "mappingDirection");
        m_typemappingNode = false;
    }

    /**
     * Constructs a {@link SettingsModelDataTypeMapping}.
     *
     * @param configName the identifier of the model's {@link Config} in node settings objects.
     * @param externalTypeColumnName the name of the column that contains the external types.
     * @param mappingDirection the direction of the data type mapping.
     * @param newNode if new datatype mapping node
     */
    protected SettingsModelDataTypeMapping(final String configName, final String externalTypeColumnName,
        final DataTypeMappingDirection mappingDirection, final boolean newNode) {
        if (StringUtils.isBlank(Objects.requireNonNull(configName, "configName"))) {
            throw new IllegalArgumentException("configName must not be blank.");
        }
        m_configName = configName;
        if (StringUtils.isBlank(Objects.requireNonNull(externalTypeColumnName, "externalTypeColumnName"))) {
            throw new IllegalArgumentException("externalTypeColumnName must not be blank.");
        }
        m_externalTypeColumnName = externalTypeColumnName;
        m_mappingDirection = Objects.requireNonNull(mappingDirection, "mappingDirection");
        m_typemappingNode = newNode;
    }

    /**
     * Constructs a {@link SettingsModelDataTypeMapping} based on an existing instance.
     *
     * @param original the {@link SettingsModelDataTypeMapping} to copy.
     */
    protected SettingsModelDataTypeMapping(final SettingsModelDataTypeMapping<X> original) {
        m_configName = original.m_configName;
        m_externalTypeColumnName = original.m_externalTypeColumnName;
        m_mappingDirection = original.m_mappingDirection;
    }

    /**
     * Gets the configuration that contains the data type mapping rules.
     *
     * @return a {@link DataTypeMappingConfiguration} object.
     */
    public DataTypeMappingConfiguration<X> getDataTypeMappingConfiguration() {
        DataTypeMappingConfiguration<X> dataTypeMappingConfiguration = m_dataTypeMappingConfiguration;
        if (dataTypeMappingConfiguration == null) {
            dataTypeMappingConfiguration =
                //TODO AP-10488 change default to empty
                Objects.requireNonNull(m_typemappingNode ? getEmptyDataTypeMappingConfiguration()
                    : getDefaultDataTypeMappingConfiguration(), "dataTypeMappingConfiguration");
            m_dataTypeMappingConfiguration = dataTypeMappingConfiguration;
        }
        return dataTypeMappingConfiguration;
    }

    /**
     * Gets the direction of the data type mapping.
     *
     * @return the direction of the data type mapping.
     */
    public final DataTypeMappingDirection getDataTypeMappingDirection() {
        return m_mappingDirection;
    }

    /**
     * Sets the configuration that contains the data type mapping rules.
     *
     * @param dataTypeMappingConfiguration the {@link DataTypeMappingConfiguration} object to set.
     */
    public void setDataTypeMappingConfiguration(final DataTypeMappingConfiguration<X> dataTypeMappingConfiguration) {
        m_dataTypeMappingConfiguration = dataTypeMappingConfiguration;
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + " ('" + m_configName + "')";
    }

    /**
     * Converts an instance of the type whose instances describe the external data types into a string that can be
     * converted back by {@link #convertStringToExternalType(String)}.
     *
     * @param externalType the object to convert to a string.
     * @return a string.
     */
    protected abstract String convertExternalTypeToString(X externalType);

    /**
     * Converts the argument string into an instance of the type whose instances describe the external data types.
     *
     * @param string the string to convert into an object.
     * @return an object that describes an external data type.
     */
    protected abstract X convertStringToExternalType(String string);

    @Override
    protected String getConfigName() {
        return m_configName;
    }

    /**
     * Gets the name of the column that contains the external types.
     *
     * @return the name of the column that contains the external types.
     */
    protected String getExternalTypeColumnName() {
        return m_externalTypeColumnName;
    }

    /**
     * Gets the data type mapping service for the external type.
     *
     * @param <D> the type that represents the external destination.
     * @return a non-{@code null} {@link DataTypeMappingService} object.
     */
    protected abstract <D extends Destination<X>> DataTypeMappingService<X, ?, D> getDataTypeMappingService();

    @Override
    protected String getModelTypeID() {
        return "SMID_dataTypeMapping";
    }

    @Override
    protected void loadSettingsForDialog(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {
        try {
            if (settings.containsKey(m_configName)) {
                final ConfigRO mappingSettings = settings.getConfig(m_configName);
                final DataTypeMappingConfiguration<X> dataTypeMappingConfiguration =
                    getDataTypeMappingService().createMappingConfiguration(m_mappingDirection);
                final boolean externalToKnime = m_mappingDirection == DataTypeMappingDirection.EXTERNAL_TO_KNIME;
                loadTypeRules(mappingSettings, dataTypeMappingConfiguration, externalToKnime);
                loadNameRules(mappingSettings, dataTypeMappingConfiguration, externalToKnime);
                m_dataTypeMappingConfiguration = dataTypeMappingConfiguration;
            } else {
                // Default mapping rules
                m_dataTypeMappingConfiguration = null;
            }
        } catch (final InvalidSettingsException exception) {
            throw new NotConfigurableException(exception.getMessage());
        }
    }

    @Override
    protected void loadSettingsForModel(final NodeSettingsRO settings) throws InvalidSettingsException {
        if (settings.containsKey(m_configName)) {
            final ConfigRO mappingSettings = settings.getConfig(m_configName);
            final DataTypeMappingConfiguration<X> dataTypeMappingConfiguration =
                getDataTypeMappingService().createMappingConfiguration(m_mappingDirection);
            final boolean externalToKnime = m_mappingDirection == DataTypeMappingDirection.EXTERNAL_TO_KNIME;
            loadTypeRules(mappingSettings, dataTypeMappingConfiguration, externalToKnime);
            loadNameRules(mappingSettings, dataTypeMappingConfiguration, externalToKnime);
            m_dataTypeMappingConfiguration = dataTypeMappingConfiguration;
        }
    }

    @Override
    protected void saveSettingsForDialog(final NodeSettingsWO settings) throws InvalidSettingsException {
        saveSettingsForModel(settings);
    }

    @Override
    protected void saveSettingsForModel(final NodeSettingsWO settings) {
        final DataTypeMappingConfiguration<X> dataTypeMappingConfiguration = m_dataTypeMappingConfiguration;
        if (dataTypeMappingConfiguration != null) { // Do not create settings for the default configuration.
            final ConfigWO mappingSettings = settings.addConfig(m_configName);
            final boolean externalToKnime = m_mappingDirection == DataTypeMappingDirection.EXTERNAL_TO_KNIME;
            saveTypeRules(mappingSettings, dataTypeMappingConfiguration, externalToKnime);
            saveNameRules(mappingSettings, dataTypeMappingConfiguration, externalToKnime);
        }
    }

    @Override
    protected void validateSettingsForModel(final NodeSettingsRO settings) throws InvalidSettingsException {
        // No extra validation for now.
    }

    /**
     * Gets a configuration with the default data type mapping rules.
     *
     * @return a non-{@code null} {@link DataTypeMappingConfiguration} object.
     */
    private DataTypeMappingConfiguration<X> getDefaultDataTypeMappingConfiguration() {
        return getDataTypeMappingDirection() == DataTypeMappingDirection.EXTERNAL_TO_KNIME
            ? getDataTypeMappingService().newDefaultExternalToKnimeMappingConfiguration()
            : getDataTypeMappingService().newDefaultKnimeToExternalMappingConfiguration();
    }

    /**
     * Gets a configuration with the empty data type mapping rules.
     *
     * @return a non-{@code null} {@link DataTypeMappingConfiguration} object.
     */
    private DataTypeMappingConfiguration<X> getEmptyDataTypeMappingConfiguration() {
        return getDataTypeMappingDirection() == DataTypeMappingDirection.EXTERNAL_TO_KNIME
            ? getDataTypeMappingService().newEmptyExternalToKnimeMappingConfiguration()
            : getDataTypeMappingService().newEmptyKnimeToExternalMappingConfiguration();
    }

    private <D extends Destination<X>> void loadNameRules(final ConfigRO settings,
        final DataTypeMappingConfiguration<X> configuration, final boolean externalToKnime)
        throws InvalidSettingsException {
        if (settings.containsKey(SETTINGS_KEY_NAME_TO_TYPE_MAPPING_RULES)) {
            final ConfigRO nameRuleSettings = settings.getConfig(SETTINGS_KEY_NAME_TO_TYPE_MAPPING_RULES);
            if (externalToKnime) {
                for (final String key : nameRuleSettings) {
                    final ConfigRO ruleSettings = nameRuleSettings.getConfig(key);
                    // Column name
                    final String columnName = ruleSettings.getString(SETTINGS_KEY_NAME);
                    // Regular expression flag
                    final boolean regex = ruleSettings.getBoolean(SETTINGS_KEY_REGEX);
                    // Converter factory (Java to KNIME converter)
                    final Optional<JavaToDataCellConverterFactory<?>> factory =
                        SerializeUtil.loadJavaToDataCellConverterFactory(ruleSettings, SETTINGS_KEY_MAPPING_PATH_END);
                    // Rule
                    if (factory.isPresent()) {
                        configuration.addRule(columnName, regex, factory.get());
                    } else {
                        try {
                            // Intermediate type
                            final Class<?> intermediateType =
                                Class.forName(ruleSettings.getString(SETTINGS_KEY_INTERMEDIATE_TYPE));
                            // KNIME type
                            final DataType knimeType = DataType.load(ruleSettings.getConfig(SETTINGS_KEY_TYPE));
                            configuration.addInvalidRule(columnName, regex, intermediateType, knimeType);
                        } catch (final ClassNotFoundException exception) {
                            LOGGER.warn("Intermediate type not found.", exception);
                        }
                    }
                }
            } else {
                final DataTypeMappingService<X, ?, D> typeMappingService = getDataTypeMappingService();
                final ConsumerRegistry<X, D> consumerRegistry = typeMappingService.getConsumerRegistry();
                for (final String key : nameRuleSettings) {
                    final ConfigRO ruleSettings = nameRuleSettings.getConfig(key);
                    // Column name
                    final String columnName = ruleSettings.getString(SETTINGS_KEY_NAME);
                    // Regular expression flag
                    final boolean regex = ruleSettings.getBoolean(SETTINGS_KEY_REGEX);
                    // Converter factory (Java consumer)
                    final Optional<CellValueConsumerFactory<D, ?, X, ?>> factory =
                        consumerRegistry.getFactory(ruleSettings.getString(SETTINGS_KEY_MAPPING_PATH_END));
                    // Rule
                    if (factory.isPresent()) {
                        configuration.addRule(columnName, regex, factory.get());
                    } else {
                        try {
                            // Intermediate type
                            final Class<?> intermediateType =
                                Class.forName(ruleSettings.getString(SETTINGS_KEY_INTERMEDIATE_TYPE));
                            // External type
                            final X externalType =
                                convertStringToExternalType(ruleSettings.getString(SETTINGS_KEY_EXTERNAL_TYPE));
                            configuration.addInvalidRule(columnName, regex, intermediateType, externalType);
                        } catch (final ClassNotFoundException exception) {
                            LOGGER.warn("Intermediate type not found.", exception);
                        }
                    }
                }
            }
        }
    }

    private void loadTypeRules(final ConfigRO settings, final DataTypeMappingConfiguration<X> configuration,
        final boolean externalToKnime) throws InvalidSettingsException {
        if (settings.containsKey(SETTINGS_KEY_TYPE_TO_TYPE_MAPPING_RULES)) {
            final ConfigRO typeRuleSettings = settings.getConfig(SETTINGS_KEY_TYPE_TO_TYPE_MAPPING_RULES);
            if (externalToKnime) {
                final ProducerRegistry<X, ?> producerRegistry = getDataTypeMappingService().getProducerRegistry();
                for (final String key : typeRuleSettings) {
                    final ConfigRO ruleSettings = typeRuleSettings.getConfig(key);
                    // Production path
                    final Optional<ProductionPath> productionPath =
                        SerializeUtil.loadProductionPath(ruleSettings, producerRegistry, SETTINGS_KEY_PRODUCTION_PATH);
                    // Rule
                    if (productionPath.isPresent()) {
                        configuration.addRule(productionPath.get());
                    } else {
                        try {
                            // External type
                            final X externalType =
                                convertStringToExternalType(ruleSettings.getString(SETTINGS_KEY_EXTERNAL_TYPE));
                            // Intermediate type
                            final Class<?> intermediateType =
                                Class.forName(ruleSettings.getString(SETTINGS_KEY_INTERMEDIATE_TYPE));
                            // KNIME type
                            final DataType knimeType = DataType.load(ruleSettings.getConfig(SETTINGS_KEY_TYPE));
                            configuration.addInvalidRule(externalType, intermediateType, knimeType);
                        } catch (final ClassNotFoundException exception) {
                            LOGGER.warn("Intermediate type not found.", exception);
                        }
                    }
                }
            } else {
                final ConsumerRegistry<X, ?> consumerRegistry = getDataTypeMappingService().getConsumerRegistry();
                for (final String key : typeRuleSettings) {
                    final ConfigRO ruleSettings = typeRuleSettings.getConfig(key);
                    // KNIME type
                    final DataType knimeType = DataType.load(ruleSettings.getConfig(SETTINGS_KEY_TYPE));
                    // Consumption path
                    final Optional<ConsumptionPath> consumptionPath = SerializeUtil.loadConsumptionPath(ruleSettings,
                        consumerRegistry, SETTINGS_KEY_CONSUMPTION_PATH);
                    // Rule
                    if (consumptionPath.isPresent()) {
                        configuration.addRule(knimeType, consumptionPath.get());
                    } else {
                        try {
                            // Intermediate type
                            final Class<?> intermediateType =
                                Class.forName(ruleSettings.getString(SETTINGS_KEY_INTERMEDIATE_TYPE));
                            // External type
                            final X externalType =
                                convertStringToExternalType(ruleSettings.getString(SETTINGS_KEY_EXTERNAL_TYPE));
                            configuration.addInvalidRule(knimeType, intermediateType, externalType);
                        } catch (final ClassNotFoundException exception) {
                            LOGGER.warn("Intermediate type not found.", exception);
                        }
                    }
                }
            }
        }
    }

    private void saveNameRules(final ConfigWO settings, final DataTypeMappingConfiguration<X> configuration,
        final boolean externalToKnime) {
        final List<DataTypeMappingConfiguration<X>.Rule> rules = configuration.getNameRules();
        if (!rules.isEmpty()) {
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
                    // Intermediate type
                    ruleSettings.addString(SETTINGS_KEY_INTERMEDIATE_TYPE, rule.getIntermediateType().getName());
                    // KNIME type
                    rule.getKnimeType().save(ruleSettings.addConfig(SETTINGS_KEY_TYPE));
                    // Converter factory
                    SerializeUtil.storeConverterFactory(rule.getConverterFactory(), ruleSettings,
                        SETTINGS_KEY_MAPPING_PATH_END);
                }
            } else {
                for (final DataTypeMappingConfiguration<X>.Rule rule : rules) {
                    final ConfigWO ruleSettings =
                        nameRuleSettings.addConfig(SETTINGS_KEY_NAME_TO_TYPE_MAPPING_RULE + i++);
                    // Column name
                    ruleSettings.addString(SETTINGS_KEY_NAME, rule.getColumnName());
                    // Regular expression flag
                    ruleSettings.addBoolean(SETTINGS_KEY_REGEX, rule.isRegex());
                    // Intermediate type
                    ruleSettings.addString(SETTINGS_KEY_INTERMEDIATE_TYPE, rule.getIntermediateType().getName());
                    // External type
                    ruleSettings.addString(SETTINGS_KEY_EXTERNAL_TYPE,
                        convertExternalTypeToString(rule.getExternalType()));
                    // Converter factory
                    SerializeUtil.storeConverterFactory(rule.getConsumerFactory(), ruleSettings,
                        SETTINGS_KEY_MAPPING_PATH_END);
                }
            }
        }
    }

    private void saveTypeRules(final ConfigWO settings, final DataTypeMappingConfiguration<X> configuration,
        final boolean externalToKnime) {
        final List<DataTypeMappingConfiguration<X>.Rule> rules = configuration.getTypeRules();
        if (!rules.isEmpty()) {
            final ConfigWO typeRuleSettings = settings.addConfig(SETTINGS_KEY_TYPE_TO_TYPE_MAPPING_RULES);
            int i = 0;
            if (externalToKnime) {
                for (final DataTypeMappingConfiguration<X>.Rule rule : rules) {
                    final ConfigWO ruleSettings =
                        typeRuleSettings.addConfig(SETTINGS_KEY_TYPE_TO_TYPE_MAPPING_RULE + i++);
                    // External type
                    ruleSettings.addString(SETTINGS_KEY_EXTERNAL_TYPE,
                        convertExternalTypeToString(rule.getExternalType()));
                    // Intermediate type
                    ruleSettings.addString(SETTINGS_KEY_INTERMEDIATE_TYPE, rule.getIntermediateType().getName());
                    // KNIME type
                    rule.getKnimeType().save(ruleSettings.addConfig(SETTINGS_KEY_TYPE));
                    // Production path
                    SerializeUtil.storeProductionPath(rule.getProductionPath(), ruleSettings,
                        SETTINGS_KEY_PRODUCTION_PATH);
                }
            } else {
                for (final DataTypeMappingConfiguration<X>.Rule rule : rules) {
                    final ConfigWO ruleSettings =
                        typeRuleSettings.addConfig(SETTINGS_KEY_TYPE_TO_TYPE_MAPPING_RULE + i++);
                    // KNIME type
                    rule.getKnimeType().save(ruleSettings.addConfig(SETTINGS_KEY_TYPE));
                    // Intermediate type
                    ruleSettings.addString(SETTINGS_KEY_INTERMEDIATE_TYPE, rule.getIntermediateType().getName());
                    // External type
                    ruleSettings.addString(SETTINGS_KEY_EXTERNAL_TYPE,
                        convertExternalTypeToString(rule.getExternalType()));
                    // Consumption path
                    SerializeUtil.storeConsumptionPath(rule.getConsumptionPath(), ruleSettings,
                        SETTINGS_KEY_CONSUMPTION_PATH);
                }
            }
        }
    }

}
