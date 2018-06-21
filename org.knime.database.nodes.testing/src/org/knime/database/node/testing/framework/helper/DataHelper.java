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

public final class DataHelper {

    /***************************** DataTableSpec *****************************/

    public static DataTableSpecBuilder dataTableSpecBulder() {
        return new DataTableSpecBuilder();
    }

    public static final class DataTableSpecBuilder {
        private final List<String> m_names = new ArrayList<>();

        private final List<DataType> m_dataTypes = new ArrayList<>();

        private DataTableSpecBuilder() {
            // private constructor
        }

        public DataTableSpecBuilder with(final String name, final DataType dataType) {
            m_names.add(name);
            m_dataTypes.add(dataType);
            return this;
        }

        public DataTableSpec build() {
            return new DataTableSpec(m_names.toArray(new String[m_names.size()]),
                m_dataTypes.toArray(new DataType[m_dataTypes.size()]));
        }
    }

    /***************************** DBDataObject *****************************/

    public static DBDataObjectBuilder dbDataObjectBuilder(final String query) {
        return new DBDataObjectBuilder(query);
    }

    public static final class DBDataObjectBuilder {
        private final String m_query;

        private final List<String> m_names = new ArrayList<>();

        private final List<DataType> m_dataTypes = new ArrayList<>();

        private final List<JDBCType> m_jdbcTypes = new ArrayList<>();

        private DBDataObjectBuilder(final String query) {
            m_query = query;
        }

        public DBDataObjectBuilder with(final String name, final DataType dataType, final JDBCType jdbcType) {
            m_names.add(name);
            m_dataTypes.add(dataType);
            m_jdbcTypes.add(jdbcType);
            return this;
        }

        public DBDataObject build() {
            final DataTableSpec knimeSpec = new DataTableSpec(m_names.toArray(new String[m_names.size()]),
                m_dataTypes.toArray(new DataType[m_dataTypes.size()]));

            final DBColumn[] columns = new DBColumn[m_names.size()];
            for (int i = 0; i < columns.length; i++) {
                columns[i] = new DefaultDBColumn(m_names.get(i), m_jdbcTypes.get(i), m_jdbcTypes.get(i).toString());
            }
            final DBTableSpec dbSpec = new DefaultDBTableSpec(columns);

            return new DBDataObject(new SQLQuery(m_query), knimeSpec, dbSpec);
        }
    }

    /***************************** BufferedDataTable *****************************/

    public static BufferedDataTableBuilder bufferedDataTableBuilder(final DataTableSpec spec,
        final ExecutionContext context) {
        return new BufferedDataTableBuilder(spec, context);
    }

    public static final class BufferedDataTableBuilder {
        private final DataTableSpec m_spec;

        private final ExecutionContext m_context;

        private final List<DataRow> m_dataRows = new ArrayList<>();

        private int m_counter = 1;

        private BufferedDataTableBuilder(final DataTableSpec spec, final ExecutionContext context) {
            m_spec = spec;
            m_context = context;
        }
        
        public BufferedDataTableBuilder withRow(final DataCell... row) {
            m_dataRows.add(new DefaultRow(String.valueOf(m_counter++), row));
            return this;
        }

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
