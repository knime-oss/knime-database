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

package org.knime.database.node.io;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.defaultnodesettings.SettingsModelBoolean;
import org.knime.core.node.defaultnodesettings.SettingsModelIntegerBounded;
import org.knime.core.node.util.filter.NameFilterConfiguration.EnforceOption;
import org.knime.core.node.util.filter.column.DataColumnSpecFilterConfiguration;
import org.knime.database.node.DBNodeConfig;
import org.knime.database.node.component.dbrowser.SettingsModelDBMetadata;
import org.knime.database.node.datatype.mapping.SettingsModelDatabaseDataTypeMapping;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.node.datatype.mapping.SettingsModelDataTypeMapping;

/**
 * Configuration class for database manipulation nodes.
 *
 * @author Mor Kalla
 */
public class DBManipulationConfig implements DBNodeConfig {

    private final boolean m_setColumnsAllowed;

    private final boolean m_whereColumnsAllowed;

    private final SettingsModelDBMetadata m_tableSelectorModel = new SettingsModelDBMetadata("dbTable");

    private final DataColumnSpecFilterConfiguration m_whereColumns =
        new DataColumnSpecFilterConfiguration("whereColumns");

    private final DataColumnSpecFilterConfiguration m_setColumns = new DataColumnSpecFilterConfiguration("setColumns");

    private final SettingsModelIntegerBounded m_batchSizeModel =
        new SettingsModelIntegerBounded("batchSize", 1000, 1, Integer.MAX_VALUE);

    private final SettingsModelBoolean m_disableDbDataPortModel = new SettingsModelBoolean("disableDbDataPort", false);

    private final SettingsModelBoolean m_failOnErrorModel = new SettingsModelBoolean("failOnError", true);

    private final SettingsModelBoolean m_showStatusModel = new SettingsModelBoolean("showStatus", true);

    private final SettingsModelDatabaseDataTypeMapping m_knimeToExternal = new SettingsModelDatabaseDataTypeMapping(
        "knime_to_external_mapping", DataTypeMappingDirection.KNIME_TO_EXTERNAL);

    /**
     * Constructor for DBManipulationConfig.
     *
     * @param allowSetColumns {@code true} if node contains set columns
     * @param allowWhereColumns {@code true} if node contains where columns
     */
    public DBManipulationConfig(final boolean allowSetColumns, final boolean allowWhereColumns) {
        this(allowSetColumns, allowWhereColumns, true);
    }

    /**
     * Constructor for DBManipulationConfig.
     *
     * @param allowSetColumns {@code true} if node contains set columns
     * @param allowWhereColumns {@code true} if node contains where columns
     * @param enableSetColumnsEnforceInclusion {@code true} if set columns component need to enforce inclusion
     */
    public DBManipulationConfig(final boolean allowSetColumns, final boolean allowWhereColumns,
        final boolean enableSetColumnsEnforceInclusion) {
        super();
        m_setColumnsAllowed = allowSetColumns;
        m_whereColumnsAllowed = allowWhereColumns;

        if (allowWhereColumns) {
            setEnforceInclusion(m_whereColumns);
        }
        if (allowSetColumns && enableSetColumnsEnforceInclusion) {
            setEnforceInclusion(m_setColumns);
        }
    }

    private static void setEnforceInclusion(final DataColumnSpecFilterConfiguration columnSpecConfig) {
        columnSpecConfig.loadDefaults(new String[]{}, new String[]{}, EnforceOption.EnforceInclusion);
    }

    /**
     * Gets the settings model to disable the DB data port.
     * @return the {@link SettingsModelDBMetadata} to disable the DB data port
     */
    public SettingsModelBoolean getDisableDbDataPort() {
        return m_disableDbDataPortModel;
    }

    /**
     * Gets the settings model for table selector.
     *
     * @return the {@link SettingsModelDBMetadata} for table selector
     */
    public SettingsModelDBMetadata getTableSelector() {
        return m_tableSelectorModel;
    }

