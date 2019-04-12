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

package org.knime.node.datatype.mapping;

import static java.util.Objects.requireNonNull;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import javax.swing.Icon;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableModel;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataType;
import org.knime.core.data.convert.map.ConsumptionPath;
import org.knime.core.data.convert.map.Destination;
import org.knime.core.data.convert.map.ProductionPath;
import org.knime.core.data.convert.map.Source;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.util.SharedIcons;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.datatype.mapping.DataTypeMappingService;
import org.knime.datatype.mapping.ExternalDataColumnSpec;

/**
 * {@link TableModel} implementation for tables that contain data-type-to-data-type mappings.
 *
 * @param <X> the type whose instances describe the external data types.
 * @author Noemi Balassa
 */
public abstract class DataTypeMappingTableModel<X> extends AbstractTableModel {

    /**
     * Model for cells of data type mapping tables.
     *
     * @param <T> the type of the cell's value.
     * @author Noemi Balassa
     */
    static class DataTypeMappingTableCellModel<T extends Serializable> implements Serializable {
        private static final long serialVersionUID = -6989059085822730965L;

        private T m_value;

        private final Class<T> m_valueType;

        /**
         * Constructs a {@link DataTypeMappingTableCellModel}.
         *
         * @param valueType the {@link Class} that represents the type of the cell's value.
         */
        DataTypeMappingTableCellModel(final Class<T> valueType) {
            this.m_valueType = Objects.requireNonNull(valueType, "valueType");
        }

        /**
         * Gets the value of this cell.
         *
         * @return the cell value.
         */
        T getValue() {
            return m_value;
        }

        /**
         * Gets the possible values of this cell.
         *
         * @param table the table that contains this cell.
         * @param row the row that contains this cell.
         * @param rowIndex the row index of this cell at the time of the call.
         * @param columnIndex the column index of this cell at the time of the call.
         * @return the list of possible values.
         */
        List<T> getValues(final DataTypeMappingTableModel<?> table, final DataTypeMappingTableRowModel row,
            final int rowIndex, final int columnIndex) {
            throw new UnsupportedOperationException();
        }

        /**
         * Sets the value of this cell.
         *
         * @param row the row this cell is in.
         * @param value the value to set.
         */
        void setValue(final Object value, final DataTypeMappingTableRowModel row) {
            m_value = m_valueType.cast(value);
        }
    }

    /**
     * Model for rows of data type mapping tables.
     *
     * @author Noemi Balassa
     */
    static class DataTypeMappingTableRowModel implements Serializable {
        private static final long serialVersionUID = 2533611407884015912L;

        private final DataTypeMappingTableCellModel<?>[] m_cells;

        private DataTypeMappingTableRowType m_rowType;

        private final String m_toolTipText;

        private final boolean m_valid;

        /**
         * Constructs a {@link DataTypeMappingTableRowModel}.
         *
         * @param rowType the type of the row.
         * @param valid the indicator of whether the row is valid.
         * @param errorMessages the messages describing the errors that make the rule invalid.
         * @param cells the cells of the row.
         */
        DataTypeMappingTableRowModel(final DataTypeMappingTableRowType rowType, final boolean valid,
            final Collection<String> errorMessages, final DataTypeMappingTableCellModel<?>... cells) {
            m_rowType = requireNonNull(rowType, "rowType");
            m_valid = valid;
            if (errorMessages.isEmpty()) {
                m_toolTipText = null;
            } else {
                final StringBuilder toolTipText = new StringBuilder("<html>");
                for (final String errorMessage : errorMessages) {
                    toolTipText.append("<p>").append(errorMessage).append("</p>");
                }
                m_toolTipText = toolTipText.append("</html>").toString();
            }
            m_cells = cells;
        }

        /**
         * Gets the row type.
         *
         * @return a {@link DataTypeMappingTableRowType} object.
         */
        public DataTypeMappingTableRowType getRowType() {
            return m_rowType;
        }

