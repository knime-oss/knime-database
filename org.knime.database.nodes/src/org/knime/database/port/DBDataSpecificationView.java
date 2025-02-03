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
 */

package org.knime.database.port;

import java.awt.BorderLayout;
import java.awt.Component;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

import javax.swing.Icon;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;

import org.knime.core.data.DataCell;
import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataColumnSpecCreator;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTable;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.data.container.DataContainer;
import org.knime.core.data.def.DefaultRow;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.data.util.DataTableSpecExtractor.TypeNameFormat;
import org.knime.core.node.NodeView;
import org.knime.core.node.tableview.TableContentView;
import org.knime.core.node.tableview.TableView;
import org.knime.database.DBDataObject;
import org.knime.database.DBTableSpec;
import org.knime.database.model.DBColumn;

/**
 * Database data specification tab for the database output port view.
 *
 * @author Viktor Buria
 */
public class DBDataSpecificationView extends JPanel {

    private static final long serialVersionUID = 279315734173775575L;

    private static final int KNIME_TYPE_ICON_WIDTH = 18;

    private static final int COLUMNS = 4;

    private static final int COLUMN_DB_TYPE = 0;

    private static final int COLUMN_DB_TYPE_NAME = 1;

    private static final int COLUMN_KNIME_TYPE = 2;

    private static final int COLUMN_INDEX = 3;

    /**
     * Constructs a {@link DBDataSpecificationView}.
     *
     * @param data a {@link DBDataObject} to display
     */
    public DBDataSpecificationView(final DBDataObject data) {
        Objects.requireNonNull(data, "data");

        setLayout(new BorderLayout());
        setBackground(NodeView.COLOR_BACKGROUND);

        final DataTable dataTable = createDataTable(data, TypeNameFormat.DISPLAY_NAME);

        final TableContentView contentView = createKNIMETypeWithIconContentView(data.getKNIMETableSpec());
        final TableView specView = new TableView(contentView);
        specView.getContentModel().setSortingAllowed(true);
        specView.setShowIconInColumnHeader(false);
        specView.setShowColorInfo(false);
        specView.getHeaderTable().setShowColorInfo(false);

        specView.setDataTable(dataTable);
        specView.getHeaderTable().sizeWidthToFit();
        updateKnimeTypeColumnWidth(contentView);

        final String title = createTitle(data.getDBTableSpec().getColumnCount());
        specView.getHeaderTable().setColumnName(title);
        setName("DB Spec - " + title);

        add(specView);
    }

    /**
     * Returns the {@link DataTableSpec} of the data specification table.
     *
     * @return the {@link DataTableSpec}
     * @see #createDataTable(DBDataObject)
     * @since 4.6
     */
    public static DataTableSpec createTableSpec() {
        final DataColumnSpec[] columnSpecs = new DataColumnSpec[COLUMNS];
        columnSpecs[COLUMN_DB_TYPE] = new DataColumnSpecCreator("DB Type", StringCell.TYPE).createSpec();
        columnSpecs[COLUMN_DB_TYPE_NAME] = new DataColumnSpecCreator("DB Type Name", StringCell.TYPE).createSpec();
        columnSpecs[COLUMN_KNIME_TYPE] = new DataColumnSpecCreator("KNIME Type", StringCell.TYPE).createSpec();
        columnSpecs[COLUMN_INDEX] = new DataColumnSpecCreator("Column Index", IntCell.TYPE).createSpec();
        return new DataTableSpec(columnSpecs);
    }

    /**
     * Return the {@link DataTable} with the column names and types.
     *
     * @param dataObject {@link DBDataObject} to extract the {@link DataTable}
     * @return the {@link DataTable} with the column names and types
     * @see #createTableSpec()
     * @since 4.6
     * @deprecated use {@link #createDataTable(DBDataObject, TypeNameFormat)} instead
     */
    @Deprecated(since = "5.5")
    public static DataTable createDataTable(final DBDataObject dataObject) {
        return createDataTable(dataObject, TypeNameFormat.LEGACY_DISPLAY_NAME);
    }

