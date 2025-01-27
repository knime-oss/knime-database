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
 *   Apr 17, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.manipulation.columnrename2;

import java.util.ArrayList;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.util.Pair;
import org.knime.core.webui.node.dialog.defaultdialog.DefaultNodeSettings;
import org.knime.database.node.manipulation.columnrename2.DBRenameColumn2NodeSettings.Renaming;
import org.knime.workflow.migration.MigrationException;
import org.knime.workflow.migration.MigrationNodeMatchResult;
import org.knime.workflow.migration.NodeMigrationAction;
import org.knime.workflow.migration.NodeMigrationRule;
import org.knime.workflow.migration.model.MigrationNode;

/**
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 */
@SuppressWarnings("restriction")
public class DBRenameColumn2NodeMigrationRule extends NodeMigrationRule {

    @Override
    protected Class<? extends NodeFactory<?>> getReplacementNodeFactoryClass(final MigrationNode migrationNode,
        final MigrationNodeMatchResult matchResult) {
        return DBRenameColumn2NodeFactory.class;
    }

    @Override
    protected MigrationNodeMatchResult match(final MigrationNode migrationNode) {
        return MigrationNodeMatchResult.of(migrationNode,
            "org.knime.database.node.manipulation.columnrename.DBRenameColumnNodeFactory"
                .equals(migrationNode.getOriginalNodeFactoryClassName()) ? NodeMigrationAction.REPLACE : null);
    }

    @Override
    protected void migrate(final MigrationNode migrationNode, final MigrationNodeMatchResult matchResult)
        throws MigrationException {

        // Ports
        associateEveryOriginalPortWithNew(migrationNode);

        // Settings
        final var pair = performMigration(migrationNode);
        final var newModelSettings = getNewNodeModelSettings(migrationNode);
        DefaultNodeSettings.saveSettings(pair.getFirst().getClass(), pair.getFirst(), newModelSettings);
        pair.getSecond().copyTo(getNewNodeVariableSettings(migrationNode));
    }

    private static final String CFG_ALL_COLUMNS = "all_columns";

    private static final String CFG_OLD_COLNAME = "old_column_name";

    private static final String CFG_NEW_COLNAME = "new_column_name";

    /**
     * @param migrationNode
     * @return the new settings and the new variable settings
     * @throws MigrationException
     */
    public static Pair<DBRenameColumn2NodeSettings, NodeSettingsRO> performMigration(final MigrationNode migrationNode)
        throws MigrationException {
        final NodeSettingsRO origVariableSettings = migrationNode.getOriginalNodeVariableSettings();
        final NodeSettingsRO origModelSettings = migrationNode.getOriginalNodeModelSettings();
        final var newSettings = new DBRenameColumn2NodeSettings();
        try {
            if (origVariableSettings.children().hasMoreElements()) {
                throw new MigrationException("Cannot migrate settings since variable migration is not implemented");
            }
            final var allColumns = origModelSettings.getNodeSettings(CFG_ALL_COLUMNS);
            final var renaming = new ArrayList<Renaming>(allColumns.getChildCount());
            for (String identifier : allColumns) {
                final var col = allColumns.getNodeSettings(identifier);
                final String oldName = col.getString(CFG_OLD_COLNAME);
                final String newName = col.getString(CFG_NEW_COLNAME);
                if (StringUtils.isNotBlank(newName)) {
                    renaming.add(new Renaming(oldName, newName));
                }
            }
            newSettings.m_renamings = renaming.toArray(Renaming[]::new);
        } catch (IllegalArgumentException ex) {
            throw new MigrationException("Cannot migrate settings", ex);
        } catch (InvalidSettingsException ex) {
            throw new MigrationException("Cannot migrate settings since loading settings failed", ex);
        }

        final NodeSettings newVariableSettings = new NodeSettings("variables");
        return new Pair<>(newSettings, newVariableSettings);
    }
}
