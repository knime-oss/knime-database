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
package org.knime.database.datatype.mapping;

import static java.lang.Boolean.FALSE;
import static java.util.Objects.requireNonNull;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.Assert.assertThat;
import static org.knime.datatype.mapping.DataTypeMappingDirection.EXTERNAL_TO_KNIME;
import static org.knime.datatype.mapping.DataTypeMappingDirection.KNIME_TO_EXTERNAL;

import java.sql.SQLType;
import java.util.List;

import org.junit.Test;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsWO;
import org.knime.database.extension.h2.H2;
import org.knime.database.testing.framework.AbstractTest;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.node.datatype.mapping.DataTypeMappingConfigurationData;

/**
 * Data type mapping data and resolved rule collection tests.
 *
 * @author Noemi Balassa
 */
@SuppressWarnings("javadoc")
public class DataTypeMappingConfigurationTest extends AbstractTest {
    private static final String CONSUMPTION_PATH_CONSUMER = "consumption_path_consumer";

    private static final String CONSUMPTION_PATH_CONSUMER_CONFIGURATION = "consumption_path_consumer_config";

    private static final String CONSUMPTION_PATH_CONSUMER_DESTINATION = "consumption_path_consumer_dst";

    private static final String CONSUMPTION_PATH_CONSUMER_NAME = "consumption_path_consumer_name";

    private static final String CONSUMPTION_PATH_CONSUMER_SOURCE = "consumption_path_consumer_src";

    private static final String CONSUMPTION_PATH_CONVERTER = "consumption_path_converter";

    private static final String CONSUMPTION_PATH_CONVERTER_CONFIGURATION = "consumption_path_converter_config";

    private static final String CONSUMPTION_PATH_CONVERTER_DESTINATION = "consumption_path_converter_dst";

    private static final String CONSUMPTION_PATH_CONVERTER_NAME = "consumption_path_converter_name";

    private static final String CONSUMPTION_PATH_CONVERTER_SOURCE = "consumption_path_converter_src";

    private static final String EXTERNAL_TYPE = "external_type";

    private static final String INTERMEDIATE_TYPE = "intermediate_type";

    private static final String NAME = "name";

    private static final String NAME_TO_TYPE_MAPPING_RULE = "name_to_type_mapping_rule_";

    private static final String NAME_TO_TYPE_MAPPING_RULES = "name_to_type_mapping_rules";

    private static final String NULL = "null";

    private static final String PRODUCTION_PATH_CONVERTER = "production_path_converter";

    private static final String PRODUCTION_PATH_CONVERTER_CONFIGURATION = "production_path_converter_config";

    private static final String PRODUCTION_PATH_CONVERTER_DESTINATION = "production_path_converter_dst";

    private static final String PRODUCTION_PATH_CONVERTER_NAME = "production_path_converter_name";

    private static final String PRODUCTION_PATH_CONVERTER_SOURCE = "production_path_converter_src";

    private static final String PRODUCTION_PATH_PRODUCER = "production_path_producer";

    private static final String PRODUCTION_PATH_PRODUCER_CONFIGURATION = "production_path_producer_config";

    private static final String PRODUCTION_PATH_PRODUCER_DESTINATION = "production_path_producer_dst";

    private static final String PRODUCTION_PATH_PRODUCER_NAME = "production_path_producer_name";

    private static final String PRODUCTION_PATH_PRODUCER_SOURCE = "production_path_producer_src";

    private static final String REGEX = "regex";

    private static final String ROOT = "data_type_mapping";

    private static final String TYPE = "type";

    private static final String TYPE_CELL_CLASS = "cell_class";

    private static final String TYPE_TO_TYPE_MAPPING_RULE = "type_to_type_mapping_rule_";

    private static final String TYPE_TO_TYPE_MAPPING_RULES = "type_to_type_mapping_rules";

    private static final String VALID_COLUMN_NAME = "TEXT";