    /**
     * Return the {@link DataTable} with the column names and types. Allows to specify the format of the type name.
     *
     * @param dataObject {@link DBDataObject} to extract the {@link DataTable}
     * @param typeNameFormat {@link TypeNameFormat} to use for the KNIME type name
     * @return the {@link DataTable} with the column names and types
     * @since 5.5
     */
    public static DataTable createDataTable(final DBDataObject dataObject, final TypeNameFormat typeNameFormat) {
        final DataTableSpec tableSpec = createTableSpec();
        final DBTableSpec dbTableSpec = dataObject.getDBTableSpec();
        final DataTableSpec knimeTableSpec = dataObject.getKNIMETableSpec();

        final int rowCount = dbTableSpec.getColumnCount();
        final DataContainer result = new DataContainer(tableSpec);
        final Set<String> uniqueColNames = new HashSet<>(rowCount);
        for (int i = 0; i < rowCount; i++) {
            final DataCell[] dataCells = new DataCell[COLUMNS];
            final DBColumn dbColumn = dbTableSpec.getColumns()[i];
            final DataType knimeType = knimeTableSpec.getColumnSpec(i).getType();
            @SuppressWarnings("deprecation")
            final String knimeTypeName = switch (typeNameFormat) {
                case LEGACY_DISPLAY_NAME -> knimeType.getLegacyName();
                case DISPLAY_NAME -> knimeType.getName();
                case IDENTIFIER -> knimeType.getIdentifier();
            };
            dataCells[COLUMN_DB_TYPE] = new StringCell(dbColumn.getColumnType().getName());
            dataCells[COLUMN_DB_TYPE_NAME] = new StringCell(dbColumn.getColumnTypeName());
            dataCells[COLUMN_KNIME_TYPE] = new StringCell(knimeTypeName);
            dataCells[COLUMN_INDEX] = new IntCell(i);
            final String colName = dbColumn.getName().trim();
            String uniqueColName = colName;
            int uniquifier = 1;
            while (!uniqueColNames.add(uniqueColName)) {
                uniqueColName = colName + " (#" + uniquifier++ + ")";
            }
            final DataRow dataRow = new DefaultRow(uniqueColName, dataCells);
            result.addRowToTable(dataRow);
        }
        result.close();
        return result.getTable();
    }

    private static TableContentView createKNIMETypeWithIconContentView(final DataTableSpec tableSpec) {
        final int count = tableSpec.getNumColumns();
        final Icon[] icons = new Icon[count];
        for (int i = 0; i < count; i++) {
            final DataType knimeType = tableSpec.getColumnSpec(i).getType();
            icons[i] = knimeType.getIcon();
        }

        final DefaultTableCellRenderer knimeTypeRenderer = new DefaultTableCellRenderer() {
            private static final long serialVersionUID = 8875800547078399938L;

            @Override
            public Component getTableCellRendererComponent(final JTable table, final Object value,
                final boolean isSelected, final boolean hasFocus, final int row, final int column) {

                final DefaultTableCellRenderer rendered =
                    (DefaultTableCellRenderer)super.getTableCellRendererComponent(table, value, isSelected, hasFocus,
                        row, column);

                if (column == COLUMN_KNIME_TYPE && row > -1 && row <= icons.length) {
                    rendered.setIcon(icons[row]);
                }
                return rendered;
            }
        };

        return new TableContentView() {
            private static final long serialVersionUID = -8487514572747944278L;

            @Override
            public TableCellRenderer getCellRenderer(final int row, final int column) {
                return column == COLUMN_KNIME_TYPE ? knimeTypeRenderer : super.getCellRenderer(row, column);
            }
        };
    }

    private static void updateKnimeTypeColumnWidth(final TableContentView contentView) {
        final TableColumn knimeTypeColumn = contentView.getColumnModel().getColumn(COLUMN_KNIME_TYPE);
        knimeTypeColumn.setPreferredWidth(knimeTypeColumn.getPreferredWidth() + KNIME_TYPE_ICON_WIDTH);
        knimeTypeColumn.setWidth(knimeTypeColumn.getWidth() + KNIME_TYPE_ICON_WIDTH);
    }

    private static String createTitle(final int numOfCols) {
        return "Column" + (numOfCols > 1 ? "s: " : ": ") + numOfCols;
    }

}
