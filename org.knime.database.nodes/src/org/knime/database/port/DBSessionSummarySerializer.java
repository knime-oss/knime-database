/*
 * ------------------------------------------------------------------------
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
 * ------------------------------------------------------------------------
 */
package org.knime.database.port;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.ModelContent;
import org.knime.core.node.config.ConfigRO;
import org.knime.core.node.config.ConfigWO;
import org.knime.core.util.Version;
import org.knime.database.DBType;
import org.knime.database.DBTypeRegistry;
import org.knime.database.driver.DBDriverDefinition;
import org.knime.database.driver.DBDriverDefinition.Origin;
import org.knime.database.node.component.attribute.Attributes;
import org.knime.database.session.DBSessionID;
import org.knime.database.session.DBSessionSummary;
import org.knime.database.session.impl.DefaultDBSessionSummary;

/**
 * Serializes a {@link DBSessionSummary} object.
 *
 * @author Tobias Koetter, KNIME
 */
final class DBSessionSummarySerializer {

    /**Config key that contains the session summary info.*/
    static final String CONFIG_SESSION_INFO = "Session Info";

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


    private DBSessionSummarySerializer() {
        // prevent object creation
    }

    /**
     * Writes the information of the provided {@link DBPortObject} into the {@link ConfigWO}.
     *
     * @param config {@link ConfigWO} to write to
     * @param po {@link DBPortObject} to write
     */
    static void saveToConfigWO(final ConfigWO config, final DBPortObject po) {
        final Optional<DBSessionSummary> sessionSummary = po.getSessionSummary();
        if (sessionSummary.isPresent()) {
            DBSessionSummarySerializer.saveToConfigWO(config, sessionSummary.get());
        } else {
            po.getSessionID().saveToConfigWO(config);
        }
    }

    /**
     * Writes the information of the provided {@link DBSessionSummary} into the {@link ConfigWO}.
     *
     * @param config {@link ConfigWO} to write to
     * @param sessionSummary {@link DBSessionSummary} to write
     * @see #saveToConfigWO(ModelContent, Optional, DBSessionID) for another option if you are not sure that the
     * {@link DBSessionSummary} exists
     */
    static void saveToConfigWO(final ConfigWO config, final DBSessionSummary sessionSummary) {
        final ConfigWO sessionConfig = config.addConfig(CONFIG_SESSION_INFO);
        sessionConfig.addString(KEY_SESSION_ID, sessionSummary.getID().toString());
        sessionConfig.addString(KEY_DB_TYPE_ID, sessionSummary.getDBType().getId());
        sessionConfig.addString(KEY_DB_DIALECT_ID, sessionSummary.getDialectId());

        final DBDriverDefinition driverDefinition = sessionSummary.getDriverDefinition();
        final ConfigWO driverConfig = config.addConfig(CONFIG_DRIVER_DEFINITION);
        driverConfig.addString(KEY_DRIVER_ID, driverDefinition.getId());
        driverConfig.addString(KEY_DRIVER_NAME, driverDefinition.getName());
        driverConfig.addString(KEY_DRIVER_VERSION, driverDefinition.getVersion().toString());
        driverConfig.addString(KEY_DRIVER_CLASS, driverDefinition.getDriverClass());
        driverConfig.addString(KEY_DRIVER_DESCRIPTION, driverDefinition.getDescription());
        driverConfig.addString(KEY_DRIVER_ORIGIN, driverDefinition.getOrigin().name());
        driverConfig.addBoolean(KEY_DEPRECATED, driverDefinition.isDeprecated());

        Attributes.saveAttributeValues(sessionSummary.getAttributeValues(), config.addConfig(CONFIG_ATTRIBUTES));
    }

    /**
     * Creates a new {@link DefaultDBSessionSummary} object from the provided {@link ConfigRO}.
     *
     * @param config {@link ConfigRO} to read form
     * @return {@link DefaultDBSessionSummary} object
     * @throws InvalidSettingsException if the settings are invalid
     */
    static DefaultDBSessionSummary loadFromConfigRO(final ConfigRO config) throws InvalidSettingsException {
        final ConfigRO sessionConfig = config.getConfig(CONFIG_SESSION_INFO);
        final DBSessionID sessionId = new DBSessionID(sessionConfig.getString(KEY_SESSION_ID));
        final String dbTypeId = StringUtils.stripToEmpty(sessionConfig.getString(KEY_DB_TYPE_ID));
        // Try fixing the obviously corrupted (empty) database type configurations.
        final DBType dbType = dbTypeId.isEmpty() ? DBType.DEFAULT
            : DBTypeRegistry.getInstance().getRegisteredOrUnregisteredDBType(dbTypeId);
        final String dialectId = sessionConfig.getString(KEY_DB_DIALECT_ID);

        final ConfigRO driverConfig = config.getConfig(CONFIG_DRIVER_DEFINITION);
        final String driverId = driverConfig.getString(KEY_DRIVER_ID);
        final String driverName = driverConfig.getString(KEY_DRIVER_NAME);
        final Version driverVersion = new Version(driverConfig.getString(KEY_DRIVER_VERSION));
        final String driverClass = driverConfig.getString(KEY_DRIVER_CLASS);
        final String driverDescription = driverConfig.getString(KEY_DRIVER_DESCRIPTION);
        // Backward compatible with the preview version that did not store the origin.
        final String driverOrigin = driverConfig.getString(KEY_DRIVER_ORIGIN, null);
        final boolean deprecated = driverConfig.getBoolean(KEY_DEPRECATED, false);
        final DBDriverDefinition driverDefinition =
            new DBDriverDefinition(driverId, driverName, driverVersion, driverClass, dbType, driverDescription,
                driverOrigin == null ? Origin.UNKNOWN : Origin.valueOf(driverOrigin), deprecated);


        final Map<String, Serializable> attributeValues = new HashMap<>();
        Attributes.loadAttributeValues(attributeValues, config.getConfig(CONFIG_ATTRIBUTES));

        return new DefaultDBSessionSummary(sessionId, dbType, dialectId, driverDefinition, attributeValues);
    }
}
