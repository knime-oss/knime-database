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

import static java.util.Objects.requireNonNull;
import static org.apache.commons.lang3.StringUtils.isBlank;
import static org.knime.database.connection.DBConnectionManagerAttributes.ATTRIBUTE_JDBC_PROPERTIES;
import static org.knime.database.connection.DBConnectionManagerAttributes.ATTRIBUTE_METADATA_IN_CONFIGURE_ENABLED;
import static org.knime.database.node.component.attribute.Attributes.saveAttributeValues;
import static org.knime.database.util.DerivableProperties.ValueType.LITERAL;
import static org.knime.datatype.mapping.DataTypeMappingDirection.EXTERNAL_TO_KNIME;
import static org.knime.datatype.mapping.DataTypeMappingDirection.KNIME_TO_EXTERNAL;
import static org.knime.workflow.migration.util.NodeSettingsMigrationUtilities.getOrAddNodeSettings;

import java.io.IOException;
import java.io.Serializable;
import java.security.InvalidKeyException;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

import javax.crypto.BadPaddingException;
import javax.crypto.IllegalBlockSizeException;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.config.Config;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication.AuthenticationType;
import org.knime.core.util.KnimeEncryption;
import org.knime.database.DBType;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.dialect.DBSQLDialectRegistry;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.node.connector.DBLocationType;
import org.knime.database.util.DerivableProperties;
import org.knime.database.util.ThrowingFunction;
import org.knime.node.datatype.mapping.DataTypeMappingConfigurationData;
import org.knime.workflow.migration.MigrationException;
import org.knime.workflow.migration.MigrationNodeMatchResult;
import org.knime.workflow.migration.NodeMigrationRule;
import org.knime.workflow.migration.NodeSettingsMigrationManager;
import org.knime.workflow.migration.MigrationMessage.Severity;
import org.knime.workflow.migration.model.MigrationNode;

/**
 * Node migration rule for the <em>Database Connector</em> node.
 *
 * @deprecated This class is deprecated.
 * @author Noemi Balassa
 */
@Deprecated
public abstract class DBConnectorNodeMigrationRule extends NodeMigrationRule {

    /**
     * The fully qualified name of the factory type that produces the legacy connector node.
     */
    protected static final String LEGACY_CONNECTOR_NODE_FACTORY_NAME =
        "org.knime.base.node.io.database.connection.JDBCConnectorNodeFactory";

    /**
     * The key of the legacy database URL setting.
     */
    protected static final String KEY_DATABASE = "database";

    /**
     * The key of the legacy database identifier setting.
     */
    protected static final String KEY_DATABASE_IDENTIFIER = "databaseIdentifier";

    private static final String KEY_ATTRIBUTES = "attributes";

    private static final String KEY_AUTHENTICATION = "authentication";

    private static final String KEY_CREDENTIAL_NAME = "credential_name";

    private static final String KEY_PASSWORD = "password";

    private static final String KEY_PASSWORD_ENCRYPTED = "passwordEncrypted";

    private static final String KEY_PATH = "path";

    private static final String KEY_RETRIEVE_METADATA_IN_CONFIGURE = "retrieveMetadataInConfigure";

    private static final String KEY_USER_NAME = "userName";

    /**
     * Migrates the common connector settings from the legacy node to the migrated one.
     *
     * @param settingsManager the manager of settings migration between the legacy and new connector nodes.
     * @param dbType the database type of the migrated node.
     * @param url the database URL of the migrated node.
     * @throws InvalidSettingsException if the legacy node settings are not valid.
     * @throws MigrationException if an error occurs during the operation.
     * @throws NullPointerException if {@code settingsManager} is {@code null}.
     */
    public static void migrateCommonLegacyConnectorSettings(final NodeSettingsMigrationManager settingsManager,
        final DBType dbType, final String url) throws InvalidSettingsException, MigrationException {
        final NodeSettingsRO legacyModelSettings =
            requireNonNull(settingsManager, "settingsManager").getSourceModelSettings();
        final NodeSettingsWO newModelSettings = settingsManager.getDestinationModelSettings();
        migrateSessionInfoAndTypeMappings(settingsManager.getSourceNode(), legacyModelSettings, newModelSettings,
            dbType, url);
        migrateAuthenticationSettings(settingsManager);
        settingsManager.copyAllMiscellaneousSettings().toIdentical();
    }