        /**
         * Gets the tool tip text of this row.
         *
         * @return a string or {@code null}.
         */
        public String getToolTipText() {
            return m_toolTipText;
        }

        /**
         * Gets the value of the cell at the specified column index.
         *
         * @param columnIndex the column index of the cell.
         * @return the value of the cell in this row at the column index.
         */
        Object getValueAt(final int columnIndex) {
            return m_cells[columnIndex].getValue();
        }

        /**
         * Gets the possible values of the cell at the specified column index.
         *
         * @param table the table that contains this row.
         * @param rowIndex the row index of the cell whose possible values are to be queried.
         * @param columnIndex the column index of the cell whose possible values are to be queried.
         * @return the list of possible values of the cell in this row at the column index.
         */
        @SuppressWarnings("unchecked")
        List<Object> getValuesAt(final DataTypeMappingTableModel<?> table, final int rowIndex, final int columnIndex) {
            return (List<Object>)m_cells[columnIndex].getValues(table, this, rowIndex, columnIndex);
        }

        /**
         * Gets whether this row model is valid or not.
         *
         * @return {@code true} iff this row is valid.
         */
        public boolean isValid() {
            return m_valid;
        }

        /**
         * Sets the row type.
         *
         * @param rowType the row type to set.
         */
        public void setRowType(final DataTypeMappingTableRowType rowType) {
            m_rowType = rowType;
        }

        /**
         * Sets the value of the cell at the specified column index.
         *
         * @param value the value to set.
         * @param columnIndex the column index of the cell.
         */
        void setValueAt(final Object value, final int columnIndex) {
            m_cells[columnIndex].setValue(value, this);
        }
    }

    /**
     * The name for the column that contains KNIME types.
     */
    public static final String COLUMN_NAME_KNIME_TYPE = "KNIME Type";

    /**
     * The name for columns that contain destination types to map to.
     */
    public static final String COLUMN_NAME_MAPPING = "Mapping";

    /**
     * A comparator of objects' {@linkplain Object#toString() string representations} that handles {@code null} values
     * by moving them last.
     */
    static final Comparator<Object> LIST_COMPARATOR = new Comparator<Object>() {
        @Override
        public int compare(final Object o1, final Object o2) {
            if (o1 == o2) {
                return 0;
            }
            if (o1 == null) {
                return 1;
            }
            if (o2 == null) {
                return -1;
            }
            return o1.toString().compareTo(o2.toString());
        }
    };

    /**
     * An unmodifiable list that contains only the empty value.
     */
    public static final List<String> VALUES_EMPTY_ONLY = Collections.singletonList("");

    /**
     * An unmodifiable list that contains only the empty consumption path cell value.
     */
    public static final List<ConsumptionPathCellValue> VALUES_EMPTY_CONSUMPTION_PATH_ONLY =
        Collections.singletonList(ConsumptionPathCellValue.EMPTY);

    /**
     * An unmodifiable list that contains only the empty production path cell value.
     */
    public static final List<ProductionPathCellValue> VALUES_EMPTY_PRODUCTION_PATH_ONLY =
        Collections.singletonList(ProductionPathCellValue.EMPTY);

    private static final long serialVersionUID = -5750887035700405460L;

    private static final Icon ICON_DELETE_ROW = SharedIcons.DELETE_TRASH.get();

    private static final Icon ICON_RESET_ROW = SharedIcons.RESET.get();

    /**
     * Checks that {@code value} is not {@code null} or <em>blank</em>.
     *
     * @param value the value to check.
     * @param name the name identifying {@code value} to construct messages with if an exception needs to be thrown.
     * @return {@code value}.
     * @throws IllegalArgumentException if {@code value} is <em>blank</em>.
     * @throws NullPointerException if {@code value} is {@code null}.
     */
    static String requireNonBlank(final String value, final String name) {
        if (StringUtils.isBlank(Objects.requireNonNull(value, name))) {
            throw new IllegalArgumentException(name + " must not be blank.");
        }
        return value;
    }

