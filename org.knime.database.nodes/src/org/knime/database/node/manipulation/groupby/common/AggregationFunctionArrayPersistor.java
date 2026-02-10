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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.knime.base.data.aggregation.AggregationOperatorParameters;
import org.knime.base.data.aggregation.parameters.FallbackAggregationOperatorParameters;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.util.CheckUtils;
import org.knime.core.webui.node.dialog.defaultdialog.NodeParametersUtil;
import org.knime.core.webui.node.dialog.defaultdialog.internal.persistence.ArrayPersistor;
import org.knime.core.webui.node.dialog.defaultdialog.internal.persistence.ElementFieldPersistor;
import org.knime.database.node.manipulation.groupby.common.AggregationFunctionArrayPersistor.AggregationLoadElement;
import org.knime.database.node.manipulation.groupby.common.AggregationFunctionArrayPersistor.AggregationSaveElement;

/**
 * An array persistor for aggregation functions that are saved in node settings under enumerated {@code f_<index>} keys.
 *
 * @param <L> type of array element to load
 * @param <S> type of array element to save
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 */
abstract class AggregationFunctionArrayPersistor<L extends AggregationLoadElement, S extends AggregationSaveElement>
    implements ArrayPersistor<L, S> {

    private static final String F_ARRAY_INDEX = "f_${array_index}";

    private static final String CFG_AGG_FUNCTION = "aggregationFunction";

    private static final String CFG_FUNCTION_SETTINGS = "functionSettings";

    private List<L> m_loadedAggregators;

    protected abstract L createLoadedElement(int index, NodeSettingsRO elementSettings, String functionId,
        NodeSettingsRO optionalSettings) throws InvalidSettingsException;

    /**
     * Gets the settings key under which the array is stored.
     * @return settings key
     */
    protected abstract String getSettingsKey();

    /**
     * Loads the aggregators from the given node settings.
     *
     * @param nodeSettings node settings to load from
     * @return list of loaded aggregators
     *
     * @throws InvalidSettingsException if the settings do not contain valid aggregator definitions
     */
    public final List<L> loadAggregators(final NodeSettingsRO nodeSettings)
        throws InvalidSettingsException {
        if (!nodeSettings.containsKey(getSettingsKey())) {
            return Collections.emptyList();
        }
        final var root = nodeSettings.getNodeSettings(getSettingsKey());
        // see DBDataTypeAggregationFunctionRow#loadFunctions
        final var settingsKeys = root.keySet();
        final var aggregators = new ArrayList<L>();
        var i = 0;
        for (final var key : settingsKeys) {
            final var cfg = root.getNodeSettings(key);
            final var functionId = cfg.getString(CFG_AGG_FUNCTION);
            final var optFunctionSettings = cfg.containsKey(CFG_FUNCTION_SETTINGS);
            final var functionSettings = optFunctionSettings ? cfg.getNodeSettings(CFG_FUNCTION_SETTINGS) : null;
            aggregators.add(createLoadedElement(i, cfg, functionId, functionSettings));
            i++;
        }
        return Collections.unmodifiableList(aggregators);
    }

    @Override
    public int getArrayLength(final NodeSettingsRO nodeSettings) throws InvalidSettingsException {
        m_loadedAggregators = loadAggregators(nodeSettings);
        return m_loadedAggregators.size();
    }

    @Override
    public L createElementLoadContext(final int index) {
        CheckUtils.checkState(m_loadedAggregators != null, "Expected that array length was queried before.");
        return m_loadedAggregators.get(index);
    }

    @Override
    public void save(final List<S> savedElements, final NodeSettingsWO nodeSettings) {
        final var root = nodeSettings.addNodeSettings(getSettingsKey());
        var i = 0;
        for (final S elem : savedElements) {
            final var settings = root.addNodeSettings("f_" + i);
            saveElement(settings, elem);
            i++;
        }
    }

    /**
     * Save element specific settings to the given element settings.
     *
     * @param elementSettings element settings to save directly into
     * @param elem the element to save
     */
    abstract void saveElementSpecificSettings(NodeSettingsWO elementSettings, S elem);

    void saveElement(final NodeSettingsWO elementSettings, final S elem) {
        final var function = elem.getFunctionId();
        elementSettings.addString(CFG_AGG_FUNCTION, function);

        saveElementSpecificSettings(elementSettings, elem);

        // optional function settings
        final var params = elem.getOptionalParameters();
        if (params != null) {
            final NodeSettings functionSettings;
            if (params instanceof FallbackAggregationOperatorParameters legacyParams) {
                // the fallback just wraps
                functionSettings = legacyParams.getNodeSettings();
            } else {
                // must be custom parameters via extension point
                final var settingsToSaveInto = new NodeSettings(CFG_FUNCTION_SETTINGS);
                NodeParametersUtil.saveSettings(params.getClass(), params, settingsToSaveInto);
                functionSettings = settingsToSaveInto;
            }
            elementSettings.addNodeSettings(functionSettings);
        }
    }

    abstract static class AbstractAggregationMethodPersistor<//
            E extends AggregationLoadElement, //
            P extends AggregationSaveElement>
        implements ElementFieldPersistor< //
                String, E, P> {

        abstract String getConfigPathPrefix();

        @Override
        public String load(final NodeSettingsRO nodeSettings, final E loadContext)
            throws InvalidSettingsException {
            return loadContext.getFunctionId();
        }

        @Override
        public final void save(final String param, final P saveDTO) {
            saveDTO.setFunctionId(param);
        }

        @Override
        public final String[][] getConfigPaths() {
            return new String[][]{getAggregationFunctionConfigPath(getConfigPathPrefix())};
        }
    }

    abstract static class AbstractOperatorParametersPersistor<//
            E extends AggregationLoadElement, //
            P extends AggregationSaveElement>
        implements ElementFieldPersistor< //
                AggregationOperatorParameters, E, P> {

        @Override
        public AggregationOperatorParameters load(final NodeSettingsRO nodeSettings,
            final E loadContext) throws InvalidSettingsException {
            final var optSettings = loadContext.getOptionalSettings();
            if (optSettings == null) {
                return null;
            }
            // we don't have access to the DB session during deserialization, so here we use the legacy fallback.
            return new FallbackAggregationOperatorParameters(CFG_FUNCTION_SETTINGS, optSettings);
        }

        @Override
        public String[][] getConfigPaths() {
            // not possible to specify arbitrary nested keys dynamically
            return new String[0][];
        }

        @Override
        public void save(final AggregationOperatorParameters param, final P saveDTO) {
            saveDTO.setOptionalParameters(param);
        }

    }

    /**
     * Builds the config path for the aggregation function entry under leaf {@code key} in the config with key
     * {@code prefix}.
     *
     * @param prefix the prefix under which all aggregation functions are stored
     * @param key the leaf key for which to build the path
     * @return the config path
     */
    protected static String[] getPrefixedConfigPath(final String prefix, final String key) {
        return new String[]{prefix, F_ARRAY_INDEX, key};
    }

    /**
     * Builds the config path for the aggregation function itself (its ID) in the config with key {@code prefix}.
     *
     * @param prefix the prefix under which all aggregation functions are stored
     * @return the config path for the aggregation function itself
     */
    protected static String[] getAggregationFunctionConfigPath(final String prefix) {
        return new String[]{prefix, F_ARRAY_INDEX, CFG_AGG_FUNCTION};
    }

    /**
     * Load element with fields that all three types of aggregation function categories share.
     */
    static class AggregationLoadElement {

        private final int m_index;

        private final String m_functionId;

        private final NodeSettingsRO m_optFunctionSettings;

        /**
         * Constructor with common fields.
         *
         * @param index index in the array
         * @param functionId aggregation function ID
         * @param optFunctionSettings optional function settings (may be {@code null})
         * @throws InvalidSettingsException if any of the required settings is missing or invalid
         */
        protected AggregationLoadElement(final int index, final String functionId,
            final NodeSettingsRO optFunctionSettings) throws InvalidSettingsException {
            CheckUtils.checkArgument(index >= 0, "Index is expected to be non-negative.");
            m_index = index;
            m_functionId = CheckUtils.checkSettingNotNull(functionId, "The aggregation function is missing.");
            m_optFunctionSettings = optFunctionSettings;
        }

        /**
         * Index in the array.
         *
         * @return index
         */
        public final int getIndex() {
            return m_index;
        }

        /**
         * Aggregation function ID.
         *
         * @return function ID
         */
        public final String getFunctionId() {
            return m_functionId;
        }

        /**
         * Raw settings for loading since we don't know the concrete parameters class yet.
         *
         * @return raw node settings, or {@code null} if no optional settings are present
         */
        public final NodeSettingsRO getOptionalSettings() {
            if (m_optFunctionSettings == null) {
                return null;
            }
            final var settingsForSave = new NodeSettings(CFG_FUNCTION_SETTINGS);
            m_optFunctionSettings.copyTo(settingsForSave);
            return settingsForSave;
        }
    }

    /**
     * Save element with fields that all three types of aggregation function categories (manual, pattern, data type)
     * share.
     */
    static class AggregationSaveElement {

        private String m_functionId;

        private AggregationOperatorParameters m_optionalParameters;

        protected AggregationSaveElement() {
            // not supposed to be instantiated directly
        }

        /**
         * Gets the aggregation function ID.
         *
         * @return function ID
         */
        public final String getFunctionId() {
            return m_functionId;
        }

        /**
         * Sets the aggregation function ID.
         *
         * @param functionId function ID
         */
        public final void setFunctionId(final String functionId) {
            m_functionId = functionId;
        }

        /**
         * Gets the optional parameters for this aggregation function.
         *
         * @return optional parameters, or {@code null} if none
         */
        public final AggregationOperatorParameters getOptionalParameters() {
            return m_optionalParameters;
        }

        /**
         * Sets the optional parameters for this aggregation function.
         *
         * @param param optional parameters (may be {@code null})
         */
        public final void setOptionalParameters(final AggregationOperatorParameters param) {
            m_optionalParameters = param;
        }
    }

}
