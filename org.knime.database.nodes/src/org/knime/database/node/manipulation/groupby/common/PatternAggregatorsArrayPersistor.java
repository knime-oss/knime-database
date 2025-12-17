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

import org.knime.base.data.aggregation.AggregationOperatorParameters;
import org.knime.base.data.aggregation.PatternType;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.util.CheckUtils;
import org.knime.core.webui.node.dialog.defaultdialog.internal.persistence.ElementFieldPersistor;
import org.knime.database.node.manipulation.groupby.common.PatternAggregatorsArrayPersistor.DBPatternAggregator;
import org.knime.database.node.manipulation.groupby.common.PatternAggregatorsArrayPersistor.DBPatternAggregatorElementSave;
import org.knime.database.node.manipulation.groupby.common.PatternAggregatorsArrayPersistor.DBPatternAggregatorSaveElement;
import org.knime.database.node.manipulation.groupby.common.PatternAggregatorsArrayPersistor.PatternAggregatorLoadCtx;

/**
 * Persistor for legacy data type aggregators array in the GroupBy, Pivot, and Column Aggregator nodes.
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 */
@SuppressWarnings("restriction")
public final class PatternAggregatorsArrayPersistor extends
    AggregationFunctionArrayPersistor<DBPatternAggregator, DBPatternAggregatorSaveElement, PatternAggregatorLoadCtx, //
            DBPatternAggregatorElementSave> {

    private static final String CFG_AGGREGATORS = "patternAggregationFunctions";

    private static final String CFG_PATTERN = "inputPattern";

    private static final String CFG_IS_REGEX = "isRegularExpression";

    private DBPatternAggregator[] m_aggregators;

    /* ===== Persistors for element fields to be used in parameters class ===== */

    static final class PatternPersistor
        implements ElementFieldPersistor<String, PatternAggregatorLoadCtx, DBPatternAggregatorElementSave> {

        @Override
        public String load(final NodeSettingsRO nodeSettings, final PatternAggregatorLoadCtx loadContext)
            throws InvalidSettingsException {
            return loadContext.getElement().pattern();
        }

        @Override
        public void save(final String param, final DBPatternAggregatorElementSave saveDTO) {
            saveDTO.m_element.m_pattern = param;
        }

        @Override
        public String[][] getConfigPaths() {
            return new String[][]{getPrefixedConfigPath(CFG_AGGREGATORS, CFG_PATTERN)};
        }
    }

    static final class PatternTypePersistor
        implements ElementFieldPersistor<PatternType, PatternAggregatorLoadCtx, DBPatternAggregatorElementSave> {

        @Override
        public PatternType load(final NodeSettingsRO nodeSettings, final PatternAggregatorLoadCtx loadContext)
            throws InvalidSettingsException {
            return loadContext.getElement().isRegex ? PatternType.REGEX : PatternType.WILDCARD;
        }

        @Override
        public void save(final PatternType param, final DBPatternAggregatorElementSave saveDTO) {
            saveDTO.m_element.m_isRegex = (param == PatternType.REGEX);
        }

        @Override
        public String[][] getConfigPaths() {
            return new String[][]{getPrefixedConfigPath(CFG_AGGREGATORS, CFG_IS_REGEX)};
        }
    }

    static final class AggregationMethodPersistor
        extends AbstractAggregationMethodPersistor<DBPatternAggregator, DBPatternAggregatorSaveElement, //
                PatternAggregatorLoadCtx, DBPatternAggregatorElementSave> {

        @Override
        String getConfigPathPrefix() {
            return CFG_AGGREGATORS;
        }
    }

    static final class OperatorParametersPersistor
        extends AbstractOperatorParametersPersistor<DBPatternAggregator, DBPatternAggregatorSaveElement, //
                PatternAggregatorLoadCtx, DBPatternAggregatorElementSave> {

        static final String CFG_FUNCTION_SETTINGS = "functionSettings";
    }

    /* ===== Overridden methods ===== */

    @Override
    protected String getSettingsKey() {
        return CFG_AGGREGATORS;
    }

    @Override
    public int getArrayLength(final NodeSettingsRO nodeSettings) throws InvalidSettingsException {
        m_aggregators = loadAggregators(nodeSettings).toArray(DBPatternAggregator[]::new);
        return m_aggregators.length;
    }

    @Override
    protected DBPatternAggregator createElement(final NodeSettingsRO elementSettings, final String functionId,
        final NodeSettingsRO optionalSettings) throws InvalidSettingsException {
        // we do not have the DB session available here, so we cannot validate the function's existence
        final var pattern = elementSettings.getString(CFG_PATTERN);
        final var isRegex = elementSettings.getBoolean(CFG_IS_REGEX);
        return new DBPatternAggregator(functionId, pattern, isRegex, optionalSettings);
    }

    @Override
    public PatternAggregatorLoadCtx createElementLoadContext(final int index) {
        CheckUtils.checkState(m_aggregators != null, "Expected that array length was queried before.");
        return new PatternAggregatorLoadCtx(m_aggregators, index);
    }

    @Override
    public DBPatternAggregatorElementSave createElementSaveDTO(final int index) {
        return new DBPatternAggregatorElementSave(index);
    }

    @Override
    void saveElementSettings(final NodeSettingsWO settings, final DBPatternAggregatorSaveElement elem) {
        settings.addString(CFG_PATTERN, elem.m_pattern);
        settings.addBoolean(CFG_IS_REGEX, elem.m_isRegex);
    }

    /* ===== Contexts for element loading and saving ===== */

    /**
     * Load context for a data type aggregator element
     */
    static class PatternAggregatorLoadCtx
        implements AggregationFunctionArrayPersistor.IndexedElement<DBPatternAggregator> {

        private final DBPatternAggregator[] m_aggregators;

        private final int m_index;

        PatternAggregatorLoadCtx(final DBPatternAggregator[] aggregators, final int index) {
            m_aggregators = CheckUtils.checkNotNull(aggregators);
            CheckUtils.check(index < m_aggregators.length, IllegalArgumentException::new,
                () -> "Index %d of array element out of bounds: %d".formatted(index, m_aggregators.length));
            m_index = index;
        }

        @Override
        public int getIndex() {
            return m_index;
        }

        @Override
        public DBPatternAggregator getElement() {
            return m_aggregators[m_index];
        }

    }

    /**
     * Save context for a data type aggregator element.
     */
    static final class DBPatternAggregatorSaveElement
        implements AggregationFunctionArrayPersistor.AggregationSaveElement {

        private String m_functionId;

        private String m_pattern;

        private boolean m_isRegex;

        private AggregationOperatorParameters m_optionalParameters;

        @Override
        public String getFunctionId() {
            return m_functionId;
        }

        @Override
        public void setFunctionId(final String functionId) {
            m_functionId = functionId;
        }

        @Override
        public AggregationOperatorParameters getOptionalParameters() {
            return m_optionalParameters;
        }

        @Override
        public void setOptionalParameters(final AggregationOperatorParameters param) {
            m_optionalParameters = param;
        }
    }

    /* ===== Context elements for load and save ===== */

    record DBPatternAggregator(String functionId, String pattern, boolean isRegex, NodeSettingsRO optFunctionSettings)
        implements AggregationFunctionArrayPersistor.AggregationLoadElement {

        @Override
        public String getFunctionId() {
            return functionId;
        }

        @Override
        public NodeSettingsRO getOptionalSettings() {
            return optFunctionSettings;
        }
    }

    static final class DBPatternAggregatorElementSave
        implements AggregationFunctionArrayPersistor.IndexedElement<DBPatternAggregatorSaveElement> {

        private final int m_index;

        private final DBPatternAggregatorSaveElement m_element;

        DBPatternAggregatorElementSave(final int index) {
            m_index = index;
            m_element = new DBPatternAggregatorSaveElement();
        }

        @Override
        public int getIndex() {
            return m_index;
        }

        @Override
        public DBPatternAggregatorSaveElement getElement() {
            return m_element;
        }

    }

}