    private final String[] m_columnHeaderNames;

    private final int m_columnCount;

    private Collection<ExternalDataColumnSpec<X>> m_externalSourceColumns;

    private Collection<DataColumnSpec> m_knimeSourceColumns;

    /**
     * The index of the column that contains the <em>add row</em> header and <em>delete row</em> cells.
     */
    private final int m_lastColumnColumnIndex;

    private final Supplier<DataTypeMappingService<X, ?, ?>> m_mappingServiceSupplier;

    private final List<DataTypeMappingTableRowModel> m_rows = new ArrayList<>();

    private final SettingsModelDataTypeMapping<X> m_settingsModel;

    private Collection<String> m_sourceColumnNames;

    private DataTypeMappingConfiguration<X> m_inputDataTypeMappingConfiguration;

    /**
     * Constructs a {@link DataTypeMappingTableModel}.
     *
     * @param settingsModel the model of the data type mapping settings.
     * @param mappingServiceSupplier a function that returns a data type mapping service.
     * @param columnNames the names of the columns before the last, <em>add/delete rows</em> column.
     */
    DataTypeMappingTableModel(final SettingsModelDataTypeMapping<X> settingsModel,
        final Supplier<DataTypeMappingService<X, ?, ?>> mappingServiceSupplier, final String... columnNames) {
        m_settingsModel = Objects.requireNonNull(settingsModel, "settingsModel");
        m_mappingServiceSupplier = Objects.requireNonNull(mappingServiceSupplier, "mappingServiceSupplier");
        int columnCount = columnNames.length;
        for (int i = 0; i < columnCount; i++) {
            requireNonBlank(columnNames[i], "columnNames[" + i + ']');
        }
        // The last column is used for adding and deleting rows.
        m_lastColumnColumnIndex = columnCount;
        ++columnCount;
        m_columnHeaderNames = Arrays.copyOf(columnNames, columnCount);
        m_columnCount = columnCount;
    }

    /**
     * Appends a new row to the end of the tabular data.
     */
    public void addRow() {
        final int index = m_rows.size();
        m_rows.add(createRow(DataTypeMappingTableRowType.NEW, null));
        fireTableRowsInserted(index, index);
    }

    /**
     * Adds the rows of this table to a mapping configuration.
     *
     * @param configuration the configuration that is to contain the data type mapping rules.
     * @throws InvalidSettingsException the values to be added are not valid.
     */
    public void addRowsTo(final DataTypeMappingConfiguration<X> configuration) throws InvalidSettingsException {

        validateDuplications(m_rows);

        for (final DataTypeMappingTableRowModel row : m_rows) {
            if (!isRowEmpty(row) && (row.getRowType() == DataTypeMappingTableRowType.CHANGED
                || row.getRowType() == DataTypeMappingTableRowType.NEW)) {
                addRule(row, configuration);
            }
        }
    }

    /**
     * Gets the row type by row index.
     *
     * @param rowIndex the index of the row
     * @return the {@link DataTypeMappingTableRowType} object
     */
    public DataTypeMappingTableRowType getRowType(final int rowIndex) {
        return m_rows.get(rowIndex).getRowType();
    }

    /**
     * Sets the received configuration that contains the data type mapping rules.
     *
     * @param inputDataTypeMappingConfiguration the {@link DataTypeMappingConfiguration} object to set.
     */
    public void
        setInputDataTypeMappingConfiguration(final DataTypeMappingConfiguration<X> inputDataTypeMappingConfiguration) {
        m_inputDataTypeMappingConfiguration = inputDataTypeMappingConfiguration;
    }

    @Override
    public Class<?> getColumnClass(final int columnIndex) {
        return columnIndex == m_lastColumnColumnIndex ? Icon.class : String.class;
    }

