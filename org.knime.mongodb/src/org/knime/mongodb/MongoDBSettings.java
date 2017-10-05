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
 *   12.01.2015 (Alexander): created
 */
package org.knime.mongodb;

import java.net.UnknownHostException;
import java.util.Arrays;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.defaultnodesettings.SettingsModelString;

import com.mongodb.MongoClient;
import com.mongodb.MongoCredential;
import com.mongodb.ServerAddress;

/**
 * Basic settings for a MongoDB node.
 * @author Alexander Fillbrunn
 */
public class MongoDBSettings {

    private static final String COLLECTION_CFG_KEY = "collection";

    private static final String HOST_CFG_KEY = "host";

    private static final String PORT_CFG_KEY = "port";

    private static final String DB_CFG_KEY = "db";

    private static final String USERNAME_CFG_KEY = "username";

    private static final String PASSWORD_CFG_KEY = "password";

    private static final String AUTHDB_CFG_KEY = "authenticationDB";

    private SettingsModelString m_collection = new SettingsModelString(COLLECTION_CFG_KEY, "");

    private SettingsModelString m_host = new SettingsModelString(HOST_CFG_KEY, "localhost");

    private SettingsModelString m_port = new SettingsModelString(PORT_CFG_KEY, "27017");

    private SettingsModelString m_db = new SettingsModelString(DB_CFG_KEY, "");

    private SettingsModelString m_username = new SettingsModelString(USERNAME_CFG_KEY, "");

    private SettingsModelString m_password = new SettingsModelString(PASSWORD_CFG_KEY, "");

    private SettingsModelString m_authdb = new SettingsModelString(AUTHDB_CFG_KEY, "");

    /**
     * @return the authdb
     */
    public SettingsModelString getAuthdb() {
        return m_authdb;
    }

    /**
     * @return the collection
     */
    public SettingsModelString getCollection() {
        return m_collection;
    }

    /**
     * @return the host
     */
    public SettingsModelString getHost() {
        return m_host;
    }

    /**
     * @return the port
     */
    public SettingsModelString getPort() {
        return m_port;
    }

    /**
     * @return the database
     */
    public SettingsModelString getDb() {
        return m_db;
    }

    /**
     * @return the username
     */
    public SettingsModelString getUsername() {
        return m_username;
    }

    /**
     * @return the password
     */
    public SettingsModelString getPassword() {
        return m_password;
    }

    /**
     * Saves the settings stored in the object.
     * @param settings the settings object to save to
     */
    public void saveSettingsTo(final NodeSettingsWO settings) {
        m_collection.saveSettingsTo(settings);
        m_host.saveSettingsTo(settings);
        m_port.saveSettingsTo(settings);
        m_db.saveSettingsTo(settings);
        m_username.saveSettingsTo(settings);
        m_password.saveSettingsTo(settings);
        m_authdb.saveSettingsTo(settings);
    }

    /**
     * Loads settings into the object.
     * @param settings the settings to load from.
     * @throws InvalidSettingsException when the settings are invalid
     */
    public void loadSettingsFrom(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_collection.loadSettingsFrom(settings);
        m_host.loadSettingsFrom(settings);
        m_port.loadSettingsFrom(settings);
        m_db.loadSettingsFrom(settings);
        m_username.loadSettingsFrom(settings);
        m_password.loadSettingsFrom(settings);
        m_authdb.loadSettingsFrom(settings);
    }

    /**
     * Validates settings for this object.
     * @param settings the settings to check
     * @throws InvalidSettingsException when the settings are invalid
     */
    public void validateSettings(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_collection.validateSettings(settings);
        m_host.validateSettings(settings);
        m_port.validateSettings(settings);
        m_db.validateSettings(settings);
        m_username.validateSettings(settings);
        m_password.validateSettings(settings);
        m_authdb.validateSettings(settings);
    }

    /**
     * Checks if important settings are empty.
     * @throws InvalidSettingsException when not all settings are ok
     */
    public void checkSettings() throws InvalidSettingsException {
        if (getCollection().getStringValue() == null
                || getCollection().getStringValue().length() == 0) {
            throw new InvalidSettingsException("No collection given");
        }
        if (getHost().getStringValue() == null
                || getHost().getStringValue().length() == 0) {
            throw new InvalidSettingsException("No host given");
        }
        if (getPort().getStringValue() == null
                || getPort().getStringValue().length() == 0) {
            throw new InvalidSettingsException("No port given");
        }
        if (getDb().getStringValue() == null
                || getDb().getStringValue().length() == 0) {
            throw new InvalidSettingsException("No database given");
        }
    }

    /**
     * Creates and returns a MongoClient for the settings.
     * @return the client object
     * @throws NumberFormatException when the port has the wrong format
     * @throws UnknownHostException when the host is unknown
     */
    public MongoClient getClient() throws NumberFormatException, UnknownHostException {
        MongoClient client;
        if (getUsername().getStringValue().length() > 0) {
            String authdb = getAuthdb().getStringValue();
            if (authdb.length() == 0) {
                authdb = getDb().getStringValue();
            }
            MongoCredential cred = MongoCredential.createCredential(getUsername().getStringValue(),
                    authdb, getPassword().getStringValue().toCharArray());

            client = new MongoClient(new ServerAddress(getHost().getStringValue(),
                                   Integer.parseInt(getPort().getStringValue())), Arrays.asList(cred));
        } else {
            client = new MongoClient(new ServerAddress(getHost().getStringValue(),
                                                       Integer.parseInt(getPort().getStringValue())));
        }
        return client;
    }
}
