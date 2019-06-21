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
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.config.Config;
import org.knime.core.node.defaultnodesettings.SettingsModelFilterString;
import org.knime.core.node.util.filter.NameFilterConfiguration.EnforceOption;
import org.knime.core.node.util.filter.column.DataColumnSpecFilterConfiguration;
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
    private static final String SPLIT_TABLE_NAME_REGEX = "\"([^\"]+)\"|'([^']+)'|`([^`]+)`|([^.\"'`]+)";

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
            final String doubleQuote = m.group(1);
            final String singleQuote = m.group(2);
            final String backtick = m.group(3);
            final String noQuote = m.group(4);
            if (doubleQuote != null) {
                allMatches.add(doubleQuote);
            } else if (singleQuote != null) {
                allMatches.add(singleQuote);
            } else if (backtick != null) {
                allMatches.add(backtick);
            } else {
                allMatches.add(noQuote);
            }
        }
        return allMatches;
    }

    /**
     * Method that removes any delimiter from the given identifier. Empty or null identifier are returned
     * as they are.
     * @param identifier the identifier to remove the delimiter from
     * @return identifier without delimiter
     * @throws MigrationException if the identifier consists of several dot separated parts e.g. schema name and
     * table name
     */
    public static String removeDelimiter(final String identifier) throws MigrationException {
        if (identifier == null || identifier.isEmpty()) {
            return identifier;
        }
        final List<String> ids = splitTableName(identifier);
        if (ids.size() != 1) {
            throw new MigrationException("Could not remove delimiter from identifier: " + identifier);
        }
        return ids.get(0);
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

    /**
     * This method gets the original table name and converts it into a {@link SettingsModelDBMetadata} by splitting the
     * table name and schema. It also checks for the original table name key in the original variable settings and
     * copies it to the new setting and appending an appropriate error message.
     *
     * @param origModelSettings The orignal model settings to get the table name from .
     * @param origVariableSettings The original variable settings to check for the table name key.
     * @param settingsManager The settings manager to copy the table name.
     * @param origConfigName The original config name for the table name config.
     * @param newConfigName The new config name for the table name config.
     * @param message The message to append the warnings. Can be null.
     * @return A {@link SettingsModelDBMetadata} object with schema and table values added.
     * @throws MigrationException if an error occurs while trying to get the original settings.
     */
    public static SettingsModelDBMetadata convertTableNameModelAndOptionalVariable(
        final NodeSettingsRO origModelSettings, final NodeSettingsRO origVariableSettings,
        final NodeSettingsMigrationManager settingsManager, final String origConfigName, final String newConfigName,
        final StringBuilder message) throws MigrationException {
        convertTableNameVariable(origVariableSettings, settingsManager, origConfigName, newConfigName, message);
        return convertTableName(origModelSettings, origConfigName, newConfigName, message);
    }

    private static SettingsModelDBMetadata convertTableName(final NodeSettingsRO origModelSettings,
        final String origConfigName, final String newConfigName, final StringBuilder message)
        throws MigrationException {
        final SettingsModelDBMetadata dbMetadata = new SettingsModelDBMetadata(newConfigName);
        try {
            if (origModelSettings.containsKey(origConfigName)) {
                final String oldTableName = origModelSettings.getString(origConfigName);
                dbMetadata.setValues(extractSchema(oldTableName), extractTableName(oldTableName));
            }
        } catch (final InvalidSettingsException ex) {
            throw new MigrationException(ex);
        }
        if (message != null) {
            message.append(CONVERTED_TABLE_NAME_MESSAGE);
        }
        return dbMetadata;
    }

    private static void convertTableNameVariable(final NodeSettingsRO origVariableSettings,
        final NodeSettingsMigrationManager settingsManager, final String origConfigName, final String newConfigName,
        final StringBuilder warn) throws MigrationException {
        if (origVariableSettings.containsKey(origConfigName)) {
            settingsManager.copyAllVariableSettings(origConfigName).to(newConfigName, "table");
            if (warn != null) {
                warn.append(DBMigrationUtil.CONVERTED_TABLE_NAME_VARIABLE_MESSAGE);
            }
        }
    }

    /**
     * Copies the data of {@link SettingsModelFilterString} into {@link DataColumnSpecFilterConfiguration} by extracting
     * the necessary data from the old settings and adding the data to the new settings with with the respective config
     * keys of {@link SettingsModelFilterString} and {@link DataColumnSpecFilterConfiguration}.
     *
     * @param origSettings The old settings to get the data from.
     * @param newSettings The new settings to copy the data into.
     * @param oldConfigName The config name of the old config.
     * @param newConfigName The config name of the new config.
     * @return The config.
     * @throws MigrationException if an error occurs while getting the old settings.
     */
    public static Config convertColumnFilterSettings(final NodeSettingsRO origSettings,
        final NodeSettingsWO newSettings, final String oldConfigName, final String newConfigName)
                throws MigrationException {
        try {
            return addColumnFilterNodeSettings(newSettings, newConfigName,
                origSettings.getConfig(oldConfigName).getStringArray("InclList"),
                origSettings.getConfig(oldConfigName).getBoolean("keep_all_columns_selected"));
        } catch (final InvalidSettingsException ex) {
            throw new MigrationException(ex);
        }
    }

    /**
     * Adds a config to the new settings that fit a {@link DataColumnSpecFilterConfiguration}.
     *
     * @param newSettings The new settings to add the config.
     * @param configName The name of the config.
     * @param includeList The columns to include.
     * @param enforceExclusion {@code true} if exclusion should be enforced, {@code false} otherwise.
     * @return The config.
     */
    public static Config addColumnFilterNodeSettings(final NodeSettingsWO newSettings, final String configName,
        final String[] includeList, final boolean enforceExclusion) {
        final Config columnilterConfig = newSettings.addConfig(configName);
        columnilterConfig.addString("filter-type", "STANDARD");
        if (enforceExclusion) {
            columnilterConfig.addString("enforce_option", EnforceOption.EnforceExclusion.toString());
        } else {
            columnilterConfig.addString("enforce_option", EnforceOption.EnforceInclusion.toString());
        }
        columnilterConfig.addStringArray("included_names", includeList);
        columnilterConfig.addStringArray("excluded_names");
        return columnilterConfig;
    }
}
