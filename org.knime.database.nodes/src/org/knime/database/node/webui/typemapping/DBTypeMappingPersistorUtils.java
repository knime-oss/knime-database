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
 *   Jun 26, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.webui.typemapping;

import java.util.List;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.data.DataType;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.database.node.webui.typemapping.DBInputTypeMapping.ByNameInputMappingSettings;
import org.knime.database.node.webui.typemapping.DBInputTypeMapping.ByTypeInputMappingSettings;
import org.knime.database.node.webui.typemapping.DBOutputTypeMapping.ByNameOutputMappingSettings;
import org.knime.database.node.webui.typemapping.DBOutputTypeMapping.ByTypeOutputMappingSettings;
import org.knime.database.node.webui.typemapping.DBTypeMappingUtils.FilterType;
import org.knime.node.parameters.migration.ConfigMigration;
import org.knime.node.parameters.migration.NodeParametersMigration;
import org.knime.node.parameters.persistence.NodeParametersPersistor;

/**
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 */
public final class DBTypeMappingPersistorUtils {

    private DBTypeMappingPersistorUtils() {
        //Utility class
    }

    /**
     * Key of the settings for External to Knime (Input) mapping.
     */
    public static final String INPUT_MAPPING_KEY = "external_to_knime_mapping";

    private static final String NAME_KEY = "name_to_type_mapping_rules";

    private static final String NAME_RULE_TEMPLATE = "name_to_type_mapping_rule_%d";

    private static final String TYPE_KEY = "type_to_type_mapping_rules";

    private static final String TYPE_RULE_TEMPLATE = "type_to_type_mapping_rule_%d";

    private static final String REGEX_KEY = "regex";

    private static final String COL_NAME_KEY = "name";

    private static final String EXTERNAL_TYPE_KEY = "external_type";

    private static final String PRODUCER_KEY = "production_path_producer";

    private static final String PRODUCTION_CONVERTER_KEY = "production_path_converter";

    /**
     * @param settings
     * @return an array of loaded (by name) input mappings from the settings.
     * @throws InvalidSettingsException
     */
    public static ByNameInputMappingSettings[] loadByNameInputSettings(final NodeSettingsRO settings)
        throws InvalidSettingsException {
        final var inputMapping = settings.getConfig(INPUT_MAPPING_KEY);
        if (inputMapping.containsKey(NAME_KEY)) {
            final var nameConfig = inputMapping.getConfig(NAME_KEY);
            final var inputNameRules = new ByNameInputMappingSettings[nameConfig.getChildCount()];
            for (int i = 0; i < inputNameRules.length; i++) {
                final var key = String.format(NAME_RULE_TEMPLATE, i);
                if (nameConfig.containsKey(key)) {
                    final var rule = nameConfig.getConfig(key);
                    inputNameRules[i] = new ByNameInputMappingSettings(
                        rule.getBoolean(REGEX_KEY) ? FilterType.REGEX : FilterType.MANUAL, rule.getString(COL_NAME_KEY),
                        rule.getString(EXTERNAL_TYPE_KEY),
                        String.format("%s;%s", rule.getString(PRODUCER_KEY), rule.getString(PRODUCTION_CONVERTER_KEY)));
                }
            }
            return inputNameRules;
        }
        return new ByNameInputMappingSettings[0];
    }

    /**
     * @param settings
     * @return an array of loaded (by type) input mappings from the settings.
     * @throws InvalidSettingsException
     */
    public static ByTypeInputMappingSettings[] loadByTypeInputSettings(final NodeSettingsRO settings)
        throws InvalidSettingsException {
        final var inputMapping = settings.getConfig(INPUT_MAPPING_KEY);
        if (inputMapping.containsKey(TYPE_KEY)) {
            final var typeConfig = inputMapping.getConfig(TYPE_KEY);
            final var inputTypeRules = new ByTypeInputMappingSettings[typeConfig.getChildCount()];
            for (int i = 0; i < inputTypeRules.length; i++) {
                final var key = String.format(TYPE_RULE_TEMPLATE, i);
                if (typeConfig.containsKey(key)) {
                    final var rule = typeConfig.getConfig(key);
                    inputTypeRules[i] = new ByTypeInputMappingSettings(rule.getString(EXTERNAL_TYPE_KEY),
                        String.format("%s;%s", rule.getString(PRODUCER_KEY), rule.getString(PRODUCTION_CONVERTER_KEY)));
                }
            }
            return inputTypeRules;
        }
        return new ByTypeInputMappingSettings[0];
    }

    /**
     * Key of the settings for Knime to External (Output) mapping.
     */
    public static final String OUTPUT_MAPPING_KEY = "knime_to_external_mapping";

    private static final String KNIME_TYPE_KEY = "type";

    private static final String CONSUMER_KEY = "consumption_path_consumer";

    private static final String CONSUMPTION_CONVERTER_KEY = "consumption_path_converter";

    /**
     * @param settings
     * @return an array of loaded (by name) input mappings from the settings.
     * @throws InvalidSettingsException
     */
    public static ByNameOutputMappingSettings[] loadByNameOutputSettings(final NodeSettingsRO settings)
        throws InvalidSettingsException {
        final var inputMapping = settings.getConfig(OUTPUT_MAPPING_KEY);
        if (inputMapping.containsKey(NAME_KEY)) {
            final var nameConfig = inputMapping.getConfig(NAME_KEY);
            final var inputNameRules = new ByNameOutputMappingSettings[nameConfig.getChildCount()];
            for (int i = 0; i < inputNameRules.length; i++) {
                final var key = String.format(NAME_RULE_TEMPLATE, i);
                if (nameConfig.containsKey(key)) {
                    final var rule = nameConfig.getConfig(key);
                    inputNameRules[i] = new ByNameOutputMappingSettings(
                        rule.getBoolean(REGEX_KEY) ? FilterType.REGEX : FilterType.MANUAL, rule.getString(COL_NAME_KEY),
                        DataType.load(rule.getConfig(KNIME_TYPE_KEY)), String.format("%s;%s",
                            rule.getString(CONSUMPTION_CONVERTER_KEY), rule.getString(CONSUMER_KEY)));
                }
            }
            return inputNameRules;
        }
        return new ByNameOutputMappingSettings[0];
    }