    /**
     * Migrates the common server connector settings from the legacy node to the migrated one.
     *
     * @param settingsManager the manager of settings migration between the legacy and new connector nodes.
     * @param connectionSettingsKey the key of the file-based database connection settings.
     * @param dbType the database type of the migrated node.
     * @throws InvalidSettingsException if the legacy node settings are not valid.
     * @throws MigrationException if an error occurs during the operation.
     * @throws NullPointerException if {@code settingsManager} or {@code connectionSettingsKey} is {@code null}.
     */
    public static void migrateCommonLegacyServerConnectorSettings(final NodeSettingsMigrationManager settingsManager,
        final String connectionSettingsKey, final DBType dbType) throws InvalidSettingsException, MigrationException {
        final NodeSettingsRO legacyModelSettings =
            requireNonNull(settingsManager, "settingsManager").getSourceModelSettings();
        final NodeSettingsWO newModelSettings = settingsManager.getDestinationModelSettings();
        migrateSessionInfoAndTypeMappings(settingsManager.getSourceNode(), legacyModelSettings, newModelSettings,
            dbType, legacyModelSettings.getString(KEY_DATABASE));
        final NodeSettingsRO legacyConnectionSettings = legacyModelSettings.getNodeSettings("default-connection");
        final NodeSettingsWO newConnectionSettings = getOrAddNodeSettings(newModelSettings, connectionSettingsKey);
        newConnectionSettings.addString("database_name", legacyConnectionSettings.getString("databaseName"));
        newConnectionSettings.addString("host", legacyConnectionSettings.getString("hostname"));
        newConnectionSettings.addInt("port", legacyConnectionSettings.getInt("port"));
        migrateAuthenticationSettings(settingsManager);
        settingsManager.copyAllMiscellaneousSettings().toIdentical();
    }

    /**
     * Migrates the common file connector settings from the legacy node to the migrated one.
     *
     * @param settingsManager the manager of settings migration between the legacy and new connector nodes.
     * @param connectionSettingsKey the key of the file-based database connection settings.
     * @param dbType the database type of the migrated node.
     * @param pathToLocationType the function that produces a location type for the new node based on the legacy path.
     * @param pathToInMemoryName the function that produces an in-memory name string based on the legacy path.
     * @param pathToUrl the function that produces a database URL based on the legacy path.
     * @throws InvalidSettingsException if the legacy node settings are not valid.
     * @throws MigrationException if an error occurs during the operation.
     * @throws NullPointerException if {@code settingsManager}, {@code connectionSettingsKey},
     *             {@code pathToLocationType}, {@code pathToInMemoryName}, or {@code pathToUrl} is {@code null}.
     */
    public static void migrateCommonLegacyFileConnectorSettings(final NodeSettingsMigrationManager settingsManager,
        final String connectionSettingsKey, final DBType dbType,
        final Function<String, DBLocationType> pathToLocationType, final Function<String, String> pathToInMemoryName,
        final ThrowingFunction<String, String, InvalidSettingsException> pathToUrl)
        throws InvalidSettingsException, MigrationException {
        final NodeSettingsRO legacyModelSettings =
            requireNonNull(settingsManager, "settingsManager").getSourceModelSettings();
        requireNonNull(connectionSettingsKey, "connectionSettingsKey");
        requireNonNull(pathToLocationType, "pathToLocationType");
        requireNonNull(pathToInMemoryName, "pathToInMemoryName");
        requireNonNull(pathToUrl, "pathToUrl");
        final NodeSettingsWO newModelSettings = settingsManager.getDestinationModelSettings();
        final NodeSettingsRO legacyConnectionSettings = legacyModelSettings.getNodeSettings(connectionSettingsKey);
        final String legacyPath = legacyConnectionSettings.getString(KEY_PATH);
        if (!isBlank(legacyPath)) {
            final NodeSettingsWO newConnectionSettings = getOrAddNodeSettings(newModelSettings, connectionSettingsKey);
            final DBLocationType locationType = pathToLocationType.apply(legacyPath);
            newConnectionSettings.addString("location", locationType.name());
            if (DBLocationType.IN_MEMORY == locationType) {
                newConnectionSettings.addString("in_memory_database_name", pathToInMemoryName.apply(legacyPath));
            } else {
                newConnectionSettings.addString("path", legacyPath);
            }
        }
        migrateSessionInfoAndTypeMappings(settingsManager.getSourceNode(), legacyModelSettings, newModelSettings,
            dbType, pathToUrl.apply(legacyPath));
        settingsManager.copyOptionalVariableSettings(connectionSettingsKey, KEY_PATH).toIdentical();
        settingsManager.copyAllMiscellaneousSettings().toIdentical();
    }

