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
 *   Jun 16, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.io.insert2;

import java.util.Optional;

import org.knime.core.webui.node.dialog.defaultdialog.dataservice.dbtablechooser.DBTableChooserDataService.DBTableAdapterProvider;
import org.knime.core.webui.node.dialog.defaultdialog.setting.dbtableselection.DBTableSelection.DBTableSelectionModification;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Modification;
import org.knime.database.node.io.DBManipulation2NodeSettings;
import org.knime.database.node.io.DBManipulation2NodeSettings.ManipulationDBTableAdapter;
import org.knime.database.node.io.insert2.DBInsert2NodeSettings.DBInsertModification;
import org.knime.database.node.io.insert2.DBInsert2NodeSettings.TableSelectionModification;
import org.knime.node.parameters.widget.choices.filter.ColumnFilter;

/**
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 */
@SuppressWarnings("restriction")
@DBTableAdapterProvider(value = ManipulationDBTableAdapter.class, validateTable = true, validateSchema = true)
@Modification({DBInsertModification.class, TableSelectionModification.class})
final class DBInsert2NodeSettings extends DBManipulation2NodeSettings {

    private static final boolean ALLOW_SET = true;

    private static final boolean ALLOW_WHERE = false;

    DBInsert2NodeSettings() {
        super(ALLOW_SET, ALLOW_WHERE, "Insert Status", "Insert Error");
        this.m_setDataColumns = (new ColumnFilter()).withIncludeUnknownColumns();
    }

    static final class DBInsertModification extends DBManipulationModification {

        protected DBInsertModification() {
            super(ALLOW_SET, ALLOW_WHERE);
        }

    }

    static final class TableSelectionModification extends DBTableSelectionModification {

        @Override
        protected Optional<String> getSchemaNameDescription() {
            return Optional.of("The optional database schema name.");
        }

        @Override
        protected Optional<String> getTableNameDescription() {
            return Optional.of("Name of the database table to insert into.");
        }
    }
}
