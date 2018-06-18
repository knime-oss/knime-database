/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME.com, Zurich, Switzerland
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

import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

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
import org.knime.database.agent.writer.InputData;
import org.knime.database.agent.writer.impl.DefaultRowInput;

import au.com.bytecode.opencsv.CSVReader;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
@SuppressWarnings({"javadoc", "boxing"})
public final class DataTableFromCSV {

    private final List<String> m_columnNameList;

    private final List<DataType> m_columnTypeList;

    private final List<FromSimpleString> m_cellFactoryList;

    private List<DataRow> m_dataRowsList;

    /**
     * Constructor for class ColumnSpecification.
     *
     */
    private DataTableFromCSV() {
        super();
        m_columnNameList = new ArrayList<>();
        m_columnTypeList = new ArrayList<>();
        m_cellFactoryList = new ArrayList<>();
        m_dataRowsList = new ArrayList<>();
    }

    public static DataTableFromCSV createDataTableMockFromCSV(final String fileName) throws IOException {

        try (CSVReader reader = new CSVReader(new FileReader(fileName), ',')) {
            final DataTableFromCSV dataTableFromCSV = new DataTableFromCSV();

            final String[] columnSpecifications = reader.readNext();

            for (final String columnNameAndType : columnSpecifications) {
                final String[] columnSpecArray = columnNameAndType.split(":");
                dataTableFromCSV.addColumn(columnSpecArray[0], columnSpecArray[1]);
            }

            final FromSimpleString[] cellFactories = dataTableFromCSV.getCellFactories();

            final List<DataRow> dataRowList = new ArrayList<>();

            String[] data;
            Integer cnt = 0;
            while ((data = reader.readNext()) != null) {
                final DataCell[] dataCells = new DataCell[data.length];
                for (int i = 0; i < data.length; i++) {
                    dataCells[i] =
                        "null".equals(data[i]) ? new MissingCell(null) : cellFactories[i].createCell(data[i]);
                }
                dataRowList.add(new DefaultRow(cnt.toString(), dataCells));
                cnt++;
            }

            dataRowList.add(null);
            dataTableFromCSV.setDataRows(dataRowList);

            return dataTableFromCSV;
        }

    }

    public void addColumn(final String columName, final String columnTypeString) {
        m_columnNameList.add(columName);

        FromSimpleString factoryType = null;
        DataType columnType = null;

        switch (columnTypeString) {
            case "int":
                columnType = IntCell.TYPE;
                factoryType = new IntCellFactory();
                break;
            case "string":
                columnType = StringCell.TYPE;
                factoryType = new StringCellFactory();
                break;
            case "double":
                columnType = DoubleCell.TYPE;
                factoryType = new DoubleCellFactory();
                break;
            case "boolean":
                columnType = BooleanCell.TYPE;
                factoryType = new BooleanCellFactory();
                break;
            default:
                break;
        }

        m_cellFactoryList.add(factoryType);
        m_columnTypeList.add(columnType);
    }

    public DataTableSpec getDataTableSpec() {
        return new DataTableSpec(getColumnNames(), getColumnTypes());
    }

    public void setDataRows(final List<DataRow> dataRowList) {
        m_dataRowsList = dataRowList;
    }

    public List<DataRow> getDataRows() {
        return m_dataRowsList;
    }

    public String[] getColumnNames() {
        return m_columnNameList.stream().toArray(String[]::new);
    }

    public DataType[] getColumnTypes() {
        return m_columnTypeList.stream().toArray(DataType[]::new);
    }

    public FromSimpleString[] getCellFactories() {
        return m_cellFactoryList.stream().toArray(FromSimpleString[]::new);
    }

    public InputData getInputDataForWriter() {
        final List<DataRow> dataRows = getDataRows();
        final DefaultRowInput rowInput = new DefaultRowInput(getDataTableSpec(), dataRows);
        return new InputData(rowInput, dataRows.size());
    }
}
