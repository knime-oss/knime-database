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

package org.knime.database.node.connector;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.Serializable;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.config.ConfigWO;
import org.knime.core.util.Version;
import org.knime.database.DBType;
import org.knime.database.DBTypeRegistry;
import org.knime.database.connection.DBConnectionController;
import org.knime.database.driver.DBDriverDefinition;
import org.knime.database.driver.DBDriverDefinition.Origin;
import org.knime.database.node.component.attribute.Attributes;
import org.knime.database.session.DBSessionID;
import org.knime.database.session.DBSessionInformation;
import org.knime.database.session.impl.DefaultDBSessionInformation;
import org.knime.database.util.ThrowingFunction;

/**
 * Save and restore of Serializer This class provide functionality to save and restore a {@link DBSessionInformation}
 * from the Node internals.
 *
 * @author Viktor Buria
 *
 */
public final class DBSessionInternalsSerializer {

    /**
     * The name of the database session XML file.
     */
    static final String FILE_DB_SESSION = "db_session.xml";

    private static final String CONFIG_SESSION_INFO = "Session Info";

    private static final String CONFIG_DRIVER_DEFINITION = "Driver Definition";

    private static final String CONFIG_ATTRIBUTES = "Attributes";

    private static final String KEY_SESSION_ID = "sessionID";

    private static final String KEY_DB_TYPE_ID = "dbTypeId";

    private static final String KEY_DB_DIALECT_ID = "dialectId";

    private static final String KEY_DRIVER_ID = "driverId";

    private static final String KEY_DRIVER_NAME = "driverName";

    private static final String KEY_DRIVER_VERSION = "driverVersion";

    private static final String KEY_DRIVER_CLASS = "driverClass";

    private static final String KEY_DRIVER_DESCRIPTION = "driverDescription";

    private static final String KEY_DRIVER_ORIGIN = "driverOrigin";

    private static final String KEY_DEPRECATED = "deprecated";

    /**
     * Stores database session configuration to the node internals.
     *
     * @param sessionInfo the {@link DBSessionInformation} to store
     * @param nodeInternDir a folder for internal configurations
     * @throws IOException if any I/O issue has accrued
     */
    public static void saveToInternals(final DBSessionInformation sessionInfo, final File nodeInternDir)
        throws IOException {
        final NodeSettings settings = new NodeSettings("db_session");

        final NodeSettingsWO sessionSettings = settings.addNodeSettings(CONFIG_SESSION_INFO);
        DBSessionAttributesCompatibilityHelper.addVersionSettings(sessionSettings);
        sessionSettings.addString(KEY_SESSION_ID, sessionInfo.getID().toString());

        final DBType dbType = sessionInfo.getDBType();
        sessionSettings.addString(KEY_DB_TYPE_ID, dbType.getId());

        sessionSettings.addString(KEY_DB_DIALECT_ID, sessionInfo.getDialectId());

        sessionInfo.getConnectionController().saveInternalsTo(sessionSettings);

        final DBDriverDefinition driverDefinition = sessionInfo.getDriverDefinition();
        final ConfigWO driverConfig = settings.addConfig(CONFIG_DRIVER_DEFINITION);
        driverConfig.addString(KEY_DRIVER_ID, driverDefinition.getId());
        driverConfig.addString(KEY_DRIVER_NAME, driverDefinition.getName());
        driverConfig.addString(KEY_DRIVER_VERSION, driverDefinition.getVersion().toString());
        driverConfig.addString(KEY_DRIVER_CLASS, driverDefinition.getDriverClass());
        driverConfig.addString(KEY_DRIVER_DESCRIPTION, driverDefinition.getDescription());
        driverConfig.addString(KEY_DRIVER_ORIGIN, driverDefinition.getOrigin().name());
        driverConfig.addBoolean(KEY_DEPRECATED, driverDefinition.isDeprecated());

        Attributes.saveAttributeValues(sessionInfo.getAttributeValues(), settings.addConfig(CONFIG_ATTRIBUTES));

        final File sessionFile = new File(nodeInternDir, FILE_DB_SESSION);
        try (OutputStream outStream = Files.newOutputStream(sessionFile.toPath())) {
            settings.saveToXML(outStream);
        }
    }

    /**
     * Restores a database session configuration from the node internals.
     *
     * @param nodeInternDir the folder for internal configurations.
     * @param connectionControllerLoader the loader of the expected {@link DBConnectionController} implementation from
     *            the internal settings.
     * @return a {@link DBSessionInformation} object.
     * @throws IOException if any I/O issue has accrued
     */
    public static DBSessionInformation loadFromInternals(final File nodeInternDir,
        final ThrowingFunction<NodeSettingsRO, DBConnectionController, InvalidSettingsException> // Forced line break.
        connectionControllerLoader) throws IOException {
        final NodeSettingsRO settings;
        final File sessionFile = new File(nodeInternDir, FILE_DB_SESSION);
        try (InputStream inStream = Files.newInputStream(sessionFile.toPath())) {
            settings = NodeSettings.loadFromXML(inStream);
        }

        try {
            final NodeSettingsRO sessionSettings = settings.getNodeSettings(CONFIG_SESSION_INFO);
            final DBSessionID sessionId = new DBSessionID(sessionSettings.getString(KEY_SESSION_ID));

            final String dbTypeId = StringUtils.stripToEmpty(sessionSettings.getString(KEY_DB_TYPE_ID));
            // Try fixing the obviously corrupted (empty) database type configurations.
            final DBType dbType = dbTypeId.isEmpty() ? DBType.DEFAULT
                : DBTypeRegistry.getInstance().getRegisteredOrUnregisteredDBType(dbTypeId);

            final String dialectId = sessionSettings.getString(KEY_DB_DIALECT_ID);

            final DBConnectionController connectionController = connectionControllerLoader.apply(sessionSettings);

            final NodeSettingsRO driverSettings = settings.getNodeSettings(CONFIG_DRIVER_DEFINITION);
            final String driverId = driverSettings.getString(KEY_DRIVER_ID);
            final String driverName = driverSettings.getString(KEY_DRIVER_NAME);
            final Version driverVersion = new Version(driverSettings.getString(KEY_DRIVER_VERSION));
            final String driverClass = driverSettings.getString(KEY_DRIVER_CLASS);
            final String driverDescription = driverSettings.getString(KEY_DRIVER_DESCRIPTION);
            // Backward compatible with the preview version that did not store the origin.
            final String driverOrigin = driverSettings.getString(KEY_DRIVER_ORIGIN, null);
            final boolean deprecated = driverSettings.getBoolean(KEY_DEPRECATED, false);
            final DBDriverDefinition driverDefinition =
                new DBDriverDefinition(driverId, driverName, driverVersion, driverClass, dbType, driverDescription,
                    driverOrigin == null ? Origin.UNKNOWN : Origin.valueOf(driverOrigin), deprecated);

            final Map<String, Serializable> attributeValues = new HashMap<>();
            Attributes.loadAttributeValues(attributeValues, settings.getNodeSettings(CONFIG_ATTRIBUTES));

            DBSessionAttributesCompatibilityHelper
                .setBackwardCompatibleAttributeValues(dbTypeId, attributeValues, sessionSettings);

            return new DefaultDBSessionInformation(dbType, dialectId, sessionId, driverDefinition, connectionController,
                attributeValues);
        } catch (InvalidSettingsException e) {
            throw new IOException(e);
        }
    }

    private DBSessionInternalsSerializer() {
        throw new UnsupportedOperationException();
    }

}
