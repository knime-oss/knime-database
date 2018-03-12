/* ------------------------------------------------------------------
 * are protected by copyright law. All rights reserved.
 * This source code, its documentation and all appendant files
 *
 * Copyright by KNIME AG, Zurich, Switzerland
 *
 * You may not modify, publish, transmit, transfer or sell, reproduce,
 * create derivative works from, distribute, perform, display, or in
 * any way exploit any of the content, in whole or in part, except as
 * otherwise expressly permitted in writing by the copyright owner or
 * as specified in the license file distributed with this product.
 *
 * If you have any questions please contact the copyright holder:
 * website: www.knime.com
 * email: contact@knime.com
 * ---------------------------------------------------------------------
 */

package org.knime.database.testing.framework.util;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.knime.core.data.DataCell;
import org.knime.core.data.DataCellFactory.FromSimpleString;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.data.MissingCell;
import org.knime.core.data.def.BooleanCell;
import org.knime.core.data.def.BooleanCell.BooleanCellFactory;
import org.knime.core.data.def.DefaultRow;
import org.knime.core.data.def.DoubleCell;
import org.knime.core.data.def.DoubleCell.DoubleCellFactory;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.IntCell.IntCellFactory;
import org.knime.core.data.def.StringCell;
import org.knime.core.data.def.StringCell.StringCellFactory;
import org.knime.core.node.streamable.RowInput;
import org.knime.database.agent.writer.impl.DefaultRowInput;

/**
 * The KNIME DataTable builder to simplify process of database table creating and inserting data for unit tests.
 *
 * @author Viktor Buria, KNIME
 */
public class DataTableBuilder {

    private static final Map<DataType, FromSimpleString> DATA_CELL_FACTORIES = new HashMap<>();
    static {
        DATA_CELL_FACTORIES.put(BooleanCell.TYPE, new BooleanCellFactory());
        DATA_CELL_FACTORIES.put(DoubleCell.TYPE, new DoubleCellFactory());
        DATA_CELL_FACTORIES.put(IntCell.TYPE, new IntCellFactory());
        DATA_CELL_FACTORIES.put(StringCell.TYPE, new StringCellFactory());
    }

    /**
     * Default Constructor.
     *
     */
    public DataTableBuilder() {
    }

    private final List<String> m_columnNames = new ArrayList<>();

    private final List<DataType> m_dataTypes = new ArrayList<>();

    private final List<DataRow> m_dataRows = new ArrayList<>();

    /**
     * Adds column definition.
     *
     * @param name the name of column
     * @param dataType the type of column
     * @return a reference to this object
     */
    public DataTableBuilder withColumn(final String name, final DataType dataType) {
        m_columnNames.add(name);
        m_dataTypes.add(dataType);
        return this;
    }

    /**
     * Adds data table row.
     *
     * @param values the array of values to be represented as data table row, not null
     */
    public void addRow(final Object... values) {
        final int size = m_columnNames.size();
        if (values == null || size != values.length) {
            throw new IllegalArgumentException();
        }

        final DataCell[] dataCells = new DataCell[size];
        for (int i = 0; i < size; i++) {
            final Object value = values[i];
            final DataType dataType = m_dataTypes.get(i);

            final DataCell dataCell;
            if (value == null) {
                dataCell = new MissingCell("Null value");
            } else {
                dataCell = DATA_CELL_FACTORIES.get(dataType).createCell(value.toString());
            }
            dataCells[i] = dataCell;
        }
        m_dataRows.add(new DefaultRow(m_dataRows.size() + "", dataCells));
    }

    /**
     * @return the {@link DataTableSpec} for this object.
     */
    public DataTableSpec getDataTableSpec() {
        return new DataTableSpec(m_columnNames.toArray(new String[m_columnNames.size()]), m_dataTypes.toArray(new DataType[m_dataTypes.size()]));
    }

    /**
     * @return the {@link List} of {@link DataRow} objects, not null.
     */
    public List<DataRow> getDataRows() {
        return Collections.unmodifiableList(m_dataRows);
    }

    /**
     * @return a {@link RowInput} for the streamable data operations.
     */
    public RowInput getRowInput() {
        return new DefaultRowInput(getDataTableSpec(), getDataRows());
    }

}
