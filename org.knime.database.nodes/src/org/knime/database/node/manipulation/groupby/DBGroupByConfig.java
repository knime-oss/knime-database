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
package org.knime.database.node.manipulation.groupby;

import org.knime.base.node.preproc.groupby.ColumnNamePolicy;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.defaultnodesettings.SettingsModelBoolean;
import org.knime.core.node.defaultnodesettings.SettingsModelFilterString;
import org.knime.core.node.defaultnodesettings.SettingsModelString;
import org.knime.database.node.DBNodeConfig;

/**
 * Configuration class for database group by node.
 *
 * @author Mor Kalla
 */
public class DBGroupByConfig implements DBNodeConfig {

    /**
     * Config key for the add count star option.
     */
    static final String CFG_ADD_COUNT_STAR = "addCountStar";

    /**
     * Config key for the columns that will be grouped.
     */
    static final String CFG_GROUP_BY_COLUMNS = "groupByColumns";

    /**
     * Config key for the name policy of aggregated columns.
     */
    static final String CFG_COLUMN_NAME_POLICY = "columnNamePolicy";

    /**
     * Config key for the manual aggregation methods applied to the columns.
     */
    static final String CFG_AGGREGATION_FUNCTIONS = "manualAggregationFunctions";

    /**
     * Config key for the pattern based aggregation methods applied to the columns.
     */
    static final String CFG_PATTERN_AGGREGATION_FUNCTIONS = "patternAggregationFunctions";

    /**
     * Config key for the type based aggregation methods applied to the columns.
     */
    static final String CFG_TYPE_AGGREGATION_FUNCTIONS = "typeAggregationFunctions";

    private final SettingsModelFilterString m_groupByCols = new SettingsModelFilterString(CFG_GROUP_BY_COLUMNS);

    private final SettingsModelString m_columnNamePolicy =
        new SettingsModelString(CFG_COLUMN_NAME_POLICY, ColumnNamePolicy.getDefault().getLabel());

    private final SettingsModelBoolean m_addCountStar = new SettingsModelBoolean(CFG_ADD_COUNT_STAR, false);

    private final SettingsModelString m_countStarColName = createCountStarColNameModel();

    /**
     * @return the count star result column name
     */
    static SettingsModelString createCountStarColNameModel() {
        final SettingsModelString model = new SettingsModelString("countStarColName", "COUNT(*)");
        model.setEnabled(false);
        return model;
    }

    /**
     * @return the groupByCols
     */
    public SettingsModelFilterString getGroupByCols() {
        return m_groupByCols;
    }

    /**
     * @return the columnNamePolicy
     */
    public SettingsModelString getColumnNamePolicy() {
        return m_columnNamePolicy;
    }

    /**
     * @return the addCountStar
     */
    public SettingsModelBoolean getAddCountStar() {
        return m_addCountStar;
    }

    /**
     * @return the countStarColName
     */
    public SettingsModelString getCountStarColName() {
        return m_countStarColName;
    }

    @Override
    public void validateSettings(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_groupByCols.validateSettings(settings);
        final boolean addCountStar =
            ((SettingsModelBoolean)m_addCountStar.createCloneWithValidatedValue(settings)).getBooleanValue();
        final String colName =
            ((SettingsModelString)m_countStarColName.createCloneWithValidatedValue(settings)).getStringValue();
        if (addCountStar && (colName == null || colName.isEmpty())) {
            throw new IllegalArgumentException("Please specify the count(*) column name");
        }
        if (ColumnNamePolicy
            .getPolicy4Label(((SettingsModelString)m_columnNamePolicy.createCloneWithValidatedValue(settings))
                .getStringValue()) == null) {
            throw new InvalidSettingsException("Invalid column name policy");
        }
    }

    /**
     * Validates settings before loading from the {@link NodeSettingsWO} for the dialog.
     *
     * @param settings the {@link NodeSettingsWO} object
     * @throws InvalidSettingsException if the settings are invalid
     */
    public void validateSettingsForDialog(final NodeSettingsWO settings) throws InvalidSettingsException {
        final ColumnNamePolicy columnNamePolicy = ColumnNamePolicy.getPolicy4Label(m_columnNamePolicy.getStringValue());
        if (columnNamePolicy == null) {
            throw new InvalidSettingsException("Invalid column name policy");
        }
    }

    @Override
    public void saveSettingsTo(final NodeSettingsWO settings) {
        m_groupByCols.saveSettingsTo(settings);
        saveSettingsForDialog(settings);
    }

    /**
     * Saves settings into the {@link NodeSettingsWO} for the dialog.
     *
     * @param settings the {@link NodeSettingsWO} object
     */
    public void saveSettingsForDialog(final NodeSettingsWO settings) {
        m_columnNamePolicy.saveSettingsTo(settings);
        m_addCountStar.saveSettingsTo(settings);
        m_countStarColName.saveSettingsTo(settings);
    }

    @Override
    public void loadValidatedSettingsFrom(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_groupByCols.loadSettingsFrom(settings);
        loadValidatedSettingsForDialog(settings);
    }

    /**
     * Loads validated settings from {@link NodeSettingsRO} for the dialog.
     *
     * @param settings the {@link NodeSettings} object
     * @throws InvalidSettingsException if the settings are invalid
     */
    public void loadValidatedSettingsForDialog(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_addCountStar.loadSettingsFrom(settings);
        m_countStarColName.loadSettingsFrom(settings);
        m_columnNamePolicy.loadSettingsFrom(settings);
    }

}
