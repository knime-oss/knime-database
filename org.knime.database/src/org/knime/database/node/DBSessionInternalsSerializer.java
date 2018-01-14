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
 *   Nov 9, 2017 (Viktor_Buria): created
 */
package org.knime.database.node;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.config.ConfigRO;
import org.knime.core.node.config.ConfigWO;
import org.knime.core.util.Version;
import org.knime.database.agent.session.DefaultDBSessionInformation;
import org.knime.database.api.DBDialect;
import org.knime.database.api.DBType;
import org.knime.database.api.agent.KNIMEDBProperties;
import org.knime.database.api.agent.connection.DBConnectionProperties;
import org.knime.database.api.agent.connection.JdbcProperties;
import org.knime.database.api.agent.driver.DriverDefinition;
import org.knime.database.api.agent.session.DBSessionID;
import org.knime.database.api.agent.session.DBSessionInformation;

/**
 * This class provide functionality to save and restore a {@link DBSessionInformation} from the Node internals
 *
 * @author Viktor Buria, KNIME
 *
 */
public class DBSessionInternalsSerializer {

    static final String FILE_DB_SESSION = "db_session.xml";

    private static final String CONFIG_SESSION_INFO = "Session Info";

    private static final String CONFIG_DRIVER_DEFINITION = "Driver Definition";

    private static final String CONFIG_KNIME_PROPERTIES = "KNIME Properties";

    private static final String CONFIG_JDBC_PROPERTIES = "JDBC Properties";

    private static final String KEY_SESSION_ID = "sessionID";

    private static final String KEY_SESSION_VERSION = "sessionVersion";

    private static final String KEY_DB_TYPE_NAME = "dbTypeName";

    private static final String KEY_DB_TYPE_DESCRIPTION = "dbTypeDescription";

    private static final String KEY_DB_DIALECT_NAME = "dbDialectName";

    private static final String KEY_DB_DIALECT_DESCRIPTION = "dbDialectDescription";

    private static final String KEY_DRIVER_NAME = "driverName";

    private static final String KEY_DRIVER_VERSION = "driverVersion";

    private static final String KEY_DRIVER_CLASS = "driverClass";

    private static final String KEY_DRIVER_DESCRIPTION = "driverDescription";

    private static final String KEY_DB_URL = "dbURL";

    private static final String KEY_DB_USER = "dbUser";

    private static final String KEY_DB_PASSWORD = "dbPassword";

    private static final String ENCRYPTION_KEY = "c-rH4Tkyk";

    /**
     * Save DB Session to Internals
     *
     * @param dbSessionInfo the {@link DBSessionInformation} to store
     * @param nodeInternDir a folder for internal configurations
     * @throws IOException
     */
    public void saveToInternals(final DBSessionInformation dbSessionInfo, final File nodeInternDir) throws IOException {
        final NodeSettings settings = new NodeSettings("db_session");

        final ConfigWO sessionConfig = settings.addConfig(CONFIG_SESSION_INFO);
        sessionConfig.addString(KEY_SESSION_ID, dbSessionInfo.getID().toString());
        sessionConfig.addString(KEY_SESSION_VERSION, dbSessionInfo.getDBVersion().toString());

        final DBType dbType = dbSessionInfo.getDBType();
        sessionConfig.addString(KEY_DB_TYPE_NAME, dbType.getName());
        sessionConfig.addString(KEY_DB_TYPE_DESCRIPTION, dbType.getDescription());

        final DBDialect dbDialect = dbSessionInfo.getDBDialect();
        sessionConfig.addString(KEY_DB_DIALECT_NAME, dbDialect.getName());
        sessionConfig.addString(KEY_DB_DIALECT_DESCRIPTION, dbDialect.getDescription());

        final DBConnectionProperties connParameter = dbSessionInfo.getConnectionParameter();
        sessionConfig.addString(KEY_DB_URL, connParameter.getJdbcUrl());
        sessionConfig.addString(KEY_DB_USER, connParameter.getUserName());
        sessionConfig.addPassword(KEY_DB_PASSWORD, ENCRYPTION_KEY, connParameter.getPassword());

        final DriverDefinition driverDefinition = dbSessionInfo.getDriverDefinition();
        final ConfigWO driverConfig = settings.addConfig(CONFIG_DRIVER_DEFINITION);
        driverConfig.addString(KEY_DRIVER_NAME, driverDefinition.getName());
        driverConfig.addString(KEY_DRIVER_VERSION, driverDefinition.getVersion().toString());
        driverConfig.addString(KEY_DRIVER_CLASS, driverDefinition.getDriverClass());
        driverConfig.addString(KEY_DRIVER_DESCRIPTION, driverDefinition.getDescription());

        final ConfigWO knimeConfig = settings.addConfig(CONFIG_KNIME_PROPERTIES);
        saveToConfig(knimeConfig, dbSessionInfo.getKNIMEDBProperties().asMap());

        final ConfigWO jdbcConfig = settings.addConfig(CONFIG_JDBC_PROPERTIES);
        saveToConfig(jdbcConfig, dbSessionInfo.getJDBCProperties().asMap());

        final File sessionFile = new File(nodeInternDir, FILE_DB_SESSION);
        try (OutputStream outStream = Files.newOutputStream(sessionFile.toPath())) {
            settings.saveToXML(outStream);
        }
    }

