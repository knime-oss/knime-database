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

import java.util.List;
import java.util.stream.Collectors;

import org.apache.commons.lang3.function.FailableSupplier;
import org.knime.base.data.aggregation.AggregationOperatorParameters;
import org.knime.core.data.DataType;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.util.CheckUtils;
import org.knime.core.webui.node.dialog.defaultdialog.internal.persistence.ElementFieldPersistor;
import org.knime.database.node.manipulation.groupby.common.ManualAggregatorsArrayPersistor.DBManualAggregator;
import org.knime.database.node.manipulation.groupby.common.ManualAggregatorsArrayPersistor.DBManualAggregatorElementSave;
import org.knime.database.node.manipulation.groupby.common.ManualAggregatorsArrayPersistor.DBManualAggregatorSaveElement;
import org.knime.database.node.manipulation.groupby.common.ManualAggregatorsArrayPersistor.ManualAggregatorLoadCtx;

/**
 * Persistor for legacy manual aggregators array in the GroupBy node.
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 */
@SuppressWarnings("restriction")
public final class ManualAggregatorsArrayPersistor extends
    AggregationFunctionArrayPersistor< //
    DBManualAggregator, //
    DBManualAggregatorSaveElement, //
    ManualAggregatorLoadCtx, //
    DBManualAggregatorElementSave> {

    private static final String CFG_AGGREGATORS = "manualAggregationFunctions";

    private static final String CFG_COLUMN_NAME = "columnName";

    private static final String CFG_COLUMN_TYPE = "columnType";

    private DBManualAggregator[] m_aggregators;

    /* ===== Persistors for element fields to be used in parameters class ===== */

    static final class ColumnNamePersistor
        implements ElementFieldPersistor<String, ManualAggregatorLoadCtx, DBManualAggregatorElementSave> {

        @Override
        public String load(final NodeSettingsRO nodeSettings, final ManualAggregatorLoadCtx loadContext)
            throws InvalidSettingsException {
            return loadContext.getElement().columnName();
        }

        @Override
        public void save(final String name, final DBManualAggregatorElementSave saveDTO) {
            saveDTO.m_element.m_columnName = name;
        }

        @Override
        public String[][] getConfigPaths() {
            return new String[][]{getPrefixedConfigPath(CFG_AGGREGATORS, CFG_COLUMN_NAME)};
        }
    }

    static final class ColumnTypePersistor implements
        ElementFieldPersistor<DataType, ManualAggregatorLoadCtx, DBManualAggregatorElementSave> {

        @Override
        public DataType load(final NodeSettingsRO nodeSettings,
            final ManualAggregatorLoadCtx loadContext) throws InvalidSettingsException {
            return loadContext.getElement().columnType();
        }

        @Override
        public void save(final DataType type, final DBManualAggregatorElementSave saveDTO) {
            saveDTO.m_element.m_columnType = type;
        }

        @Override
        public String[][] getConfigPaths() {
            return new String[][]{getPrefixedConfigPath(CFG_AGGREGATORS, CFG_COLUMN_TYPE)};
        }
    }

    static final class AggregationMethodPersistor extends
        AbstractAggregationMethodPersistor< //
        DBManualAggregator, //
        DBManualAggregatorSaveElement, //
        ManualAggregatorLoadCtx, //
        DBManualAggregatorElementSave> {

        @Override
        String getConfigPathPrefix() {
            return CFG_AGGREGATORS;
        }
    }

    static final class OperatorParametersPersistor extends
        AbstractOperatorParametersPersistor< //
        DBManualAggregator, //
        DBManualAggregatorSaveElement, //
        ManualAggregatorLoadCtx, //
        DBManualAggregatorElementSave> {

        static final String CFG_FUNCTION_SETTINGS = "functionSettings";
    }

    /* ===== Overridden methods ===== */

    @Override
    protected String getSettingsKey() {
        return CFG_AGGREGATORS;
    }

    @Override
    public int getArrayLength(final NodeSettingsRO nodeSettings) throws InvalidSettingsException {
        m_aggregators = loadAggregators(nodeSettings).toArray(DBManualAggregator[]::new);
        return m_aggregators.length;
    }

    @Override
    protected DBManualAggregator createElement(final NodeSettingsRO elementSettings, final String functionId,
        final NodeSettingsRO optionalSettings) throws InvalidSettingsException {
        final var columnName = elementSettings.getString(CFG_COLUMN_NAME);
        final var columnType = elementSettings.getDataType(CFG_COLUMN_TYPE);
        return new DBManualAggregator(functionId, columnName, columnType, optionalSettings);
    }

    @Override
    public ManualAggregatorLoadCtx createElementLoadContext(final int index) {
        CheckUtils.checkState(m_aggregators != null, "Expected that array length was queried before.");
        return new ManualAggregatorLoadCtx(m_aggregators, index);
    }

    @Override
    public DBManualAggregatorElementSave createElementSaveDTO(final int index) {
        return new DBManualAggregatorElementSave(index);
    }

    @Override
    void saveElementSettings(final NodeSettingsWO settings, final DBManualAggregatorSaveElement elem) {
        settings.addString(CFG_COLUMN_NAME, elem.m_columnName);
        settings.addDataType(CFG_COLUMN_TYPE, elem.m_columnType);
    }

    /* ===== Contexts for element loading and saving ===== */

    /**
     * Load context for a manual aggregator element
     */
    static class ManualAggregatorLoadCtx
        implements AggregationFunctionArrayPersistor.IndexedElement<DBManualAggregator> {

        private final DBManualAggregator[] m_aggregators;

        private final int m_index;

        ManualAggregatorLoadCtx(final DBManualAggregator[] aggregators, final int index) {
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
        public DBManualAggregator getElement() {
            return m_aggregators[m_index];
        }

    }

    /**
     * Save context for a manual aggregator element.
     */
    static final class DBManualAggregatorSaveElement
        implements AggregationFunctionArrayPersistor.AggregationSaveElement {

        private String m_columnName;

        private DataType m_columnType;

        private String m_functionId;

        private AggregationOperatorParameters m_optionalParameters;

        @Override
        public String getFunctionId() {
            return m_functionId;
        }

        @Override
        public void setFunctionId(final String functionId) {
            m_functionId = CheckUtils.checkNotNull(functionId);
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

    record DBManualAggregator(String functionId, String columnName, DataType columnType,
        NodeSettingsRO optFunctionSettings) implements AggregationFunctionArrayPersistor.AggregationLoadElement {

        @Override
        public String getFunctionId() {
            return functionId;
        }

        @Override
        public NodeSettingsRO getOptionalSettings() {
            return optFunctionSettings;
        }
    }

    static final class DBManualAggregatorElementSave
        implements AggregationFunctionArrayPersistor.IndexedElement<DBManualAggregatorSaveElement> {

        private final int m_index;

        private final DBManualAggregatorSaveElement m_element;

        DBManualAggregatorElementSave(final int index) {
            m_index = index;
            m_element = new DBManualAggregatorSaveElement();
        }

        @Override
        public int getIndex() {
            return m_index;
        }

        @Override
        public DBManualAggregatorSaveElement getElement() {
            return m_element;
        }

    }

    /* ===== Validation ===== */

    /**
     * Config key for a feature flag to validate that columns chosen for manual aggregation are not group-by columns.
     * This was made possible with the introduction of {@link DBGroupByNodeParameters} with 5.10
     */
    public static final String CFG_VALIDATE_AGGREGATION_COLUMNS = "validateAggregationColumns";

    /**
     * Validates that no column is manually selected both as group-by column and for aggregation.
     *
     * @param settings node settings
     * @param groupByColsSupplier supplier for the list of group-by columns
     * @throws InvalidSettingsException if a column is selected both as group-by column and for aggregation
     */
    public static void validateManualColumnAggregators(final NodeSettingsRO settings,
        final FailableSupplier<List<String>, InvalidSettingsException> groupByColsSupplier)
                throws InvalidSettingsException {
        if (settings.getBoolean(CFG_VALIDATE_AGGREGATION_COLUMNS, false)) {
            final var groupByCols = groupByColsSupplier.get();
            final var aggregators = new ManualAggregatorsArrayPersistor().loadAggregators(settings);
            final var aggrCols = aggregators.stream().map(agg -> agg.columnName()).collect(Collectors.toSet());
            for (final var groupByCol : groupByCols) {
                if (aggrCols.contains(groupByCol)) {
                    throw new InvalidSettingsException(String.format("Column \"%s\" is selected both as"
                        + " group-by column and for aggregation.", groupByCol));
                }
            }


        }
    }
}
