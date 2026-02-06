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
 */

package org.knime.database.function.aggregation.impl.functions.column;

import java.util.List;

import org.knime.base.data.aggregation.AggregationOperatorParameters;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataValue;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.database.function.aggregation.impl.functions.parameter.SelectFunctionSettings;
import org.knime.database.function.aggregation.impl.functions.parameter.SelectFunctionSettingsPanel;
import org.knime.database.function.aggregation.parameters.ColumnDBFunctionParameters;
import org.knime.database.function.aggregation.parameters.ParameterSelectionDBFunctionParameters;

/**
 * Abstract class on top of the {@link AbstractColumnDBAggregationFunction} class. Allowing to set a parameter after
 * selecting another column. (Often used for statistics in databases such as Oracle.)
 *
 * <p>
 * <b>WebUI configuration dialog</b><br>
 * To obtain a non-fallback webui dialog to configure the parameters of this function, derive your function's class from
 * this class and override the {@link #getParametersClass()} method, providing your own parameters class.
 *
 * Your parameters class needs to embed (via {@code @PersistEmbedded}) the following classes,
 * using their contained modifier classes to set title, description and optional choices providers:
 *
 * <ul>
 * <li>{@link ColumnDBFunctionParameters} class and
 * {@link ColumnDBFunctionParameters.ColumnNameModifier}
 * <li>{@link ParameterSelectionDBFunctionParameters} class and
 * {@link ParameterSelectionDBFunctionParameters.ParameterModifier}
 *
 * @author Ole Ostergaard, KNIME.com
 */
public abstract class AbstractColumnFunctionSelectDBAggregationFunction extends AbstractColumnDBAggregationFunction {

    private SelectFunctionSettingsPanel m_parameterSettingsPanel;

    private final SelectFunctionSettings m_parameterSettings;

    private List<String> m_parameters;

    private String m_parameterLabel;

    /**
     * @param selectionLabel The label for the parameter selection
     * @param defaultSelection The default selection parameter selection
     * @param functions a {@link List} of function parameters for the Aggregation Method
     * @param colLabel The label for the column selection
     * @param defaultColName The default selection for the column selection
     * @param classFilter Which classes are available for selection
     */
    @SafeVarargs
    protected AbstractColumnFunctionSelectDBAggregationFunction(final String selectionLabel,
        final String defaultSelection, final List<String> functions, final String colLabel, final String defaultColName,
        final Class<? extends DataValue>... classFilter) {
        super(colLabel, defaultColName, classFilter);
        m_parameterLabel = selectionLabel;
        m_parameters = functions;
        m_parameterSettings = new SelectFunctionSettings(defaultSelection);
    }

    @Override
    public String getExtraFragment() {
        return ", '" + getSelectedParameter() + "'";
    }

    /**
     * @return the selected parameter
     */
    protected String getSelectedParameter() {
        return m_parameterSettings.getParameter();
    }

    @Override
    public ColumnFuntionSettingsPanel getSettingsPanel() {
        final ColumnFuntionSettingsPanel settingsPanel = super.getSettingsPanel();
        checkParameterPanel();
        settingsPanel.add(m_parameterSettingsPanel);
        return settingsPanel;
    }

    private void checkParameterPanel() {
        if (m_parameterSettingsPanel == null) {
            m_parameterSettingsPanel =
                new SelectFunctionSettingsPanel(m_parameterSettings, m_parameterLabel, m_parameters);
        }
    }

    @Override
    public void loadValidatedSettings(final NodeSettingsRO settings) throws InvalidSettingsException {
        super.loadValidatedSettings(settings);
        m_parameterSettings.loadSettingsFrom(settings);
    }

    @Override
    public void loadSettingsFrom(final NodeSettingsRO settings, final DataTableSpec spec)
        throws NotConfigurableException {
        super.getSettingsPanel().loadSettingsFrom(settings, spec);
        checkParameterPanel();
        m_parameterSettingsPanel.loadSettingsFrom(settings, spec);
    }

    @Override
    public void saveSettingsTo(final NodeSettingsWO settings) {
        super.saveSettingsTo(settings);
        m_parameterSettings.saveSettingsTo(settings);
    }

    @Override
    public void validateSettings(final NodeSettingsRO settings) throws InvalidSettingsException {
        super.validateSettings(settings);
        m_parameterSettings.validateSettings(settings);
    }

    @Override
    public Class<? extends AggregationOperatorParameters> getParametersClass() {
        NodeLogger.getLogger(getClass()).coding(String.format("""
                Aggregation function "%s" does not define a custom parameters class and will therefore \
                use a fallback dialog. To provide a custom dialog, override `getParametersClass()` and provide a \
                class implementing `AggregationOperatorParameters` that `@PersistEmbedded`s \
                `ColumnDBFunctionParameters` and `ParameterSelectionDBFunctionParameters`, \
                using their respective modifiers to set widget title, description and choices provider. \
                See class javadoc for more information.""", getId()));
        return null;
    }
}
