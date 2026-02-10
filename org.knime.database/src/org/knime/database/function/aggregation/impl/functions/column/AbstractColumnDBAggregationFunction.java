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

import org.knime.base.data.aggregation.AggregationOperatorParameters;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataValue;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.function.aggregation.DBAggregationFunction;
import org.knime.database.function.aggregation.parameters.ColumnDBFunctionParameters;

/**
 * Abstract class that allows the user to select a column from the input table.
 *
 * <p>
 * <b>WebUI configuration dialog</b><br>
 * To obtain a non-fallback webui dialog to configure the parameters of this function, derive your function's class from
 * this class and override the {@link #getParametersClass()} method, providing your own parameters class.
 *
 * Your parameters class needs to embed (via {@code @PersistEmbedded}) the {@link ColumnDBFunctionParameters} class and
 * use the {@link ColumnDBFunctionParameters.ColumnNameModifier} to define the widget's title, description and optional
 * choices provider.
 *
 * <p><b>Example</b>
 * <pre><code>
 * ...
 * static final class ParametersModification implements Modifier {
 *
 *     &#64;Override
 *     public void modify(final WidgetGroupModifier group) {
 *         new ColumnDBFunctionParameters.ColumnNameModifier("My column widget title",
 *             "My column widget description",
 *             MyChoicesProvider.class \/* can be null*\/)
 *             .modify(group);
 *         ... any other modifiers for embedded parameters
 *     }
 *
 * }
 * ...
 *
 * &#64;Modification(ParametersModification.class)
 * static final class MyParameters implements AggregationOperatorParameters {
 *    &#64;PersistEmbedded
 *    ColumnDBFunctionParameters m_columnParam = new ColumnDBFunctionParameters(DEFAULT);
 * }
 * ...
 * </code></pre>
 *
 * @author Tobias Koetter, KNIME AG, Zurich, Switzerland
 */
public abstract class AbstractColumnDBAggregationFunction implements DBAggregationFunction {

    private ColumnFuntionSettingsPanel m_settingsPanel;

    private final ColumnFuntionSettings m_settings;

    private final String m_label;

    private final Class<? extends DataValue>[] m_classFilter;

    /**
     * @param label the label of the column option
     * @param defaultColName the column name to select as default or <code>null</code> for none
     * @param classFilter which classes are available for selection
     */
    @SafeVarargs
    protected AbstractColumnDBAggregationFunction(final String label, final String defaultColName,
        final Class<? extends DataValue>... classFilter) {
        m_label = label;
        m_classFilter = classFilter;
        m_settings = new ColumnFuntionSettings(defaultColName);
    }

    @Override
    public String getSQLFragment(final String tableName, final String columnName, final DBSQLDialect dialect) {
        return getLabel() + "(" + dialect.delimit(tableName) + "." + dialect.delimit(columnName) + ", "
            + dialect.delimit(tableName) + "." + dialect.delimit(getSelectedColumnName()) + getExtraFragment() + ")";
    }

    @Override
    public String getSQLFragment4SubQuery(final String tableName, final String subQuery, final DBSQLDialect dialect) {
        return getLabel() + "((" + subQuery + "), " + dialect.delimit(tableName) + "."
            + dialect.delimit(getSelectedColumnName()) + getExtraFragment() + ")";
    }

    /**
     * This method allows to add extra statements to the SQL fragment after the column has been added.
     *
     * @return Additional String for the SQL fragment.
     */
    public String getExtraFragment() {
        return "";
    }

    @Override
    public String getColumnName() {
        return getLabel() + "_" + getSelectedColumnName();
    }

    /**
     * @return the selected second column name if available otherwise it returns <code>null</code>
     */
    protected String getSelectedColumnName() {
        return m_settings.getColumnName();
    }

    @Override
    public boolean hasOptionalSettings() {
        return true;
    }

    @Override
    public ColumnFuntionSettingsPanel getSettingsPanel() {
        if (m_settingsPanel == null) {
            m_settingsPanel = new ColumnFuntionSettingsPanel(m_settings, m_label, m_classFilter);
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
        getSettingsPanel().loadSettingsFrom(settings, spec);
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
        m_settings.validate();
    }

    @Override
    public void configure(final DataTableSpec spec) throws InvalidSettingsException {
        if (!spec.containsName(getSelectedColumnName())) {
            throw new InvalidSettingsException("Column '" + getSelectedColumnName() + "' not found in input table.");
        }
    }

    @Override
    public Class<? extends AggregationOperatorParameters> getParametersClass() {
        NodeLogger.getLogger(getClass()).coding(String.format("""
                Aggregation function "%s" does not define a custom parameters class and will therefore \
                use a fallback dialog. To provide a custom dialog, override `getParametersClass()` and provide a \
                class implementing `AggregationOperatorParameters` that `@PersistEmbedded`s \
                `ColumnDBFunctionParameters` with a `@Modification` \
                using `ColumnDBFunctionParameters.ColumnNameModifier` to set widget title, description and \
                choices provider. See class javadoc for an example.""", getId()));
        return null;
    }
}
