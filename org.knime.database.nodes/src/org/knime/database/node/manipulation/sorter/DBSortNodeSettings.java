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
 *   Jan 28, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.manipulation.sorter;

import java.util.Arrays;
import java.util.Optional;
import java.util.stream.IntStream;

import org.knime.core.data.DataColumnSpec;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.webui.node.dialog.defaultdialog.DefaultNodeSettings;
import org.knime.core.webui.node.dialog.defaultdialog.layout.Layout;
import org.knime.core.webui.node.dialog.defaultdialog.layout.Section;
import org.knime.core.webui.node.dialog.defaultdialog.persistence.api.NodeSettingsPersistor;
import org.knime.core.webui.node.dialog.defaultdialog.persistence.api.Persistor;
import org.knime.core.webui.node.dialog.defaultdialog.widget.ArrayWidget;
import org.knime.core.webui.node.dialog.defaultdialog.widget.ChoicesProvider;
import org.knime.core.webui.node.dialog.defaultdialog.widget.ChoicesWidget;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Label;
import org.knime.core.webui.node.dialog.defaultdialog.widget.ValueSwitchWidget;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Widget;
import org.knime.database.node.manipulation.sorter.DBSortNodeSettings.SortingCriterionSettings.SortingOrder;
import org.knime.database.port.DBDataPortObjectSpec;

/**
 * The settings for the "DB Sorter" node.
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 */
@SuppressWarnings("restriction")
public class DBSortNodeSettings implements DefaultNodeSettings {

    DBSortNodeSettings() {
    }

    DBSortNodeSettings(final DefaultNodeSettingsContext context) {
        m_sortingCriteria = new SortingCriterionSettings[]{new SortingCriterionSettings(context)};
    }

    @Section(title = "Sorting")
    interface Criteria {
    }

    @Layout(Criteria.class)
    @Widget(title = "Sorting", description = "A list of sorting critera.")
    @Persistor(SortingCriterionSettingsPersistor.class)
    @ArrayWidget(elementTitle = "Criterion", addButtonText = "Add sorting criterion", showSortButtons = true)
    SortingCriterionSettings[] m_sortingCriteria = new SortingCriterionSettings[]{};

    static final class SortingCriterionSettings implements DefaultNodeSettings {

        private SortingCriterionSettings(final String column, final SortingOrder sortingOrder) {
            m_column = column;
            m_sortingOrder = sortingOrder;
        }

        SortingCriterionSettings() {
            this((DataColumnSpec)null);
        }

        SortingCriterionSettings(final DefaultNodeSettingsContext context) {
            this(context.getPortObjectSpec(0).flatMap(SortingCriterionSettings::getFirstColumnSpec).orElse(null));
        }

        SortingCriterionSettings(final DataColumnSpec colSpec) {
            m_column = colSpec == null ? "" : colSpec.getName();
        }

        private static Optional<DataColumnSpec> getFirstColumnSpec(final PortObjectSpec portSpec) {
            if (portSpec instanceof DBDataPortObjectSpec dbSpec) {
                final var tableSpec = dbSpec.getData().getKNIMETableSpec();
                if (tableSpec.getNumColumns() > 0) {
                    return Optional.of(tableSpec.getColumnSpec(0));
                }
            }
            return Optional.empty();
        }

        @Widget(title = "Column", description = """
                Sort rows by the values in this column. If you set multiple sorting criteria, the table is \
                sorted by the first criterion. The following criteria are only considered, if the comparison \
                by all previous criteria results in a tie.
                """)
        @ChoicesWidget(choices = DBColumnProvider.class)
        String m_column;

        enum SortingOrder {
                @Label(value = "Ascending", description = """
                        The smallest or earliest in the order will appear at the top of the list. E.g., for \
                        numbers the sort is smallest to largest, for dates the sort will be oldest dates to \
                        most recent.
                        """)
                ASCENDING, //
                @Label(value = "Descending", description = """
                        The largest or latest in the order will appear at the top of the list. E.g., for numbers \
                        the sort is largest to smallest, for dates the sort will be most recent dates to oldest.
                        """)
                DESCENDING;
        }

        @Widget(title = "Order", description = "Specifies the sorting order:")
        @ValueSwitchWidget
        SortingOrder m_sortingOrder = SortingOrder.ASCENDING;
    }

    static final class DBColumnProvider implements ChoicesProvider {
        @Override
        public String[] choices(final DefaultNodeSettingsContext context) {
            final var spec = context.getPortObjectSpec(0);
            if (spec.isEmpty()) {
                return new String[0];
            }
            if (spec.get() instanceof DBDataPortObjectSpec dbSpec) {
                return dbSpec.getData().getKNIMETableSpec().getColumnNames();
            } else {
                throw new IllegalArgumentException("PortObjectSpec is not an instance of DBDataPortObjectSpec");
            }
        }
    }

    static final class SortingCriterionSettingsPersistor implements NodeSettingsPersistor<SortingCriterionSettings[]> {

        @Override
        public void save(final SortingCriterionSettings[] obj, final NodeSettingsWO settings) {
            settings.addStringArray(DBSortNodeModel.CFG_COLUMNS,
                Arrays.stream(obj).map(crit -> crit.m_column).toArray(String[]::new));
            final boolean[] sortOders = new boolean[obj.length];
            for (int i = 0; i < obj.length; i++) {
                sortOders[i] = obj[i].m_sortingOrder == SortingOrder.ASCENDING;
            }
            settings.addBooleanArray(DBSortNodeModel.CFG_SORT_ORDERS, sortOders);

        }

        @Override
        public SortingCriterionSettings[] load(final NodeSettingsRO settings) throws InvalidSettingsException {
            final var columns = settings.getStringArray(DBSortNodeModel.CFG_COLUMNS, new String[0]);
            final var sortOrders = settings.getBooleanArray(DBSortNodeModel.CFG_SORT_ORDERS, new boolean[0]);
            return IntStream.range(0, Math.min(columns.length, sortOrders.length))
                .mapToObj(i -> new SortingCriterionSettings(columns[i],
                    sortOrders[i] ? SortingOrder.ASCENDING : SortingOrder.DESCENDING))
                .toArray(SortingCriterionSettings[]::new);
        }

        @Override
        public String[][] getConfigPaths() {
            return new String[][]{{DBSortNodeModel.CFG_COLUMNS}, {DBSortNodeModel.CFG_SORT_ORDERS}};
        }

    }
}
