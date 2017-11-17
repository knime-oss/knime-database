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
package org.knime.database.node.connect.connector.generic.domain;

import java.util.Properties;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.config.Config;
import org.knime.core.node.config.ConfigRO;
import org.knime.core.node.config.ConfigWO;
import org.knime.core.util.Version;
import org.knime.database.api.DBSessionID;
import org.knime.database.api.DBSessionInformation;
import org.knime.database.api.DBType;
import org.knime.database.api.KNIMEDBProperties;
import org.knime.database.connection.DBConnectionProperties;
import org.knime.database.connection.JdbcProperties;
import org.knime.database.driver.DriverDefinition;
import org.knime.database.session.DefaultDBSessionInformation;

/**
 *
 * @author Viktor Buria, KNIME
 *
 * @deprecated for a future use
 */
@Deprecated
public class DBSessionToNodeSettingsSerializer {

    private static final String CONFIG_DB_SESSION = "db_session";

    private static final String CONFIG_DB_TYPE = "db_type";

    private static final String CONFIG_DRIVER_DEFINITION = "driver_definition";

    private static final String CONFIG_KNIME_PROPERTIES = "knime_properties";

    private static final String CONFIG_JDBC_PROPERTIES = "Jdbc_properties";

    private static final String KEY_SESSION_ID = "session_id";

    private static final String KEY_JDBC_URL = "jdbc_url";

    private static final String KEY_DESCRIPTION = "description";

    private static final String KEY_DRIVER_CLASS = "driver_class";

    private static final String KEY_VERSION = "version";

    private static final String KEY_NAME = "name";

    private static final String KEY_TYPE = "type";

    /**
     * Serialize SessionInformation object to the NodeSettings
     *
     * @param sessionInformation {@link DBSessionInformation}
     * @param settings {@link ConfigWO}
     */
    public void saveSessionInformationTo(final DBSessionInformation sessionInformation, final ConfigWO settings) {
        final ConfigWO dbSessionConfig = settings.addConfig(CONFIG_DB_SESSION);
        dbSessionConfig.addString(KEY_SESSION_ID, sessionInformation.getID().getID());
        writeDBType(sessionInformation.getDBType(), dbSessionConfig);
        writeVersion(sessionInformation.getDBVersion(), dbSessionConfig);
        writeDriverDefinition(sessionInformation.getDriverDefinition(), dbSessionConfig);
        writeConnectionProperties(sessionInformation.getConnectionParameter(), dbSessionConfig);
        writeKNIMEDBProperties(sessionInformation.getKNIMEDBProperties(), dbSessionConfig);
        writeJdbcProperties(sessionInformation.getJDBCProperties(), dbSessionConfig);
    }

    private void writeDBType(final DBType dbType, final ConfigWO config) {
        final Config typeConfig = config.addConfig(CONFIG_DB_TYPE);
        typeConfig.addString(KEY_TYPE, dbType.getName());
        typeConfig.addString(KEY_NAME, dbType.getDescription());
    }

    private void writeVersion(final Version dbVersion, final ConfigWO config) {
        config.addString(KEY_VERSION, dbVersion.toString());
    }

    private void writeDriverDefinition(final DriverDefinition driverDefinition, final ConfigWO config) {
        final Config driverDefinitionConfig = config.addConfig(CONFIG_DRIVER_DEFINITION);
        driverDefinitionConfig.addString(KEY_NAME, driverDefinition.getName());
        writeVersion(driverDefinition.getVersion(), driverDefinitionConfig);
        driverDefinitionConfig.addString(KEY_DRIVER_CLASS, driverDefinition.getDriverClass());
        writeDBType(driverDefinition.getDBType(), driverDefinitionConfig);
        driverDefinitionConfig.addString(KEY_DESCRIPTION, driverDefinition.getDescription());
    }

    private void writeConnectionProperties(final DBConnectionProperties connectionProperties, final ConfigWO config) {
        config.addString(KEY_JDBC_URL, connectionProperties.getJdbcUrl());
    }

