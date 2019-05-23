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

package org.knime.database.agent.metadata;

import java.sql.JDBCType;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.SQLType;
import java.util.HashMap;
import java.util.Map;

import org.knime.core.data.DataColumnSpecCreator;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.data.convert.map.CellValueConsumerFactory;
import org.knime.core.data.convert.map.ConsumptionPath;
import org.knime.core.data.convert.map.ProductionPath;
import org.knime.database.DBTableSpec;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.model.DBColumn;
import org.knime.database.model.impl.DefaultDBColumn;

/**
 * The database metadata to KNIME table specification utilities.
 *
 * @author Viktor Buria
 */
public final class DBMetaDataHelper {

    private static final Map<String, SQLType> COLUMN_TYPE_MAPPER = new HashMap<>();
    static {
        // SQLite
        COLUMN_TYPE_MAPPER.put("TIME", JDBCType.TIME);
        COLUMN_TYPE_MAPPER.put("TIMESTAMP WITH TIME ZONE", JDBCType.TIMESTAMP_WITH_TIMEZONE);
    }

    /**
     * Creates a {@code DataTableSpec} for the given database table specification.
     *
     * @param dbTableSpec the database table specification.
     * @param paths the production paths to be taken to write the external data into KNIME data cells.
     * @return a {@link DataTableSpec} object.
     */
    public static DataTableSpec createKNIMETableSpec(final DBTableSpec dbTableSpec, final ProductionPath[] paths) {
        final DBColumn[] dbCols = dbTableSpec.getColumns();
        DataTableSpec spec = null;
        final int columnCount = dbCols.length;
        for (int i = 0; i < columnCount; i++) {
            final String columnName = dbCols[i].getName();
            final DataType knimeType = paths[i].m_converterFactory.getDestinationType();
            spec = addNewColumnToTableSpec(spec, columnName, knimeType);
        }
        return spec;
    }

    /**
     * Adds new column into an existing data table specification.
     *
     * @param spec the given {@link DataTableSpec}
     * @param columnName the new column's name
     * @param type the new column's type
     * @return the given {@link DataTableSpec} with the new column
     */
    public static DataTableSpec addNewColumnToTableSpec(final DataTableSpec spec, final String columnName,
        final DataType type) {
        if (spec == null) {
            return new DataTableSpec("database", new DataColumnSpecCreator(columnName, type).createSpec());
        } else {
            final String newColumnName = DataTableSpec.getUniqueColumnName(spec, columnName);
            return new DataTableSpec("database", spec,
                new DataTableSpec(new DataColumnSpecCreator(newColumnName, type).createSpec()));
        }
    }

    /**
     * Creates an array of database columns for the given KNIME table specification.
     *
     * @param specification the KNIME table specification.
     * @param paths the consumption paths specifying what type each column's values are to be converted to when written
     *            to the database.
     * @return an array of {@link DBColumn} objects.
     */
    public static DBColumn[] createDBTableSpec(final DataTableSpec specification, final ConsumptionPath[] paths) {
        final int columnCount = specification.getNumColumns();
        final DBColumn[] columns = new DBColumn[columnCount];
        for (int i = 0; i < columnCount; ++i) {
            @SuppressWarnings("unchecked")
            final SQLType sqlType =
                ((CellValueConsumerFactory<?, ?, SQLType, ?>)paths[i].getConsumerFactory()).getDestinationType();
            columns[i] = new DefaultDBColumn(specification.getColumnSpec(i).getName(), sqlType, sqlType.getName());
        }
        return columns;
    }

    /**
     * Creates an array of database columns from the provided metadata.
     *
     * @param dialect the {@link DBSQLDialect} used to get the unqualified column name
     * @param metaData the {@link ResultSetMetaData} object
     * @return array of {@link DBColumn}
     * @throws SQLException if metadata is not available
     */
    public static DBColumn[] createDBTableSpec(final DBSQLDialect dialect, final ResultSetMetaData metaData)
        throws SQLException {
        final int length = metaData.getColumnCount();
        final DBColumn[] cols = new DBColumn[length];
        for (int i = 0; i < length; i++) {
            final int dbColIdx = i + 1;
            final String columnName = dialect.getUnqualifiedColumnName(metaData.getColumnLabel(dbColIdx));
            final String typeName = metaData.getColumnTypeName(dbColIdx);

            final SQLType columnType;
            if (isSQLite(metaData)) {
                columnType = COLUMN_TYPE_MAPPER.containsKey(typeName) ? COLUMN_TYPE_MAPPER.get(typeName)
                    : JDBCType.valueOf(metaData.getColumnType(dbColIdx));
            } else {
                columnType = JDBCType.valueOf(metaData.getColumnType(dbColIdx));
            }
            cols[i] = new DefaultDBColumn(columnName, columnType, typeName);
        }
        return cols;
    }

    private static boolean isSQLite(final ResultSetMetaData metaData) {
        return metaData.getClass().getName().startsWith("org.sqlite.");
    }

    private DBMetaDataHelper() {
        throw new UnsupportedOperationException();
    }

}
