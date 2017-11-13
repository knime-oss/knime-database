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
 *   11 но€б. 2017 г. (viktor): created
 */
package org.knime.database.node.connect.connector.generic.domain;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.config.Config;
import org.knime.core.node.config.ConfigRO;
import org.knime.core.node.config.ConfigWO;

/**
 *
 * @author Viktor Buria, KNIME
 */
public class DBSessionSettings {

    private static final String CONFIG_SESSION_INFO = "session_info";

    private static final String KEY_DB_TYPE = "db_type";

    private static final String KEY_DRIVER_NAME = "driver_name";

    private static final String KEY_DB_URL = "db_url";

    private String m_dbTypeName;

    private String m_dbDriverName;

    private String m_dbUrl;

    public String getDBTypeName() {
        return m_dbTypeName;
    }

    public void setDbTypeName(final String dbTypeName) {
        this.m_dbTypeName = dbTypeName;
    }

    public String getDriverName() {
        return m_dbDriverName;
    }

    public void setDriverName(final String driverName) {
        this.m_dbDriverName = driverName;
    }

    public String getDBUrl() {
        return m_dbUrl;
    }

    public void setDBUrl(final String dbUrl) {
        this.m_dbUrl = dbUrl;
    }

    public void saveTo(final ConfigWO settings) {
        final ConfigWO sessionInfoConfig = settings.addConfig(CONFIG_SESSION_INFO);
        sessionInfoConfig.addString(KEY_DB_TYPE, m_dbTypeName);
        sessionInfoConfig.addString(KEY_DRIVER_NAME, m_dbDriverName);
        sessionInfoConfig.addString(KEY_DB_URL, m_dbUrl);
    }

    public void loadFrom(final ConfigRO settings) throws InvalidSettingsException {
        final Config sessionInfoConfig = settings.getConfig(CONFIG_SESSION_INFO);
        m_dbTypeName = sessionInfoConfig.getString(KEY_DB_TYPE);
        m_dbDriverName = sessionInfoConfig.getString(KEY_DRIVER_NAME);
        m_dbUrl = sessionInfoConfig.getString(KEY_DB_URL);
    }

}