    @Override
    public int getColumnCount() {
        return m_columnCount;
    }

    @Override
    public String getColumnName(final int column) {
        return m_columnHeaderNames[column];
    }

    /**
     * Gets the direction of the data type mapping.
     *
     * @return the direction of the data type mapping.
     */
    public final DataTypeMappingDirection getDataTypeMappingDirection() {
        return m_settingsModel.getDataTypeMappingDirection();
    }

    /**
     * Gets the data type mapping settings model associated with this component.
     *
     * @return a {@link SettingsModelDataTypeMapping} object.
     */
    public SettingsModelDataTypeMapping<X> getDataTypeMappingModel() {
        return m_settingsModel;
    }

    @Override
    public int getRowCount() {
        return m_rows.size();
    }

    /**
     * Gets the tool tip text of the row at the speicified index.
     *
     * @param rowIndex the index of the row.
     * @return a string or {@code null}.
     */
    public String getRowToolTipText(final int rowIndex) {
        return m_rows.get(rowIndex).getToolTipText();
    }

    @Override
    public Object getValueAt(final int rowIndex, final int columnIndex) {

        final DataTypeMappingTableRowModel row = m_rows.get(rowIndex);
        if (columnIndex == m_lastColumnColumnIndex) {
            if (DataTypeMappingTableRowType.NEW == row.getRowType()) {
                return ICON_DELETE_ROW;
            } else if (DataTypeMappingTableRowType.CHANGED == row.getRowType()) {
                return ICON_RESET_ROW;
            }
            return null;
        }

        return row.getValueAt(columnIndex);
    }

    /**
     * Gets the possible values for a cell at {@code columnIndex} and {@code rowIndex}.
     *
     * @param rowIndex the row whose possible values are to be queried.
     * @param columnIndex the column whose possible values are to be queried.
     * @return the list of possible values at the specified cell.
     */
    public List<Object> getValuesAt(final int rowIndex, final int columnIndex) {
        return m_rows.get(rowIndex).getValuesAt(this, rowIndex, columnIndex);
    }

    /**
     * Gets all the values for the column at {@code columnIndex}, optionally except for the cell at {@code rowIndex}.
     *
     * @param rowIndex the row whose value is to be omitted from the result. Use {@code -1} to include every row.
     * @param columnIndex the column whose values are to be queried.
     * @return the values at the specified column.
     */
    public List<Object> getValuesOfColumnAt(final int rowIndex, final int columnIndex) {
        final boolean everyRow = rowIndex == -1;
        final List<DataTypeMappingTableRowModel> rows = m_rows;
        final int size = rows.size();
        if (!everyRow && rowIndex < 0 || rowIndex >= size) {
            throw new IndexOutOfBoundsException("rowIndex is not within [-1," + size + "): " + rowIndex);
        }
        if (columnIndex < 0 || columnIndex >= m_columnCount) {
            throw new IndexOutOfBoundsException("columnIndex is not within [0," + m_columnCount + "): " + columnIndex);
        }
        if (size == 0) {
            return Collections.emptyList();
        }
        final List<Object> values = new ArrayList<>(size - (rowIndex > 0 && rowIndex < size ? 1 : 0));
        for (int i = 0; i < size; i++) {
            if (i != rowIndex) {
                values.add(rows.get(i).getValueAt(columnIndex));
            }
        }
        return values;
    }

    @Override
    public boolean isCellEditable(final int rowIndex, final int columnIndex) {
        return columnIndex != m_lastColumnColumnIndex && isRowValid(rowIndex);
    }

    /**
     * Gets whether a custom value can be entered into a cell at {@code rowIndex} and {@code columnIndex}.
     * <p>
     * This property has meaning for cells that {@linkplain #getValuesAt have a collection of possible values} to choose
     * from.
     * </p>
     *
     * @param rowIndex the row of the cell.
     * @param columnIndex the column of the cell.
     * @return {@code true} iff it is allowed the enter a custom value into the cell.
     * @see #getValuesAt(int, int)
     */
    public boolean isCustomValueAllowed(final int rowIndex, final int columnIndex) {
        return false;
    }

