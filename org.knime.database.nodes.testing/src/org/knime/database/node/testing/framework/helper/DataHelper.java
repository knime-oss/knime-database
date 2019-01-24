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

package org.knime.database.node.testing.framework.helper;

import java.sql.JDBCType;
import java.util.ArrayList;
import java.util.List;

import org.knime.core.data.DataCell;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.data.def.DefaultRow;
import org.knime.core.node.BufferedDataContainer;
import org.knime.core.node.BufferedDataTable;
import org.knime.core.node.ExecutionContext;
import org.knime.database.DBDataObject;
import org.knime.database.DBTableSpec;
import org.knime.database.SQLQuery;
import org.knime.database.agent.metadata.impl.DefaultDBTableSpec;
import org.knime.database.model.DBColumn;
import org.knime.database.model.impl.DefaultDBColumn;

/**
 * KNIME data table helper class.
 * 
 * @author Viktor Buria
 */
public final class DataHelper {

    //--------------------------------- DataTableSpec ---------------------------------/

    /**
     * Creates a data table specification builder object.
     * 
     * @return the {@link DataTableSpecBuilder} object
     */
    public static DataTableSpecBuilder dataTableSpecBulder() {
        return new DataTableSpecBuilder();
    }

    /**
     * KNIME data table specification builder.
     * 
     * @author Viktor Buria
     */
    public static final class DataTableSpecBuilder {

        private final List<String> m_columnNames = new ArrayList<>();

        private final List<DataType> m_columnTypes = new ArrayList<>();

        private DataTableSpecBuilder() {
            // visibility
        }

        /**
         * Adds a data table column by the given column name and column data type.
         * 
         * @param columnName the column name
         * @param type the column {@link DataType}
         * @return self
         */
        public DataTableSpecBuilder with(final String columnName, final DataType type) {
            m_columnNames.add(columnName);
            m_columnTypes.add(type);
            return this;
        }

        /**
         * Builds KNIME data table specification object.
         * 
         * @return the {@link DataTableSpec} object
         */
        public DataTableSpec build() {
            return new DataTableSpec(m_columnNames.toArray(new String[m_columnNames.size()]),
                m_columnTypes.toArray(new DataType[m_columnTypes.size()]));
        }
    }

    //--------------------------------- DBDataObject ---------------------------------/

    /**
     * Creates a database data object builder.
     * 
     * @param query the SQL query
     * @return the {@link DBDataObjectBuilder} object
     */
    public static DBDataObjectBuilder dbDataObjectBuilder(final String query) {
        return new DBDataObjectBuilder(query);
    }

    /**
     * Database data object builder.
     * 
     * @author Viktor Buria
     */
    public static final class DBDataObjectBuilder {
        private final String m_query;

        private final List<String> m_columnNames = new ArrayList<>();

        private final List<DataType> m_knimeTypes = new ArrayList<>();

        private final List<JDBCType> m_jdbcTypes = new ArrayList<>();

        private DBDataObjectBuilder(final String query) {
            m_query = query;
        }

        /**
         * Creates a {@link DataTableSpecBuilder} object.
         * 
         * @param columnName the column name
         * @param knimeType the KNIME {@link DataType}
         * @param jdbcType the {@link JDBCType}
         * @return self
         */
        public DBDataObjectBuilder with(final String columnName, final DataType knimeType, final JDBCType jdbcType) {
            m_columnNames.add(columnName);
            m_knimeTypes.add(knimeType);
            m_jdbcTypes.add(jdbcType);
            return this;
        }

        /**
         * Builds a database data object.
         * 
         * @return the {@link DBDataObject} object
         */
        public DBDataObject build() {
            final DataTableSpec knimeSpec = new DataTableSpec(m_columnNames.toArray(new String[m_columnNames.size()]),
                m_knimeTypes.toArray(new DataType[m_knimeTypes.size()]));

            final DBColumn[] columns = new DBColumn[m_columnNames.size()];
            for (int i = 0; i < columns.length; i++) {
                columns[i] =
                    new DefaultDBColumn(m_columnNames.get(i), m_jdbcTypes.get(i), m_jdbcTypes.get(i).toString());
            }
            final DBTableSpec dbSpec = new DefaultDBTableSpec(columns);

            return new DBDataObject(new SQLQuery(m_query), knimeSpec, dbSpec);
        }
    }

    //--------------------------------- BufferedDataTable ---------------------------------/

    /**
     * Creates a buffered data table object builder.
     * 
     * @param spec the {@link DataTableSpec} object
     * @param context the {@link ExecutionContext} object
     * @return the {@link BufferedDataTableBuilder}
     */
    public static BufferedDataTableBuilder bufferedDataTableBuilder(final DataTableSpec spec,
        final ExecutionContext context) {
        return new BufferedDataTableBuilder(spec, context);
    }

    /**
     * Buffered data table object builder.
     * 
     * @author Viktor Buria
     */
    public static final class BufferedDataTableBuilder {
        private final DataTableSpec m_spec;

        private final ExecutionContext m_context;

        private final List<DataRow> m_dataRows = new ArrayList<>();

        private int m_counter = 1;

        private BufferedDataTableBuilder(final DataTableSpec spec, final ExecutionContext context) {
            m_spec = spec;
            m_context = context;
        }

        /**
         * Adds data table row by the given data table cell array.
         * 
         * @param row the data table row in a form data cell array
         * @return the {@link BufferedDataTableBuilder}
         */
        public BufferedDataTableBuilder withRow(final DataCell... row) {
            m_dataRows.add(new DefaultRow(String.valueOf(m_counter++), row));
            return this;
        }

        /**
         * Builds a buffered data table object.
         * 
         * @return the {@link BufferedDataTable} object
         */
        public BufferedDataTable build() {
            final BufferedDataContainer container = m_context.createDataContainer(m_spec);
            m_dataRows.forEach(container::addRowToTable);
            container.close();
            return container.getTable();
        }
    }

    private DataHelper() {
        throw new UnsupportedOperationException();
    }

}