    /**
     * @param settings
     * @return an array of loaded (by type) input mappings from the settings.
     * @throws InvalidSettingsException
     */
    public static ByTypeOutputMappingSettings[] loadByTypeOutputSettings(final NodeSettingsRO settings)
        throws InvalidSettingsException {
        final var inputMapping = settings.getConfig(OUTPUT_MAPPING_KEY);
        if (inputMapping.containsKey(TYPE_KEY)) {
            final var typeConfig = inputMapping.getConfig(TYPE_KEY);
            final var inputTypeRules = new ByTypeOutputMappingSettings[typeConfig.getChildCount()];
            for (int i = 0; i < inputTypeRules.length; i++) {
                final var key = String.format(TYPE_RULE_TEMPLATE, i);
                if (typeConfig.containsKey(key)) {
                    final var rule = typeConfig.getConfig(key);
                    inputTypeRules[i] =
                        new ByTypeOutputMappingSettings(DataType.load(rule.getConfig(KNIME_TYPE_KEY)), String
                            .format("%s;%s", rule.getString(CONSUMPTION_CONVERTER_KEY), rule.getString(CONSUMER_KEY)));
                }
            }
            return inputTypeRules;
        }
        return new ByTypeOutputMappingSettings[0];
    }

    abstract static class PathPersistor implements NodeParametersPersistor<String> {

        PathPersistor(final String fromKey, final String toKey) {
            this.m_fromKey = fromKey;
            this.m_toKey = toKey;
        }

        final String m_fromKey;

        final String m_toKey;

        @Override
        public String load(final NodeSettingsRO settings) throws InvalidSettingsException {
            final var from = settings.getString(m_fromKey, "");
            final var to = settings.getString(m_toKey, "");
            if (StringUtils.isBlank(from) && StringUtils.isBlank(to)) {
                return "";
            }
            return String.format("%s;%s", from, to);
        }

        @Override
        public void save(final String obj, final NodeSettingsWO settings) {
            if (obj != null && obj.contains(";")) {
                final var split = obj.split(";");
                settings.addString(m_fromKey, split[0]);
                settings.addString(m_toKey, split[1]);
            }
        }

        @Override
        public String[][] getConfigPaths() {
            return new String[][]{new String[]{m_fromKey}, new String[]{m_toKey}};
        }
    }

    /**
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     */
    public static final class ProductionPathPersistor extends PathPersistor {

        ProductionPathPersistor() {
            super(PRODUCER_FACTORY, CONVERTER_FACTORY);
        }

        static final String PRODUCER_FACTORY = "production_path_producer";

        static final String CONVERTER_FACTORY = "production_path_converter";
    }

    /**
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     */
    public static final class ConsumptionPathPersistor extends PathPersistor {

        ConsumptionPathPersistor() {
            super(CONVERTER_FACTORY, CONSUMER_FACTORY);
        }

        static final String CONSUMER_FACTORY = "consumption_path_consumer";

        static final String CONVERTER_FACTORY = "consumption_path_converter";
    }

    /**
     * Migration for the type mapping settings of input mappings. It loads the type mapping settings from the old format
     * (if present) and migrates them to the new format.
     */
    public static final class DBInputTypeMappingMigration
        implements NodeParametersMigration<DBInputTypeMappingParameters> {

        private static DBInputTypeMappingParameters load(final NodeSettingsRO settings)
            throws InvalidSettingsException {
            final var newSettings = new DBInputTypeMappingParameters();

            // Load the type mapping from old format
            newSettings.m_byNameSettings = loadByNameInputSettings(settings);
            newSettings.m_byTypeSettings = loadByTypeInputSettings(settings);

            return newSettings;
        }

        @Override
        public List<ConfigMigration<DBInputTypeMappingParameters>> getConfigMigrations() {
            return List.of(//
                ConfigMigration.builder(DBInputTypeMappingMigration::load) //
                    .withDeprecatedConfigPath(INPUT_MAPPING_KEY) //
                    .build());
        }
    }

    /**
     * Migration for the type mapping settings of output mappings. It loads the type mapping settings from the old
     * format (if present) and migrates them to the new format.
     */
    public static final class DBOutputTypeMappingMigration
        implements NodeParametersMigration<DBOutputTypeMappingParameters> {

        private static DBOutputTypeMappingParameters load(final NodeSettingsRO settings)
            throws InvalidSettingsException {
            final var newSettings = new DBOutputTypeMappingParameters();

            // Load the type mapping from old format
            newSettings.m_byNameSettings = loadByNameOutputSettings(settings);
            newSettings.m_byTypeSettings = loadByTypeOutputSettings(settings);

            return newSettings;
        }

        @Override
        public List<ConfigMigration<DBOutputTypeMappingParameters>> getConfigMigrations() {
            return List.of(//
                ConfigMigration.builder(DBOutputTypeMappingMigration::load) //
                    .withDeprecatedConfigPath(OUTPUT_MAPPING_KEY) //
                    .build());
        }
    }
}
