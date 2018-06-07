/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME GmbH, Konstanz, Germany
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
 *  KNIME and ECLIPSE being a combined program, KNIME GMBH herewith grants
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
 */
package org.knime.database.node.utility.tablecreator.util;

import java.awt.Component;
import java.awt.event.ActionEvent;
import java.sql.SQLType;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.stream.Collectors;

import javax.swing.ComboBoxModel;
import javax.swing.DefaultCellEditor;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JTable;
import javax.swing.event.PopupMenuEvent;
import javax.swing.event.PopupMenuListener;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.data.DataType;
import org.knime.core.node.util.StringHistory;
import org.knime.database.datatype.converter.registry.DBTypeConverterRegistry;

/**
 * Cell editor used the SQL data type in the table.
 *
 * @author Mor Kalla
 */
class SQLTypeCellEditor extends DefaultCellEditor {

    private static final long serialVersionUID = 1L;

    private static final int STRING_HISTORY_MAX_ENTRY = 50;

    private static final String STRING_HISTORY_DELIMITER = "|";

    /** Value that describes the case when no related column need for the cell editor. */
    static final int NO_RELATED_COLUMN = -1;

    private final int m_relatedColumn;

    private String m_relatedKey;

    private String m_dbIdentifier;

    private final Map<String, SQLTypeComboBoxModel> m_comboBoxModels = new HashMap<>();

    private static final String DEFAULT_MODEL_KEY = "modelKey";

    private JTable m_table;

    private int m_row;

    private int m_col;

    /**
     * Creates a new instance of SQLTypeCellEditor.
     */
    SQLTypeCellEditor() {
        this(NO_RELATED_COLUMN);
    }

    /**
     * Creates a new instance of SQLTypeCellEditor.
     *
     * @param relatedColumn the index of the related column
     */
    SQLTypeCellEditor(final int relatedColumn) {
        this(new JComboBox<String>(), relatedColumn);
    }

    private SQLTypeCellEditor(final JComboBox<String> comboBox, final int relatedColumn) {
        super(comboBox);
        initializeComboBox(comboBox);
        m_relatedColumn = relatedColumn;
        m_relatedKey = DEFAULT_MODEL_KEY;
    }

    private void initializeComboBox(final JComboBox<String> comboBox) {
        comboBox.setEditable(true);

        comboBox.addActionListener((final ActionEvent ev) -> {
            if (ev.getActionCommand().equals("comboBoxEdited")) {
                final Object item = comboBox.getEditor().getItem();
                final SQLTypeUI elem = new SQLTypeUI(item.toString().trim());
                m_table.setValueAt(elem, m_row, m_col);
                addElement(m_relatedKey.toString(), elem);
            }
        });

        comboBox.addPopupMenuListener(new PopupMenuListener() {

            @Override
            public void popupMenuWillBecomeVisible(final PopupMenuEvent e) {
                comboBox.getEditor().getEditorComponent().setEnabled(false);
            }

            @Override
            public void popupMenuWillBecomeInvisible(final PopupMenuEvent e) {
                comboBox.getEditor().getEditorComponent().setEnabled(true);
            }

            @Override
            public void popupMenuCanceled(final PopupMenuEvent e) {

            }
        });
    }

    @Override
    public Component getTableCellEditorComponent(final JTable table, final Object value, final boolean isSelected,
        final int row, final int column) {
        final ComboBoxModel<SQLTypeUI> comboBoxModel = getComboboxModelForRow(table, row, value);
        @SuppressWarnings("unchecked")
        final JComboBox<SQLTypeUI> comboBox = (JComboBox<SQLTypeUI>)getComponent();
        comboBox.setModel(comboBoxModel);
        comboBox.setSelectedItem(value);
        m_table = table;
        m_row = row;
        m_col = column;
        return comboBox;
    }

    private ComboBoxModel<SQLTypeUI> getComboboxModelForRow(final JTable table, final int row, final Object value) {
        if (m_relatedColumn == NO_RELATED_COLUMN) {
            return m_comboBoxModels.get(DEFAULT_MODEL_KEY);
        }

        //  Use the value from the related column to do the lookup for the model
        m_relatedKey = table.getModel().getValueAt(row, m_relatedColumn).toString();
        SQLTypeComboBoxModel comboBoxModel = m_comboBoxModels.get(m_relatedKey);
        if (comboBoxModel == null) {
            final Collection<SQLTypeUI> options = new LinkedList<>();
            options.add((SQLTypeUI)value);
            comboBoxModel = new SQLTypeComboBoxModel(options);
            m_comboBoxModels.put(m_relatedKey, comboBoxModel);
        }
        return comboBoxModel;
    }

