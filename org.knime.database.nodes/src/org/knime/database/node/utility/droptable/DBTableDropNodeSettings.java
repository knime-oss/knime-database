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
 *   Jul 1, 2025 (david): created
 */
package org.knime.database.node.utility.droptable;

import java.util.Collections;
import java.util.List;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.webui.node.dialog.defaultdialog.dataservice.dbtablechooser.DBTableChooserDataService.DBTableAdapterProvider;
import org.knime.core.webui.node.dialog.defaultdialog.setting.dbtableselection.DBTableSelection;
import org.knime.database.node.webui.dbbrowser.DBTableMigration;
import org.knime.database.node.webui.dbbrowser.DefaultDBTableAdapter;
import org.knime.node.parameters.NodeParameters;
import org.knime.node.parameters.Widget;
import org.knime.node.parameters.migration.ConfigMigration;
import org.knime.node.parameters.migration.Migration;
import org.knime.node.parameters.migration.NodeParametersMigration;
import org.knime.node.parameters.widget.choices.Label;
import org.knime.node.parameters.widget.choices.RadioButtonsWidget;
import org.knime.node.parameters.widget.choices.ValueSwitchWidget;

/**
 * Settings class for the database drop table node Web UI.
 *
 * @author David Hickey, TNG Technology Consulting GmbH
 */
@SuppressWarnings("restriction")
@DBTableAdapterProvider(value = DefaultDBTableAdapter.class, allowViews = false)
final class DBTableDropNodeSettings implements NodeParameters {

    @Widget(title = "Table Selection", description = "Select the table to drop.")
    @Migration(DBTableSelectionMigration.class)
    DBTableSelection m_tableSelection = new DBTableSelection("", "", "");

    @Widget(title = "If table does not exist", description = "The behavior if the selected table does not exist.")
    @ValueSwitchWidget
    @Migration(IfTableDoesNotExistMigration.class)
    IfTableDoesNotExist m_ifTableDoesNotExist = IfTableDoesNotExist.IGNORE;

    @Widget(title = "If other tables have relations to this table",
        description = "The behavior if other tables have relations to the selected table.")
    @RadioButtonsWidget
    @Migration(IfTableHasRelationsMigration.class)
    IfTableHasRelations m_ifTableHasRelations = IfTableHasRelations.IGNORE;

    static final class DBTableSelectionMigration extends DBTableMigration {
        DBTableSelectionMigration() {
            super("tableName");
        }
    }

    static final class IfTableDoesNotExistMigration implements NodeParametersMigration<IfTableDoesNotExist> {
        private static final String CFG_KEY_IF_TABLE_DOES_NOT_EXIST = "failIfNotExists";

        public IfTableDoesNotExist load(final NodeSettingsRO settings) throws InvalidSettingsException {
            return settings.getBoolean(CFG_KEY_IF_TABLE_DOES_NOT_EXIST, false) //
                ? IfTableDoesNotExist.FAIL //
                : IfTableDoesNotExist.IGNORE;
        }

        @Override
        public List<ConfigMigration<IfTableDoesNotExist>> getConfigMigrations() {
            return Collections.singletonList( //
                ConfigMigration.builder(this::load) //
                    .withDeprecatedConfigPath(CFG_KEY_IF_TABLE_DOES_NOT_EXIST) //
                    .build() //
            );
        }
    }

    static final class IfTableHasRelationsMigration implements NodeParametersMigration<IfTableHasRelations> {
        private static final String CFG_KEY_IF_TABLE_HAS_RELATIONS = "cascade";

        public IfTableHasRelations load(final NodeSettingsRO settings) throws InvalidSettingsException {
            return settings.getBoolean(CFG_KEY_IF_TABLE_HAS_RELATIONS, false) //
                ? IfTableHasRelations.DELETE_ALL_RELATED //
                : IfTableHasRelations.IGNORE;
        }

        @Override
        public List<ConfigMigration<IfTableHasRelations>> getConfigMigrations() {
            return Collections.singletonList( //
                ConfigMigration.builder(this::load) //
                    .withDeprecatedConfigPath(CFG_KEY_IF_TABLE_HAS_RELATIONS) //
                    .build() //
            );
        }
    }

    enum IfTableDoesNotExist {
            @Label(value = "Ignore", description = "Skip the deletion of non-existent tables silently.")
            IGNORE, //
            @Label(value = "Fail", description = "Throw an error and abort node execution.")
            FAIL;
    }

    enum IfTableHasRelations {
            @Label(value = "Ignore", description = "Don't drop the table from the database.")
            IGNORE, //
            @Label(value = "Delete all related tables", description = """
                    Delete the selected table and all related tables, recursively.
                    This also removes any data in those tables - use with caution!
                    <br/>
                    The option is ignored if it is not supported by the database \
                    e.g. DB2, Hive, Impala or SQLite.
                    """)
            DELETE_ALL_RELATED;
    }
}
