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

import java.io.Serializable;
import java.util.Map;

import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.database.DBType;
import org.knime.database.agent.metadata.impl.DefaultDBMetadataReader;
import org.knime.database.agent.writer.impl.DefaultDBWriter;
import org.knime.database.connection.DBConnectionManagerAttributes;
import org.knime.database.util.DerivableProperties;
import org.knime.database.util.DerivableProperties.ValueType;

/**
 * Helper class for supporting backward compatible loading of session attributes between different KNIME versions.
 *
 * @author Zkriya Rakhimberdiyev
 */
final class DBSessionAttributesCompatibilityHelper {

    private static final String CFG_VERSION = "version";

    private static final int CURRENT_VERSION = 7;

    /**
     * Adds current version number to settings.
     *
     * @param sessionSettings session settings to add version number
     */
    static void addVersionSettings(final NodeSettingsWO sessionSettings) {
        sessionSettings.addInt(CFG_VERSION, CURRENT_VERSION);
    }

    /**
     * Sets attribute values based an retrieved version number.
     *
     * @param dbTypeId the id of the {@link DBType}
     * @param attributeValues the attribute values map to update
     * @param sessionSettings session settings with version number
     */
    static void setBackwardCompatibleAttributeValues(final String dbTypeId,
        final Map<String, Serializable> attributeValues, final NodeSettingsRO sessionSettings) {

        final int retrievedVersion = sessionSettings.getInt(CFG_VERSION, 0);

        if (retrievedVersion < 1) {
            //these settings are older then KNIME 4.1 where the db session of executed nodes was restored by default
            attributeValues.put(DBConnectionManagerAttributes.ATTRIBUTE_RESTORE_CONNECTION.getId(), Boolean.TRUE);
        }
        if (retrievedVersion < 2) {
            //these settings are older then KNIME 4.3 where multi database support wasn't supported so we
            //should set it to false again for all nodes even though they now support multiple databases
            attributeValues.put(DefaultDBMetadataReader.ATTRIBUTE_CAPABILITY_MULTI_DBS.getId(), Boolean.FALSE);
        }
        if (retrievedVersion < 3) {
            //these settings are older then KNIME 4.5 where the missing value check in the WHERE clause wasn't supported
            attributeValues.put(DefaultDBWriter.ATTRIBUTE_FAIL_ON_MISSING_IN_WHERE_CLAUSE.getId(), Boolean.FALSE);
        }
        if (retrievedVersion < 4) {
            if ("athena".equalsIgnoreCase(dbTypeId)) {
                attributeValues.put(DefaultDBMetadataReader.ATTRIBUTE_TABLE_TYPES.getId(), "EXTERNAL_TABLE");
            } else {
                //these settings are older then KNIME 4.7 where table types where hardcoded for TABLE and VIEW
                attributeValues.put(DefaultDBMetadataReader.ATTRIBUTE_TABLE_TYPES.getId(), "TABLE, VIEW");
            }
        }
        if (retrievedVersion < 5 && "databricks".equalsIgnoreCase(dbTypeId)) {
            //with 5.2 the default for support multiple db for databricks has changed to true
            if (!attributeValues.containsKey(DefaultDBMetadataReader.ATTRIBUTE_CAPABILITY_MULTI_DBS.getId())) {
                //only set the old default value if the user hasn't changed it e.g. the attribute is not present
                attributeValues.put(DefaultDBMetadataReader.ATTRIBUTE_CAPABILITY_MULTI_DBS.getId(), Boolean.FALSE);
            }
        }
        if (retrievedVersion < 6) {
            //with 5.4 the default for retrieve metadata in configure changed to false
            if (!attributeValues
                .containsKey(DBConnectionManagerAttributes.ATTRIBUTE_METADATA_IN_CONFIGURE_ENABLED.getId())) {
                //only set the old default value if the user hasn't changed it e.g. the attribute is not present
                attributeValues.put(DBConnectionManagerAttributes.ATTRIBUTE_METADATA_IN_CONFIGURE_ENABLED.getId(),
                    Boolean.TRUE);
            }
        }
        if (retrievedVersion < 7 && "mysql".equalsIgnoreCase(dbTypeId)) {
            //with 5.4.1 the default JDBC parameters for MySQL have changed to fix memory issues in AP-23764
            if (!attributeValues.containsKey(DBConnectionManagerAttributes.ATTRIBUTE_JDBC_PROPERTIES.getId())) {
                //only set the old default value if the user hasn't changed it e.g. the attribute is not present
                final DerivableProperties jdbcProperties = new DerivableProperties();
                jdbcProperties.setDerivableProperty("allowLoadLocalInfile", ValueType.LITERAL, "true");
                attributeValues.put(DBConnectionManagerAttributes.ATTRIBUTE_JDBC_PROPERTIES.getId(), jdbcProperties);
            }
        }
    }

    private DBSessionAttributesCompatibilityHelper() {
        throw new UnsupportedOperationException();
    }
}