    /**
     * Gets the database identifier from the legacy node model settings.
     *
     * @param legacyModelSettings the legacy node model settings to get the database identifier from.
     * @return the assumed database identifier, or {@code null} if no candidate could be found.
     * @throws InvalidSettingsException if the legacy database identifier or URL setting is missing.
     */
    protected static String getDatabaseIdentifier(final NodeSettingsRO legacyModelSettings)
        throws InvalidSettingsException {
        final String databaseIdentifier = legacyModelSettings.getString(KEY_DATABASE_IDENTIFIER);
        return databaseIdentifier == null
            ? getDatabaseIdentifierFromJDBCUrl(legacyModelSettings.getString(KEY_DATABASE)) : databaseIdentifier;
    }

    /**
     * Gets the database identifier from the JDBC URL.
     * <p>
     * This is the legacy method for attempting to obtain this information.
     * </p>
     *
     * @param jdbcUrl the JDBC URL to extract the database identifier from.
     * @return the string assumed to be the database identifier, or {@code null} if no candidate could be found.
     */
    protected static String getDatabaseIdentifierFromJDBCUrl(final String jdbcUrl) {
        if (jdbcUrl == null) {
            return null;
        }
        final String[] parts = jdbcUrl.split(":");
        final int partCount = parts.length;
        if (partCount < 2 || !"jdbc".equals(parts[0])) {
            return null;
        }
        int followingPartIndex = -1;
        for (int i = 2; i < partCount; ++i) {
            final String part = parts[i];
            if (part.contains("/")) {
                followingPartIndex = i;
                break;
            }
        }
        return parts[followingPartIndex == -1 ? 1 : followingPartIndex - 1];
    }

    private static void migrateAuthenticationSettings(final NodeSettingsMigrationManager settingsManager)
        throws InvalidSettingsException, MigrationException {
        final NodeSettingsRO legacyModelSettings =
            requireNonNull(settingsManager, "settingsManager").getSourceModelSettings();
        final NodeSettingsWO newModelSettings = settingsManager.getDestinationModelSettings();
        if (legacyModelSettings.containsKey(KEY_CREDENTIAL_NAME)) {
            final String credentialName = legacyModelSettings.getString(KEY_CREDENTIAL_NAME);
            if (!isBlank(credentialName)) {
                final NodeSettingsWO newAuthentication = getOrAddNodeSettings(newModelSettings, KEY_AUTHENTICATION);
                newAuthentication.addString("credentials", credentialName);
                newAuthentication.addString("selectedType", AuthenticationType.CREDENTIALS.name());
            }
        } else if (legacyModelSettings.getBoolean("kerberos", false)) {
            final NodeSettingsWO newAuthentication = getOrAddNodeSettings(newModelSettings, KEY_AUTHENTICATION);
            newAuthentication.addString("selectedType", AuthenticationType.KERBEROS.name());
        } else {
            final String userName = legacyModelSettings.getString(KEY_USER_NAME);
            if (!isBlank(userName)) {
                final NodeSettingsWO newAuthentication = getOrAddNodeSettings(newModelSettings, KEY_AUTHENTICATION);
                newAuthentication.addString("username", userName);
                String password = legacyModelSettings.getString(KEY_PASSWORD);
                if (isBlank(password)) {
                    password = legacyModelSettings.getPassword(KEY_PASSWORD_ENCRYPTED,
                        ";Op5~pK{31AIN^eH~Ab`:YaiKM8CM`8_Dw:1Kl4_WHrvuAXO", null);
                } else {
                    try {
                        password = KnimeEncryption.decrypt(password);
                    } catch (BadPaddingException | IllegalBlockSizeException | IOException
                            | InvalidKeyException exception) {
                        throw new InvalidSettingsException(exception.getMessage(), exception);
                    }
                }
                if (isBlank(password)) {
                    newAuthentication.addString("selectedType", AuthenticationType.USER.name());
                } else {
                    newAuthentication.addString("selectedType", AuthenticationType.USER_PWD.name());
                    newAuthentication.addPassword(KEY_PASSWORD, "c-rH4Tkyk", password);
                }
            }
        }
        settingsManager.copyOptionalVariableSettings(KEY_CREDENTIAL_NAME).to(KEY_AUTHENTICATION, "credentials")
            .copyOptionalVariableSettings(KEY_USER_NAME).to(KEY_AUTHENTICATION, "username")
            .copyOptionalVariableSettings(KEY_PASSWORD_ENCRYPTED).to(KEY_AUTHENTICATION, KEY_PASSWORD);
    }

