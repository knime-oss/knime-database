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
 *   17 Dec 2025 (Manuel Hotz, KNIME GmbH, Konstanz, Germany): created
 */

package org.knime.database.node.manipulation.groupby.common;

import org.knime.base.data.aggregation.parameters.PatternType;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.util.CheckUtils;
import org.knime.core.webui.node.dialog.defaultdialog.internal.persistence.ElementFieldPersistor;

/**
 * Persistor for legacy data type aggregators array in the GroupBy, Pivot, and Column Aggregator nodes.
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 */
public final class PatternAggregatorsArrayPersistor extends
    AggregationFunctionArrayPersistor<PatternAggregatorsArrayPersistor.LoadedDBPatternAggregator,
        PatternAggregatorsArrayPersistor.SaveDBPatternAggregator> {

    private static final String CFG_AGGREGATORS = "patternAggregationFunctions";

    private static final String CFG_PATTERN = "inputPattern";

    private static final String CFG_IS_REGEX = "isRegularExpression";

    /* ===== Persistors for element fields to be used in parameters class ===== */

    static final class PatternPersistor
        implements ElementFieldPersistor<String, LoadedDBPatternAggregator, SaveDBPatternAggregator> {

        @Override
        public String load(final NodeSettingsRO nodeSettings, final LoadedDBPatternAggregator loaded)
            throws InvalidSettingsException {
            return loaded.pattern();
        }

        @Override
        public void save(final String param, final SaveDBPatternAggregator toSave) {
            toSave.setPattern(param);
        }

        @Override
        public String[][] getConfigPaths() {
            return new String[][]{getPrefixedConfigPath(CFG_AGGREGATORS, CFG_PATTERN)};
        }
    }

    static final class PatternTypePersistor
        implements ElementFieldPersistor<PatternType, LoadedDBPatternAggregator, SaveDBPatternAggregator> {

        @Override
        public PatternType load(final NodeSettingsRO nodeSettings, final LoadedDBPatternAggregator loaded)
            throws InvalidSettingsException {
            return loaded.isRegex() ? PatternType.REGEX : PatternType.WILDCARD;
        }

        @Override
        public void save(final PatternType param, final SaveDBPatternAggregator toSave) {
            toSave.setIsRegex(param == PatternType.REGEX);
        }

        @Override
        public String[][] getConfigPaths() {
            return new String[][]{getPrefixedConfigPath(CFG_AGGREGATORS, CFG_IS_REGEX)};
        }
    }

    static final class AggregationMethodPersistor
        extends AbstractAggregationMethodPersistor<LoadedDBPatternAggregator, SaveDBPatternAggregator> {

        @Override
        String getConfigPathPrefix() {
            return CFG_AGGREGATORS;
        }
    }

    static final class OperatorParametersPersistor
        extends AbstractOperatorParametersPersistor<LoadedDBPatternAggregator, SaveDBPatternAggregator> {
    }

    /* ===== Overridden methods ===== */

    @Override
    protected String getSettingsKey() {
        return CFG_AGGREGATORS;
    }

    @Override
    protected LoadedDBPatternAggregator createLoadedElement(final int index, final NodeSettingsRO elementSettings,
        final String functionId, final NodeSettingsRO optionalSettings) throws InvalidSettingsException {
        final var pattern = elementSettings.getString(CFG_PATTERN);
        final var isRegex = elementSettings.getBoolean(CFG_IS_REGEX);
        return new LoadedDBPatternAggregator(index, functionId, pattern, isRegex, optionalSettings);
    }

    @Override
    public SaveDBPatternAggregator createElementSaveDTO(final int index) {
        return new SaveDBPatternAggregator();
    }

    @Override
    void saveElementSpecificSettings(final NodeSettingsWO settings, final SaveDBPatternAggregator elem) {
        settings.addString(CFG_PATTERN, elem.getPattern());
        settings.addBoolean(CFG_IS_REGEX, elem.isRegex());
    }

    /* ===== Elements for saving and loading to/from array widgets ===== */

    /**
     * Save context for a pattern aggregator element.
     */
    static final class SaveDBPatternAggregator extends AggregationFunctionArrayPersistor.AggregationSaveElement {

        private String m_pattern;

        private boolean m_isRegex;

        String getPattern() {
            return m_pattern;
        }

        void setPattern(final String pattern) {
            m_pattern = pattern;
        }

        boolean isRegex() {
            return m_isRegex;
        }

        void setIsRegex(final boolean isRegex) {
            m_isRegex = isRegex;
        }
    }

    static final class LoadedDBPatternAggregator extends AggregationFunctionArrayPersistor.AggregationLoadElement {

        private final String m_pattern;

        private final boolean m_isRegex;

        LoadedDBPatternAggregator(final int index, final String functionId, final String pattern,
            final boolean isRegex, final NodeSettingsRO optFunctionSettings) throws InvalidSettingsException {
            super(index, functionId, optFunctionSettings);
            m_pattern = CheckUtils.checkSettingNotNull(pattern, "The pattern is missing.");
            m_isRegex = isRegex;
        }

        String pattern() {
            return m_pattern;
        }

        boolean isRegex() {
            return m_isRegex;
        }
    }

    /* ===== Validation ===== */

    /**
     * Validates that pattern aggregators have valid aggregation functions.
     *
     * @param settings node settings
     * @throws InvalidSettingsException if an aggregation function is missing
     */
    public static void validatePatternAggregators(final NodeSettingsRO settings)
        throws InvalidSettingsException {
        // conditional for backwards-compatibility (old dialog did not even open on missing spec)
        if (settings.getBoolean(ManualAggregatorsArrayPersistor.CFG_VALIDATE_AGGREGATION_COLUMNS, false)) {
            new PatternAggregatorsArrayPersistor().loadAggregators(settings);
        }
    }
}