    private void saveToConfig(final ConfigWO settings, final Map<String, String> properties) {
        for (Map.Entry<String, String> entry : properties.entrySet()) {
            settings.addString(entry.getKey(), entry.getValue());
        }
    }

    /**
     * Load DB Session from internals
     *
     * @param nodeInternDir a folder for internal configurations
     * @return restored {@link DBSessionInformation} object
     * @throws IOException
     */
    public DBSessionInformation loadFromInternals(final File nodeInternDir) throws IOException {
        final NodeSettingsRO settings;
        final File sessionFile = new File(nodeInternDir, FILE_DB_SESSION);
        try (InputStream inStream = Files.newInputStream(sessionFile.toPath())) {
            settings = NodeSettings.loadFromXML(inStream);
        }

        try {
            final ConfigRO sessionConfig = settings.getConfig(CONFIG_SESSION_INFO);
            final DBSessionID sessionId = new DBSessionID(sessionConfig.getString(KEY_SESSION_ID));
            final Version sessionVersion = new Version(sessionConfig.getString(KEY_SESSION_VERSION));
            final DBType dbType =
                new DBType(sessionConfig.getString(KEY_DB_TYPE_NAME), sessionConfig.getString(KEY_DB_TYPE_DESCRIPTION));

            //TODO: AP-8655: Remove default values
            final DBDialect dbDialect = new DBDialect(sessionConfig.getString(KEY_DB_DIALECT_NAME, "Default"),
                sessionConfig.getString(KEY_DB_DIALECT_DESCRIPTION, "default"));

            final String dbUrl = sessionConfig.getString(KEY_DB_URL);
            final String user = sessionConfig.getString(KEY_DB_USER);
            final String password = sessionConfig.getPassword(KEY_DB_PASSWORD, ENCRYPTION_KEY);
            final DBConnectionProperties connProperties = new DBConnectionProperties(dbUrl, user, password);

            final ConfigRO driverConfig = settings.getConfig(CONFIG_DRIVER_DEFINITION);
            final String driverName = driverConfig.getString(KEY_DRIVER_NAME);
            final Version driverVersion = new Version(driverConfig.getString(KEY_DRIVER_VERSION));
            final String driverClass = driverConfig.getString(KEY_DRIVER_CLASS);
            final String driverDescription = driverConfig.getString(KEY_DRIVER_DESCRIPTION);
            final DriverDefinition driverDefinition =
                new DriverDefinition(driverName, driverVersion, driverClass, dbType, driverDescription);

            final ConfigRO knimeConfig = settings.getConfig(CONFIG_KNIME_PROPERTIES);
            final KNIMEDBProperties knimeProperties = new KNIMEDBProperties(loadFromConfig(knimeConfig));

            final ConfigRO jdbcConfig = settings.getConfig(CONFIG_JDBC_PROPERTIES);
            final JdbcProperties jdbcProperties = new JdbcProperties(loadFromConfig(jdbcConfig));

            return new DefaultDBSessionInformation(dbType, dbDialect, sessionVersion, sessionId, driverDefinition,
                connProperties, knimeProperties, jdbcProperties);
        } catch (InvalidSettingsException e) {
            throw new IOException(e);
        }
    }

    private Map<String, String> loadFromConfig(final ConfigRO settings) throws InvalidSettingsException {
        final Map<String, String> properties = new HashMap<>();
        for (String key : settings.keySet()) {
            properties.put(key, settings.getString(key));
        }
        return properties;
    }

}
