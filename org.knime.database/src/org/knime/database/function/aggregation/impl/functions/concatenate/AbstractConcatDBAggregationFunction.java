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

package org.knime.database.function.aggregation.impl.functions.concatenate;

import java.awt.Component;

import org.knime.base.data.aggregation.AggregationOperatorParameters;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.function.aggregation.DBAggregationFunction;

/**
 * Abstract class that can be used by concatenation functions. It provides a simple dialog that allows to set the
 * concatenation separator.
 *
 * @author Tobias Koetter, KNIME AG, Zurich, Switzerland
 */
public abstract class AbstractConcatDBAggregationFunction implements DBAggregationFunction {

    private ConcatDBAggregationFuntionSettingsPanel m_settingsPanel;

    private final ConcatDBAggregationFuntionSettings m_settings;

    /**
     * @param settings {@link ConcatDBAggregationFuntionSettings}
     */
    public AbstractConcatDBAggregationFunction(final ConcatDBAggregationFuntionSettings settings) {
        m_settings = settings;
    }

    /**
     * @return the settings
     */
    protected ConcatDBAggregationFuntionSettings getSettings() {
        return m_settings;
    }

    @Override
    public String getSQLFragment(final String tableName, final String colName, final DBSQLDialect dialect) {
        return getFunction() + "(" + tableName + "." + dialect.delimit(colName) + ", "
            + quoteSeparator(getSettings().getSeparator()) + ")";
    }

    @Override
    public String getSQLFragment4SubQuery(final String tableName, final String subQuery, final DBSQLDialect dialect) {
        return getFunction() + "((" + subQuery + "), " + quoteSeparator(getSettings().getSeparator()) + ")";
    }

    /**
     * @return the database aggregation function to use e.g. CONCAT
     */
    protected abstract String getFunction();

    /**
     * @param separator the value separator
     * @return the quoted separator
     */
    protected String quoteSeparator(final String separator) {
        return "'" + separator + "'";
    }

    @Override
    public boolean hasOptionalSettings() {
        return true;
    }

    @Override
    public Component getSettingsPanel() {
        if (m_settingsPanel == null) {
            m_settingsPanel = new ConcatDBAggregationFuntionSettingsPanel(m_settings);
        }
        return m_settingsPanel;
    }

    @Override
    public void loadValidatedSettings(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_settings.loadSettingsFrom(settings);
    }

    @Override
    public void loadSettingsFrom(final NodeSettingsRO settings, final DataTableSpec spec)
        throws NotConfigurableException {
        try {
            m_settings.loadSettingsFrom(settings);
        } catch (InvalidSettingsException e) {
            throw new NotConfigurableException(e.getMessage(), e);
        }
    }

    @Override
    public void saveSettingsTo(final NodeSettingsWO settings) {
        m_settings.saveSettingsTo(settings);
    }

    @Override
    public void validateSettings(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_settings.validateSettings(settings);
    }

    @Override
    public void validate() throws InvalidSettingsException {
        //nothing to validate
    }

    @Override
    public void configure(final DataTableSpec spec) throws InvalidSettingsException {
        //nothing to check or do
    }

    @Override
    public Class<? extends AggregationOperatorParameters> getParametersClass() {
        NodeLogger.getLogger(getClass()).coding(String.format("""
                Aggregation function "%s" does not define a custom parameters class and will therefore \
                use a fallback dialog. To provide a custom dialog, override `getParametersClass()` and provide a \
                class implementing `AggregationOperatorParameters` which uses `SeparatorDBFunctionParameters`.""",
            getId()));
        return null;
    }
}
