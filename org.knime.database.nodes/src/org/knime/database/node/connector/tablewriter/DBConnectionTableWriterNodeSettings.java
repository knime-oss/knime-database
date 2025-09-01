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
 *   Jun 25, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.connector.tablewriter;

import java.util.List;
import java.util.Optional;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.webui.node.dialog.defaultdialog.dataservice.dbtablechooser.DBTableChooserDataService.DBTableAdapterProvider;
import org.knime.core.webui.node.dialog.defaultdialog.setting.dbtableselection.DBTableSelection;
import org.knime.core.webui.node.dialog.defaultdialog.setting.dbtableselection.DBTableSelection.DBTableSelectionModification;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Modification;
import org.knime.database.node.webui.dbbrowser.DBTableMigration;
import org.knime.database.node.webui.dbbrowser.DefaultDBTableAdapter;
import org.knime.node.parameters.NodeParameters;
import org.knime.node.parameters.Widget;
import org.knime.node.parameters.migration.ConfigMigration;
import org.knime.node.parameters.migration.Migration;
import org.knime.node.parameters.migration.NodeParametersMigration;
import org.knime.node.parameters.widget.choices.Label;
import org.knime.node.parameters.widget.choices.RadioButtonsWidget;

/**
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 */
@SuppressWarnings("restriction")
@DBTableAdapterProvider(value = DefaultDBTableAdapter.class, validateTable = false, allowViews = false)
final class DBConnectionTableWriterNodeSettings implements NodeParameters {

    @Widget(title = "Database table selection", description = "Select a database table to use in this node.")
    @Migration(DBTableMigration.class)
    @Modification(TableSelectionModification.class)
    DBTableSelection m_tableSelection = new DBTableSelection();

    static final class TableSelectionModification extends DBTableSelectionModification {

        @Override
        protected Optional<String> getSchemaNameDescription() {
            return Optional.of("The optional database schema name.");
        }

        @Override
        protected Optional<String> getTableNameDescription() {
            return Optional.of("The table name to append or create.");
        }
    }

    @Widget(title = "If table exists...", description = """
            If no table with the given name exists in the database a new table will be created. However if a table \
            with the entered name already exists in the database one of the following operations is performed \
            depending on the selected option:
            """)
    @RadioButtonsWidget
    @Migration(ActionOnTableExistMigration.class)
    ActionOnTableExist m_actionOnTableExists = ActionOnTableExist.FAIL;

    enum ActionOnTableExist {
            @Label(value = "Overwrite",
                description = "Overwrites an existing database table. All previous data will be deleted.")
            OVERWRITE, //
            @Label(value = "Append", description = """
                    All data rows will be appended to an existing database table. All previous data will be preserved.\
                    """)
            APPEND, //
            @Label(value = "Fail",
                description = "The node will fail if a table with the same name already exists in the database.")
            FAIL
    }

    static final class ActionOnTableExistMigration implements NodeParametersMigration<ActionOnTableExist> {

        private static final String KEY = "table_exist_command";

        private static final String OVERWRITE_VALUE = "OVERWRITE";

        private static final String APPEND_VALUE = "APPEND";

        private static final String FAIL_VALUE = "FAIL";

        private ActionOnTableExist load(final NodeSettingsRO settings) throws InvalidSettingsException {
            final var value = settings.getString(KEY);
            return switch (value) {
                case OVERWRITE_VALUE -> ActionOnTableExist.OVERWRITE;
                case APPEND_VALUE -> ActionOnTableExist.APPEND;
                case FAIL_VALUE -> ActionOnTableExist.FAIL;
                default -> throw new InvalidSettingsException("Unknown action: " + value);
            };
        }

        @Override
        public List<ConfigMigration<ActionOnTableExist>> getConfigMigrations() {
            return List.of(//
                ConfigMigration.builder(this::load) //
                    .withDeprecatedConfigPath(KEY) //
                    .build());
        }

    }
}
