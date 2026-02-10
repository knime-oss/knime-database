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

import org.knime.core.data.DataType;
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
public final class DataTypeAggregatorsArrayPersistor extends
    AggregationFunctionArrayPersistor<
        DataTypeAggregatorsArrayPersistor.LoadedDBDataTypeAggregator,
        DataTypeAggregatorsArrayPersistor.SaveDBDataTypeAggregator> {

    private static final String CFG_DATA_TYPE_AGGREGATORS = "typeAggregationFunctions";

    private static final String CFG_DATA_TYPE = "dataType";

    /* ===== Persistors for element fields to be used in parameters class ===== */

    static final class DataTypePersistor
        implements ElementFieldPersistor<DataType, LoadedDBDataTypeAggregator, SaveDBDataTypeAggregator> {

        @Override
        public DataType load(final NodeSettingsRO nodeSettings, final LoadedDBDataTypeAggregator loaded)
            throws InvalidSettingsException {
            return loaded.dataType();
        }

        @Override
        public void save(final DataType param, final SaveDBDataTypeAggregator toSave) {
            toSave.setDataType(param);
        }

        @Override
        public String[][] getConfigPaths() {
            return new String[][]{getPrefixedConfigPath(CFG_DATA_TYPE_AGGREGATORS, CFG_DATA_TYPE)};
        }
    }

    static final class AggregationMethodPersistor
        extends AbstractAggregationMethodPersistor<LoadedDBDataTypeAggregator, SaveDBDataTypeAggregator> {

        @Override
        String getConfigPathPrefix() {
            return CFG_DATA_TYPE_AGGREGATORS;
        }
    }

    static final class OperatorParametersPersistor
        extends AbstractOperatorParametersPersistor<LoadedDBDataTypeAggregator, SaveDBDataTypeAggregator> {
    }

    /* ===== Overridden methods ===== */

    @Override
    protected String getSettingsKey() {
        return CFG_DATA_TYPE_AGGREGATORS;
    }

    @Override
    protected LoadedDBDataTypeAggregator createLoadedElement(final int index, final NodeSettingsRO elementSettings,
        final String functionId, final NodeSettingsRO optionalSettings) throws InvalidSettingsException {
        final var dataType = elementSettings.getDataType(CFG_DATA_TYPE);
        return new LoadedDBDataTypeAggregator(index, functionId, dataType, optionalSettings);
    }

    @Override
    public SaveDBDataTypeAggregator createElementSaveDTO(final int index) {
        return new SaveDBDataTypeAggregator();
    }

    @Override
    void saveElementSpecificSettings(final NodeSettingsWO settings, final SaveDBDataTypeAggregator elem) {
        settings.addDataType(CFG_DATA_TYPE, elem.getDataType());
    }

    /* ===== Elements for saving and loading to/from array widgets ===== */

    /**
     * Save context for a data type aggregator element.
     */
    static final class SaveDBDataTypeAggregator extends AggregationFunctionArrayPersistor.AggregationSaveElement {

        private DataType m_dataType;

        DataType getDataType() {
            CheckUtils.checkState(m_dataType != null, "Data type was expected to be set before.");
            return m_dataType;
        }

        void setDataType(final DataType dataType) {
            m_dataType = CheckUtils.checkNotNull(dataType);
        }
    }

    static final class LoadedDBDataTypeAggregator extends AggregationFunctionArrayPersistor.AggregationLoadElement {

        private final DataType m_dataType;

        LoadedDBDataTypeAggregator(final int index, final String functionId, final DataType dataType,
            final NodeSettingsRO optFunctionSettings) throws InvalidSettingsException {
            super(index, functionId, optFunctionSettings);
            m_dataType = CheckUtils.checkSettingNotNull(dataType, "The data type is missing.");
        }

        DataType dataType() {
            return m_dataType;
        }
    }

    /* ===== Validation ===== */

    /**
     * Validates that data type aggregators have valid aggregation functions.
     *
     * @param settings node settings
     * @throws InvalidSettingsException if an aggregation function is missing
     */
    public static void validateDataTypeAggregators(final NodeSettingsRO settings)
        throws InvalidSettingsException {
        // conditional for backwards-compatibility (old dialog did not even open on missing spec)
        if (settings.getBoolean(ManualAggregatorsArrayPersistor.CFG_VALIDATE_AGGREGATION_COLUMNS, false)) {
            new DataTypeAggregatorsArrayPersistor().loadAggregators(settings);
        }
    }

}
