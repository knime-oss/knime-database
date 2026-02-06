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
import org.knime.core.data.DataType;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.util.CheckUtils;
import org.knime.core.webui.node.dialog.defaultdialog.internal.persistence.ElementFieldPersistor;

/**
 * Persistor for legacy manual aggregators array in the GroupBy node.
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 */
@SuppressWarnings("restriction")
public final class ManualAggregatorsArrayPersistor extends
    AggregationFunctionArrayPersistor<ManualAggregatorsArrayPersistor.LoadedDBManualAggregator,
        ManualAggregatorsArrayPersistor.SaveDBManualAggregator> {

    private static final String CFG_AGGREGATORS = "manualAggregationFunctions";

    private static final String CFG_COLUMN_NAME = "columnName";

    private static final String CFG_COLUMN_TYPE = "columnType";

    /* ===== Persistors for element fields to be used in parameters class ===== */

    static final class ColumnNamePersistor
        implements ElementFieldPersistor<String, LoadedDBManualAggregator, SaveDBManualAggregator> {

        @Override
        public String load(final NodeSettingsRO nodeSettings, final LoadedDBManualAggregator loaded)
            throws InvalidSettingsException {
            return loaded.columnName();
        }

        @Override
        public void save(final String name, final SaveDBManualAggregator toSave) {
            toSave.setColumnName(name);
        }

        @Override
        public String[][] getConfigPaths() {
            return new String[][]{getPrefixedConfigPath(CFG_AGGREGATORS, CFG_COLUMN_NAME)};
        }
    }

    static final class ColumnTypePersistor implements
        ElementFieldPersistor<DataType, LoadedDBManualAggregator, SaveDBManualAggregator> {

        @Override
        public DataType load(final NodeSettingsRO nodeSettings,
            final LoadedDBManualAggregator loaded) throws InvalidSettingsException {
            return loaded.columnType();
        }

        @Override
        public void save(final DataType type, final SaveDBManualAggregator toSave) {
            toSave.setColumnType(type);
        }

        @Override
        public String[][] getConfigPaths() {
            return new String[][]{getPrefixedConfigPath(CFG_AGGREGATORS, CFG_COLUMN_TYPE)};
        }
    }

    static final class AggregationMethodPersistor extends
        AbstractAggregationMethodPersistor<LoadedDBManualAggregator, SaveDBManualAggregator> {

        @Override
        String getConfigPathPrefix() {
            return CFG_AGGREGATORS;
        }
    }

    static final class OperatorParametersPersistor extends
        AbstractOperatorParametersPersistor<LoadedDBManualAggregator, SaveDBManualAggregator> {
    }

    /* ===== Custom methods for manual aggregators ===== */

    @Override
    protected String getSettingsKey() {
        return CFG_AGGREGATORS;
    }

    @Override
    public SaveDBManualAggregator createElementSaveDTO(final int index) {
        return new SaveDBManualAggregator();
    }

    @Override
    protected LoadedDBManualAggregator createLoadedElement(final int index, final NodeSettingsRO elementSettings,
        final String functionId, final NodeSettingsRO optionalSettings) throws InvalidSettingsException {
        final var columnName = elementSettings.getString(CFG_COLUMN_NAME);
        final var columnType = elementSettings.getDataType(CFG_COLUMN_TYPE);
        return new LoadedDBManualAggregator(index, functionId, columnName, columnType, optionalSettings);
    }

    @Override
    void saveElementSpecificSettings(final NodeSettingsWO settings, final SaveDBManualAggregator elem) {
        settings.addString(CFG_COLUMN_NAME, elem.getColumnName());
        settings.addDataType(CFG_COLUMN_TYPE, elem.getColumnType());
    }

    /* ===== Elements for saving and loading to/from array widgets ===== */

    /**
     * Save context for a manual aggregator element.
     */
    static final class SaveDBManualAggregator extends AggregationFunctionArrayPersistor.AggregationSaveElement {

        private String m_columnName;

        private DataType m_columnType;

        String getColumnName() {
            CheckUtils.checkState(m_columnName != null, "Column name was expected to be set before.");
            return m_columnName;
        }

        void setColumnName(final String columnName) {
            m_columnName = CheckUtils.checkNotNull(columnName);
        }

        DataType getColumnType() {
            CheckUtils.checkState(m_columnType != null, "Column type was expected to be set before.");
            return m_columnType;
        }

        void setColumnType(final DataType columnType) {
            m_columnType = CheckUtils.checkNotNull(columnType);
        }
    }

    static final class LoadedDBManualAggregator extends AggregationFunctionArrayPersistor.AggregationLoadElement {

        private final String m_columnName;

        private final DataType m_columnType;

        LoadedDBManualAggregator(final int index, final String functionId, final String columnName,
            final DataType columnType, final NodeSettingsRO optFunctionSettings) {
            super(index, functionId, optFunctionSettings);
            m_columnName = CheckUtils.checkNotNull(columnName, "Column name is expected to be non-null.");
            m_columnType = CheckUtils.checkNotNull(columnType, "Column type is expected to be non-null.");
        }

        String columnName() {
            return m_columnName;
        }

        DataType columnType() {
            return m_columnType;
        }
    }

    /* ===== Validation ===== */

    /**
     * Config key for a feature flag to validate that columns chosen for manual aggregation are not group-by columns.
     * This scenario was made possible with the introduction of the DB GroupBy webui dialog, but is not possible
     * via the Swing dialog.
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
            final var aggrCols = aggregators.stream().map(LoadedDBManualAggregator::columnName)
                .collect(Collectors.toSet());
            for (final var groupByCol : groupByCols) {
                if (aggrCols.contains(groupByCol)) {
                    throw new InvalidSettingsException(String.format("Column \"%s\" is selected both as"
                        + " group-by column and for aggregation.", groupByCol));
                }
            }


        }
    }
}