    /**
     * Gets whether the row at the speicified index is valid.
     *
     * @param rowIndex the index of the row.
     * @return {@code true} iff the row is valid.
     */
    public boolean isRowValid(final int rowIndex) {
        return m_rows.get(rowIndex).isValid();
    }

    /**
     * Removes the row at the specified index.
     *
     * @param index the index of the row to be removed.
     */
    public void removeRow(final int index) {
        m_rows.remove(index);
        fireTableRowsDeleted(index, index);
    }

    /**
     * Sets all the rows in the table to reflect the rules in a mapping configuration.
     *
     * @param inputConfiguration the configuration that contains the input data type mapping rules.
     * @param configuration the configuration that contains the data type mapping rules.
     */
    public void setRowsFrom(final DataTypeMappingConfiguration<X> inputConfiguration,
        final DataTypeMappingConfiguration<X> configuration) {
        m_rows.clear();
        addRowsFrom(inputConfiguration, configuration);
        fireTableDataChanged();
    }

    /**
     * Resets the row status based on to the input configuration.
     *
     * @param rowIndex the index of the row to reset.
     */
    public void resetRow(final int rowIndex) {
        final DataTypeMappingTableRowModel row = m_rows.get(rowIndex);
        row.setRowType(DataTypeMappingTableRowType.INPUT);
        resetRowValue(row);
        fireTableRowsUpdated(rowIndex, rowIndex);
    }

    @Override
    public void setValueAt(final Object value, final int rowIndex, final int columnIndex) {
        final DataTypeMappingTableRowModel row = m_rows.get(rowIndex);
        row.setValueAt(value, columnIndex);
        updateRowStatus(row);
        fireTableRowsUpdated(rowIndex, rowIndex);
    }

    /**
     * Finds consumption path from row.
     *
     * @param row the given row object
     * @return the production paths if any
     */
    protected ProductionPath findProductionPath(final DataTypeMappingTableRowModel row) {
        final String externalTypeValue = (String)row.getValueAt(getSourceTypeColumnIndex());
        if (StringUtils.isBlank(externalTypeValue)) {
            throw new IllegalStateException(getColumnName(getSourceTypeColumnIndex()) + " must not be empty.");
        }
        final ProductionPathCellValue cellValue = (ProductionPathCellValue)row.getValueAt(getMappingColumnIndex());
        if (cellValue == ProductionPathCellValue.EMPTY) {
            throw new IllegalStateException(getColumnName(getMappingColumnIndex()) + " must not be empty.");
        }
        final ProductionPath productionPath = cellValue.getProductionPath();
        if (productionPath == null) {
            throw new IllegalStateException(getColumnName(getMappingColumnIndex()) + " contains invalid value.");
        }
        return productionPath;
    }

    /**
     * Finds KNIME type from row.
     *
     * @param row the given row object
     * @return the KNIME type if any
     */
    protected DataType findKnimeType(final DataTypeMappingTableRowModel row) {
        final DataTypeCellValue dataTypeValue = (DataTypeCellValue)row.getValueAt(getSourceTypeColumnIndex());
        if (dataTypeValue == DataTypeCellValue.EMPTY) {
            throw new IllegalStateException(getColumnName(getSourceTypeColumnIndex()) + " must not be empty.");
        }
        final DataType knimeType = dataTypeValue.getDataType();
        return knimeType;
    }

    /**
     * Gets the received data type mapping configuration. (Not to be mutated.)
     *
     * @return a {@link DataTypeMappingConfiguration} object
     */
    protected DataTypeMappingConfiguration<X> getInputDataTypeMappingConfiguration() {
        return m_inputDataTypeMappingConfiguration;
    }

