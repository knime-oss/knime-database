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
import java.util.Comparator;
import java.util.List;

import org.knime.base.data.aggregation.AggregationOperatorParameters;
import org.knime.base.data.aggregation.FallbackAggregationOperatorParameters;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.webui.node.dialog.defaultdialog.NodeParametersUtil;
import org.knime.core.webui.node.dialog.defaultdialog.internal.persistence.ArrayPersistor;
import org.knime.core.webui.node.dialog.defaultdialog.internal.persistence.ElementFieldPersistor;
import org.knime.database.node.manipulation.groupby.common.AggregationFunctionArrayPersistor.AggregationLoadElement;
import org.knime.database.node.manipulation.groupby.common.AggregationFunctionArrayPersistor.AggregationSaveElement;
import org.knime.database.node.manipulation.groupby.common.AggregationFunctionArrayPersistor.IndexedElement;

/**
 * An array persistor for aggregation functions that are saved in node settings under enumerated {@code f_<index>} keys.
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 */
@SuppressWarnings("restriction") // webui
abstract class AggregationFunctionArrayPersistor< //
    E extends AggregationLoadElement, //
    P extends AggregationSaveElement, //
    L extends IndexedElement<E>, //
    S extends IndexedElement<P>>
    implements ArrayPersistor<L, S> {

    private static final String F_ARRAY_INDEX = "f_${array_index}";

    private static final String CFG_AGG_FUNCTION = "aggregationFunction";

    private static final String CFG_FUNCTION_SETTINGS = "functionSettings";

    protected abstract E createElement(NodeSettingsRO elementSettings, String functionId,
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
    public final List<E> loadAggregators(final NodeSettingsRO nodeSettings)
        throws InvalidSettingsException {
        if (!nodeSettings.containsKey(getSettingsKey())) {
            return Collections.emptyList();
        }
        final var root = nodeSettings.getNodeSettings(getSettingsKey());
        // see DBDataTypeAggregationFunctionRow#loadFunctions
        final var settingsKeys = root.keySet();
        final var aggregators = new ArrayList<E>();
        for (final var key : settingsKeys) {
            final var cfg = root.getNodeSettings(key);
            final var functionId = cfg.getString(CFG_AGG_FUNCTION);
            final var optFunctionSettings = cfg.containsKey(CFG_FUNCTION_SETTINGS);
            final var functionSettings = optFunctionSettings ? cfg.getNodeSettings(CFG_FUNCTION_SETTINGS) : null;
            aggregators.add(createElement(cfg, functionId, functionSettings));
        }
        return Collections.unmodifiableList(aggregators);
    }

    @Override
    public void save(final List<S> savedElements, final NodeSettingsWO nodeSettings) {
        final var sortedElements = savedElements.stream() //
            .sorted(Comparator.comparingInt(ie -> ie.getIndex())) //
            .map(IndexedElement::getElement) //
            .toList();
        final var root = nodeSettings.addNodeSettings(getSettingsKey());
        var i = 0;
        for (final var elem : sortedElements) {
            final var settings = root.addNodeSettings("f_" + i);
            saveElement(settings, elem);
            i++;
        }
    }

    abstract void saveElementSettings(NodeSettingsWO settings, P elem);

    void saveElement(final NodeSettingsWO settings, final P elem) {

        final var function = elem.getFunctionId();
        settings.addString(CFG_AGG_FUNCTION, function);

        saveElementSettings(settings, elem);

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
            settings.addNodeSettings(functionSettings);
        }
    }

    abstract static class AbstractOperatorParametersPersistor<//
            E extends AggregationLoadElement, //
            P extends AggregationSaveElement, //
            L extends IndexedElement<E>, //
            S extends IndexedElement<P>>
        implements ElementFieldPersistor< //
                AggregationOperatorParameters, L, S> {

        @Override
        public AggregationOperatorParameters load(final NodeSettingsRO nodeSettings,
            final L loadContext) throws InvalidSettingsException {
            final var aggr = loadContext.getElement();
            final var optSettings = aggr.getOptionalSettings();
            if (optSettings == null) {
                return null;
            }
            // We don't have access to the DB session during deserialization, so here we use the legacy fallback.
            return new FallbackAggregationOperatorParameters(CFG_FUNCTION_SETTINGS, optSettings);
        }

        @Override
        public String[][] getConfigPaths() {
            // Not possible to specify arbitrary nested keys dynamically
            return new String[0][];
        }

        @Override
        public void save(final AggregationOperatorParameters param, final S saveDTO) {
            saveDTO.getElement().setOptionalParameters(param);
        }

    }

    abstract static class AbstractAggregationMethodPersistor<//
            E extends AggregationLoadElement, //
            P extends AggregationSaveElement, //
            L extends IndexedElement<E>, //
            S extends IndexedElement<P>>
        implements ElementFieldPersistor< //
                String, L, S> {

        abstract String getConfigPathPrefix();

        @Override
        public String load(final NodeSettingsRO nodeSettings, final L loadContext)
            throws InvalidSettingsException {
            return loadContext.getElement().getFunctionId();
        }

        @Override
        public final void save(final String param, final S saveDTO) {
            saveDTO.getElement().setFunctionId(param);
        }

        @Override
        public final String[][] getConfigPaths() {
            return new String[][]{getAggregationFunctionConfigPath(getConfigPathPrefix())};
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

    interface IndexedElement<T> {
        int getIndex();
        T getElement();
    }

    interface AggregationLoadElement {
        String getFunctionId();

        // node settings for loading, since we don't yet know the parameters class
        NodeSettingsRO getOptionalSettings();
    }

    /**
     * Methods that all three types of aggregation function categories (manual, pattern, data type) share.
     */
    interface AggregationSaveElement {
        String getFunctionId();

        void setFunctionId(String functionId);

        // parameters class for saving...
        AggregationOperatorParameters getOptionalParameters();

        void setOptionalParameters(AggregationOperatorParameters param);
    }


}