    private static final String VALID_CONSUMPTION_PATH_CONSUMER = "java.lang.String->VARCHAR";

    private static final String VALID_CONSUMPTION_PATH_CONSUMER_DESTINATION = "VARCHAR";

    private static final String VALID_CONSUMPTION_PATH_CONSUMER_NAME = "VARCHAR";

    private static final String VALID_CONSUMPTION_PATH_CONSUMER_SOURCE = "java.lang.String";

    private static final String VALID_CONSUMPTION_PATH_CONVERTER =
        "org.knime.core.data.convert.java.SimpleDataCellToJavaConverterFactory(StringValue,class java.lang.String,String)";

    private static final String VALID_CONSUMPTION_PATH_CONVERTER_DESTINATION = "java.lang.String";

    private static final String VALID_CONSUMPTION_PATH_CONVERTER_NAME = "String";

    private static final String VALID_CONSUMPTION_PATH_CONVERTER_SOURCE = "org.knime.core.data.StringValue";

    private static final String VALID_EXTERNAL_TYPE = "VARCHAR";

    private static final String VALID_INTERMEDIATE_TYPE = "java.lang.String";

    private static final String VALID_KNIME_TYPE = "org.knime.core.data.def.StringCell";

    private static final String VALID_PRODUCTION_PATH_CONVERTER =
        "org.knime.core.data.def.StringCell$StringCellFactory.createCell(class java.lang.String)";

    private static final String VALID_PRODUCTION_PATH_CONVERTER_DESTINATION = "String";

    private static final String VALID_PRODUCTION_PATH_CONVERTER_NAME = "String";

    private static final String VALID_PRODUCTION_PATH_CONVERTER_SOURCE = "java.lang.String";

    private static final String VALID_PRODUCTION_PATH_PRODUCER = "VARCHAR->java.lang.String";

    private static final String VALID_PRODUCTION_PATH_PRODUCER_DESTINATION = "java.lang.String";

    private static final String VALID_PRODUCTION_PATH_PRODUCER_NAME = "java.lang.String";

    private static final String VALID_PRODUCTION_PATH_PRODUCER_SOURCE = "VARCHAR";

    private static void addBoolean(final NodeSettingsWO settings, final String key, final Boolean value) {
        requireNonNull(settings, "settings");
        requireNonNull(key, "key");
        if (value != null) {
            settings.addBoolean(key, value);
        }
    }

    private static void addConsumptionPath(final NodeSettingsWO settings, final String consumptionPathConverter,
        final String consumptionPathConverterSrc, final String consumptionPathConverterDst,
        final String consumptionPathConverterName, final String consumptionPathConsumer,
        final String consumptionPathConsumerSrc, final String consumptionPathConsumerDst,
        final String consumptionPathConsumerName) {
        addString(settings, CONSUMPTION_PATH_CONVERTER, consumptionPathConverter);
        addString(settings, CONSUMPTION_PATH_CONVERTER_SOURCE, consumptionPathConverterSrc);
        addString(settings, CONSUMPTION_PATH_CONVERTER_DESTINATION, consumptionPathConverterDst);
        addString(settings, CONSUMPTION_PATH_CONVERTER_NAME, consumptionPathConverterName);
        settings.addNodeSettings(CONSUMPTION_PATH_CONVERTER_CONFIGURATION);
        addString(settings, CONSUMPTION_PATH_CONSUMER, consumptionPathConsumer);
        addString(settings, CONSUMPTION_PATH_CONSUMER_SOURCE, consumptionPathConsumerSrc);
        addString(settings, CONSUMPTION_PATH_CONSUMER_DESTINATION, consumptionPathConsumerDst);
        addString(settings, CONSUMPTION_PATH_CONSUMER_NAME, consumptionPathConsumerName);
        settings.addNodeSettings(CONSUMPTION_PATH_CONSUMER_CONFIGURATION);
    }

