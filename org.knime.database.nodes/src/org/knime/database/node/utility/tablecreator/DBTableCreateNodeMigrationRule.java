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

package org.knime.database.node.utility.tablecreator;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.config.Config;
import org.knime.database.migration.DBMigrationUtil;
import org.knime.node.workflow.migration.MigrationException;
import org.knime.node.workflow.migration.MigrationNodeMatchResult;
import org.knime.node.workflow.migration.NodeMigrationAction;
import org.knime.node.workflow.migration.NodeMigrationRule;
import org.knime.node.workflow.migration.NodeSettingsMigrationManager;
import org.knime.node.workflow.migration.model.MigrationNode;

/**
 * Node migration rule for the <em>Database Table Creator</em> node.
 *
 * @author Kevin Kress, Knime GmbH, Konstanz, Germany
 */
public class DBTableCreateNodeMigrationRule extends NodeMigrationRule {

    @Override
    protected Class<? extends NodeFactory<?>> getReplacementNodeFactoryClass(final MigrationNode migrationNode,
        final MigrationNodeMatchResult matchResult) {
        return DBTableCreateNodeFactory.class;
    }

    @Override
    protected MigrationNodeMatchResult match(final MigrationNode migrationNode) {
        return MigrationNodeMatchResult.of(migrationNode,
            "org.knime.base.node.io.database.tablecreator.DBTableCreatorNodeFactory"
                .equals(migrationNode.getOriginalNodeFactoryClassName()) ? NodeMigrationAction.REPLACE : null);
    }

    @Override
    protected void migrate(final MigrationNode migrationNode, final MigrationNodeMatchResult matchResult)
        throws MigrationException {
        //Ports
        associateEveryOriginalPortWithNew(migrationNode);

        // Settings
        final NodeSettingsMigrationManager settingsManager = createSettingsManager(migrationNode);

        // Model and variable settings
        settingsManager.copyAllModelAndOptionalVariableSettings().toIdentical();
        final NodeSettingsRO origNodeModelSettings = migrationNode.getOriginalNodeModelSettings();
        final NodeSettingsWO newNodeModelSettings = getNewNodeModelSettings(migrationNode);
        try {
            newNodeModelSettings.addBoolean("FailIfTableExists",
                !(origNodeModelSettings.containsKey("IfNotExists") && origNodeModelSettings.getBoolean("IfNotExists")));

            newNodeModelSettings.addString("Schema",
                DBMigrationUtil.removeDelimiter(origNodeModelSettings.getString("Schema", "")));
            newNodeModelSettings.addString("TableName",
                DBMigrationUtil.removeDelimiter(origNodeModelSettings.getString("TableName")));

            final Config newKnimeMappings = newNodeModelSettings.addConfig("KnimeBasedTypeMapping");
            final Config origKnimeMappings = origNodeModelSettings.getConfig("KnimeBasedTypeMapping");
            for (final String origKnimeMappingKey : origKnimeMappings.keySet()) {
                final Config origKnimeMapping = origKnimeMappings.getConfig(origKnimeMappingKey);
                final Config newKnimeMapping = newKnimeMappings.addConfig(origKnimeMappingKey);
                origKnimeMapping.getConfig("knimeType").copyTo(newKnimeMapping.addConfig("knimeType"));
                newKnimeMapping.addString("sqlTypeString", origKnimeMapping.getString("sqlType"));
                newKnimeMapping.addBoolean("notNull", origKnimeMapping.getBoolean("notNull"));
                settingsManager.copyOptionalVariableSettings("KnimeBasedTypeMapping", origKnimeMappingKey, "sqlType")
                    .to("KnimeBasedTypeMapping", origKnimeMappingKey, "sqlTypeString");
            }

            final Config newNameMappings = newNodeModelSettings.addConfig("NameBasedTypeMapping");
            final Config origNameMappings = origNodeModelSettings.getConfig("NameBasedTypeMapping");
            for (final String origNameMappingKey : origNameMappings.keySet()) {
                final Config origNameMapping = origNameMappings.getConfig(origNameMappingKey);
                final Config newNameMapping = newNameMappings.addConfig(origNameMappingKey);
                newNameMapping.addString("namePattern", origNameMapping.getString("namePattern"));
                newNameMapping.addBoolean("isRegex", origNameMapping.getBoolean("isRegex"));
                newNameMapping.addString("sqlTypeString", origNameMapping.getString("sqlType"));
                newNameMapping.addBoolean("notNull", origNameMapping.getBoolean("notNull"));
                settingsManager.copyOptionalVariableSettings("KnimeBasedTypeMapping", origNameMappingKey, "sqlType")
                    .to("KnimeBasedTypeMapping", origNameMappingKey, "sqlTypeString");
            }

            for (final String column : origNodeModelSettings.getConfig("Columns").keySet()) {
                settingsManager.copyModelAndOptionalVariableSettings("Columns", column, "columnType").to("Columns",
                    column, "sqlTypeString");
            }
        } catch (final InvalidSettingsException e) {
            throw new MigrationException(e);
        }

        // Miscellaneous settings
        settingsManager.copyAllMiscellaneousSettings().toIdentical();
    }
}
