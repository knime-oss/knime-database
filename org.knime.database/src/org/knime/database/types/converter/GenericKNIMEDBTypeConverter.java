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

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectOutputStream;
import java.io.ObjectStreamClass;
import java.io.OutputStream;
import java.sql.JDBCType;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collection;
import java.util.Optional;

import org.knime.core.data.DataCell;
import org.knime.core.data.DataCellDataInput;
import org.knime.core.data.DataCellDataOutput;
import org.knime.core.data.DataCellSerializer;
import org.knime.core.data.DataType;
import org.knime.core.data.DataTypeRegistry;
import org.knime.core.data.blob.BinaryObjectDataCell;
import org.knime.core.eclipseUtil.GlobalObjectInputStream;
import org.knime.database.types.converter.helper.AbstractBidirectionalDBTypeConverter;

/**
 * Implementation {@link AbstractBidirectionalDBTypeConverter} class that uses the {@link DataType} specific
 * {@link DataCellSerializer} to write and read the object.
 *
 * @author Tobias Koetter, KNIME.com
 */
public class GenericKNIMEDBTypeConverter extends AbstractBidirectionalDBTypeConverter<DataCell, DataCell, InputStream> {

    /**
     * @param knimeType {@link DataType}
     */
    public GenericKNIMEDBTypeConverter(final DataType knimeType) {
        super("genericSerializer" + knimeType.getCellClass().getName(), "Generic converter for " + knimeType.getName(),
            "This converter supports all KNIME data types and converts them into a BLOB value",
            knimeType, JDBCType.VARBINARY, -10);
    }

    /**
     * @return default type converter
     */
    public static GenericKNIMEDBTypeConverter[]  getDefaultConverter() {
        final Collection<DataType> types = DataTypeRegistry.getInstance().availableDataTypes();
        final GenericKNIMEDBTypeConverter[] converter = new GenericKNIMEDBTypeConverter[types.size()];
        int i = 0;
        for (DataType type : types) {
            converter[i++] = new GenericKNIMEDBTypeConverter(type);
        }
        return converter;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void writeNonNullValue(final PreparedStatement stmt, final int parameterIndex,
        final DataCell value)
        throws SQLException {
        Optional<DataCellSerializer<DataCell>> optional =
                DataTypeRegistry.getInstance().getSerializer(value.getClass());
            try (final DBByteArrayOutStream bos = new DBByteArrayOutStream();
                    final DBDataCellDataOutput cos = new DBDataCellDataOutput(bos)) {
                if (optional.isPresent()) {
                    final DataCellSerializer<DataCell> serializer = optional.get();
                        serializer.serialize(value, cos);
                } else {
                    cos.writeObject(value);
                }
                cos.flush();
                stmt.setBinaryStream(parameterIndex, bos.getInputStream());
            } catch (IOException e) {
                throw new SQLException(e);
            }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected InputStream readObject(final ResultSet rs, final int columnIndex) throws SQLException, IOException {
        return rs.getBinaryStream(columnIndex);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected DataCell convertValue(final InputStream bis) throws SQLException, IOException {
        final Class<? extends DataCell> cellClass = getKNIMEType().getCellClass();
        final Optional<DataCellSerializer<DataCell>> serializer = DataTypeRegistry.getInstance().getSerializer(cellClass);
        try (final DBDataCellObjectInputStream in = new DBDataCellObjectInputStream(bis, cellClass.getClassLoader())) {
            final DataCell result;
            if (serializer.isPresent()) {
                result = serializer.get().deserialize(in);
            } else {
                try {
                    result = (BinaryObjectDataCell)in.readObject();
                } catch (ClassNotFoundException e) {
                    throw new IOException("Can't read from object input stream: " + e.getMessage(), e);
                }
            }
            return result;
        } catch (IOException e) {
            throw new SQLException(e);
        } finally {
            bis.close();
        }
    }

    /*Allows us to use the buffered byte array directly instead of copying it first.*/
    class DBByteArrayOutStream extends ByteArrayOutputStream {
        /**
         * @return {@link ByteArrayInputStream} that reads from the input buffer
         */
        public ByteArrayInputStream getInputStream() {
            final ByteArrayInputStream in = new ByteArrayInputStream(this.buf, 0, this.count);
            return in;
        }
    }

     /*Copy of DataCellCloneObjectOutputStream of PortObjectRepository class.*/
    class DBDataCellDataOutput extends ObjectOutputStream implements DataCellDataOutput {
        /**
         * @param output
         * @throws IOException
         */
        public DBDataCellDataOutput(final OutputStream output) throws IOException {
            super(output);
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public void writeDataCell(final DataCell cell) throws IOException {
            writeUTF(cell.getClass().getName());
            Optional<DataCellSerializer<DataCell>> cellSerializer =
                    DataTypeRegistry.getInstance().getSerializer(cell.getClass());
            if (cellSerializer.isPresent()) {
                cellSerializer.get().serialize(cell, this);
            } else {
                writeObject(cell);
            }
        }
    }

    /* Copy of DataCellCloneObjectInputStream of PortObjectRepository class. */
    class DBDataCellObjectInputStream
        extends GlobalObjectInputStream implements DataCellDataInput {

        private final ClassLoader m_loader;

        /** Create new stream.
         * @param in to read from
         * @param loader class loader for restoring cell.
         * @throws IOException if super constructor throws it.
         */
        DBDataCellObjectInputStream(final InputStream in,
                final ClassLoader loader) throws IOException {
            super(in);
            m_loader = loader;
        }

        /** {@inheritDoc} */
        @Override
        public DataCell readDataCell() throws IOException {
            try {
                return readDataCellImpl();
            } catch (IOException e) {
                throw e;
            } catch (Exception e) {
                throw new IOException("Can't read nested cell: "
                        + e.getMessage(), e);
            }
        }

        private DataCell readDataCellImpl() throws Exception {
            String clName = readUTF();
            Class<? extends DataCell> cellClass = DataTypeRegistry.getInstance().getCellClass(clName)
                    .orElseThrow(() -> new IOException("No implementation for cell class '" + clName + "' found."));
            Optional<DataCellSerializer<DataCell>> cellSerializer =
                DataTypeRegistry.getInstance().getSerializer(cellClass);
            if (cellSerializer.isPresent()) {
                return cellSerializer.get().deserialize(this);
            } else {
                return (DataCell)readObject();
            }
        }

        /** {@inheritDoc} */
        @Override
        protected Class<?> resolveClass(final ObjectStreamClass desc)
                throws IOException, ClassNotFoundException {
            if (m_loader != null) {
                try {
                    return Class.forName(desc.getName(), true, m_loader);
                } catch (ClassNotFoundException cnfe) {
                    // ignore and let super do it.
                }
            }
            return super.resolveClass(desc);
        }

    }
}
