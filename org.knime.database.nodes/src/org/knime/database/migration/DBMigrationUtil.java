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
package org.knime.database.migration;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.database.node.component.dbrowser.SettingsModelDBMetadata;
import org.knime.node.workflow.migration.MigrationException;
import org.knime.node.workflow.migration.NodeSettingsMigrationManager;

/**
 * Util class for DB migration rules.
 *
 * @author Kevin Kress, Knime GmbH, Konstanz, Germany
 */
public final class DBMigrationUtil {

    /**
     * The message to show if the old table name is converted to the new split schema and table name.
     */
    public static final String CONVERTED_TABLE_NAME_MESSAGE =
        "Tried to convert table name as well as possible. Please check it for correctness.";

    /**
     * The message to show if the node used or exposed a flow variable for the old table name, since it can not be ued
     * or exposed as a single variable anymore.
     */
    public static final String CONVERTED_TABLE_NAME_VARIABLE_MESSAGE =
        "Schema and table name can not be defined or exposed as a single variable anymore.";

    /**
     * Regex for splitting the table name into schema and the table name if they are divided by a '.'. The regex ignores
     * the '.' if it is between the following three different kind of quotes: {@code "'`}.
     */
    private static final String SPLIT_TABLE_NAME_REGEX = "\"[^\"]*\"|'[^']*'|`[^`]*`|[^.]+";

    private DBMigrationUtil() {
    }

    /**
     * Splits the table name at {@code .} and returns the splitted components. Used for splitting the schema from the
     * table name.
     *
     * @param name The table name to split.
     * @return An array of the splitted components.
     */
    public static List<String> splitTableName(final String name) {
        final List<String> allMatches = new ArrayList<>();
        final Matcher m = Pattern.compile(SPLIT_TABLE_NAME_REGEX).matcher(name);
        while (m.find()) {
            allMatches.add(m.group());
        }
        return allMatches;
    }

    /**
     * Extracts the schema from the old table name format.
     *
     * @param tableName The old table name to extract the schema from.
     * @return The schema.
     */
    public static String extractSchema(final String tableName) {
        final List<String> splitTableName = splitTableName(tableName);
        if (splitTableName.size() > 1) {
            return splitTableName.get(splitTableName.size() - 2);
        }
        return "";
    }

    /**
     * Extracts the table name from the old table name format.
     *
     * @param tableName The old table name to extract the table name from.
     * @return The table name.
     */
    public static String extractTableName(final String tableName) {
        final List<String> splitTableName = splitTableName(tableName);
        if (!splitTableName.isEmpty()) {
            return splitTableName.get(splitTableName.size() - 1);
        }
        return "";
    }

    public static SettingsModelDBMetadata convertTableNameWithVariable(final NodeSettingsRO origModelSettings,
        final NodeSettingsRO origVariableSettings, final NodeSettingsMigrationManager settingsManager,
        final String oldConfigName, final String newConfigName, final StringBuilder message) throws MigrationException {
        convertTableNameVariable(origVariableSettings, settingsManager, oldConfigName, newConfigName, message);
        return convertTableName(origModelSettings, oldConfigName, newConfigName, message);
    }

    public static SettingsModelDBMetadata convertTableName(final NodeSettingsRO origModelSettings,
        final String origConfigName, final String newConfigName, final StringBuilder message)
        throws MigrationException {
        final SettingsModelDBMetadata dbMetadata = new SettingsModelDBMetadata(newConfigName);
        try {
            if (origModelSettings.containsKey(origConfigName)) {
                String oldTableName = origModelSettings.getString(origConfigName);
                dbMetadata.setValues(extractSchema(oldTableName), extractTableName(oldTableName));
            }
        } catch (InvalidSettingsException ex) {
            throw new MigrationException(ex);
        }
        if (message != null) {
            message.append(CONVERTED_TABLE_NAME_MESSAGE);
        }
        return dbMetadata;
    }

    /**
     * @param origVariableSettings
     * @param settingsManager
     * @param oldConfigEntry
     * @param newConfigEntry
     * @param warn
     * @throws MigrationException
     */
    public static void convertTableNameVariable(final NodeSettingsRO origVariableSettings,
        final NodeSettingsMigrationManager settingsManager, final String oldConfigEntry, final String newConfigEntry,
        final StringBuilder warn) throws MigrationException {
        if (origVariableSettings.containsKey(oldConfigEntry)) {
            settingsManager.copyAllVariableSettings(oldConfigEntry).to(newConfigEntry, "table");
            if (warn != null) {
                warn.append(DBMigrationUtil.CONVERTED_TABLE_NAME_VARIABLE_MESSAGE);
            }
        }
    }
}
