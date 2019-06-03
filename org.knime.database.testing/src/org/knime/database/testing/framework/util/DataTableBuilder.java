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

import static org.knime.core.data.RowKey.createRowKey;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.knime.core.data.DataCell;
import org.knime.core.data.DataCellFactory.FromSimpleString;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.data.MissingCell;
import org.knime.core.data.def.BooleanCell.BooleanCellFactory;
import org.knime.core.data.def.DefaultRow;
import org.knime.core.data.def.DoubleCell.DoubleCellFactory;
import org.knime.core.data.def.IntCell.IntCellFactory;
import org.knime.core.data.def.LongCell.LongCellFactory;
import org.knime.core.data.def.StringCell.StringCellFactory;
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
        DATA_CELL_FACTORIES.put(StringCellFactory.TYPE, new StringCellFactory());
        DATA_CELL_FACTORIES.put(IntCellFactory.TYPE, new IntCellFactory());
        DATA_CELL_FACTORIES.put(LongCellFactory.TYPE, new LongCellFactory());
        DATA_CELL_FACTORIES.put(DoubleCellFactory.TYPE, new DoubleCellFactory());
        DATA_CELL_FACTORIES.put(BooleanCellFactory.TYPE, new BooleanCellFactory());
        DATA_CELL_FACTORIES.put(LocalDateCellFactory.TYPE, new LocalDateCellFactory());
        DATA_CELL_FACTORIES.put(LocalTimeCellFactory.TYPE, new LocalTimeCellFactory());
        DATA_CELL_FACTORIES.put(LocalDateTimeCellFactory.TYPE, new LocalDateTimeCellFactory());
        DATA_CELL_FACTORIES.put(ZonedDateTimeCellFactory.TYPE, new ZonedDateTimeCellFactory());
        DATA_CELL_FACTORIES.put(DurationCellFactory.TYPE, new DurationCellFactory());
        DATA_CELL_FACTORIES.put(PeriodCellFactory.TYPE, new PeriodCellFactory());
        // FIXME: Bit and Byte vector types do not have a default constructor. What should be used instead?
        //DATA_CELL_FACTORIES.put(DenseBitVectorCell.TYPE, new DenseBitVectorCellFactory(???));
        //DATA_CELL_FACTORIES.put(DenseByteVectorCell.TYPE, new DenseByteVectorCellFactory(???));
        DATA_CELL_FACTORIES.put(URIDataCell.TYPE, new UriCellFactory());
        DATA_CELL_FACTORIES.put(JSONCell.TYPE, new JSONCellFactory());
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
        m_columnNames.add(Objects.requireNonNull(name, "name"));
        m_dataTypes.add(Objects.requireNonNull(dataType, "dataType"));
        return this;
    }

    /**
     * Adds column definitions from the given data table specification.
     *
     * @param spec the {@link DataTableSpec} object
     * @return a reference to this object
     */
    public DataTableBuilder withDataTableSpec(final DataTableSpec spec) {
        final String[] names = Objects.requireNonNull(spec, "spec").getColumnNames();
        for (int i = 0; i < spec.getNumColumns(); i++) {
            m_columnNames.add(names[i]);
            m_dataTypes.add(spec.getColumnSpec(i).getType());
        }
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
        m_dataRows.add(new DefaultRow(createRowKey((long)m_dataRows.size()), dataCells));
    }

    /**
     * Gets the {@link DataTableSpec} for this object.
     *
     * @return the {@link DataTableSpec} for this object.
     */
    public DataTableSpec getDataTableSpec() {
        return new DataTableSpec(m_columnNames.toArray(new String[m_columnNames.size()]),
            m_dataTypes.toArray(new DataType[m_dataTypes.size()]));
    }

    /**
     * Gets the {@link List} of {@link DataRow} objects, not null.
     *
     * @return the {@link List} of {@link DataRow} objects, not null.
     */
    public List<DataRow> getDataRows() {
        return Collections.unmodifiableList(m_dataRows);
    }

    /**
     * Gets a {@link RowInput} for the streamable data operations.
     *
     * @return a {@link RowInput} for the streamable data operations.
     */
    public RowInput getRowInput() {
        return new DefaultRowInput(getDataTableSpec(), getDataRows());
    }

}