    /**
     * Gets the settings model for where columns.
     *
     * @return the {@link DataColumnSpecFilterConfiguration} for where columns
     */
    public DataColumnSpecFilterConfiguration getWhereColumns() {
        return m_whereColumnsAllowed ? m_whereColumns : null;
    }

    /**
     * Gets the settings model for set columns.
     *
     * @return the {@link DataColumnSpecFilterConfiguration} for set columns
     */
    public DataColumnSpecFilterConfiguration getSetColumns() {
        return m_setColumnsAllowed ? m_setColumns : null;
    }

    /**
     * Gets the settings model for batch size.
     *
     * @return the {@link SettingsModelIntegerBounded} for batch size
     */
    public SettingsModelIntegerBounded getBatchSize() {
        return m_batchSizeModel;
    }

    /**
     * Gets the settings model for fail on error.
     *
     * @return the {@link SettingsModelBoolean} for fail on error
     */
    public SettingsModelBoolean getFailOnError() {
        return m_failOnErrorModel;
    }

    /**
     * Gets the settings model for show status.
     *
     * @return the {@link SettingsModelBoolean} for show status
     */
    public SettingsModelBoolean getShowStatus() {
        return m_showStatusModel;
    }

    /**
     * Gets the settings model of KNIME to external type mapping.
     *
     * @return a {@link SettingsModelDataTypeMapping} object.
     */
    public SettingsModelDatabaseDataTypeMapping getKnimeToExternalMapping() {
        return m_knimeToExternal;
    }

    /**
     * Gets {@code true} if set columns are allowed.
     *
     * @return the allow set columns option
     */
    public boolean isSetColumnsAllowed() {
        return m_setColumnsAllowed;
    }

    /**
     * Gets {@code true} if where columns are allowed.
     *
     * @return the allow where columns option
     */
    public boolean isWhereColumnsAllowed() {
        return m_whereColumnsAllowed;
    }

    @Override
    public void saveSettingsTo(final NodeSettingsWO settings) {
        m_tableSelectorModel.saveSettingsTo(settings);
        m_failOnErrorModel.saveSettingsTo(settings);
        m_batchSizeModel.saveSettingsTo(settings);
        m_disableDbDataPortModel.saveSettingsTo(settings);
        m_showStatusModel.saveSettingsTo(settings);
        m_knimeToExternal.saveSettingsTo(settings);

        if (m_setColumnsAllowed) {
            m_setColumns.saveConfiguration(settings);
        }

        if (m_whereColumnsAllowed) {
            m_whereColumns.saveConfiguration(settings);
        }
    }

    @Override
    public void validateSettings(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_tableSelectorModel.validateSettings(settings);
        m_knimeToExternal.validateSettings(settings);

        final SettingsModelDBMetadata tableSelectorClone = m_tableSelectorModel.createCloneWithValidatedValue(settings);
        final String table = tableSelectorClone.getTable();
        if (StringUtils.isBlank(table)) {
            throw new InvalidSettingsException("Configure node and enter a valid table name.");
        }

        final int batchSize = m_batchSizeModel.getIntValue();
        if (batchSize <= 0) {
            throw new InvalidSettingsException("Batch size must be greater than 0, is " + batchSize);
        }
        if (settings.containsKey(m_disableDbDataPortModel.getConfigName())) {
            //introduce with KNIME 4.1
            m_disableDbDataPortModel.validateSettings(settings);
        }
    }

    @Override
    public void loadValidatedSettingsFrom(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_tableSelectorModel.loadSettingsFrom(settings);
        m_batchSizeModel.loadSettingsFrom(settings);
        m_failOnErrorModel.loadSettingsFrom(settings);
        m_showStatusModel.loadSettingsFrom(settings);
        m_knimeToExternal.loadSettingsFrom(settings);

        if (m_setColumnsAllowed) {
            m_setColumns.loadConfigurationInModel(settings);
        }

        if (m_whereColumnsAllowed) {
            m_whereColumns.loadConfigurationInModel(settings);
        }
        if (settings.containsKey(m_disableDbDataPortModel.getConfigName())) {
            //introduce with KNIME 4.1
            m_disableDbDataPortModel.loadSettingsFrom(settings);
        }
    }
}
