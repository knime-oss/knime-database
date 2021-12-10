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

package org.knime.database.node.manipulation.concatenate;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.defaultnodesettings.SettingsModelBoolean;
import org.knime.database.node.DBNodeConfig;

/**
 * Configuration class for database concatenate node.
 *
 * @author Zkriya Rakhimberdiyev
 */
public class DBConcatenateConfig implements DBNodeConfig {

    private SettingsModelBoolean m_intersectOfColumns =
            new SettingsModelBoolean("intersectionOfColumns", false);

    private SettingsModelBoolean m_unionOfRows = new SettingsModelBoolean("unionOfRows", false);

    /**
     * Gets the settings of the intersection of columns. The value is {@code true}
     * if concatenate query generation should use intersection of all columns,
     * otherwise it will use union of all columns.
     *
     * @return the intersection of columns value
     */
    public SettingsModelBoolean getIntersectOfColumns() {
        return m_intersectOfColumns;
    }

    /**
     * Sets the settings of the intersection of columns.
     *
     * @param value the intersection of columns to set
     */
    public void setIntersectOfColumns(final boolean value) {
        m_intersectOfColumns.setBooleanValue(value);
    }

    /**
     * Gets the settings of the union of rows. The value is {@code true}
     * if concatenate query generation should use SQL UNION operator,
     * otherwise it will use SQL UNION ALL operator.
     *
     * @return the union of rows value
     */
    public SettingsModelBoolean getUnionOfRows() {
        return m_unionOfRows;
    }

    /**
     * Sets the settings of the union of rows.
     *
     * @param value the union of rows to set
     */
    public void setUnionOfRows(final boolean value) {
        m_unionOfRows.setBooleanValue(value);
    }

    @Override
    public void saveSettingsTo(final NodeSettingsWO settings) {
        m_intersectOfColumns.saveSettingsTo(settings);
        m_unionOfRows.saveSettingsTo(settings);
    }

    @Override
    public void validateSettings(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_intersectOfColumns.validateSettings(settings);
        m_unionOfRows.validateSettings(settings);
    }

    /**
     * Loads validated settings from the {@link NodeSettings}. It used in the dialog.
     *
     * @param settings the {@link NodeSettings} object
     * @throws InvalidSettingsException if the settings are invalid
     */
    public void loadSettingsInDialog(final NodeSettingsRO settings) throws InvalidSettingsException {
        loadValidatedSettingsFrom(settings);
    }

    @Override
    public void loadValidatedSettingsFrom(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_intersectOfColumns.loadSettingsFrom(settings);
        m_unionOfRows.loadSettingsFrom(settings);
    }
}
