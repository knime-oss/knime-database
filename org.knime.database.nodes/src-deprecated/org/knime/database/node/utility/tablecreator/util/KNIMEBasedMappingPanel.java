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

package org.knime.database.node.utility.tablecreator.util;

import java.awt.event.ActionEvent;
import java.sql.SQLType;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.TreeMap;

import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPopupMenu;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableColumnModel;

import org.knime.base.data.aggregation.dialogutil.BooleanCellRenderer;
import org.knime.base.data.aggregation.dialogutil.type.DataTypeNameSorter;
import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.data.DataTypeRegistry;
import org.knime.core.data.collection.ListCell;
import org.knime.core.data.collection.SetCell;
import org.knime.database.datatype.mapping.DBTypeMappingService;

/**
 * Panel used to map columns to SQL data types based on the KNIME data type of the columns.
 *
 * @author Mor Kalla
 */
@Deprecated
public class KNIMEBasedMappingPanel extends AbstractTablePanel {

    private static final long serialVersionUID = 1L;

    private static final String DEFAULT_TITLE = "KNIME-Based SQL Type Mapping";

    private static final int NOT_NULL_SIZE = 60;

    private SQLTypeCellEditor m_sqlTypeEditor;

    private KNIMETypeCellEditor m_knimeTypeEditor;

    private DBTypeMappingService<?, ?> m_dbTypeMappingService;

    /**
     * Creates a new instance of KnimeBasedMappingPanel.
     *
     * @param key key used to store settings to NodeSettingsWO
     * @param config {@link DBTableCreatorConfiguration} to store all of the settings
     */
    public KNIMEBasedMappingPanel(final String key, final DBTableCreatorConfiguration config) {
        this(key, config, null, null, null);
    }

    /**
     * Creates a new instance of KnimeBasedMappingPanel.
     *
     * @param key key used to store settings to NodeSettingsWO
     * @param config {@link DBTableCreatorConfiguration} to store all of the settings
     * @param addButtonText text of the add button
     * @param removeButtonText text of the remove button
     * @param removeAllButtonText text of the removeAll button
     */
    public KNIMEBasedMappingPanel(final String key, final DBTableCreatorConfiguration config,
        final String addButtonText, final String removeButtonText, final String removeAllButtonText) {
        super(key, DEFAULT_TITLE, config, createTableModel(key, config), addButtonText, removeButtonText,
            removeAllButtonText);
    }

    private static KNIMEBasedMappingPanelTableModel createTableModel(final String key,
        final DBTableCreatorConfiguration config) {
        return new KNIMEBasedMappingPanelTableModel(KNIMEBasedMappingElement.COLUMN_NAMES,
            KNIMEBasedMappingElement.COLUMN_CLASSES, config.getRowElements(key));
    }

    @Override
    protected void adaptTableColumnModel(final TableColumnModel columnModel) {
        // Adapts column "SQL-Type"
        final SQLTypeEditorContainer sqlTypeEditorContainer = getConfig().getSQLTypeEditorContainer();
        m_sqlTypeEditor =
            sqlTypeEditorContainer.getSqlTypeCellEditor(getKey(), KNIMEBasedMappingElement.COLUMN_IDX_KNIME_TYPE);

        columnModel.getColumn(KNIMEBasedMappingElement.COLUMN_IDX_SQL_TYPE).setCellEditor(m_sqlTypeEditor);

        // Adapts column "Knime-Type"
        m_knimeTypeEditor = new KNIMETypeCellEditor();
        columnModel.getColumn(KNIMEBasedMappingElement.COLUMN_IDX_KNIME_TYPE).setCellEditor(m_knimeTypeEditor);
        columnModel.getColumn(KNIMEBasedMappingElement.COLUMN_IDX_KNIME_TYPE)
            .setCellRenderer(new DefaultTableCellRenderer() {

                private static final long serialVersionUID = 1L;

                @Override
                protected void setValue(final Object value) {
                    final DataType dt = (DataType)value;
                    if (dt == null) {
                        setText("");
                    } else {
                        setText(dt.toString());
                        setIcon(dt.getIcon());
                    }
                }
            });

        // Adapts column "Not Null"
        final int colIdx = KNIMEBasedMappingElement.COLUMN_IDX_NOT_NULL;
        columnModel.getColumn(colIdx).setCellRenderer(
            new BooleanCellRenderer("Tick if the columns that have the selected knime type should be not null"));
        columnModel.getColumn(colIdx).setMinWidth(NOT_NULL_SIZE);
        columnModel.getColumn(colIdx).setMaxWidth(NOT_NULL_SIZE);
    }