    /**
     * Gets cell model for consumption path type mapping column.
     *
     * @return the cell model
     */
    protected DataTypeMappingTableCellModel<ConsumptionPathCellValue> getTypeMappingConsumptionPathCell() {
        return new DataTypeMappingTableCellModel<ConsumptionPathCellValue>(ConsumptionPathCellValue.class) {
            private static final long serialVersionUID = 0L;

            @Override
            protected List<ConsumptionPathCellValue> getValues(final DataTypeMappingTableModel<?> table,
                final DataTypeMappingTableRowModel row, final int rowIndex, final int columnIndex) {
                final DataTypeCellValue sourceValue = (DataTypeCellValue)row.getValueAt(getSourceTypeColumnIndex());
                final DataType sourceType = sourceValue.getDataType();
                final ConsumptionPathCellValue currentValue = getValue();
                if (sourceType == null) {
                    if (StringUtils.isBlank(sourceValue.toString()) || currentValue == ConsumptionPathCellValue.EMPTY) {
                        return Collections.emptyList();
                    }
                    final List<ConsumptionPathCellValue> values = new ArrayList<>(2);
                    values.add(ConsumptionPathCellValue.EMPTY);
                    values.add(currentValue);
                    return values;
                }
                final Collection<ConsumptionPath> consumptionPaths =
                    getMappingService().getConsumptionPathsFor(sourceType);
                // Space is left for the empty or erroneous current value.
                final List<ConsumptionPathCellValue> values = new ArrayList<>(consumptionPaths.size() + 1);
                boolean found = currentValue == ConsumptionPathCellValue.EMPTY;
                if (found) {
                    values.add(currentValue);
                }
                for (final ConsumptionPath consumptionPath : consumptionPaths) {
                    final ConsumptionPathCellValue value = new ConsumptionPathCellValue(consumptionPath);
                    if (Objects.equals(currentValue, value)) {
                        found = true;
                    }
                    values.add(value);
                }
                values.sort(LIST_COMPARATOR);
                if (!found) {
                    values.add(currentValue);
                }
                return values;
            }
        };
    }

    /**
     * Gets cell model for production path type mapping column.
     *
     * @return the cell model
     */
    protected DataTypeMappingTableCellModel<ProductionPathCellValue> getTypeMappingProductionPathCell() {
        return new DataTypeMappingTableCellModel<ProductionPathCellValue>(ProductionPathCellValue.class) {
            private static final long serialVersionUID = 0L;

            @Override
            protected List<ProductionPathCellValue> getValues(final DataTypeMappingTableModel<?> table,
                final DataTypeMappingTableRowModel row, final int rowIndex, final int columnIndex) {
                final String sourceTypeName = (String)row.getValueAt(getSourceTypeColumnIndex());
                if (StringUtils.isBlank(sourceTypeName)) {
                    return Collections.emptyList();
                }
                final X sourceType = getMappingService().convertStringToExternalType(sourceTypeName);
                final Collection<ProductionPath> productionPaths =
                    getMappingService().getProductionPathsFor(sourceType);
                // Space is left for the empty or erroneous current value.
                final List<ProductionPathCellValue> values = new ArrayList<>(productionPaths.size() + 1);
                final ProductionPathCellValue currentValue = getValue();
                boolean found = currentValue == ProductionPathCellValue.EMPTY;
                if (found) {
                    values.add(currentValue);
                }
                for (final ProductionPath productionPath : productionPaths) {
                    final ProductionPathCellValue value = new ProductionPathCellValue(productionPath);
                    if (Objects.equals(currentValue, value)) {
                        found = true;
                    }
                    values.add(value);
                }
                values.sort(LIST_COMPARATOR);
                if (!found) {
                    values.add(currentValue);
                }
                return values;
            }
        };
    }

