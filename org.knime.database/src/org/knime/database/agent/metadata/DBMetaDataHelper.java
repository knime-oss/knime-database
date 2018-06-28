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
 *   Oct 2, 2017 (Tobias): created
 */
package org.knime.database.agent.metadata;

import java.sql.JDBCType;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;

import org.knime.core.data.DataColumnSpecCreator;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.database.datatype.converter.DB2KNIMETypeConverterFactory;
import org.knime.database.model.DBColumn;
import org.knime.database.model.impl.DefaultDBColumn;

/**
 * The database metadata to KNIME table specification utilities.
 *
 * @author Viktor Buria
 */
public final class DBMetaDataHelper {

    private DBMetaDataHelper() {
        throw new UnsupportedOperationException();
    }

    /**
     * Creates a {@code DataTableSpec} for the given database metadata.
     *
     * @param metaData the {@link ResultSetMetaData} object
     * @param converterFactories the array of database to KNIME type converter factyories
     * @return {@link DataTableSpec}
     * @throws SQLException if metadata is not available
     */
    public static DataTableSpec createKNIMETableSpec(final ResultSetMetaData metaData,
        final DB2KNIMETypeConverterFactory[] converterFactories) throws SQLException {
        final int length = metaData.getColumnCount();
        DataTableSpec spec = null;
        for (int i = 0; i < length; i++) {
            final String columnName = metaData.getColumnLabel(i + 1);
            final DataType knimeType = converterFactories[i].getKNIMEType();
            spec = addNewColumnToTableSpec(spec, columnName, knimeType);

        }
        return spec;
    }

    /**
     * Adds new column into an existing data table specification.
     *
     * @param spec the given @{link DataTableSpec}
     * @param columnName the new column's name
     * @param type the new column's type
     * @return the given @{link DataTableSpec} with the new column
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
     * Creates array of database columns by provided metadata.
     *
     * @param metaData the {@link ResultSetMetaData} object
     * @return array of @{link DBColumn}
     * @throws SQLException if metadata is not available
     */
    public static DBColumn[] createDBTableSpec(final ResultSetMetaData metaData) throws SQLException {
        final int length = metaData.getColumnCount();
        final DBColumn[] cols = new DBColumn[length];
        for (int i = 0; i < length; i++) {
            final String colName = metaData.getColumnLabel(i + 1);
            final String typeName = metaData.getColumnTypeName(i + 1);
            final JDBCType columnType = JDBCType.valueOf(metaData.getColumnType(i + 1));
            cols[i] = new DefaultDBColumn(colName, columnType, typeName);
        }
        return cols;
    }
}
