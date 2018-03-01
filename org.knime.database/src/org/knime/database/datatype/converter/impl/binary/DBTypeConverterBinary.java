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
 *   05.05.2017 (koetter): created
 */
package org.knime.database.datatype.converter.impl.binary;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.JDBCType;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;

import org.apache.commons.lang3.exception.ExceptionUtils;
import org.knime.core.data.DataCell;
import org.knime.core.data.DataType;
import org.knime.core.data.blob.BinaryObjectCellFactory;
import org.knime.core.data.blob.BinaryObjectDataCell;
import org.knime.core.data.blob.BinaryObjectDataValue;
import org.knime.core.node.NodeLogger;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.datatype.converter.DB2KNIMETypeConverter;
import org.knime.database.datatype.converter.impl.helper.AbstractBidirectionalDBTypeConverter;

/**
 *
 * @author Tobias Koetter, KNIME.com
 */
public class DBTypeConverterBinary
    extends AbstractBidirectionalDBTypeConverter<BinaryObjectDataValue, DataCell, InputStream> {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBTypeConverterBinary.class);

    private final BinaryObjectCellFactory m_cellFactory;

    private boolean m_readString = false;

    /**
     * @param cellFactory the {@link BinaryObjectCellFactory} to use to create binary cells
     */
    public DBTypeConverterBinary(final BinaryObjectCellFactory cellFactory) {
        super("binaryConverter", "Binary converter", BinaryObjectDataCell.TYPE, JDBCType.BINARY);
        m_cellFactory = cellFactory;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DB2KNIMETypeConverter getConverter(final AttributeValueRepository attributeValues,
        final BinaryObjectCellFactory cellFactory, final ResultSetMetaData meta, final int colIdx) throws SQLException {
        return new DBTypeConverterBinary(cellFactory);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void writeNonNullValue(final PreparedStatement stmt, final int parameterIndex,
        final BinaryObjectDataValue value) throws SQLException {

    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DataCell readValue(final ResultSet rs, final int idx) throws SQLException, IOException {
        if (!m_readString) {
            try (InputStream o = readObject(rs, idx)) {
                if (rs.wasNull() || o == null) {
                    return DataType.getMissingCell();
                }
                return convertValue(o);
            } catch (IOException | SQLException ex) {
                m_readString = true;
                Throwable cause = ExceptionUtils.getRootCause(ex);
                if (cause == null) {
                    cause = ex;
                }

                LOGGER.error("Can't read from BINARY stream, trying to read string... " + cause.getMessage()
                    + " - all further errors are suppressed and reported on debug level only", ex);
            }
        }
        //this is only executed if reading from binary stream fails
        final String stringVal = rs.getString(idx);
        if (rs.wasNull() || stringVal == null) {
            return DataType.getMissingCell();
        }
        return m_cellFactory.create(stringVal.getBytes(StandardCharsets.UTF_8));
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
    protected DataCell convertValue(final InputStream o) throws IOException {
        return m_cellFactory.create(o);
    }
}