    private static void addKnimeType(final NodeSettingsWO settings, final String cellClass) {
        requireNonNull(settings, "settings");
        if (cellClass != null) {
            settings.addNodeSettings(TYPE).addString(TYPE_CELL_CLASS, cellClass);
        }
    }

    private static void addProductionPath(final NodeSettingsWO settings, final String productionPathConverter,
        final String productionPathConverterSrc, final String productionPathConverterDst,
        final String productionPathConverterName, final String productionPathProducer,
        final String productionPathProducerSrc, final String productionPathProducerDst,
        final String productionPathProducerName) {
        addString(settings, PRODUCTION_PATH_CONVERTER, productionPathConverter);
        addString(settings, PRODUCTION_PATH_CONVERTER_SOURCE, productionPathConverterSrc);
        addString(settings, PRODUCTION_PATH_CONVERTER_DESTINATION, productionPathConverterDst);
        addString(settings, PRODUCTION_PATH_CONVERTER_NAME, productionPathConverterName);
        settings.addNodeSettings(PRODUCTION_PATH_CONVERTER_CONFIGURATION);
        addString(settings, PRODUCTION_PATH_PRODUCER, productionPathProducer);
        addString(settings, PRODUCTION_PATH_PRODUCER_SOURCE, productionPathProducerSrc);
        addString(settings, PRODUCTION_PATH_PRODUCER_DESTINATION, productionPathProducerDst);
        addString(settings, PRODUCTION_PATH_PRODUCER_NAME, productionPathProducerName);
        settings.addNodeSettings(PRODUCTION_PATH_PRODUCER_CONFIGURATION);
    }

    private static void addRegex(final NodeSettingsWO settings, final String key, final Object value) {
        if (value instanceof String) {
            addString(settings, REGEX, (String)value);
        } else if (value == null || value instanceof Boolean) {
            addBoolean(settings, REGEX, (Boolean)value);
        } else {
            throw new IllegalArgumentException("regex must be a string or boolean object.");
        }
    }

    private static void addString(final NodeSettingsWO settings, final String key, final String value) {
        requireNonNull(settings, "settings");
        requireNonNull(key, "key");
        if (value != null) {
            settings.addString(key, NULL.equals(value) ? null : value);
        }
    }

    private static void createExternalToKnimeTypeRuleSettings(final NodeSettingsWO parentSettings, final int index,
        final String externalType, final String intermediateType, final String knimeType,
        final String productionPathConverter, final String productionPathConverterSrc,
        final String productionPathConverterDst, final String productionPathConverterName,
        final String productionPathProducer, final String productionPathProducerSrc,
        final String productionPathProducerDst, final String productionPathProducerName) {
        final NodeSettingsWO settings = parentSettings.addNodeSettings(TYPE_TO_TYPE_MAPPING_RULE + index);
        addString(settings, EXTERNAL_TYPE, externalType);
        addString(settings, INTERMEDIATE_TYPE, intermediateType);
        addKnimeType(settings, knimeType);
        addProductionPath(settings, productionPathConverter, productionPathConverterSrc, productionPathConverterDst,
            productionPathConverterName, productionPathProducer, productionPathProducerSrc, productionPathProducerDst,
            productionPathProducerName);
    }

    private static void createKnimeToExternalTypeRuleSettings(final NodeSettingsWO parentSettings, final int index,
        final String knimeType, final String intermediateType, final String externalType,
        final String consumptionPathConverter, final String consumptionPathConverterSrc,
        final String consumptionPathConverterDst, final String consumptionPathConverterName,
        final String consumptionPathConsumer, final String consumptionPathConsumerSrc,
        final String consumptionPathConsumerDst, final String consumptionPathConsumerName) {
        final NodeSettingsWO settings = parentSettings.addNodeSettings(TYPE_TO_TYPE_MAPPING_RULE + index);
        addKnimeType(settings, knimeType);
        addString(settings, INTERMEDIATE_TYPE, intermediateType);
        addString(settings, EXTERNAL_TYPE, externalType);
        // Consumption path
        addConsumptionPath(settings, consumptionPathConverter, consumptionPathConverterSrc, consumptionPathConverterDst,
            consumptionPathConverterName, consumptionPathConsumer, consumptionPathConsumerSrc,
            consumptionPathConsumerDst, consumptionPathConsumerName);
    }

