/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME GmbH, Konstanz, Germany
 *  Website: http://www.knime.org; Email: contact@knime.org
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
 *  KNIME and ECLIPSE being a combined program, KNIME GMBH herewith grants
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
 *   2018. jan. 3. (Mor Kalla): created
 */
package org.knime.database.node.manipulation.pivot;

import org.knime.base.node.preproc.pivot.Pivot2NodeModel.ColNameOption;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.defaultnodesettings.SettingsModelFilterString;
import org.knime.core.node.defaultnodesettings.SettingsModelString;
import org.knime.database.node.DBNodeConfig;
import org.knime.database.node.manipulation.ColumnNamePolicy;

/**
 * Configuration class for database pivot node.
 *
 * @author Mor Kalla
 */
public class DBPivotConfig implements DBNodeConfig {

    private final SettingsModelFilterString m_groupByCols = new SettingsModelFilterString("groupByColumns");

    private final SettingsModelFilterString m_pivotCols = new SettingsModelFilterString("pivotColumns");

    private final SettingsModelString m_aggregationNamePolicy =
        new SettingsModelString("aggregationNamePolicy", ColumnNamePolicy.getDefault().getLabel());

    private final SettingsModelString m_columnNamePolicy =
        new SettingsModelString("columnNamePolicy", ColNameOption.PIV_FIRST_AGG_LAST.toString());

    /**
     * @return the groupByCols
     */
    public SettingsModelFilterString getGroupByCols() {
        return m_groupByCols;
    }

    /**
     * @return the pivotCols
     */
    public SettingsModelFilterString getPivotCols() {
        return m_pivotCols;
    }

    /**
     * @return the aggregationNamePolicy
     */
    public SettingsModelString getAggregationNamePolicy() {
        return m_aggregationNamePolicy;
    }

    /**
     * @return the columnNamePolicy
     */
    public SettingsModelString getColumnNamePolicy() {
        return m_columnNamePolicy;
    }

    @Override
    public void loadValidatedSettingsFrom(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_groupByCols.loadSettingsFrom(settings);
        m_pivotCols.loadSettingsFrom(settings);
        loadValidatedSettingsForDialog(settings);
    }

    /**
     * Loads validated settings from {@link NodeSettingsRO} for dialog.
     *
     * @param settings the {@link NodeSettings} object
     * @throws InvalidSettingsException if the settings are invalid
     */
    public void loadValidatedSettingsForDialog(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_columnNamePolicy.loadSettingsFrom(settings);
        m_aggregationNamePolicy.loadSettingsFrom(settings);
    }

    @Override
    public void saveSettingsTo(final NodeSettingsWO settings) {
        m_groupByCols.saveSettingsTo(settings);
        m_pivotCols.saveSettingsTo(settings);
        saveSettingsForDialog(settings);
    }

    /**
     * Saves settings into the {@link NodeSettingsWO} for the dialog.
     *
     * @param settings the {@link NodeSettingsWO} object
     */
    public void saveSettingsForDialog(final NodeSettingsWO settings) {
        m_columnNamePolicy.saveSettingsTo(settings);
        m_aggregationNamePolicy.saveSettingsTo(settings);
    }

    @Override
    public void validateSettings(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_groupByCols.validateSettings(settings);
        m_pivotCols.validateSettings(settings);

        final SettingsModelString cloneColumnNamePolicy =
            (SettingsModelString)m_columnNamePolicy.createCloneWithValidatedValue(settings);

        String label = cloneColumnNamePolicy.getStringValue();
        if (ColNameOption.getEnum(label) == null) {
            throw new InvalidSettingsException("Invalid column name policy");
        }

        final SettingsModelString cloneaggregationNamePolicy =
            (SettingsModelString)m_aggregationNamePolicy.createCloneWithValidatedValue(settings);

        label = cloneaggregationNamePolicy.getStringValue();
        if (ColumnNamePolicy.getPolicy4Label(label) == null) {
            throw new InvalidSettingsException("Invalid aggregation name policy");
        }

    }

}
