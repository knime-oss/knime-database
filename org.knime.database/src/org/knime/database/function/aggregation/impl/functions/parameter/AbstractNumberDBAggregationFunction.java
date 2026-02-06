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

package org.knime.database.function.aggregation.impl.functions.parameter;

import javax.swing.JPanel;

import org.knime.base.data.aggregation.AggregationOperatorParameters;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.database.function.aggregation.DBAggregationFunction;
import org.knime.database.function.aggregation.parameters.NumberParameterDBFunctionParameters;

/**
 * Abstract class that allows the user to enter a numeric parameter.
 *
 * <p><b>WebUI configuration dialog</b><br>
 * To obtain a non-fallback webui dialog to configure the parameters of this function, derive your function's class from
 * this class and override the {@link #getParametersClass()} method, providing your own parameters class.
 *
 * Your parameters class needs to `@PersistEmbedded` the {@link NumberParameterDBFunctionParameters} class, setting a
 * title and description for it via its modifier {@link NumberParameterDBFunctionParameters.NumberParameterModifier}.
 *
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 * @since 4.4
 */
public abstract class AbstractNumberDBAggregationFunction implements DBAggregationFunction {

    private NumberParameterSettingsPanel m_numberParameterPanel;
    private final NumberParameterSettings m_numberParameterSettings;
    private final String m_numberParameterLabel;

    /**
     * @param numberParameterLabel The label for the number parameter field
     * @param numberParameterMin The lower bound for the number parameter field
     * @param numberParameterMax The upper bound for the number parameter field
     * @param numberParameterDefault The default number parameter
     */
    public AbstractNumberDBAggregationFunction(final String numberParameterLabel,
        final double numberParameterMin, final double numberParameterMax, final double numberParameterDefault) {
        m_numberParameterLabel = numberParameterLabel;
        m_numberParameterSettings =
            new NumberParameterSettings(numberParameterMin, numberParameterMax, numberParameterDefault);
    }

    /**
     * Returns the number parameter from the numberParameterSettings
     *
     * @return the number parameter from the numberParameterSettings
     */
    public Double getNumberParameter() {
        return m_numberParameterSettings.getParameter();
    }

    @Override
    public JPanel getSettingsPanel() {
        final JPanel panel = new JPanel();
        if (m_numberParameterPanel == null) {
            m_numberParameterPanel =
                new NumberParameterSettingsPanel(m_numberParameterSettings, m_numberParameterLabel);
        }
        panel.add(m_numberParameterPanel);
        return panel;
    }

    @Override
    public void loadValidatedSettings(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_numberParameterSettings.loadSettingsFrom(settings);
    }

    @Override
    public void loadSettingsFrom(final NodeSettingsRO settings, final DataTableSpec spec)
        throws NotConfigurableException {
        getSettingsPanel();
        m_numberParameterPanel.loadSettingsFrom(settings, spec);
    }

    @Override
    public void saveSettingsTo(final NodeSettingsWO settings) {
        m_numberParameterSettings.saveSettingsTo(settings);
    }

    @Override
    public void validateSettings(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_numberParameterSettings.validateSettings(settings);
    }

    @Override
    public boolean hasOptionalSettings() {
        return true;
    }

    @Override
    public void validate() throws InvalidSettingsException {
        //nothing to do
    }

    @Override
    public void configure(final DataTableSpec spec) throws InvalidSettingsException {
        //nothing to do
    }

    @Override
    public Class<? extends AggregationOperatorParameters> getParametersClass() {
        NodeLogger.getLogger(getClass()).coding(String.format("""
                Aggregation function "%s" does not define a custom parameters class and will therefore \
                use a fallback dialog. To provide a custom dialog, override `getParametersClass()` and provide a \
                class implementing `AggregationOperatorParameters` that `@PersistEmbedded`s \
                `NumberParameterDBFunctionParameters`, \
                using `NumberParameterDBFunctionParameters.NumberParameterModifier` \
                to set widget title and description. See class javadoc for more information.""", getId()));
        return null;
    }
}
