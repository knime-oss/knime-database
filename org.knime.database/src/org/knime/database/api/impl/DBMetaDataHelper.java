/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME GmbH, Konstanz, Germany
 *  Website: http://www.knime.org; Email: contact@knime.org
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
 *  KNIME and ECLIPSE being a combined program, KNIME GMBH herewith grants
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
package org.knime.database.api.impl;

import java.sql.JDBCType;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.SQLType;

import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataColumnSpecCreator;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.data.def.StringCell;
import org.knime.database.metadata.model.DBColumn;
import org.knime.database.types.DB2KNIMETypeConverterFactory;

/**
 *
 * @author Tobias
 */
public class DBMetaDataHelper {

    public static DataTableSpec createKNIMETableSpec(final ResultSetMetaData rs,
        final DB2KNIMETypeConverterFactory[] converterFactories) throws SQLException {
        final int length = rs.getColumnCount();
        final DataColumnSpecCreator specCreator = new DataColumnSpecCreator("DUMMY", StringCell.TYPE);
        final DataColumnSpec[] colSpecs = new DataColumnSpec[length];
        for (int i = 0; i < length; i++) {
            final String name = rs.getColumnName(i + 1);
            final DataType knimeType = converterFactories[i].getKNIMEType();
            specCreator.setName(name);
            specCreator.setType(knimeType);
            colSpecs[i] = specCreator.createSpec();
        }
        return new DataTableSpec(colSpecs);
    }

    /**
     * @param resultSetMetaData
     * @return
     * @throws SQLException
     */
    public static DBColumn[] createDBTableSpec(final ResultSetMetaData rs) throws SQLException {
        final int length = rs.getColumnCount();
        final DBColumn[] cols = new DBColumn[length];
        for (int i = 0; i < length; i++) {
            final String colName = rs.getColumnName(i + 1);
            final String typeName = rs.getColumnTypeName(i + 1);
            JDBCType columnType = JDBCType.valueOf(rs.getColumnType(i + 1));
            cols[i] = new DBColumn() {

                @Override
                public String getName() {
                    return colName;
                }

                @Override
                public String getColumnTypeName() {
                    return typeName;
                }

                @Override
                public SQLType getColumnType() {
                    return columnType;
                }
            };
        }
        return cols;
    }
}
