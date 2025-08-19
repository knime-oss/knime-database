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
 *
 * History
 *   Jul 29, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.io;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.util.Pair;
import org.knime.core.webui.node.dialog.defaultdialog.NodeParametersUtil;
import org.knime.core.webui.node.dialog.defaultdialog.setting.dbtableselection.DBTableSelection;
import org.knime.core.webui.node.dialog.defaultdialog.setting.filter.column.LegacyColumnFilterPersistor;
import org.knime.database.node.io.DBManipulation2NodeSettings.ActionOnDatabaseError;
import org.knime.database.node.io.DBManipulation2NodeSettings.OutputMapping;
import org.knime.database.node.webui.typemapping.DBTypeMappingPersistorUtils;
import org.knime.workflow.migration.MigrationException;
import org.knime.workflow.migration.MigrationNodeMatchResult;
import org.knime.workflow.migration.NodeMigrationRule;
import org.knime.workflow.migration.model.MigrationNode;
import org.knime.workflow.migration.util.NodeSettingsMigrationVariablesUtilities;

/**
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 * @param <S>
 */

@SuppressWarnings("restriction")
public abstract class DBManipulation2NodeMigrationRule<S extends DBManipulation2NodeSettings>
    extends NodeMigrationRule {

    private static final String SET_KEY = "setColumns";

    private static final String WHERE_KEY = "whereColumns";

    private static final String DBTABLE_PARENT_KEY = "dbTable";

    private static final String DBTABLE_PARENT_NEW_KEY = "tableSelection";

    private static final String DBTABLE_TABLE_KEY = "table";

    private static final String DBTABLE_TABLE_NEW_KEY = "tableName";

    private static final String DBTABLE_SCHEMA_KEY = "schema";

    private static final String DBTABLE_SCHEMA_NEW_KEY = "schemaName";

    private static final String DBTABLE_DATABASE_KEY = "database";

    private static final String DBTABLE_DATABASE_NEW_KEY = "databaseName";

    private static final String FAIL_ON_ERROR_KEY = "failOnError";

    private static final String BATCH_SIZE_KEY = "batchSize";

    private static final String SHOW_STATUS_KEY = "showStatus";

    private static final String SHOW_STATUS_NEW_KEY = "appendStatus";

    private static final String SHOW_ERROR_NEW_KEY = "appendError";

    private static final String DISABLE_PORT_KEY = "disableDbDataPort";

    private static final String DISABLE_PORT_NEW_KEY = "disablePort";

    private static final String MAPPING_KEY = "knime_to_external_mapping";

    private final String m_nodeName;

    /**
     * @param nodeName
     */
    protected DBManipulation2NodeMigrationRule(final String nodeName) {
        this.m_nodeName = nodeName;
    }

    @Override
    protected void migrate(final MigrationNode migrationNode, final MigrationNodeMatchResult matchResult)
        throws MigrationException {
        // Ports
        associateEveryOriginalPortWithNew(migrationNode);
        // Settings
        final var pair = performMigration(migrationNode);
        final var newModelSettings = getNewNodeModelSettings(migrationNode);
        NodeParametersUtil.saveSettings(pair.getFirst().getClass(), pair.getFirst(), newModelSettings);
        pair.getSecond().copyTo(getNewNodeVariableSettings(migrationNode));
    }

    /**
     * @return an instance of the new settings.
     */
    protected abstract S createNewSettings();

    protected Pair<S, NodeSettingsRO> performMigration(final MigrationNode migrationNode) throws MigrationException {
        final NodeSettingsRO origVariableSettings = migrationNode.getOriginalNodeVariableSettings();
        final NodeSettingsRO origModelSettings = migrationNode.getOriginalNodeModelSettings();
        final var newSettings = createNewSettings();
        final NodeSettings newVariableSettings = NodeSettingsMigrationVariablesUtilities.createVariableSettings();
        final NodeSettingsWO variablesTree = NodeSettingsMigrationVariablesUtilities.createTree(newVariableSettings);
        try {
            final var allowSet = origModelSettings.containsKey(SET_KEY);
            final var allowWhere = origModelSettings.containsKey(WHERE_KEY);

            final var tableConfig = origModelSettings.getConfig(DBTABLE_PARENT_KEY);
            newSettings.m_tableSelection = new DBTableSelection(tableConfig.getString(DBTABLE_DATABASE_KEY, ""),
                tableConfig.getString(DBTABLE_SCHEMA_KEY), tableConfig.getString(DBTABLE_TABLE_KEY));

            newSettings.m_actionOnDBError = origModelSettings.getBoolean(FAIL_ON_ERROR_KEY) ? ActionOnDatabaseError.FAIL
                : ActionOnDatabaseError.IGNORE;

            newSettings.m_batchSize = origModelSettings.getInt(BATCH_SIZE_KEY);

            if (allowSet) {
                newSettings.m_setDataColumns = LegacyColumnFilterPersistor.load(origModelSettings, SET_KEY);
            }
            if (allowWhere) {
                newSettings.m_whereDataColumns = LegacyColumnFilterPersistor.load(origModelSettings, WHERE_KEY);
            }

            newSettings.m_appendStatus = origModelSettings.getBoolean(SHOW_STATUS_KEY);
            newSettings.m_statusColumn = m_nodeName + "Status";
            newSettings.m_appendError = origModelSettings.getBoolean(SHOW_STATUS_KEY);
            newSettings.m_errorColumn = m_nodeName + "Error";

            final var mapping = new OutputMapping();
            mapping.m_byNameSettings = DBTypeMappingPersistorUtils.loadByNameOutputSettings(origModelSettings);
            mapping.m_byTypeSettings = DBTypeMappingPersistorUtils.loadByTypeOutputSettings(origModelSettings);

            newSettings.m_outputMapping = mapping;

            newSettings.m_disablePort = origModelSettings.getBoolean(DISABLE_PORT_KEY, false);

            migrateFlowVariables(origVariableSettings, variablesTree);

        } catch (IllegalArgumentException ex) {
            throw new MigrationException("Cannot migrate settings", ex);
        } catch (InvalidSettingsException ex) {
            throw new MigrationException("Cannot migrate settings since loading settings failed", ex);
        }
        return new Pair<>(newSettings, newVariableSettings);
    }

    private static void migrateFlowVariables(final NodeSettingsRO origVariableSettings,
        final NodeSettingsWO variablesTree) throws InvalidSettingsException, MigrationException {
        final var tree = toVariableTree(origVariableSettings);
        if (tree.containsKey(SET_KEY) || tree.containsKey(WHERE_KEY)) {
            throw new MigrationException("Cannot migrate node because ColumnSelection is set by flow variable.");
        }
        if (tree.containsKey(MAPPING_KEY)) {
            throw new MigrationException("Cannot migrate node because output mapping is set by flow variable.");
        }
        if (tree.containsKey(DBTABLE_PARENT_KEY)) {
            final var oldTableConfig = tree.getConfig(DBTABLE_PARENT_KEY);
            final var newTableConfig = variablesTree.addNodeSettings(DBTABLE_PARENT_NEW_KEY);
            if (oldTableConfig.containsKey(DBTABLE_DATABASE_KEY)) {
                NodeSettingsMigrationVariablesUtilities.copyFlowVariable(newTableConfig, DBTABLE_DATABASE_NEW_KEY,
                    oldTableConfig.getConfig(DBTABLE_DATABASE_KEY));
            }
            if (oldTableConfig.containsKey(DBTABLE_SCHEMA_KEY)) {
                NodeSettingsMigrationVariablesUtilities.copyFlowVariable(newTableConfig, DBTABLE_SCHEMA_NEW_KEY,
                    oldTableConfig.getConfig(DBTABLE_SCHEMA_KEY));
            }
            if (oldTableConfig.containsKey(DBTABLE_TABLE_KEY)) {
                NodeSettingsMigrationVariablesUtilities.copyFlowVariable(newTableConfig, DBTABLE_TABLE_NEW_KEY,
                    oldTableConfig.getConfig(DBTABLE_TABLE_KEY));
            }
        }
        if (tree.containsKey(BATCH_SIZE_KEY)) {
            NodeSettingsMigrationVariablesUtilities.copyFlowVariable(variablesTree, BATCH_SIZE_KEY,
                tree.getConfig(BATCH_SIZE_KEY));
        }
        if (tree.containsKey(SHOW_STATUS_KEY)) {
            NodeSettingsMigrationVariablesUtilities.copyFlowVariable(variablesTree, SHOW_STATUS_NEW_KEY,
                tree.getConfig(SHOW_STATUS_KEY));
            NodeSettingsMigrationVariablesUtilities.copyFlowVariable(variablesTree, SHOW_ERROR_NEW_KEY,
                tree.getConfig(SHOW_STATUS_KEY));
        }
        if (tree.containsKey(DISABLE_PORT_KEY)) {
            NodeSettingsMigrationVariablesUtilities.copyFlowVariable(variablesTree, DISABLE_PORT_NEW_KEY,
                tree.getConfig(DISABLE_PORT_KEY));
        }
    }

    private static NodeSettingsRO toVariableTree(final NodeSettingsRO origVariableSettings)
        throws InvalidSettingsException {
        if (origVariableSettings.containsKey(NodeSettingsMigrationVariablesUtilities.VARIABLE_TREE_KEY)) {
            return origVariableSettings.getNodeSettings(NodeSettingsMigrationVariablesUtilities.VARIABLE_TREE_KEY);
        } else {
            return origVariableSettings;
        }
    }

}