    private void writeKNIMEDBProperties(final KNIMEDBProperties knimedbProperties, final ConfigWO config) {
        final Config jdbcPropertiesConfig = config.addConfig(CONFIG_JDBC_PROPERTIES);
        //TODO: implement me
    }

    private void writeJdbcProperties(final JdbcProperties jdbcProperties, final ConfigWO config) {
        final Config knimedbPropertiesConfig = config.addConfig(CONFIG_KNIME_PROPERTIES);
        //TODO: implement me
    }

    /**
     * Deserialize DBSessionInformation object from the NodeSettings
     *
     * @param settings {@link ConfigRO}
     * @return Restored {@link DBSessionInformation} object
     * @throws InvalidSettingsException
     */
    public DBSessionInformation loadSessionInformationFrom(final ConfigRO settings) throws InvalidSettingsException {
        final Config dbSessionConfig = settings.getConfig(CONFIG_DB_SESSION);
        final DBSessionID dbSessionID = new DBSessionID(dbSessionConfig.getString(KEY_SESSION_ID));
        final DBType dbType = readDBTypeFrom(dbSessionConfig);
        final Version version = readVersionFrom(dbSessionConfig);
        final DriverDefinition driverDefinition = readDriverDefinitionFrom(dbSessionConfig);
        final DBConnectionProperties connectionProperties = readConnectionPropertiesFrom(dbSessionConfig);
        final KNIMEDBProperties knimedbProperties = readKNIMEDBPropertiesFrom(dbSessionConfig);
        final JdbcProperties jdbcProperties = readJdbcPropertiesFrom(dbSessionConfig);

        return new DefaultDBSessionInformation(dbType, version, dbSessionID, driverDefinition, connectionProperties,
            knimedbProperties, jdbcProperties);
    }

    private DBType readDBTypeFrom(final ConfigRO config) throws InvalidSettingsException {
        final Config typeConfig = config.getConfig(CONFIG_DB_TYPE);
        final String type = typeConfig.getString(KEY_TYPE);
        final String name = typeConfig.getString(KEY_NAME);
        return new DBType(type, name);
    }

    private Version readVersionFrom(final ConfigRO config) throws InvalidSettingsException {
        return new Version(config.getString(KEY_VERSION));
    }

    private DriverDefinition readDriverDefinitionFrom(final ConfigRO config) throws InvalidSettingsException {
        final Config driverDefinitionConfig = config.getConfig(CONFIG_DRIVER_DEFINITION);
        final String name = driverDefinitionConfig.getString(KEY_NAME);
        final Version version = readVersionFrom(driverDefinitionConfig);
        final String driverClass = driverDefinitionConfig.getString(KEY_DRIVER_CLASS);
        final DBType dbType = readDBTypeFrom(driverDefinitionConfig);
        final String description = driverDefinitionConfig.getString(KEY_DESCRIPTION);
        return new DriverDefinition(name, version, driverClass, dbType, description);
    }

    private DBConnectionProperties readConnectionPropertiesFrom(final ConfigRO dbSessionConfig)
        throws InvalidSettingsException {
        final String jdbcUrl = dbSessionConfig.getString(KEY_JDBC_URL);
        return new DBConnectionProperties(jdbcUrl, null, null);
    }

    private JdbcProperties readJdbcPropertiesFrom(final ConfigRO config) throws InvalidSettingsException {
        final Config jdbcPropertiesConfig = config.getConfig(CONFIG_JDBC_PROPERTIES);
        //TODO: implement me
        return new JdbcProperties(new Properties());
    }

    private KNIMEDBProperties readKNIMEDBPropertiesFrom(final ConfigRO config) throws InvalidSettingsException {
        final Config knimedbPropertiesConfig = config.getConfig(CONFIG_KNIME_PROPERTIES);
        //TODO: implement me
        return KNIMEDBProperties.DEFAULT_PROPERTIES;
    }

}
