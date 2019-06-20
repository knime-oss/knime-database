/*
 * ------------------------------------------------------------------------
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
 * ------------------------------------------------------------------------
 */

package org.knime.database.node.manipulation.joiner;

import org.knime.core.data.DataTableSpec;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.defaultnodesettings.SettingsModelBoolean;
import org.knime.core.node.defaultnodesettings.SettingsModelString;
import org.knime.core.node.defaultnodesettings.SettingsModelStringArray;
import org.knime.core.node.util.filter.column.DataColumnSpecFilterConfiguration;
import org.knime.database.agent.joiner.DuplicateHandling;
import org.knime.database.agent.joiner.JoinType;
import org.knime.database.node.DBNodeConfig;

/**
 * Configuration class for database joiner node.
 *
 * @author Mor Kalla
 */
public final class DBJoinConfig implements DBNodeConfig {

    private static final String CFG_DUPLICATE_HANDLING = "duplicateHandling";

    private final SettingsModelBoolean m_andCompositionModel = new SettingsModelBoolean("andComposition", true);

    private final SettingsModelString m_joinMode = new SettingsModelString("joinMode", JoinType.INNER_JOIN.toString());

    private SettingsModelStringArray m_leftJoinOnColumns =
        new SettingsModelStringArray("leftJoinOnColumns", new String[0]);

    private SettingsModelStringArray m_rightJoinOnColumns =
        new SettingsModelStringArray("rightJoinOnColumns", new String[0]);

    private final DataColumnSpecFilterConfiguration m_leftColumns =
        new DataColumnSpecFilterConfiguration("leftColumns");

    private final DataColumnSpecFilterConfiguration m_rightColumns =
        new DataColumnSpecFilterConfiguration("rightColumns");

    private final SettingsModelBoolean m_filterLeftJoinOnColumns =
        new SettingsModelBoolean("filterLeftJoinOnColumns", false);

    private final SettingsModelBoolean m_filterRightJoinOnColumns =
        new SettingsModelBoolean("filterRightJoinOnColumns", true);

    private DuplicateHandling m_duplicateHandling = DuplicateHandling.APPEND_SUFFIX_AUTOMATIC;

    private final SettingsModelString m_customSuffix = new SettingsModelString("customSuffix", "(*)");

    /**
     * Gets the settings of the and composition. The value is {@code true} if join query generation should use match all
     * logic on join on columns, otherwise it's match any logic.
     *
     * @return the and composition value
     */
    public SettingsModelBoolean getAndComposition() {
        return m_andCompositionModel;
    }

    /**
     * Sets the settings of the and composition.
     *
     * @param value the new value of the setting
     */
    public void setAndComposition(final boolean value) {
        m_andCompositionModel.setBooleanValue(value);
    }

    /**
     * Gets the settings of the left table's columns.
     *
     * @return the left columns
     */
    public DataColumnSpecFilterConfiguration getLeftColumns() {
        return m_leftColumns;
    }

    /**
     * Gets the settings of the right table's columns.
     *
     * @return the right columns
     */
    public DataColumnSpecFilterConfiguration getRightColumns() {
        return m_rightColumns;
    }

    /**
     * Gets the settings of filter left join on columns. The setting is true when the query generation should filter out
     * left columns when they are join on columns too.
     *
     * @return the filter left join on columns settings model
     */
    public SettingsModelBoolean getFilterLeftJoinOnColumns() {
        return m_filterLeftJoinOnColumns;
    }

    /**
     * Gets the settings of filter right join on columns. The setting is true when the query generation should filter
     * out right columns when they are join on columns too.
     *
     * @return the filter right join on columns settings model
     */
    public SettingsModelBoolean getFilterRightJoinOnColumns() {
        return m_filterRightJoinOnColumns;
    }

    /**
     * Gets the settings of the selected left join on columns.
     *
     * @return the left join on columns
     */
    public SettingsModelStringArray getLeftJoinOnColumns() {
        return m_leftJoinOnColumns;
    }

    /**
     * Gets the settings of the selected right join on columns.
     *
     * @return the right join on columns
     */
    public SettingsModelStringArray getRightJoinOnColumns() {
        return m_rightJoinOnColumns;
    }

    /**
     * Gets settings of the selected join mode.
     *
     * @return the join mode
     */
    public SettingsModelString getJoinMode() {
        return m_joinMode;
    }