    private static void createNameToKnimeTypeRuleSettings(final NodeSettingsWO parentSettings, final int index,
        final String columnName, final Object regex, final String externalType, final String intermediateType,
        final String knimeType, final String productionPathConverter, final String productionPathConverterSrc,
        final String productionPathConverterDst, final String productionPathConverterName,
        final String productionPathProducer, final String productionPathProducerSrc,
        final String productionPathProducerDst, final String productionPathProducerName) {
        final NodeSettingsWO settings = parentSettings.addNodeSettings(NAME_TO_TYPE_MAPPING_RULE + index);
        addString(settings, NAME, columnName);
        addRegex(settings, REGEX, regex);
        addString(settings, EXTERNAL_TYPE, externalType);
        addString(settings, INTERMEDIATE_TYPE, intermediateType);
        addKnimeType(settings, knimeType);
        addProductionPath(settings, productionPathConverter, productionPathConverterSrc, productionPathConverterDst,
            productionPathConverterName, productionPathProducer, productionPathProducerSrc, productionPathProducerDst,
            productionPathProducerName);
    }

    private static void createNameToExternalTypeRuleSettings(final NodeSettingsWO parentSettings, final int index,
        final String columnName, final Object regex, final String knimeType, final String intermediateType,
        final String externalType, final String consumptionPathConverter, final String consumptionPathConverterSrc,
        final String consumptionPathConverterDst, final String consumptionPathConverterName,
        final String consumptionPathConsumer, final String consumptionPathConsumerSrc,
        final String consumptionPathConsumerDst, final String consumptionPathConsumerName) {
        final NodeSettingsWO settings = parentSettings.addNodeSettings(NAME_TO_TYPE_MAPPING_RULE + index);
        addString(settings, NAME, columnName);
        addRegex(settings, REGEX, regex);
        addKnimeType(settings, knimeType);
        addString(settings, INTERMEDIATE_TYPE, intermediateType);
        addString(settings, EXTERNAL_TYPE, externalType);
        // Consumption path
        addConsumptionPath(settings, consumptionPathConverter, consumptionPathConverterSrc, consumptionPathConverterDst,
            consumptionPathConverterName, consumptionPathConsumer, consumptionPathConsumerSrc,
            consumptionPathConsumerDst, consumptionPathConsumerName);
    }

    @Test
    public void invalidExternalToKnimeConfiguration_whenRuleKeysAreMissing() throws Exception {
        // Given
        final NodeSettings settings = new NodeSettings("model");
        final NodeSettingsWO nameToTypeSettings = settings.addNodeSettings(NAME_TO_TYPE_MAPPING_RULES);
        createNameToKnimeTypeRuleSettings(nameToTypeSettings, 0, null, null, null, null, null, null, null, null, null,
            null, null, null, null);
        final NodeSettingsWO typeToTypeSettings = settings.addNodeSettings(TYPE_TO_TYPE_MAPPING_RULES);
        createExternalToKnimeTypeRuleSettings(typeToTypeSettings, 0, null, null, null, null, null, null, null, null,
            null, null, null);
        // When
        final DataTypeMappingConfigurationData data = DataTypeMappingConfigurationData.from(settings);
        final DataTypeMappingConfiguration<SQLType> configuration =
            data.resolve(DBTypeMappingRegistry.getInstance().getDBTypeMappingService(H2.DB_TYPE), EXTERNAL_TO_KNIME);
        // Then
        assertThat(configuration, is(not(nullValue())));
        assertThat(configuration.isValid(), is(false));
        final List<DataTypeMappingConfiguration<SQLType>.Rule> nameRules = configuration.getNameRules();
        assertThat(nameRules, is(not(nullValue())));
        assertThat(nameRules, hasSize(1));
        final DataTypeMappingConfiguration<SQLType>.Rule nameRule = nameRules.get(0);
        assertThat(nameRule.isValid(), is(false));
        assertThat(nameRule.getErrorMessages(), contains(// Forced line break.
            "The column name is missing.", // Forced line break.
            "The regular expression flag is missing.", // Forced line break.
            "The production path could not be resolved.", // Forced line break.
            "The external type is missing.", // Forced line break.
            "The intermediate type is missing.", // Forced line break.
            "The KNIME type could not be resolved."));
        final List<DataTypeMappingConfiguration<SQLType>.Rule> typeRules = configuration.getTypeRules();
        assertThat(typeRules, is(not(nullValue())));
        assertThat(typeRules, hasSize(1));
        final DataTypeMappingConfiguration<SQLType>.Rule typeRule = typeRules.get(0);
        assertThat(typeRule.isValid(), is(false));
        assertThat(typeRule.getErrorMessages(), contains(// Forced line break.
            "The production path could not be resolved.", // Forced line break.
            "The external type is missing.", // Forced line break.
            "The intermediate type is missing.", // Forced line break.
            "The KNIME type could not be resolved."));
    }