    @Override
    protected RowElement createRowElement() {
        final DataType dataType = m_knimeTypeEditor.getNextItem();
        if (dataType != null) {
            if (m_knimeTypeEditor.isItemAvailable()) {
                setEnabledAddButton(false);
            }

            final SQLType sqlType = m_dbTypeMappingService.getDefaultSQLType();
            return new KNIMEBasedMappingElement(dataType,
                new SQLTypeUI(sqlType, m_dbTypeMappingService.getColumnType(sqlType)));
        }

        return null;
    }

    @Override
    public void onLoad() {
        super.onLoad();

        m_knimeTypeEditor.setKNIMETypes(getKNIMETypes(getConfig().getTableSpec(), m_dbTypeMappingService));
        m_knimeTypeEditor.removeAllFromHash();
        for (RowElement elem : getTableModel().getElements()) {
            final DataType dt = ((KNIMEBasedMappingElement)elem).getKnimeType();
            m_knimeTypeEditor.addItemToHash(dt);
        }

        if (m_knimeTypeEditor.isItemAvailable()) {
            setEnabledAddButton(false);
        }
    }

    private static List<DataType> getKNIMETypes(final DataTableSpec spec,
        final DBTypeMappingService<?, ?> dbTypeMappingService) {

        Collection<DataType> basicTypes = DataTypeRegistry.getInstance().availableDataTypes();
        if (dbTypeMappingService != null) {
            basicTypes = dbTypeMappingService.getKnimeSourceTypes();
        }

        final Set<DataType> types = new HashSet<>(basicTypes);
        for (DataType type : basicTypes) {
            types.add(ListCell.getCollectionType(type));
            types.add(SetCell.getCollectionType(type));
        }
        //also add the types from the input spec if available
        if (spec != null) {
            for (DataColumnSpec colSpec : spec) {
                final DataType type = colSpec.getType();
                types.add(type);
                if (!type.isCollectionType()) {
                    types.add(ListCell.getCollectionType(type));
                    types.add(SetCell.getCollectionType(type));
                }
            }
        }
        final List<DataType> typeList = new ArrayList<>(types);
        typeList.sort(DataTypeNameSorter.getInstance());
        return typeList;
    }

    @Override
    public void onLoadAndSetDBTypeMappingService(final DBTypeMappingService<?, ?> dbTypeMappingService,
        final String dbType) {
        m_dbTypeMappingService = dbTypeMappingService;
        setTypeConverterUtilToTableModel(m_dbTypeMappingService);
        m_knimeTypeEditor.setKNIMETypes(getKNIMETypes(getConfig().getTableSpec(), dbTypeMappingService));
        super.onLoadAndSetDBTypeMappingService(dbTypeMappingService, dbType);
    }

    private void setTypeConverterUtilToTableModel(final DBTypeMappingService<?, ?> dbTypeMappingService) {
        ((KNIMEBasedMappingPanelTableModel)getTableModel()).setDBCreateTableTypeMapping(dbTypeMappingService);
    }

    @Override
    protected void onRemoveAction() {
        for (int idx : getTable().getSelectedRows()) {
            final KNIMEBasedMappingElement elem = (KNIMEBasedMappingElement)getTableModel().getElement(idx);
            m_knimeTypeEditor.removeItemFromHash(elem.getKnimeType());
        }
        if (!isEnabledAddButton()) {
            setEnabledAddButton(true);
        }
        super.onRemoveAction();
    }

    @Override
    protected void onRemoveAllAction() {
        m_knimeTypeEditor.removeAllFromHash();
        if (!isEnabledAddButton()) {
            setEnabledAddButton(true);
        }
        super.onRemoveAllAction();
    }

    @Override
    protected void createTablePopupMenu(final JPopupMenu menu) {
        createNoRowSelectedMenu(menu);
        menu.addSeparator();
        createToggleNotNullMenu(menu);
        menu.addSeparator();
        createSetToTypeMenu(menu);
        createSetToNewTypeMenu(menu);
    }

    @Override
    protected void createNoRowSelectedMenu(final JPopupMenu menu) {
        createSelectKnimeTypesMapTo(menu);
    }