    /**
     * Appends a new row that is created from a type mapping rule to the end of the tabular data, without firing any
     * events.
     *
     * @param rule the rule whose data to create the row to be appended from.
     * @param rowType type of the row
     */
    void addRow(final DataTypeMappingConfiguration<X>.Rule rule, final DataTypeMappingTableRowType rowType) {
        m_rows.add(createRow(rowType, Objects.requireNonNull(rule, "rule")));
    }

    /**
     * Adds all rows for the rules in a mapping configuration.
     * <p>
     * This method is called from {@link #setRowsFrom(DataTypeMappingConfiguration, DataTypeMappingConfiguration)}.
     * </p>
     *
     * @param inputConfiguration the configuration that contains the input data type mapping rules.
     * @param configuration the configuration that contains the data type mapping rules.
     * @see #setRowsFrom(DataTypeMappingConfiguration, DataTypeMappingConfiguration)
     */
    abstract void addRowsFrom(DataTypeMappingConfiguration<X> inputConfiguration,
        DataTypeMappingConfiguration<X> configuration);

    /**
     * Adds a rule to a mapping configuration based on a row's data.
     *
     * @param row whose data to turn into a rule.
     * @param configuration the configuration that is to contain the data type mapping rule.
     * @throws InvalidSettingsException the values to be added to the rule are not valid.
     */
    abstract void addRule(DataTypeMappingTableRowModel row, DataTypeMappingConfiguration<X> configuration)
        throws InvalidSettingsException;

    /**
     * Creates a new row to be added to this table.
     *
     * @param rowType the {@link DataTypeMappingTableRowType} object
     * @param rule the rule whose data to create the row from. Optional. If {@code null} an empty row will be created.
     * @return the created row.
     */
    abstract DataTypeMappingTableRowModel createRow(DataTypeMappingTableRowType rowType,
        DataTypeMappingConfiguration<X>.Rule rule);

    /**
     * Gets the index of the column that contains the <em>add row</em> header and <em>delete row</em> cells.
     *
     * @return a column index; {@code -1} if there is no <em>add/delete rows</em> column in this table.
     */
    int getLastColumnIndex() {
        return m_lastColumnColumnIndex;
    }

    /**
     * Gets the source table's column names.
     *
     * @return the collection of column names. May be {@code null}.
     */
    Collection<String> getSourceColumnNames() {
        return m_sourceColumnNames;
    }

    /**
     * Gets the external source table's columns.
     *
     * @return the collection of column types. May be {@code null}.
     */
    Collection<ExternalDataColumnSpec<X>> getExternalSourceColumnSpecs() {
        return m_externalSourceColumns;
    }

    /**
     * Gets the KNIME source table's columns.
     *
     * @return the collection of column types. May be {@code null}.
     */
    Collection<DataColumnSpec> getKnimeSourceColumnSpecs() {
        return m_knimeSourceColumns;
    }

    /**
     * Gets the index of the type mapping column.
     *
     * @return a column index; {@code -1} if there is no mapping column in this table.
     */
    abstract int getMappingColumnIndex();

    /**
     * Gets the data type mapping service for this model to use.
     *
     * @param <S> the type that represents the external source.
     * @param <D> the type that represents the external destination.
     * @return a {@link DataTypeMappingService} object.
     * @throws IllegalStateException if no data type mapping service is available.
     */
    @SuppressWarnings("unchecked") // The source and destination types are unspecified.
    // The type parameters can be used when getting a service to denote the same (not known) type.
    <S extends Source<X>, D extends Destination<X>> DataTypeMappingService<X, S, D> getMappingService() {
        final DataTypeMappingService<X, S, D> service = (DataTypeMappingService<X, S, D>)m_mappingServiceSupplier.get();
        if (service == null) {
            throw new IllegalStateException("Data type mapping service is not available.");
        }
        return service;
    }

    /**
     * Gets the index of the source type column.
     *
     * @return a column index; {@code -1} if there is no source type column in this table.
     */
    abstract int getSourceTypeColumnIndex();

