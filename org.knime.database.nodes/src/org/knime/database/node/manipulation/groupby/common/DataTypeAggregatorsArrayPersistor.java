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
import org.knime.core.data.DataType;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.util.CheckUtils;
import org.knime.core.webui.node.dialog.defaultdialog.internal.persistence.ElementFieldPersistor;
import org.knime.database.node.manipulation.groupby.common.DataTypeAggregatorsArrayPersistor.DBDataTypeAggregator;
import org.knime.database.node.manipulation.groupby.common.DataTypeAggregatorsArrayPersistor.DBDataTypeAggregatorElement;
import org.knime.database.node.manipulation.groupby.common.DataTypeAggregatorsArrayPersistor.DataTypeAggregatorElementSave;
import org.knime.database.node.manipulation.groupby.common.DataTypeAggregatorsArrayPersistor.DataTypeAggregatorLoadCtx;

/**
 * Persistor for legacy data type aggregators array in the GroupBy, Pivot, and Column Aggregator nodes.
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 */
@SuppressWarnings("restriction")
final class DataTypeAggregatorsArrayPersistor extends
    AggregationFunctionArrayPersistor<DBDataTypeAggregator, DBDataTypeAggregatorElement, DataTypeAggregatorLoadCtx, //
            DataTypeAggregatorElementSave> {

    private static final String CFG_DATA_TYPE_AGGREGATORS = "typeAggregationFunctions";

    private static final String CFG_DATA_TYPE = "dataType";

    private DBDataTypeAggregator[] m_aggregators;

    /* ===== Persistors for element fields to be used in parameters class ===== */

    static final class DataTypePersistor
        implements ElementFieldPersistor<DataType, DataTypeAggregatorLoadCtx, DataTypeAggregatorElementSave> {

        @Override
        public DataType load(final NodeSettingsRO nodeSettings, final DataTypeAggregatorLoadCtx loadContext)
            throws InvalidSettingsException {
            return loadContext.getElement().dataType();
        }

        @Override
        public void save(final DataType param, final DataTypeAggregatorElementSave saveDTO) {
            saveDTO.m_element.m_dataType = param;
        }

        @Override
        public String[][] getConfigPaths() {
            return new String[][]{getPrefixedConfigPath(CFG_DATA_TYPE_AGGREGATORS, CFG_DATA_TYPE)};
        }
    }

    static final class AggregationMethodPersistor
        extends AbstractAggregationMethodPersistor<DBDataTypeAggregator, DBDataTypeAggregatorElement, //
                DataTypeAggregatorLoadCtx, DataTypeAggregatorElementSave> {

        @Override
        String getConfigPathPrefix() {
            return CFG_DATA_TYPE_AGGREGATORS;
        }
    }

    static final class OperatorParametersPersistor
        extends AbstractOperatorParametersPersistor<DBDataTypeAggregator, DBDataTypeAggregatorElement, //
                DataTypeAggregatorLoadCtx, DataTypeAggregatorElementSave> {

        static final String CFG_FUNCTION_SETTINGS = "functionSettings";
    }

    /* ===== Overridden methods ===== */

    @Override
    protected String getSettingsKey() {
        return CFG_DATA_TYPE_AGGREGATORS;
    }

    @Override
    public int getArrayLength(final NodeSettingsRO nodeSettings) throws InvalidSettingsException {
        m_aggregators = loadAggregators(nodeSettings).toArray(DBDataTypeAggregator[]::new);
        return m_aggregators.length;
    }

    @Override
    protected DBDataTypeAggregator createElement(final NodeSettingsRO elementSettings, final String functionId,
        final NodeSettingsRO optionalSettings) throws InvalidSettingsException {
        // we do not have the DB session available here, so we cannot validate the function's existence at this point
        final var dataType = elementSettings.getDataType(CFG_DATA_TYPE);
        return new DBDataTypeAggregator(functionId, dataType, optionalSettings);
    }

    @Override
    public DataTypeAggregatorLoadCtx createElementLoadContext(final int index) {
        CheckUtils.checkState(m_aggregators != null, "Expected that array length was queried before.");
        return new DataTypeAggregatorLoadCtx(m_aggregators, index);
    }

    @Override
    public DataTypeAggregatorElementSave createElementSaveDTO(final int index) {
        return new DataTypeAggregatorElementSave(index);
    }

    @Override
    void saveElementSettings(final NodeSettingsWO settings, final DBDataTypeAggregatorElement elem) {
        settings.addDataType(CFG_DATA_TYPE, elem.m_dataType);
    }

    /* ===== Contexts for element loading and saving ===== */

    /**
     * Load context for a data type aggregator element
     */
    static class DataTypeAggregatorLoadCtx
        implements AggregationFunctionArrayPersistor.IndexedElement<DBDataTypeAggregator> {

        private final DBDataTypeAggregator[] m_aggregators;

        private final int m_index;

        DataTypeAggregatorLoadCtx(final DBDataTypeAggregator[] aggregators, final int index) {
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
        public DBDataTypeAggregator getElement() {
            return m_aggregators[m_index];
        }

    }

    /**
     * Save context for a data type aggregator element.
     */
    static final class DBDataTypeAggregatorElement implements AggregationFunctionArrayPersistor.AggregationSaveElement {

        private String m_functionId;

        private DataType m_dataType;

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

    record DBDataTypeAggregator(String functionId, DataType dataType, NodeSettingsRO optFunctionSettings)
        implements AggregationFunctionArrayPersistor.AggregationLoadElement {

        @Override
        public String getFunctionId() {
            return functionId;
        }

        @Override
        public NodeSettingsRO getOptionalSettings() {
            if (optFunctionSettings == null) {
                return null;
            }
            final var settingsForSave = new NodeSettings(OperatorParametersPersistor.CFG_FUNCTION_SETTINGS);
            optFunctionSettings.copyTo(settingsForSave);
            return settingsForSave;
        }
    }

    static final class DataTypeAggregatorElementSave
        implements AggregationFunctionArrayPersistor.IndexedElement<DBDataTypeAggregatorElement> {

        private final int m_index;

        private final DBDataTypeAggregatorElement m_element;

        DataTypeAggregatorElementSave(final int index) {
            m_index = index;
            m_element = new DBDataTypeAggregatorElement();
        }

        @Override
        public int getIndex() {
            return m_index;
        }

        @Override
        public DBDataTypeAggregatorElement getElement() {
            return m_element;
        }

    }

}