    /**
     * Creates pop up menu to select all KNIME data types that map to a specified type.
     *
     * @param menu the parent pop up menu to attach the menu items
     */
    private void createSelectKnimeTypesMapTo(final JPopupMenu menu) {
        final JMenu subMenu = new JMenu("Select knime types map to");
        menu.add(subMenu);

        // Store all data types used in the table and their corresponding row indices
        final Map<String, List<Integer>> typeRowIdxMapping = new TreeMap<>();
        for (int i = 0; i < getTableModel().getRowCount(); i++) {
            final KNIMEBasedMappingElement elem = (KNIMEBasedMappingElement)getTableModel().getElement(i);
            final SQLTypeUI type = elem.getSqlType();
            List<Integer> indices = typeRowIdxMapping.get(type.toString());
            if (indices == null) {
                indices = new ArrayList<>();
                indices.add(i);
                typeRowIdxMapping.put(type.toString(), indices);
            } else {
                indices.add(i);
            }
        }

        // Create menu items for all used data types and add their ActionListener
        for (Entry<String, List<Integer>> entry : typeRowIdxMapping.entrySet()) {
            final JMenuItem item = new JMenuItem(entry.getKey());
            item.addActionListener((final ActionEvent e) -> {
                // Select all knime types that map to the specified type
                getTable().clearSelection();
                for (int idx : entry.getValue()) {
                    getTable().addRowSelectionInterval(idx, idx);
                }
            });
            subMenu.add(item);
        }
    }

    /**
     * Creates pop up menu item to toggle not null options for all selected items.
     *
     * @param menu the parent pop up menu to attach the menu item
     */
    private void createToggleNotNullMenu(final JPopupMenu menu) {
        final JMenuItem item = new JMenuItem("Toggle not null options");
        item.addActionListener((final ActionEvent e) -> {
            for (final int row : getTable().getSelectedRows()) {
                final KNIMEBasedMappingElement elem = (KNIMEBasedMappingElement)getTableModel().getElement(row);
                getTableModel().setValueAt(!elem.isNotNull(), row, KNIMEBasedMappingElement.COLUMN_IDX_NOT_NULL);
            }
        });

        menu.add(item);
    }

    /**
     * Creates pop up menu to set all selected items to the specified type.
     *
     * @param menu the parent pop up menu to attach the menu items
     */
    private void createSetToTypeMenu(final JPopupMenu menu) {
        final JMenu subMenu = new JMenu("Set type to");
        menu.add(subMenu);
        final Set<String> typeHash = new HashSet<>();
        for (final int row : getTable().getSelectedRows()) {
            final KNIMEBasedMappingElement elem = (KNIMEBasedMappingElement)getTableModel().getElement(row);
            final String modelKey = elem.getKnimeType().toString();
            for (int i = 0; i < m_sqlTypeEditor.getSize(modelKey); i++) {
                final SQLTypeUI type = m_sqlTypeEditor.getElementAt(modelKey, i);
                if (typeHash.add(type.toString())) {
                    final JMenuItem item = new JMenuItem(type.toString());
                    item.addActionListener((final ActionEvent e) -> {
                        for (final int idx : getTable().getSelectedRows()) {
                            final KNIMEBasedMappingElement el =
                                (KNIMEBasedMappingElement)getTableModel().getElement(idx);
                            m_sqlTypeEditor.addElement(el.getKnimeType().toString(), type);
                            getTableModel().setValueAt(type, idx, KNIMEBasedMappingElement.COLUMN_IDX_SQL_TYPE);
                        }
                    });
                    subMenu.add(item);
                }
            }
        }
    }

    /**
     * Creates pop up menu to set all selected items to a newly created type.
     *
     * @param menu the parent pop up menu to attach the menu item
     */
    private void createSetToNewTypeMenu(final JPopupMenu menu) {
        final JMenuItem item = new JMenuItem("Set to a new type");
        item.addActionListener((final ActionEvent e) -> {
            // Shows an input dialog to allow user to input a new type
            String newType =
                JOptionPane.showInputDialog(menu, "Enter a new type: ", "Create New Type", JOptionPane.PLAIN_MESSAGE);

            if (newType == null) {
                // Do nothing, the user click cancel button
            } else if (newType.isEmpty()) {
                // Type cannot be empty, show error dialog
                JOptionPane.showMessageDialog(menu, "Type cannot be empty", "Error: Empty Type",
                    JOptionPane.ERROR_MESSAGE);
            } else { // Everything is okay, set to new type
                newType = newType.trim();

                for (final int row : getTable().getSelectedRows()) {
                    final KNIMEBasedMappingElement elem = (KNIMEBasedMappingElement)getTableModel().getElement(row);
                    m_sqlTypeEditor.addElement(elem.getKnimeType().toString(), new SQLTypeUI(newType));
                    getTableModel().setValueAt(newType, row, KNIMEBasedMappingElement.COLUMN_IDX_SQL_TYPE);
                }
            }
        });
        menu.add(item);
    }
}