    /**
     * Gets the settings of the custom suffix. It's used when the selected duplicate handling is
     * {@code DuplicateHandling#APPEND_SUFFIX}
     *
     * @return the custom suffix
     */
    public SettingsModelString getCustomSuffix() {
        return m_customSuffix;
    }

    /**
     * Sets the custom suffix value from UI.
     *
     * @param value the given custom suffix from UI
     */
    public void setCustomSuffix(final String value) {
        m_customSuffix.setStringValue(value);
    }

    /**
     * Gets the {@code DuplicateHandling} object, that describes how should the node should handle duplicate columns.
     *
     * @return the {@link DuplicateHandling} object
     */
    public DuplicateHandling getDuplicateHandling() {
        return m_duplicateHandling;
    }

    /**
     * Sets the {@code DuplicateHandling} from UI.
     *
     * @param duplicateHandling the duplicate handling mode from UI to set
     */
    public void setDuplicateHandling(final DuplicateHandling duplicateHandling) {
        m_duplicateHandling = duplicateHandling;
    }

    @Override
    public void saveSettingsTo(final NodeSettingsWO settings) {
        m_joinMode.saveSettingsTo(settings);
        m_andCompositionModel.saveSettingsTo(settings);
        m_leftJoinOnColumns.saveSettingsTo(settings);
        m_rightJoinOnColumns.saveSettingsTo(settings);
        m_leftColumns.saveConfiguration(settings);
        m_rightColumns.saveConfiguration(settings);
        settings.addString(CFG_DUPLICATE_HANDLING, m_duplicateHandling.name());
        m_customSuffix.saveSettingsTo(settings);
        m_filterLeftJoinOnColumns.saveSettingsTo(settings);
        m_filterRightJoinOnColumns.saveSettingsTo(settings);
    }

    @Override
    public void validateSettings(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_joinMode.validateSettings(settings);
        m_andCompositionModel.validateSettings(settings);
        m_leftJoinOnColumns.validateSettings(settings);
        m_rightJoinOnColumns.validateSettings(settings);
        m_customSuffix.validateSettings(settings);
        m_filterLeftJoinOnColumns.validateSettings(settings);
        m_filterRightJoinOnColumns.validateSettings(settings);
    }

    /**
     * Loads validated settings from the {@link NodeSettings}. It used in the dialog.
     *
     * @param settings the {@link NodeSettings} object
     * @param leftSpec input {@link DataTableSpec} of the left (top) table
     * @param rightSpec input {@link DataTableSpec} of the right (bottom) table
     * @throws InvalidSettingsException if the settings are invalid
     */
    public void loadSettingsInDialog(final NodeSettingsRO settings, final DataTableSpec leftSpec,
        final DataTableSpec rightSpec)
            throws InvalidSettingsException {
        m_joinMode.loadSettingsFrom(settings);
        m_andCompositionModel.loadSettingsFrom(settings);
        m_leftJoinOnColumns.loadSettingsFrom(settings);
        m_rightJoinOnColumns.loadSettingsFrom(settings);
        m_leftColumns.loadConfigurationInDialog(settings, leftSpec);
        m_rightColumns.loadConfigurationInDialog(settings, rightSpec);
        m_duplicateHandling = DuplicateHandling.valueOf(settings.getString(CFG_DUPLICATE_HANDLING));
        m_customSuffix.loadSettingsFrom(settings);
        m_filterLeftJoinOnColumns.loadSettingsFrom(settings);
        m_filterRightJoinOnColumns.loadSettingsFrom(settings);
    }

    @Override
    public void loadValidatedSettingsFrom(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_joinMode.loadSettingsFrom(settings);
        m_andCompositionModel.loadSettingsFrom(settings);
        m_leftJoinOnColumns.loadSettingsFrom(settings);
        m_rightJoinOnColumns.loadSettingsFrom(settings);
        m_leftColumns.loadConfigurationInModel(settings);
        m_rightColumns.loadConfigurationInModel(settings);
        m_duplicateHandling = DuplicateHandling.valueOf(settings.getString(CFG_DUPLICATE_HANDLING));
        m_customSuffix.loadSettingsFrom(settings);
        m_filterLeftJoinOnColumns.loadSettingsFrom(settings);
        m_filterRightJoinOnColumns.loadSettingsFrom(settings);
    }

}
