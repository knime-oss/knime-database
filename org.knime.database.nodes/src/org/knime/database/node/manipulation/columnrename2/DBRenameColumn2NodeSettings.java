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
 *   Jan 27, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.manipulation.columnrename2;

import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

import org.knime.core.data.DataColumnSpec;
import org.knime.core.webui.node.dialog.defaultdialog.DefaultNodeSettings;
import org.knime.core.webui.node.dialog.defaultdialog.layout.HorizontalLayout;
import org.knime.core.webui.node.dialog.defaultdialog.layout.Layout;
import org.knime.core.webui.node.dialog.defaultdialog.widget.ArrayWidget;
import org.knime.core.webui.node.dialog.defaultdialog.widget.TextInputWidget;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Widget;
import org.knime.core.webui.node.dialog.defaultdialog.widget.choices.ChoicesProvider;
import org.knime.core.webui.node.dialog.defaultdialog.widget.choices.column.ColumnChoicesProvider;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.Reference;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.StateProvider;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.ValueReference;
import org.knime.core.webui.node.dialog.defaultdialog.widget.validation.TextInputWidgetValidation;
import org.knime.database.port.DBDataPortObjectSpec;

/**
 * The settings for the "DB Rename Column" node.
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 */
@SuppressWarnings("restriction")
public final class DBRenameColumn2NodeSettings implements DefaultNodeSettings {

    @Widget(title = "Renamings", description = "Allows to define new names for columns.")
    @ArrayWidget(elementLayout = ArrayWidget.ElementLayout.HORIZONTAL_SINGLE_LINE, addButtonText = "Add column",
        elementDefaultValueProvider = NewDBColumnProvider.class)
    @ValueReference(RenamingsRef.class)
    Renaming[] m_renamings = new Renaming[0];

    static final class Renaming implements DefaultNodeSettings {

        Renaming() {
        }

        Renaming(final String oldName, final String newName) {
            this.m_oldName = oldName;
            this.m_newName = newName;
        }

        @HorizontalLayout
        interface RenamingLayout {
        }

        @Widget(title = "Column", description = "The column to rename.")
        @ChoicesProvider(DynamicDBColumnsProvider.class)
        @Layout(RenamingLayout.class)
        @ValueReference(OldNameRef.class)
        String m_oldName;

        @Widget(title = "New name",
            description = "The new column name. Must not be empty or consist only of whitespaces.")
        @TextInputWidget(patternValidation = DBColumnNamePatternValidation.class)
        @Layout(RenamingLayout.class)
        String m_newName;

        /**
         * @return the oldName
         */
        public String getOldName() {
            return m_oldName;
        }

        /**
         * @return the newName
         */
        public String getNewName() {
            return m_newName;
        }

        interface OldNameRef extends Reference<String> {
        }

    }

    interface RenamingsRef extends Reference<Renaming[]> {
    }

    private static final class DBColumnNamePatternValidation extends TextInputWidgetValidation.PatternValidation {

        @Override
        protected String getPattern() {
            return "\\S+.*";
        }

    }

    private static final class NewDBColumnProvider implements StateProvider<Renaming> {
        private Supplier<Renaming[]> m_renamings;

        @Override
        public void init(final StateProviderInitializer initializer) {
            this.m_renamings = initializer.computeFromValueSupplier(RenamingsRef.class);
            initializer.computeBeforeOpenDialog();
        }

        @Override
        public Renaming computeState(final DefaultNodeSettingsContext context) {
            final var renamings = this.m_renamings.get();
            final var selectedColumns = this.m_renamings.get() != null
                ? Arrays.stream(renamings).map(Renaming::getOldName).filter(name -> name != null).toList() : List.of();
            final var nextName =
                context.getPortObjectSpec(0).flatMap(spec -> ((DBDataPortObjectSpec)spec).getDataTableSpec().stream()
                    .filter(colSpec -> !selectedColumns.contains(colSpec.getName())).findFirst());
            if (nextName.isPresent()) {
                return new Renaming(nextName.get().getName(), "");
            }
            return new Renaming();
        }
    }

    private static final class DynamicDBColumnsProvider implements ColumnChoicesProvider {

        private Supplier<String> m_oldName;

        private Supplier<Renaming[]> m_renamings;

        @Override
        public void init(final StateProviderInitializer initializer) {
            this.m_oldName = initializer.computeFromValueSupplier(Renaming.OldNameRef.class);
            this.m_renamings = initializer.computeFromValueSupplier(RenamingsRef.class);
        }

        @Override
        public List<DataColumnSpec> columnChoices(final DefaultNodeSettingsContext context) {
            final var selectedColumns = Arrays.stream(this.m_renamings.get()).map(Renaming::getOldName).toList();
            return context.getPortObjectSpec(0)
                .map(spec -> ((DBDataPortObjectSpec)spec).getDataTableSpec().stream()
                    .filter(colSpec -> !selectedColumns.contains(colSpec.getName())
                        || colSpec.getName().equals(this.m_oldName.get()))
                    .toList())
                .orElse(List.of());
        }

    }
}
