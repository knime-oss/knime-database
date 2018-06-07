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
 *   2017. nov. 20. (Mor_Kalla): created
 */
package org.knime.database.node.utility.droptable;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.defaultnodesettings.SettingsModelBoolean;
import org.knime.database.node.DBNodeConfig;
import org.knime.database.node.component.dbrowser.SettingsModelDBMetadata;

/**
 * Configuration class for database drop table node.
 *
 * @author Viktor Buria
 */
public class DBDropTableConfig implements DBNodeConfig {

    private final SettingsModelDBMetadata m_tableName = new SettingsModelDBMetadata("tableName");

    private final SettingsModelBoolean m_cascade = new SettingsModelBoolean("cascade", false);

    private final SettingsModelBoolean m_failIfNotExists = new SettingsModelBoolean("failIfNotExists", false);

    /**
     * Gets the settings model for table name.
     *
     * @return the table name settings model.
     */
    public SettingsModelDBMetadata getTableName() {
        return m_tableName;
    }

    /**
     * Gets the settings model for cascade.
     *
     * @return the drop cascade model.
     */
    public SettingsModelBoolean getCascade() {
        return m_cascade;
    }

    /**
     * Gets the settings model for fail if not exists.
     *
     * @return the fail if not exists model.
     */
    public SettingsModelBoolean getFailIfNotExists() {
        return m_failIfNotExists;
    }

    @Override
    public void saveSettingsTo(final NodeSettingsWO settings) {
        m_tableName.saveSettingsTo(settings);
        m_cascade.saveSettingsTo(settings);
        m_failIfNotExists.saveSettingsTo(settings);
    }

    @Override
    public void validateSettings(final NodeSettingsRO settings) throws InvalidSettingsException {
        final SettingsModelDBMetadata tableNameClone = m_tableName.createCloneWithValidatedValue(settings);
        if (StringUtils.isEmpty(tableNameClone.getTable())) {
            throw new InvalidSettingsException("Please provide the table name to drop.");
        }
        m_cascade.validateSettings(settings);
        m_failIfNotExists.validateSettings(settings);
    }

    @Override
    public void loadValidatedSettingsFrom(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_tableName.loadSettingsFrom(settings);
        m_cascade.loadSettingsFrom(settings);
        m_failIfNotExists.loadSettingsFrom(settings);
    }

}