    /**
     * Checks if the row is empty or not.
     *
     * @param row the given {@link DataTypeMappingTableRowModel} to check
     * @return if the row is empty or not
     */
    boolean isRowEmpty(final DataTypeMappingTableRowModel row) {
        if (getDataTypeMappingDirection() == DataTypeMappingDirection.EXTERNAL_TO_KNIME) {
            final String externalType = (String)row.getValueAt(getSourceTypeColumnIndex());
            final ProductionPathCellValue productionPathCell =
                (ProductionPathCellValue)row.getValueAt(getMappingColumnIndex());

            return (externalType == null || externalType.isEmpty())
                && productionPathCell == ProductionPathCellValue.EMPTY;
        }
        final DataTypeCellValue dataTypeCell = (DataTypeCellValue)row.getValueAt(getSourceTypeColumnIndex());
        final ConsumptionPathCellValue consumptionPathCell =
            (ConsumptionPathCellValue)row.getValueAt(getMappingColumnIndex());
        return dataTypeCell == DataTypeCellValue.EMPTY && consumptionPathCell == ConsumptionPathCellValue.EMPTY;
    }

    /**
     * Resets the row status based on to the input configuration.
     *
     * @param row the {@link DataTypeMappingTableRowModel} to reset
     * @throws InvalidSettingsException if settings are invalid
     */
    abstract void resetRowValue(DataTypeMappingTableRowModel row);

    /**
     * Sets the source table's column names.
     *
     * @param sourceColumnNames the collection of column names. May be {@code null}.
     */
    void setSourceColumnNames(final Collection<String> sourceColumnNames) {
        m_sourceColumnNames = sourceColumnNames;
    }

    /**
     * Sets the external source table's columns.
     *
     * @param externalSourceColumns the collection of columns. May be {@code null}.
     */
    void setExternalSourceColumnSpecs(final Collection<ExternalDataColumnSpec<X>> externalSourceColumns) {
        DataTypeMappingConfiguration.ensureMappingDirection(getDataTypeMappingDirection(),
            DataTypeMappingDirection.EXTERNAL_TO_KNIME);
        m_externalSourceColumns = externalSourceColumns;
    }

    /**
     * Sets the KNIME source table's columns.
     *
     * @param knimeSourceColumns the collection of columns. May be {@code null}.
     */
    void setKnimeSourceColumnSpecs(final Collection<DataColumnSpec> knimeSourceColumns) {
        DataTypeMappingConfiguration.ensureMappingDirection(getDataTypeMappingDirection(),
            DataTypeMappingDirection.KNIME_TO_EXTERNAL);
        m_knimeSourceColumns = knimeSourceColumns;
    }

    /**
     * Updates the row status based on to the input configuration.
     *
     * @param row the {@link DataTypeMappingTableRowModel} whose status to update.
     */
    abstract void updateRowStatus(DataTypeMappingTableRowModel row);

    /**
     * Checks if rows has duplications or not.
     *
     * @param rows the rows of the table
     * @throws InvalidSettingsException if rows has duplicate keys
     */
    abstract void validateDuplications(List<DataTypeMappingTableRowModel> rows) throws InvalidSettingsException;

    /**
     * Finds consumption path from row.
     *
     * @param row the given row object
     * @return the consumption paths if any
     */
    protected ConsumptionPath findConsumptionPath(final DataTypeMappingTableRowModel row) {
        final ConsumptionPathCellValue cellValue = (ConsumptionPathCellValue)row.getValueAt(getMappingColumnIndex());
        if (cellValue == ConsumptionPathCellValue.EMPTY) {
            throw new IllegalStateException(getColumnName(getMappingColumnIndex()) + " must not be empty.");
        }
        final ConsumptionPath consumptionPath = cellValue.getConsumptionPath();
        if (consumptionPath == null) {
            throw new IllegalStateException(getColumnName(getMappingColumnIndex()) + " contains invalid value.");
        }
        return consumptionPath;
    }

}
