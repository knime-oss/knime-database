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
 *   Sep 24, 2025 (benjaminwilhelm): created
 */
package org.knime.database.node.manipulation.query;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.LongStream;

import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataTableSpec;
import org.knime.core.webui.node.view.table.data.ImageDimension;
import org.knime.core.webui.node.view.table.data.Table;
import org.knime.core.webui.node.view.table.data.render.DataCellContentType;
import org.knime.database.DBRowOutput;
import org.knime.database.agent.reader.DBReader;
import org.knime.database.agent.reader.ReaderFunction;

/**
 * A record holding the data needed to display a table preview in the WebUI via {@link DBOutputTablePreview}. Use
 * {@link #reader(DBRowOutput)} as the {@link ReaderFunction} for {@link DBReader#read} to create a new instance from an
 * SQL Query.
 *
 * @param rows the table rows, each row is a list of cell values as {@link String}
 * @param spec the {@link DataTableSpec} of the table
 * @author Benjamin Wilhelm, KNIME GmbH, Berlin, Germany
 */
@SuppressWarnings("restriction") // WebUI API is still restricted
record DBPreviewTable(List<List<Object>> rows, DataTableSpec spec) {

    public static DBPreviewTable reader(final DBRowOutput rowOutput) {
        var spec = rowOutput.getKNIMETableSpec();
        var rows = new ArrayList<List<Object>>();

        int rowNumber = 1; // row number is 1-based
        while (rowOutput.hasNext()) {
            var row = rowOutput.next();
            var rowData = new ArrayList<Object>(spec.getNumColumns() + 2);

            // Row number
            rowData.add(String.valueOf(rowNumber));

            // RowID
            rowData.add(row.getKey().getString());

            // Cell values
            for (int i = 0; i < spec.getNumColumns(); i++) {
                rowData.add(row.getCell(i).toString());
            }

            // Add to output
            rows.add(rowData);
            rowNumber++;
        }

        return new DBPreviewTable(rows, spec);
    }

    /** @return the number of rows in the table */
    public int getNumRows() {
        return rows.size();
    }

    /** @return a {@link Table} implementation of this preview table to be serialized for the initial data */
    public Table getTable() {
        return new Table() {
            @Override
            public String[] getDisplayedColumns() {
                return spec.getColumnNames();
            }

            @Override
            public String[] getColumnContentTypes() {
                var types = new String[spec.getNumColumns()];
                Arrays.fill(types, DataCellContentType.TXT.toString());
                return types;
            }

            @Override
            public String[] getColumnDataTypeIds() {
                return Arrays.stream(spec().getColumnNames()) //
                    .map(spec::getColumnSpec) //
                    .map(DataColumnSpec::getType) //
                    .map(type -> String.valueOf(type.hashCode())) //
                    .toArray(String[]::new);
            }

            @Override
            public String[] getColumnFormatterDescriptions() {
                return new String[spec.getNumColumns()];
            }

            @Override
            public String[] getColumnNamesColors() {
                return new String[0];
            }

            @Override
            public List<List<Object>> getRows() {
                return rows;
            }

            @Override
            public long[] getRowIndices() {
                return LongStream.range(0, rows.size()).toArray();
            }

            @Override
            public long getRowCount() {
                return rows.size();
            }

            @Override
            public long getColumnCount() {
                return spec.getNumColumns();
            }

            @Override
            public Long getTotalSelected() {
                return 0L;
            }

            @Override
            public Map<String, ImageDimension> getFirstRowImageDimensions() {
                return Map.of();
            }

        };
    }
}
