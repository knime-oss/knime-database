/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by
 *  University of Konstanz, Germany and
 *  KNIME GmbH, Konstanz, Germany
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
 *   08.01.2015 (Alexander): created
 */
package org.knime.mongodb.update;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.defaultnodesettings.SettingsModelBoolean;
import org.knime.core.node.defaultnodesettings.SettingsModelString;
import org.knime.mongodb.MongoDBSettings;

/**
 * Settings for the MongoDB Update node
 * @author Alexander Fillbrunn
 */
public class MongoDBUpdateSettings extends MongoDBSettings {

    private static final String QUERYCOL_CFG_KEY = "queryColumn";

    private static final String UPDATECOL_CFG_KEY = "updateColumn";

    private static final String UPSERT_CFG_KEY = "upsert";

    private static final String MULTI_CFG_KEY = "multi";

    private SettingsModelString m_queryColumn = new SettingsModelString(QUERYCOL_CFG_KEY, "");

    private SettingsModelString m_updateColumn = new SettingsModelString(UPDATECOL_CFG_KEY, "");

    private SettingsModelBoolean m_upsert = new SettingsModelBoolean(UPSERT_CFG_KEY, false);

    private SettingsModelBoolean m_multi = new SettingsModelBoolean(MULTI_CFG_KEY, true);

    /**
     * @return the queryColumn
     */
    public SettingsModelString getQueryColumn() {
        return m_queryColumn;
    }

    /**
     * @return the updateColumn
     */
    public SettingsModelString getUpdateColumn() {
        return m_updateColumn;
    }

    /**
     * @return the upsert
     */
    public SettingsModelBoolean getUpsert() {
        return m_upsert;
    }

    /**
     * @return the multi
     */
    public SettingsModelBoolean getMulti() {
        return m_multi;
    }

    /**
     * Saves the settings stored in the object.
     * @param settings the settings object to save to
     */
    @Override
    public void saveSettingsTo(final NodeSettingsWO settings) {
        super.saveSettingsTo(settings);
        m_queryColumn.saveSettingsTo(settings);
        m_updateColumn.saveSettingsTo(settings);
        m_upsert.saveSettingsTo(settings);
        m_multi.saveSettingsTo(settings);
    }

    /**
     * Loads settings into the object.
     * @param settings the settings to load from.
     * @throws InvalidSettingsException when the settings are invalid
     */
    @Override
    public void loadSettingsFrom(final NodeSettingsRO settings) throws InvalidSettingsException {
        super.loadSettingsFrom(settings);
        m_queryColumn.loadSettingsFrom(settings);
        m_updateColumn.loadSettingsFrom(settings);
        m_upsert.loadSettingsFrom(settings);
        m_multi.loadSettingsFrom(settings);
    }

    /**
     * Validates settings for this object.
     * @param settings the settings to check
     * @throws InvalidSettingsException when the settings are invalid
     */
    @Override
    public void validateSettings(final NodeSettingsRO settings) throws InvalidSettingsException {
        super.validateSettings(settings);
        m_queryColumn.validateSettings(settings);
        m_updateColumn.validateSettings(settings);
        m_upsert.validateSettings(settings);
        m_multi.validateSettings(settings);
    }
}