    @Test
    public void invalidExternalToKnimeConfiguration_whenRuleValuesAreNull() throws Exception {
        // Given
        final NodeSettings settings = new NodeSettings("model");
        final NodeSettingsWO nameToTypeSettings = settings.addNodeSettings(NAME_TO_TYPE_MAPPING_RULES);
        createNameToKnimeTypeRuleSettings(nameToTypeSettings, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL,
            NULL, NULL, NULL, NULL);
        final NodeSettingsWO typeToTypeSettings = settings.addNodeSettings(TYPE_TO_TYPE_MAPPING_RULES);
        createExternalToKnimeTypeRuleSettings(typeToTypeSettings, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL,
            NULL, NULL, NULL);
        // When
        final DataTypeMappingConfigurationData data = DataTypeMappingConfigurationData.from(settings);
        final DataTypeMappingConfiguration<SQLType> configuration =
            data.resolve(DBTypeMappingRegistry.getInstance().getDBTypeMappingService(H2.DB_TYPE), EXTERNAL_TO_KNIME);
        // Then
        assertThat(configuration, is(not(nullValue())));
        assertThat(configuration.isValid(), is(false));
        final List<DataTypeMappingConfiguration<SQLType>.Rule> nameRules = configuration.getNameRules();
        assertThat(nameRules, is(not(nullValue())));
        assertThat(nameRules, hasSize(1));
        final DataTypeMappingConfiguration<SQLType>.Rule nameRule = nameRules.get(0);
        assertThat(nameRule.isValid(), is(false));
        assertThat(nameRule.getErrorMessages(), contains(// Forced line break.
            "The column name is blank.", // Forced line break.
            "The regular expression flag is missing.", // Forced line break.
            "The production path is not available.", // Forced line break.
            "The external type could not be resolved.", // Forced line break.
            "The intermediate type could not be resolved.", // Forced line break.
            "The KNIME type could not be resolved."));
        final List<DataTypeMappingConfiguration<SQLType>.Rule> typeRules = configuration.getTypeRules();
        assertThat(typeRules, is(not(nullValue())));
        assertThat(typeRules, hasSize(1));
        final DataTypeMappingConfiguration<SQLType>.Rule typeRule = typeRules.get(0);
        assertThat(typeRule.isValid(), is(false));
        assertThat(typeRule.getErrorMessages(), contains(// Forced line break.
            "The production path is not available.", // Forced line break.
            "The external type could not be resolved.", // Forced line break.
            "The intermediate type could not be resolved.", // Forced line break.
            "The KNIME type could not be resolved."));
    }

