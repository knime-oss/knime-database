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
import org.knime.core.data.def.DefaultRow;
import org.knime.core.data.def.DoubleCell;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.LongCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.data.json.JSONCell;
import org.knime.core.data.json.JSONCellFactory;
import org.knime.core.data.time.duration.DurationCellFactory;
import org.knime.core.data.time.localdate.LocalDateCellFactory;
import org.knime.core.data.time.localdatetime.LocalDateTimeCellFactory;
import org.knime.core.data.time.localtime.LocalTimeCellFactory;
import org.knime.core.data.time.period.PeriodCellFactory;
import org.knime.core.data.time.zoneddatetime.ZonedDateTimeCellFactory;
import org.knime.core.data.uri.URIDataCell;
import org.knime.core.data.uri.UriCellFactory;
import org.knime.core.data.vector.bitvector.DenseBitVectorCell;
import org.knime.core.data.vector.bytevector.DenseByteVectorCell;
import org.knime.database.agent.writer.InputData;
import org.knime.database.agent.writer.impl.DefaultRowInput;

import au.com.bytecode.opencsv.CSVReader;

/**
 * Create a KNIME data table object from a CSV file.
 *
 * @author Mor Kalla, KNIME.com
 */
public final class DataTableFromCSV {

    private final List<String> m_columnNames;

    private final List<DataType> m_columnTypes;

    private final List<FromSimpleString> m_cellFactories;

    private List<DataRow> m_dataRows;

    /**
     * Constructs a {@link DataTableFromCSV} object.
     *
     */
    private DataTableFromCSV() {
        m_columnNames = new ArrayList<>();
        m_columnTypes = new ArrayList<>();
        m_cellFactories = new ArrayList<>();
        m_dataRows = new ArrayList<>();
    }

    /**
     * Creates a data table mock object from the given CSV file.
     *
     * @param fileName the path to the CSV file with data.
     * @return the {@link DataTableFromCSV}
     * @throws IOException if cannot find a CSV file
     */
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
            int cnt = 0;
            while ((data = reader.readNext()) != null) {
                final DataCell[] dataCells = new DataCell[data.length];
                for (int i = 0; i < data.length; i++) {
                    dataCells[i] =
                        "null".equals(data[i]) ? new MissingCell(null) : cellFactories[i].createCell(data[i]);
                }
                dataRowList.add(new DefaultRow(Integer.toString(cnt), dataCells));
                cnt++;
            }

            dataRowList.add(null);
            dataTableFromCSV.setDataRows(dataRowList);

            return dataTableFromCSV;
        }

    }

    private void addColumn(final String columName, final String columnTypeString) {
        m_columnNames.add(columName);

        FromSimpleString factoryType = null;
        DataType columnType = null;

        switch (columnTypeString) {
            case "string":
                columnType = StringCell.TYPE;
                factoryType = new StringCell.StringCellFactory();
                break;
            case "int":
                columnType = IntCell.TYPE;
                factoryType = new IntCell.IntCellFactory();
                break;
            case "long":
                columnType = LongCell.TYPE;
                factoryType = new LongCell.LongCellFactory();
                break;
            case "double":
                columnType = DoubleCell.TYPE;
                factoryType = new DoubleCell.DoubleCellFactory();
                break;
            case "boolean":
                columnType = BooleanCell.TYPE;
                factoryType = new BooleanCell.BooleanCellFactory();
                break;
            case "date":
                columnType = LocalDateCellFactory.TYPE;
                factoryType = new LocalDateCellFactory();
                break;
            case "time":
                columnType = LocalTimeCellFactory.TYPE;
                factoryType = new LocalTimeCellFactory();
                break;
            case "datetime":
                columnType = LocalDateTimeCellFactory.TYPE;
                factoryType = new LocalDateTimeCellFactory();
                break;
            case "zoneddatetime":
                columnType = ZonedDateTimeCellFactory.TYPE;
                factoryType = new ZonedDateTimeCellFactory();
                break;
            case "duration":
                columnType = DurationCellFactory.TYPE;
                factoryType = new DurationCellFactory();
                break;
            case "period":
                columnType = PeriodCellFactory.TYPE;
                factoryType = new PeriodCellFactory();
                break;
            case "bitvector":
                columnType = DenseBitVectorCell.TYPE;
                factoryType = new DenseBitVectorCell.Factory();
                break;
            case "bytevector":
                columnType = DenseByteVectorCell.TYPE;
                factoryType = new DenseByteVectorCell.Factory();
                break;
            case "uri":
                columnType = URIDataCell.TYPE;
                factoryType = new UriCellFactory();
                break;
            case "json":
                columnType = JSONCell.TYPE;
                factoryType = new JSONCellFactory();
                break;
            default:
                break;
        }

        m_cellFactories.add(factoryType);
        m_columnTypes.add(columnType);
    }

    /**
     * Gets a KNIME data table specification.
     *
     * @return the {@link DataTableSpec} object
     */
    public DataTableSpec getDataTableSpec() {
        return new DataTableSpec(getColumnNames(), getColumnTypes());
    }

    /**
     * Sets a list of data row objects.
     *
     * @param dataRows the list of {@link DataRow} objects
     */
    public void setDataRows(final List<DataRow> dataRows) {
        m_dataRows = dataRows;
    }

    /**
     * Gets a list of data row objects.
     *
     * @return list of {@link DataRow} objects
     */
    public List<DataRow> getDataRows() {
        return m_dataRows;
    }

    /**
     * Gets data table column names as an array.
     *
     * @return an array of data table column names.
     */
    public String[] getColumnNames() {
        return m_columnNames.toArray(new String[0]);
    }

    /**
     * Gets data table column types as an array.
     *
     * @return an array of data table column types.
     */
    public DataType[] getColumnTypes() {
        return m_columnTypes.toArray(new DataType[0]);
    }
    /**
     * Returns the number of columns.
     *
     * @return the number of columns
     */
    public int getNumColumns() {
        return m_columnNames.size();
    }

    /**
     * Gets data cell factories as an array.
     *
     * @return an array of the {@link FromSimpleString} objects.
     */
    public FromSimpleString[] getCellFactories() {
        return m_cellFactories.toArray(new FromSimpleString[0]);
    }

    /**
     * Gets a data table mock data as an input data object.
     *
     * @return the {@link InputData} object
     */
    public InputData getInputDataForWriter() {
        final List<DataRow> dataRows = getDataRows();
        final DefaultRowInput rowInput = new DefaultRowInput(getDataTableSpec(), dataRows);
        return new InputData(rowInput, dataRows.size());
    }
}
