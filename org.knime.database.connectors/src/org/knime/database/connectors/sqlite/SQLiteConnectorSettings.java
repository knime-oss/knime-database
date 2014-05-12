/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by
 * KNIME.com, Zurich, Switzerland
 *
 * You may not modify, publish, transmit, transfer or sell, reproduce,
 * create derivative works from, distribute, perform, display, or in
 * any way exploit any of the content, in whole or in part, except as
 * otherwise expressly permitted in writing by the copyright owner or
 * as specified in the license file distributed with this product.
 *
 * If you have any questions please contact the copyright holder:
 * website: www.knime.com
 * email: contact@knime.com
 * ---------------------------------------------------------------------
 *
 * History
 *   Created on 06.05.2014 by thor
 */
package org.knime.database.connectors.sqlite;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.config.Config;
import org.knime.core.node.config.ConfigRO;
import org.knime.core.node.config.ConfigWO;
import org.knime.core.node.port.database.DatabaseConnectionSettings;
import org.knime.core.node.workflow.CredentialsProvider;

/**
 * Settings for the SQLite connector node.
 * 
 * @author Thorsten Meinl, KNIME.com, Zurich, Switzerland
 * @author Patrick Winter, KNIME.com, Zurich, Switzerland
 */
class SQLiteConnectorSettings extends DatabaseConnectionSettings {

    private String m_path = "";

    /**
     * Create SQLiteConnectorSettings.
     */
    public SQLiteConnectorSettings() {
        // If no user name and password are set the DatabaseConnectionSettings will throw an error when creating the connection
        setUserName("");
        setPassword("");
    }

    /**
     * @return the path
     */
    public String getPath() {
        return m_path;
    }

    /**
     * @param path the path to set
     */
    public void setPath(final String path) {
        m_path = path;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void saveConnection(final ConfigWO settings) {
        super.saveConnection(settings);

        Config sqliteConfig = settings.addConfig("sqlite-connection");
        sqliteConfig.addString("path", m_path);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void validateConnection(final ConfigRO settings, final CredentialsProvider cp)
        throws InvalidSettingsException {
        super.validateConnection(settings, cp);

        Config sqliteConfig = settings.getConfig("sqlite-connection");
        sqliteConfig.getString("path");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean loadValidatedConnection(final ConfigRO settings, final CredentialsProvider cp)
        throws InvalidSettingsException {
        boolean b = super.loadValidatedConnection(settings, cp);

        Config sqliteConfig = settings.getConfig("sqlite-connection");
        m_path = sqliteConfig.getString("path");

        return b;
    }
}
