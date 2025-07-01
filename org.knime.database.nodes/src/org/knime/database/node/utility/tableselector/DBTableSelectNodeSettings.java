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
package org.knime.database.node.utility.tableselector;

import java.util.Optional;

import org.knime.core.webui.node.dialog.defaultdialog.dataservice.dbtablechooser.DBTableChooserDataService.DBTableAdapterProvider;
import org.knime.core.webui.node.dialog.defaultdialog.setting.dbtableselection.DBTableSelection;
import org.knime.core.webui.node.dialog.defaultdialog.util.updates.StateComputationFailureException;
import org.knime.database.node.webui.dbbrowser.DBTableMigration;
import org.knime.database.node.webui.dbbrowser.DefaultDBTableAdapter;
import org.knime.database.node.webui.typemapping.DBInputTypeMappingParameters;
import org.knime.node.parameters.Advanced;
import org.knime.node.parameters.NodeParameters;
import org.knime.node.parameters.NodeParametersInput;
import org.knime.node.parameters.Widget;
import org.knime.node.parameters.layout.Layout;
import org.knime.node.parameters.layout.Section;
import org.knime.node.parameters.migration.Migration;
import org.knime.node.parameters.widget.OptionalWidget;
import org.knime.node.parameters.widget.text.TextAreaWidget;

/**
 * Settings for the DB table selector node.
 *
 * @author David Hickey, TNG Technology Consulting GmbH
 */
@SuppressWarnings("restriction")
@DBTableAdapterProvider(value = DefaultDBTableAdapter.class, allowViews = true)
final class DBTableSelectNodeSettings implements NodeParameters {

    @Widget(title = "Select a table", description = """
            Click on the button to open the Database Table Browser \
            which allows you to browse the database metadata and to \
            select a table or view.
            """)
    @Migration(DBTableMigration.class)
    DBTableSelection m_dbTableSelection = new DBTableSelection();

    @Widget(title = "Custom query", description = """
            An input field to enter the <i>SELECT</i> statement that should be \
            propagated to all connected nodes. Optionally, the <i>#table#</i> \
            placeholder can be used to refer to the table or view selected above.
            """)
    @OptionalWidget(defaultProvider = DefaultQueryProvider.class)
    @TextAreaWidget
    Optional<String> m_customQuery = Optional.empty();

    static final class DefaultQueryProvider implements OptionalWidget.DefaultValueProvider<String> {
        @Override
        public String computeState(final NodeParametersInput parametersInput) throws StateComputationFailureException {
            return "SELECT * FROM #table#";
        }
    }

    @Layout(MappingSection.class)
    DBInputTypeMappingParameters m_typeMappingSettings = new DBInputTypeMappingParameters();

    @Section(title = "Input Type Mapping", sideDrawer = true)
    @Advanced
    interface MappingSection {
    }

}