    /**
     * Adds a new user-defined SQL data type to the list retrieved using the given key.
     *
     * @param modelKey key to retrieve the list from map
     * @param element the SQL data type to add
     */
    void addElement(final String modelKey, final SQLTypeUI element) {
        if (m_comboBoxModels.get(modelKey) == null) {
            m_comboBoxModels.put(modelKey, new SQLTypeComboBoxModel());
        }
        m_comboBoxModels.get(modelKey).addElement(element);
    }

    /**
     * Adds a new user-defined SQL data type to the list retrieved using the default key.
     *
     * @param element the SQL data type to add
     */
    void addElement(final SQLTypeUI element) {
        validateMethod();
        addElement(DEFAULT_MODEL_KEY, element);
    }

    /**
     * Returns the SQL data type at specified index in the list retrieved using the given key.
     *
     * @param modelKey key to retrieve the SQL data type list
     * @param index index of the SQL data type in the list
     * @return the {@link SQLTypeUI} object
     */
    SQLTypeUI getElementAt(final String modelKey, final int index) {
        if (m_comboBoxModels.get(modelKey) == null) {
            return null;
        }
        return m_comboBoxModels.get(modelKey).getElementAt(index);
    }

    /**
     * Returns the SQL data type at specified index in the list retrieved using the default key.
     *
     * @param index index of the SQL data type in the list
     * @return the SQL data type
     */
    SQLTypeUI getElementAt(final int index) {
        validateMethod();
        return getElementAt(DEFAULT_MODEL_KEY, index);
    }

    /**
     * Return the selected item by default key.
     *
     * @return the selected item
     */
    String getSelectedItem() {
        validateMethod();
        return getSelectedItem(DEFAULT_MODEL_KEY);
    }

    /**
     * Return the selected item by key.
     *
     * @param modelKey the key of the model
     * @return the selected item by key, or {@code null} if it doesn't exist
     */
    String getSelectedItem(final String modelKey) {
        if (m_comboBoxModels.get(modelKey) == null) {
            return null;
        }
        return m_comboBoxModels.get(modelKey).getSelectedItem().toString();
    }

    /**
     * Returns the number of elements in the list retrieved using the given key.
     *
     * @param modelKey key used to retrieve the list
     * @return the number of elements in the list
     */
    int getSize(final String modelKey) {
        if (m_comboBoxModels.get(modelKey) == null) {
            return -1;
        }
        return m_comboBoxModels.get(modelKey).getSize();
    }

    /**
     * Returns the number of elements in the list retrieved using the default key.
     *
     * @return the number of elements in the list
     */
    int getSize() {
        validateMethod();
        return getSize(DEFAULT_MODEL_KEY);
    }

    /**
     * A helper method to verify that the default key can be used to retrieve the list of SQL data types from the map.
     */
    private void validateMethod() {
        if (m_relatedColumn != NO_RELATED_COLUMN && m_comboBoxModels.size() > 1) {
            throw new IllegalArgumentException("there are more than 1 model.");
        }
    }

    /**
     * Saves all SQL data types to StringHistory.
     */
    void saveSettings() {
        final String historyId = createHistoryId(m_dbIdentifier);
        final StringHistory sh = StringHistory.getInstance(historyId, STRING_HISTORY_MAX_ENTRY);
        for (Entry<String, SQLTypeComboBoxModel> entry : m_comboBoxModels.entrySet()) {
            final String history = entry.getKey() + STRING_HISTORY_DELIMITER;
            final SQLTypeComboBoxModel model = entry.getValue();
            for (int i = 0; i < model.getSize(); i++) {
                if (model.getElementAt(i).isManuallyAdded()) {
                    sh.add(history + model.getElementAt(i));
                }
            }
        }
    }

    /**
     * Loads SQL data types from StringHistory.
     *
     * @param key identifier used to get the corresponding StringHistory
     * @param dbTypeConverterRegistry the {@link DBTypeConverterRegistry} object
     */
    void loadSettings(final String key, final DBTypeConverterRegistry dbTypeConverterRegistry) {

        m_dbIdentifier = key;
        m_comboBoxModels.clear();
        loadItemsFromStringHistoryToModel();
        loadItemsToModel(dbTypeConverterRegistry);

    }

    private void loadItemsFromStringHistoryToModel() {
        final String historyId = createHistoryId(m_dbIdentifier);
        final String[] data = StringHistory.getInstance(historyId, STRING_HISTORY_MAX_ENTRY).getHistory();
        for (String elem : data) {
            final String[] history = elem.split("\\" + STRING_HISTORY_DELIMITER);
            addElement(history[0].trim(), new SQLTypeUI(history[1].trim()));
        }
    }

    private void loadItemsToModel(final DBTypeConverterRegistry dbTypeConverterRegistry) {
        if (m_relatedColumn == NO_RELATED_COLUMN) {
            final List<SQLTypeUI> sqlTypesUI = mapSQLTypeToSQLTypeUI(dbTypeConverterRegistry.getSqlTypes());
            createNewModelOrAddItemsToExisting(DEFAULT_MODEL_KEY, sqlTypesUI);
        } else {
            for (Entry<DataType, List<SQLType>> entry : dbTypeConverterRegistry.getSqlTypesMap().entrySet()) {
                final List<SQLTypeUI> sqlTypesUI = mapSQLTypeToSQLTypeUI(entry.getValue());
                final String dataKey = entry.getKey().toString();
                createNewModelOrAddItemsToExisting(dataKey, sqlTypesUI);
            }
        }
    }

