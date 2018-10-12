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
 * -------------------------------------------------------------------
 *
 */
package org.knime.database.node.manipulation.sorter;

import java.util.Arrays;
import java.util.List;

import javax.swing.JScrollPane;

import org.knime.core.data.DataTableSpec;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.dialect.SortOrder;
import org.knime.database.node.util.DBNodeDialogHelper;
import org.knime.database.port.DBDataPortObjectSpec;

/**
 * Dialog for choosing the columns that will be sorted. It is also possible to set the order of columns
 *
 * @author Mor Kalla
 */
class DBSorterNodeDialog extends NodeDialogPane {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBSorterNodeDialog.class);

    private final DBSorterNodeDialogPanel m_panel = new DBSorterNodeDialogPanel();

    /**
     * Constructor for DBSorterNodeDialog.
     */
    DBSorterNodeDialog() {
        super.addTab("Sorting Filter", new JScrollPane(m_panel));
    }

    @Override
    protected void loadSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {
        final DBDataPortObjectSpec dbPortSpec = DBNodeDialogHelper.asDBDataPortObjectSpec(specs[0]);

        List<String> columns = null;
        boolean[] ascOrders = null;

        if (settings.containsKey(DBSorterNodeModel.CFG_COLUMNS)) {
            try {
                final String[] columnsFromSetting = settings.getStringArray(DBSorterNodeModel.CFG_COLUMNS);
                if (columnsFromSetting != null) {
                    columns = Arrays.asList(columnsFromSetting);
                }
            } catch (InvalidSettingsException ex) {
                LOGGER.error(ex.getMessage());
            }
        }

        if (settings.containsKey(DBSorterNodeModel.CFG_SORT_ORDERS)) {
            try {
                ascOrders = settings.getBooleanArray(DBSorterNodeModel.CFG_SORT_ORDERS);
            } catch (InvalidSettingsException ex) {
                LOGGER.error(ex.getMessage());
            }
        }
        if (columns == null || ascOrders == null || columns.isEmpty() || columns.size() != ascOrders.length) {
            columns = null;
            ascOrders = null;
        }
        final DataTableSpec spec = dbPortSpec.getData().getKNIMETableSpec();

        m_panel.update(spec, columns, toSortOrders(columns, ascOrders));
    }

    private static SortOrder[] toSortOrders(final List<String> columns, final boolean[] ascOrders) {
        if (!isValidSettings(columns, ascOrders)) {
            return null;
        } else {
            final SortOrder[] sortOrders = new SortOrder[ascOrders.length];
            for (int i = 0; i < ascOrders.length; i++) {
                sortOrders[i] = ascOrders[i] ? SortOrder.ASCENDING : SortOrder.DESCENDING;
            }
            return sortOrders;
        }
    }

    private static boolean isValidSettings(final List<String> columns, final boolean[] ascendingOrders) {
        return columns != null && ascendingOrders != null;
    }

    @Override
    protected void saveSettingsTo(final NodeSettingsWO settings) throws InvalidSettingsException {
        m_panel.checkValid();
        final List<String> columns = m_panel.getSelectedColumns();
        settings.addStringArray(DBSorterNodeModel.CFG_COLUMNS, columns.toArray(new String[0]));

        final SortOrder[] sortOrders = m_panel.getSortOrders();
        final boolean[] ascendingOrders = new boolean[sortOrders.length];
        for (int i = 0; i < sortOrders.length; i++) {
            ascendingOrders[i] = SortOrder.ASCENDING == sortOrders[i];
        }

        settings.addBooleanArray(DBSorterNodeModel.CFG_SORT_ORDERS, ascendingOrders);
    }
}
