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
 *   Dec 23, 2025 (Marc Lehner): created
 */
package org.knime.database.node.io.parameterizedquery;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.node.parameters.NodeParameters;
import org.knime.node.parameters.Widget;
import org.knime.node.parameters.layout.Layout;
import org.knime.node.parameters.layout.Section;
import org.knime.node.parameters.persistence.NodeParametersPersistor;
import org.knime.node.parameters.persistence.Persist;
import org.knime.node.parameters.persistence.Persistor;

/**
 * Settings for the Parameterized DB Query Reader node.
 *
 * @author Marc Lehner
 */
public class ParameterizedDBSQLQueryScriptingNodeParameters implements NodeParameters {

    @Persist(configKey = ParameterizedDBSQLQueryNodeModel.CFG_SQL_STATEMENT)
    String m_sql_statement = "";

    @Section(title = "Output Options")
    interface OutputOptionsSection {}

    @Widget(title = "Append input columns",
            description = """
                If selected, the columns from the input table will be appended to the output table.
                Only columns that are used in the looping SQL statement will be appended.
                """)
    @Persist(configKey = "append_input_columns")
    @Layout(OutputOptionsSection.class)
    boolean m_appendInputColumns = ParameterizedDBSQLQueryNodeModel.DEFAULT_APPEND_INPUT_COLUMNS;

    @Widget(title = "Include empty results",
            description = """
                If selected, all empty results will be appended to the output table and represented as
                missing cells. All input rows will be retained.
                """)
    @Persist(configKey = "include_empty_results")
    //@Effect(predicate = AppendInputColumnsSelected.class, type = EffectType.SHOW)
    @Layout(OutputOptionsSection.class)
    boolean m_includeEmptyResults = ParameterizedDBSQLQueryNodeModel.DEFAULT_INCLUDE_EMPTY_RESULTS;

    @Widget(title = "Retain all columns",
            description = """
                If selected, all columns including columns that are not used in the looping SQL statement
                will be appended to the output table.
                """)
    @Persist(configKey = "retain_all_columns")
    //@Effect(predicate = AppendInputColumnsSelected.class, type = EffectType.SHOW)
    @Layout(OutputOptionsSection.class)
    boolean m_retainAllColumns = ParameterizedDBSQLQueryNodeModel.DEFAULT_RETAIN_ALL_COLUMNS;

    @Widget(title = "Fail on error",
            description = """
                If selected, the node will fail if there is any error. Otherwise, the node will continue
                executing and all errors will be collected in the second output table.
                """)
    @Persist(configKey = "fail_if_exception")
    @Layout(OutputOptionsSection.class)
    boolean m_failIfException = ParameterizedDBSQLQueryNodeModel.DEFAULT_FAIL_IF_EXCEPTION;

    /**
     * TODO: replace everything below by proper type mapping
     */
    @Persistor(KnimeToExternalMappingPersistor.class)
    MockTypeMapping m_knimeToExternalMapping = new MockTypeMapping();

    @Persistor(ExternalToKnimeMappingPersistor.class)
    MockTypeMapping m_externalToKnimeMapping = new MockTypeMapping();

    /**
     * Mock type mapping placeholder for database type mappings.
     */
    static class MockTypeMapping {
    }

    /**
     * Custom persistor for knime_to_external_mapping that saves/loads an empty NodeSettings object.
     */
    static final class KnimeToExternalMappingPersistor implements NodeParametersPersistor<MockTypeMapping> {

        private static final String CFG_KEY = "knime_to_external_mapping";
        private static final String CFG_RULES_KEY = "name_to_type_mapping_rules";

        @Override
        public MockTypeMapping load(final NodeSettingsRO settings) throws InvalidSettingsException {
            // Load empty NodeSettings object from the config key, or create empty one if not present
            if (settings.containsKey(CFG_KEY)) {
                settings.getNodeSettings(CFG_KEY);
            }
            return new MockTypeMapping();
        }

        @Override
        public void save(final MockTypeMapping param, final NodeSettingsWO settings) {
            // Save NodeSettings structure expected by SettingsModelDataTypeMapping
            var mappingSettings = settings.addNodeSettings(CFG_KEY);
            // Add empty rules config that SettingsModelDataTypeMapping expects
            mappingSettings.addNodeSettings(CFG_RULES_KEY);
        }

        @Override
        public String[][] getConfigPaths() {
            return new String[][]{{CFG_KEY}};
        }
    }

    /**
     * Custom persistor for external_to_knime_mapping that saves/loads an empty NodeSettings object.
     */
    static final class ExternalToKnimeMappingPersistor implements NodeParametersPersistor<MockTypeMapping> {

        private static final String CFG_KEY = "external_to_knime_mapping";
        private static final String CFG_RULES_KEY = "name_to_type_mapping_rules";

        @Override
        public MockTypeMapping load(final NodeSettingsRO settings) throws InvalidSettingsException {
            // Load empty NodeSettings object from the config key, or create empty one if not present
            if (settings.containsKey(CFG_KEY)) {
                settings.getNodeSettings(CFG_KEY);
            }
            return new MockTypeMapping();
        }

        @Override
        public void save(final MockTypeMapping param, final NodeSettingsWO settings) {
            // Save NodeSettings structure expected by SettingsModelDataTypeMapping
            var mappingSettings = settings.addNodeSettings(CFG_KEY);
            // Add empty rules config that SettingsModelDataTypeMapping expects
            mappingSettings.addNodeSettings(CFG_RULES_KEY);
        }

        @Override
        public String[][] getConfigPaths() {
            return new String[][]{{CFG_KEY}};
        }
    }

    /*static final class AppendInputColumnsSelected implements PredicateProvider {
        @Override
        public Predicate init(final PredicateInitializer i) {
            return i.getBoolean(ParameterizedDBSQLQueryScriptingNodeParameters.class::m_appendInputColumns);
        }
    }*/

}
