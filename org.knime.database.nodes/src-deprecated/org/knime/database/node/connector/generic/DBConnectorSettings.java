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

package org.knime.database.node.connector.generic;

import static org.apache.commons.lang3.StringUtils.isBlank;
import static org.knime.database.node.connector.ConnectorMessages.DATABASE_URL_IS_NOT_DEFINED;

import java.net.URL;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication.AuthenticationType;
import org.knime.database.VariableContext;
import org.knime.database.node.connector.DBSessionSettings;

/**
 * DTO to exchange the settings between the DBConnectorNodeDialog and the DBConnectorNodeModel entities.
 *
 * @deprecated This class is deprecated.
 * @author Viktor Buria
 */
@Deprecated
public class DBConnectorSettings extends DBSessionSettings {
    private static final String KEY_DB_URL = "db_url";

    /**
     * A configuration name for the Authentication component settings.
     */
    private static final String CONFIG_AUTHENTICATION = "authentication";

    private final SettingsModelAuthentication m_authentication =
        new SettingsModelAuthentication(CONFIG_AUTHENTICATION, AuthenticationType.NONE);

    private String m_dbUrl;

    /**
     * Gets the {@linkplain SettingsModelAuthentication authentication model} for the node.
     *
     * @return the {@linkplain SettingsModelAuthentication authentication model}
     */
    SettingsModelAuthentication getAuthenticationModel() {
        return m_authentication;
    }

    @Override
    public String getDBUrl() {
        return m_dbUrl;
    }

    /**
     * Sets the current database {@link URL}.
     *
     * @param dbUrl the new database URL
     */
    public void setDBUrl(final String dbUrl) {
        this.m_dbUrl = dbUrl;
    }

    //************************* Save, Validate & Load Settings *************************

    @Override
    public void saveSettingsTo(final NodeSettingsWO settings) {
        super.saveSettingsTo(settings);
        m_authentication.saveSettingsTo(settings);
    }

    @Override
    public void validate(final VariableContext variableContext) throws InvalidSettingsException {
        super.validate(variableContext);
        if (isBlank(m_dbUrl)) {
            throw new InvalidSettingsException(DATABASE_URL_IS_NOT_DEFINED);
        }
        final NodeSettings authenticationSettings = new NodeSettings("temporary");
        m_authentication.saveSettingsTo(authenticationSettings);
        m_authentication.validateSettings(authenticationSettings);
    }

    @Override
    public void validateSettings(final NodeSettingsRO settings) throws InvalidSettingsException {
        super.validateSettings(settings);
        m_authentication.validateSettings(settings);
    }

    @Override
    protected void addSessionInfoSettings(final NodeSettingsWO sessionInfoSettings) {
        sessionInfoSettings.addString(KEY_DB_URL, m_dbUrl);
    }

    @Override
    protected void getSessionInfoSettings(final NodeSettingsRO sessionInfoSettings) throws InvalidSettingsException {
        m_dbUrl = sessionInfoSettings.getString(KEY_DB_URL);
    }

    @Override
    protected void loadSettingsFrom(final NodeSettingsRO settings) throws InvalidSettingsException {
        super.loadSettingsFrom(settings);
        m_authentication.loadSettingsFrom(settings);
    }

    @Override
    protected void validateSessionInfoSettings(final NodeSettingsRO sessionInfoSettings)
        throws InvalidSettingsException {
        if (isBlank(sessionInfoSettings.getString(KEY_DB_URL))) {
            throw new InvalidSettingsException(DATABASE_URL_IS_NOT_DEFINED);
        }
    }
}