    private void createNewModelOrAddItemsToExisting(final String dataKey, final List<SQLTypeUI> sqlTypesUI) {
        if (m_comboBoxModels.containsKey(dataKey)) {
            addItemsToExistingModel(dataKey, sqlTypesUI);
        } else {
            putModelToModelsMap(dataKey, sqlTypesUI);
        }
    }

    private void addItemsToExistingModel(final String dataKey, final List<SQLTypeUI> sqlTypesUI) {
        for (SQLTypeUI sqlType : sqlTypesUI) {
            m_comboBoxModels.get(dataKey).addElement(sqlType);
        }
    }

    private void putModelToModelsMap(final String key, final List<SQLTypeUI> sqlTypesUI) {
        final SQLTypeComboBoxModel model = new SQLTypeComboBoxModel(sqlTypesUI);
        m_comboBoxModels.put(key, model);
    }

    /**
     * Maps the {@code SQLType}s to {@code SQLTypeUI}s.
     *
     * @param sqlTypes the given {@link SQLType}s
     * @return the {@link SQLTypeUI}s from the given {@link SQLType}s
     */
    public List<SQLTypeUI> mapSQLTypeToSQLTypeUI(final List<SQLType> sqlTypes) {
        return sqlTypes.stream().map(type -> new SQLTypeUI(type)).collect(Collectors.toList());
    }

    /**
     * Creates a history id for StringHistory.
     *
     * @param identifier identifier used to create the history id
     * @return a history id for StringHistory
     */
    private String createHistoryId(final String identifier) {
        return this.getClass().getCanonicalName() + "_" + identifier;
    }

    /**
     * Creates a new instance of SQLTypeComboBoxModel.
     *
     * @author Budi Yanto, KNIME.com
     */
    private static final class SQLTypeComboBoxModel extends DefaultComboBoxModel<SQLTypeUI> {

        private static final long serialVersionUID = 1L;

        /**
         * Creates a new instance of SQLTypeComboBoxModel.
         */
        private SQLTypeComboBoxModel() {
            super();
        }

        /**
         * Creates a new instance of SQLTypeComboBoxModel.
         *
         * @param elements elements used to initialize the SQLTypeComboBoxModel
         */
        private SQLTypeComboBoxModel(final Collection<SQLTypeUI> elements) {
            for (SQLTypeUI elem : elements) {
                addElement(elem);
            }
        }

        @Override
        public void addElement(final SQLTypeUI sqlTypeUI) {
            insertElementAt(sqlTypeUI, 0);
        }

        /**
         * Adds an {@code SQLTypeUI} item according to its ordering. Derived implementations of this method should also
         * notify all registered {@code ListDataListener}s about the item having been added.
         *
         * @param sqlTypeUI the {@code SQLTypeUI} item to be add.
         * @param ignored ignored location parameter from the interface.
         */
        @Override
        public void insertElementAt(final SQLTypeUI sqlTypeUI, final int ignored) {
            if (sqlTypeUI != null && !StringUtils.isBlank(sqlTypeUI.toString())) {
                if (getIndexOf(sqlTypeUI) < 0) { // Object doesn't exist in the list
                    // Determine where to insert element to keep model in sorted order
                    int index = 0;
                    for (; index < getSize(); index++) {
                        final SQLTypeUI elem = getElementAt(index);
                        if (elem.compareTo(sqlTypeUI) > 0) {
                            break;
                        }
                    }
                    super.insertElementAt(sqlTypeUI, index);
                }
                setSelectedItem(sqlTypeUI);
            } else {
                // Select the first item in the list if the inserted object is null or empty
                setSelectedItem(getElementAt(0));
            }
        }
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public boolean stopCellEditing() {
        final JComboBox<SQLTypeUI> comboBox = (JComboBox<SQLTypeUI>)getComponent();
        final DefaultComboBoxModel<SQLTypeUI> comboBoxModel = (DefaultComboBoxModel)comboBox.getModel();

        final String newValueString = comboBox.getEditor().getItem().toString();
        final SQLTypeUI newValue = new SQLTypeUI(newValueString);
        final int selectedIndex = comboBoxModel.getIndexOf(newValue);

        if (selectedIndex == -1) {
            comboBox.addItem(newValue);
            m_table.setValueAt(newValue, m_row, m_col);
            addElement(m_relatedKey.toString(), newValue);
        } else {
            comboBox.setSelectedIndex(selectedIndex);
        }

        return super.stopCellEditing();

    }

}