    @Test
    public void invalidKnimeToExternalConfiguration_whenRuleKeysAreMissing() throws Exception {
        // Given
        final NodeSettings settings = new NodeSettings("model");
        final NodeSettingsWO nameToTypeSettings = settings.addNodeSettings(NAME_TO_TYPE_MAPPING_RULES);
        createNameToExternalTypeRuleSettings(nameToTypeSettings, 0, null, null, null, null, null, null, null, null,
            null, null, null, null, null);
        final NodeSettingsWO typeToTypeSettings = settings.addNodeSettings(TYPE_TO_TYPE_MAPPING_RULES);
        createKnimeToExternalTypeRuleSettings(typeToTypeSettings, 0, null, null, null, null, null, null, null, null,
            null, null, null);
        // When
        final DataTypeMappingConfigurationData data = DataTypeMappingConfigurationData.from(settings);
        final DataTypeMappingConfiguration<SQLType> configuration =
            data.resolve(DBTypeMappingRegistry.getInstance().getDBTypeMappingService(H2.DB_TYPE), KNIME_TO_EXTERNAL);
        // Then
        assertThat(configuration, is(not(nullValue())));
        assertThat(configuration.isValid(), is(false));
        final List<DataTypeMappingConfiguration<SQLType>.Rule> nameRules = configuration.getNameRules();
        assertThat(nameRules, is(not(nullValue())));
        assertThat(nameRules, hasSize(1));
        final DataTypeMappingConfiguration<SQLType>.Rule nameRule = nameRules.get(0);
        assertThat(nameRule.isValid(), is(false));
        assertThat(nameRule.getErrorMessages(), contains(// Forced line break.
            "The column name is missing.", // Forced line break.
            "The regular expression flag is missing.", // Forced line break.
            "The consumption path could not be resolved.", // Forced line break.
            "The KNIME type could not be resolved.", // Forced line break.
            "The intermediate type is missing.", // Forced line break.
            "The external type is missing."));
        final List<DataTypeMappingConfiguration<SQLType>.Rule> typeRules = configuration.getTypeRules();
        assertThat(typeRules, is(not(nullValue())));
        assertThat(typeRules, hasSize(1));
        final DataTypeMappingConfiguration<SQLType>.Rule typeRule = typeRules.get(0);
        assertThat(typeRule.isValid(), is(false));
        assertThat(typeRule.getErrorMessages(), contains(// Forced line break.
            "The consumption path could not be resolved.", // Forced line break.
            "The KNIME type could not be resolved.", // Forced line break.
            "The intermediate type is missing.", // Forced line break.
            "The external type is missing."));
    }

    @Test
    public void invalidKnimeToExternalConfiguration_whenRuleValuesAreNull() throws Exception {
        // Given
        final NodeSettings settings = new NodeSettings("model");
        final NodeSettingsWO nameToTypeSettings = settings.addNodeSettings(NAME_TO_TYPE_MAPPING_RULES);
        createNameToExternalTypeRuleSettings(nameToTypeSettings, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL,
            NULL, NULL, NULL, NULL, NULL);
        final NodeSettingsWO typeToTypeSettings = settings.addNodeSettings(TYPE_TO_TYPE_MAPPING_RULES);
        createKnimeToExternalTypeRuleSettings(typeToTypeSettings, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL,
            NULL, NULL, NULL);
        // When
        final DataTypeMappingConfigurationData data = DataTypeMappingConfigurationData.from(settings);
        final DataTypeMappingConfiguration<SQLType> configuration =
            data.resolve(DBTypeMappingRegistry.getInstance().getDBTypeMappingService(H2.DB_TYPE), KNIME_TO_EXTERNAL);
        // Then
        assertThat(configuration, is(not(nullValue())));
        assertThat(configuration.isValid(), is(false));
        final List<DataTypeMappingConfiguration<SQLType>.Rule> nameRules = configuration.getNameRules();
        assertThat(nameRules, is(not(nullValue())));
        assertThat(nameRules, hasSize(1));
        final DataTypeMappingConfiguration<SQLType>.Rule nameRule = nameRules.get(0);
        assertThat(nameRule.isValid(), is(false));
        assertThat(nameRule.getErrorMessages(), contains(// Forced line break.
            "The column name is blank.", // Forced line break.
            "The regular expression flag is missing.", // Forced line break.
            "The consumption path is not available.", // Forced line break.
            "The KNIME type could not be resolved.", // Forced line break.
            "The intermediate type could not be resolved.", // Forced line break.
            "The external type could not be resolved."));
        final List<DataTypeMappingConfiguration<SQLType>.Rule> typeRules = configuration.getTypeRules();
        assertThat(typeRules, is(not(nullValue())));
        assertThat(typeRules, hasSize(1));
        final DataTypeMappingConfiguration<SQLType>.Rule typeRule = typeRules.get(0);
        assertThat(typeRule.isValid(), is(false));
        assertThat(typeRule.getErrorMessages(), contains(// Forced line break.
            "The consumption path is not available.", // Forced line break.
            "The KNIME type could not be resolved.", // Forced line break.
            "The intermediate type could not be resolved.", // Forced line break.
            "The external type could not be resolved."));
    }

