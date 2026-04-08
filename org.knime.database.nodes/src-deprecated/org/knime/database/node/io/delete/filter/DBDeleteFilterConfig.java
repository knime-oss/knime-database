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

package org.knime.database.node.io.delete.filter;

import org.knime.base.data.filter.row.dialog.component.RowFilterConfig;
import org.knime.base.data.filter.row.dialog.model.GroupType;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.database.DBType;
import org.knime.database.SettingsModelDBType;
import org.knime.database.agent.rowfilter.registry.DBOperatorRegistry;
import org.knime.database.node.component.dbrowser.SettingsModelDBMetadata;

/**
 * Configuration class for database delete of filtered rows node.
 *
 * @author Zkriya Rakhimberdiyev
 */
public class DBDeleteFilterConfig {

    private final SettingsModelDBMetadata m_tableModel = new SettingsModelDBMetadata("dbTable");

    private SettingsModelDBType m_typeModel = new SettingsModelDBType("dbType");

    private final RowFilterConfig m_rowFilterModel;

    /**
     * Creates a {@link DBDeleteFilterConfig}.
     *
     * @param configName the name of of Delete Filter configuration
     * @param groupTypes the available group types.
     */
    public DBDeleteFilterConfig(final String configName, final GroupType[] groupTypes) {
        m_rowFilterModel = new RowFilterConfig(configName, groupTypes);
    }

    /**
     * Gets the settings model for table.
     *
     * @return the table settings model.
     */
    public SettingsModelDBMetadata getTableModel() {
        return m_tableModel;
    }

    /**
     * Gets the settings model for database type.
     *
     * @return the type settings model.
     */
    public SettingsModelDBType getTypeModel() {
        return m_typeModel;
    }

    /**
     * Sets the {@link DBType} wrapped in this settings model.
     *
     * @param dbType the {@link DBType} to set.
     */
    public void setTypeModel(final DBType dbType) {
        m_typeModel.setDbType(dbType);
    }

    /**
     * Gets the {@link RowFilterConfig} settings model.
     *
     * @return the rowFilterModel
     */
    public RowFilterConfig getRowFilterModel() {
        return m_rowFilterModel;
    }

    /**
     * Loads configuration from the Node settings.
     *
     * @param settings the {@link NodeSettingsRO}
     * @throws InvalidSettingsException if settings are invalid or can't be retrieved
     */
    public void loadValidatedSettingsFrom(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_tableModel.loadSettingsFrom(settings);
        m_typeModel.loadSettingsFrom(settings);
        m_rowFilterModel.loadValidatedSettingsFrom(settings);
    }

    /**
     * Validates configuration before loading from the Node settings.
     *
     * @param settings the {@link NodeSettingsRO}
     * @param tableSpec the {@linkplain DataTableSpec input table specification} to check
     * @throws InvalidSettingsException if settings are invalid or can't be retrieved
     */
    public void validateSettings(final NodeSettingsRO settings, final DataTableSpec tableSpec)
            throws InvalidSettingsException {
        m_tableModel.validateSettings(settings);
        m_typeModel.validateSettings(settings);

        m_typeModel.loadSettingsFrom(settings);
        m_rowFilterModel.validateSettings(settings, tableSpec,
            DBOperatorRegistry.getInstance(m_typeModel.getDbType()));
    }

    /**
     * Saves settings into the {@link NodeSettings}.
     *
     * @param settings the {@link NodeSettings} object
     */
    public void saveSettingsTo(final NodeSettingsWO settings) {
        m_tableModel.saveSettingsTo(settings);
        m_typeModel.saveSettingsTo(settings);
        m_rowFilterModel.saveSettingsTo(settings);
    }
}