    private static void migrateSessionInfoAndTypeMappings(final MigrationNode migrationNode,
        final NodeSettingsRO legacyModelSettings, final NodeSettingsWO newModelSettings, final DBType dbType,
        final String url) throws MigrationException {
        final NodeSettingsWO newSessionInfo = getOrAddNodeSettings(newModelSettings, "session_info");
        if (dbType != null) {
            newSessionInfo.addString("db_type", dbType.getId());
            newSessionInfo.addString("db_dialect",
                DBSQLDialectRegistry.getInstance().getDefaultFactoryFor(dbType).getId());
            newSessionInfo.addString("db_driver",
                DBDriverRegistry.getInstance().getLatestDriver(dbType).getDriverDefinition().getId());
            newSessionInfo.addString("db_url", url);
            migrationNode.addMessage(Severity.WARNING,
                "Please validate the node settings before execution:<ul>"
                    + "<li>The default database dialect and driver have been selected.</li>"
                    + "<li>Flow variable settings may not have been migrated.</li>" // Forced line break.
                    + "</ul>");
            // Type mapping
            final DBTypeMappingService<?, ?> mappingService =
                DBTypeMappingRegistry.getInstance().getDBTypeMappingService(dbType);
            DataTypeMappingConfigurationData.from(mappingService.createDefaultMappingConfiguration(EXTERNAL_TO_KNIME))
                .copyTo(newModelSettings.addNodeSettings("external_to_knime_mapping"));
            DataTypeMappingConfigurationData.from(mappingService.createDefaultMappingConfiguration(KNIME_TO_EXTERNAL))
                .copyTo(newModelSettings.addNodeSettings("knime_to_external_mapping"));
        }
        // Attributes
        final Map<String, Serializable> attributeValues = extractAttributeValues(legacyModelSettings);
        saveAttributeValues(attributeValues, getOrAddNodeSettings(newModelSettings, "session_info", KEY_ATTRIBUTES));
    }

    /**
     * Helper method that extracts the common attribute values from the given legacy settings model
     * e.g. retrieve metadata in configure or JDBC parameter
     * @param legacyModelSettings {@link NodeSettingsRO} from the legacy node
     * @return attribute value map the common attributes map
     */
    public static Map<String, Serializable> extractAttributeValues(final NodeSettingsRO legacyModelSettings) {
        final Map<String, Serializable> attributeValues = new HashMap<>();
        if (!legacyModelSettings.getBoolean(KEY_RETRIEVE_METADATA_IN_CONFIGURE, true)) {
            attributeValues.put(ATTRIBUTE_METADATA_IN_CONFIGURE_ENABLED.getId(), Boolean.FALSE);
        }
        if (legacyModelSettings.containsKey("parameter")) {
            final DerivableProperties jdbcProperties = ATTRIBUTE_JDBC_PROPERTIES.getDefaultValue().copy();
            String parameter;
            try {
                final Config parameterConfig = legacyModelSettings.getConfig("parameter");
                parameter = parameterConfig.getString("parameter", "");
            } catch (InvalidSettingsException ex) {
                // parameters aren't a config but a String
                parameter = legacyModelSettings.getString("parameter", "");
            }
            if (parameter.startsWith("?")) {
                //remove leading ?
                parameter = parameter.substring(1);
            }
            final String[] keyValues = parameter.split(";");
            for (String kv : keyValues) {
                final String[] keyValue = kv.split("=");
                if (keyValue.length == 2) {
                    jdbcProperties.setDerivableProperty(keyValue[0], LITERAL, keyValue[1]);
                }
            }
            attributeValues.put(ATTRIBUTE_JDBC_PROPERTIES.getId(), jdbcProperties);
        }
        return attributeValues;
    }

    @Override
    protected Class<? extends NodeFactory<?>> getReplacementNodeFactoryClass(final MigrationNode migrationNode,
        final MigrationNodeMatchResult matchResult) {
        return DBConnectorNodeFactory.class;
    }

}