    @Test
    public void validExternalToKnimeConfiguration() throws Exception {
        // Given
        final NodeSettings settings = new NodeSettings("model");
        final NodeSettingsWO nameToTypeSettings = settings.addNodeSettings(NAME_TO_TYPE_MAPPING_RULES);
        createNameToKnimeTypeRuleSettings(nameToTypeSettings, 0, VALID_COLUMN_NAME, FALSE, VALID_EXTERNAL_TYPE,
            VALID_INTERMEDIATE_TYPE, VALID_KNIME_TYPE, VALID_PRODUCTION_PATH_CONVERTER,
            VALID_PRODUCTION_PATH_CONVERTER_SOURCE, VALID_PRODUCTION_PATH_CONVERTER_DESTINATION,
            VALID_PRODUCTION_PATH_CONVERTER_NAME, VALID_PRODUCTION_PATH_PRODUCER, VALID_PRODUCTION_PATH_PRODUCER_SOURCE,
            VALID_PRODUCTION_PATH_PRODUCER_DESTINATION, VALID_PRODUCTION_PATH_PRODUCER_NAME);
        final NodeSettingsWO typeToTypeSettings = settings.addNodeSettings(TYPE_TO_TYPE_MAPPING_RULES);
        createExternalToKnimeTypeRuleSettings(typeToTypeSettings, 0, VALID_EXTERNAL_TYPE, VALID_INTERMEDIATE_TYPE,
            VALID_KNIME_TYPE, VALID_PRODUCTION_PATH_CONVERTER, VALID_PRODUCTION_PATH_CONVERTER_SOURCE,
            VALID_PRODUCTION_PATH_CONVERTER_DESTINATION, VALID_PRODUCTION_PATH_CONVERTER_NAME,
            VALID_PRODUCTION_PATH_PRODUCER, VALID_PRODUCTION_PATH_PRODUCER_SOURCE,
            VALID_PRODUCTION_PATH_PRODUCER_DESTINATION, VALID_PRODUCTION_PATH_PRODUCER_NAME);
        // When
        final DataTypeMappingConfigurationData data = DataTypeMappingConfigurationData.from(settings);
        final DataTypeMappingConfiguration<SQLType> configuration =
            data.resolve(DBTypeMappingRegistry.getInstance().getDBTypeMappingService(H2.DB_TYPE), EXTERNAL_TO_KNIME);
        // Then
        assertThat(configuration, is(not(nullValue())));
        assertThat(configuration.isValid(), is(true));
        final List<DataTypeMappingConfiguration<SQLType>.Rule> nameRules = configuration.getNameRules();
        assertThat(nameRules, is(not(nullValue())));
        assertThat(nameRules, hasSize(1));
        final DataTypeMappingConfiguration<SQLType>.Rule nameRule = nameRules.get(0);
        assertThat(nameRule.isValid(), is(true));
        assertThat(nameRule.getErrorMessages(), is(empty()));
        final List<DataTypeMappingConfiguration<SQLType>.Rule> typeRules = configuration.getTypeRules();
        assertThat(typeRules, is(not(nullValue())));
        assertThat(typeRules, hasSize(1));
        final DataTypeMappingConfiguration<SQLType>.Rule typeRule = typeRules.get(0);
        assertThat(typeRule.isValid(), is(true));
        assertThat(typeRule.getErrorMessages(), is(empty()));
    }

