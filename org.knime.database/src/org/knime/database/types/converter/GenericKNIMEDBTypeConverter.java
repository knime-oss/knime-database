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
 *   17.04.2017 (koetter): created
 */
package org.knime.database.types.converter;

import java.io.IOException;
import java.sql.JDBCType;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

import org.knime.core.data.DataCell;
import org.knime.core.data.DataCellSerializer;
import org.knime.core.data.DataTypeRegistry;
import org.knime.core.data.blob.BinaryObjectDataCell;
import org.knime.core.util.Version;
import org.knime.database.types.DB2KNIMETypeConverter;
import org.knime.database.types.converter.helper.AbstractBidirectionalDBTypeConverter;

/**
 * Abstract implementation of the {@link DB2KNIMETypeConverter} interface that handles all methods except for the converter
 * methods.
 *
 * @author Tobias Koetter, KNIME.com
 */
public abstract class GenericKNIMEDBTypeConverter extends AbstractBidirectionalDBTypeConverter {

    /**The only instance of the generic type converter.*/
    // FIXME
    // public static final DB2KNIMETypeConverter INSTANCE = new GenericKNIMEDBTypeConverter();

    private GenericKNIMEDBTypeConverter() {
        super("Generic converter", "This converter supports all KNIME data types and converts them into a BLOB value",
            new Version(1,0,0), BinaryObjectDataCell.TYPE,
            JDBCType.BINARY);

        // FIXME
/*        super("Generic converter", "This converter supports all KNIME data types and converts them into a BLOB value",
            BinaryObjectDataCell.TYPE, new DataType[] {DataType.getType(DataCell.class)},
            JDBCType.BINARY, new SQLType[] {JDBCType.BINARY});*/
    }

    /**
     * {@inheritDoc}
     */
    // FIXME
    // @Override
    public int priority() {
        return -10;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void writeValue(final PreparedStatement stmt, final int idx, final DataCell cell) throws SQLException {
        if (cell == null || cell.isMissing()) {
            stmt.setNull(idx, getSQLType().getVendorTypeNumber());
        } else {
            Optional<DataCellSerializer<DataCell>> optional =
                    DataTypeRegistry.getInstance().getSerializer(cell.getClass());
            if (optional.isPresent()) {
                final DataCellSerializer<DataCell> serializer = optional.get();
                // FIXME
                // serializer.serialize(cell, output);
                // stmt.setBinaryStream(idx, x);
            } else {
            }
        }

    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DataCell readValue(final ResultSet rs, final int idx) throws SQLException, IOException {
        // TK_TODO Auto-generated method stub
        return null;
    }
}