    @Test
    public void validKnimeToExternalConfiguration() throws Exception {
        // Given
        final NodeSettings settings = new NodeSettings("model");
        final NodeSettingsWO nameToTypeSettings = settings.addNodeSettings(NAME_TO_TYPE_MAPPING_RULES);
        createNameToExternalTypeRuleSettings(nameToTypeSettings, 0, VALID_COLUMN_NAME, FALSE, VALID_KNIME_TYPE,
            VALID_INTERMEDIATE_TYPE, VALID_EXTERNAL_TYPE, VALID_CONSUMPTION_PATH_CONVERTER,
            VALID_CONSUMPTION_PATH_CONVERTER_SOURCE, VALID_CONSUMPTION_PATH_CONVERTER_DESTINATION,
            VALID_CONSUMPTION_PATH_CONVERTER_NAME, VALID_CONSUMPTION_PATH_CONSUMER,
            VALID_CONSUMPTION_PATH_CONSUMER_SOURCE, VALID_CONSUMPTION_PATH_CONSUMER_DESTINATION,
            VALID_CONSUMPTION_PATH_CONSUMER_NAME);
        final NodeSettingsWO typeToTypeSettings = settings.addNodeSettings(TYPE_TO_TYPE_MAPPING_RULES);
        createKnimeToExternalTypeRuleSettings(typeToTypeSettings, 0, VALID_KNIME_TYPE, VALID_INTERMEDIATE_TYPE,
            VALID_EXTERNAL_TYPE, VALID_CONSUMPTION_PATH_CONVERTER, VALID_CONSUMPTION_PATH_CONVERTER_SOURCE,
            VALID_CONSUMPTION_PATH_CONVERTER_DESTINATION, VALID_CONSUMPTION_PATH_CONVERTER_NAME,
            VALID_CONSUMPTION_PATH_CONSUMER, VALID_CONSUMPTION_PATH_CONSUMER_SOURCE,
            VALID_CONSUMPTION_PATH_CONSUMER_DESTINATION, VALID_CONSUMPTION_PATH_CONSUMER_NAME);
        // When
        final DataTypeMappingConfigurationData data = DataTypeMappingConfigurationData.from(settings);
        final DataTypeMappingConfiguration<SQLType> configuration =
            data.resolve(DBTypeMappingRegistry.getInstance().getDBTypeMappingService(H2.DB_TYPE), KNIME_TO_EXTERNAL);
        // Then
        assertThat(configuration, is(not(nullValue())));
        assertThat(configuration.isValid(), is(true));
        final List<DataTypeMappingConfiguration<SQLType>.Rule> nameRules = configuration.getNameRules();
        assertThat(nameRules, is(not(nullValue())));
        assertThat(nameRules, hasSize(1));
        final DataTypeMappingConfiguration<SQLType>.Rule nameRule = nameRules.get(0);
        assertThat(nameRule.isValid(), is(true));
        assertThat(nameRule.getErrorMessages(), is(empty()));
        final List<DataTypeMappingConfiguration<SQLType>.Rule> typeRules = configuration.getTypeRules();
        assertThat(typeRules, is(not(nullValue())));
        assertThat(typeRules, hasSize(1));
        final DataTypeMappingConfiguration<SQLType>.Rule typeRule = typeRules.get(0);
        assertThat(typeRule.isValid(), is(true));
        assertThat(typeRule.getErrorMessages(), is(empty()));
    }
}
