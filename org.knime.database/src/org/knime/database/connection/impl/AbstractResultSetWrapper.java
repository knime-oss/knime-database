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
 *   May 09, 2018 (Noemi_Balassa): created
 */
package org.knime.database.connection.impl;

import java.io.InputStream;
import java.io.Reader;
import java.math.BigDecimal;
import java.net.URL;
import java.sql.Array;
import java.sql.Blob;
import java.sql.Clob;
import java.sql.Date;
import java.sql.NClob;
import java.sql.Ref;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.RowId;
import java.sql.SQLException;
import java.sql.SQLWarning;
import java.sql.SQLXML;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Timestamp;
import java.util.Calendar;
import java.util.Map;
import java.util.Objects;

/**
 * {@link ResultSet} wrapper that delegates every call to the wrapped instance.
 *
 * @author Noemi Balassa
 */
public abstract class AbstractResultSetWrapper implements ResultSet {

    private final ResultSet m_resultSet;

    private final Statement m_statement;

    /**
     * Constructs an {@link AbstractResultSetWrapper}.
     *
     * @param statement the {@link Statement} object that produces the result set. May be {@code null}.
     * @param resultSet the {@link ResultSet} object to wrap.
     */
    protected AbstractResultSetWrapper(final Statement statement, final ResultSet resultSet) {
        m_statement = statement;
        m_resultSet = Objects.requireNonNull(resultSet, "resultSet");
    }

    @Override
    public <T> T unwrap(final Class<T> iface) throws SQLException {
        if (iface.isInstance(this)) {
            return iface.cast(this);
        }
        return m_resultSet.unwrap(iface);
    }

    @Override
    public boolean isWrapperFor(final Class<?> iface) throws SQLException {
        return iface.isInstance(this) || m_resultSet.isWrapperFor(iface);
    }

    @Override
    public boolean next() throws SQLException {
        return m_resultSet.next();
    }

    @Override
    public void close() throws SQLException {
        m_resultSet.close();
    }

    @Override
    public boolean wasNull() throws SQLException {
        return m_resultSet.wasNull();
    }

    @Override
    public String getString(final int columnIndex) throws SQLException {
        return m_resultSet.getString(columnIndex);
    }

    @Override
    public boolean getBoolean(final int columnIndex) throws SQLException {
        return m_resultSet.getBoolean(columnIndex);
    }

    @Override
    public byte getByte(final int columnIndex) throws SQLException {
        return m_resultSet.getByte(columnIndex);
    }

    @Override
    public short getShort(final int columnIndex) throws SQLException {
        return m_resultSet.getShort(columnIndex);
    }

    @Override
    public int getInt(final int columnIndex) throws SQLException {
        return m_resultSet.getInt(columnIndex);
    }

    @Override
    public long getLong(final int columnIndex) throws SQLException {
        return m_resultSet.getLong(columnIndex);
    }

    @Override
    public float getFloat(final int columnIndex) throws SQLException {
        return m_resultSet.getFloat(columnIndex);
    }

    @Override
    public double getDouble(final int columnIndex) throws SQLException {
        return m_resultSet.getDouble(columnIndex);
    }

    @Deprecated
    @Override
    public BigDecimal getBigDecimal(final int columnIndex, final int scale) throws SQLException {
        return m_resultSet.getBigDecimal(columnIndex, scale);
    }

    @Override
    public byte[] getBytes(final int columnIndex) throws SQLException {
        return m_resultSet.getBytes(columnIndex);
    }

    @Override
    public Date getDate(final int columnIndex) throws SQLException {
        return m_resultSet.getDate(columnIndex);
    }

    @Override
    public Time getTime(final int columnIndex) throws SQLException {
        return m_resultSet.getTime(columnIndex);
    }

    @Override
    public Timestamp getTimestamp(final int columnIndex) throws SQLException {
        return m_resultSet.getTimestamp(columnIndex);
    }

    @Override
    public InputStream getAsciiStream(final int columnIndex) throws SQLException {
        return m_resultSet.getAsciiStream(columnIndex);
    }

    @Deprecated
    @Override
    public InputStream getUnicodeStream(final int columnIndex) throws SQLException {
        return m_resultSet.getUnicodeStream(columnIndex);
    }

    @Override
    public InputStream getBinaryStream(final int columnIndex) throws SQLException {
        return m_resultSet.getBinaryStream(columnIndex);
    }

    @Override
    public String getString(final String columnLabel) throws SQLException {
        return m_resultSet.getString(columnLabel);
    }

    @Override
    public boolean getBoolean(final String columnLabel) throws SQLException {
        return m_resultSet.getBoolean(columnLabel);
    }

    @Override
    public byte getByte(final String columnLabel) throws SQLException {
        return m_resultSet.getByte(columnLabel);
    }

    @Override
    public short getShort(final String columnLabel) throws SQLException {
        return m_resultSet.getShort(columnLabel);
    }

    @Override
    public int getInt(final String columnLabel) throws SQLException {
        return m_resultSet.getInt(columnLabel);
    }

    @Override
    public long getLong(final String columnLabel) throws SQLException {
        return m_resultSet.getLong(columnLabel);
    }

    @Override
    public float getFloat(final String columnLabel) throws SQLException {
        return m_resultSet.getFloat(columnLabel);
    }

    @Override
    public double getDouble(final String columnLabel) throws SQLException {
        return m_resultSet.getDouble(columnLabel);
    }

    @Deprecated
    @Override
    public BigDecimal getBigDecimal(final String columnLabel, final int scale) throws SQLException {
        return m_resultSet.getBigDecimal(columnLabel, scale);
    }

    @Override
    public byte[] getBytes(final String columnLabel) throws SQLException {
        return m_resultSet.getBytes(columnLabel);
    }

    @Override
    public Date getDate(final String columnLabel) throws SQLException {
        return m_resultSet.getDate(columnLabel);
    }

    @Override
    public Time getTime(final String columnLabel) throws SQLException {
        return m_resultSet.getTime(columnLabel);
    }

    @Override
    public Timestamp getTimestamp(final String columnLabel) throws SQLException {
        return m_resultSet.getTimestamp(columnLabel);
    }

    @Override
    public InputStream getAsciiStream(final String columnLabel) throws SQLException {
        return m_resultSet.getAsciiStream(columnLabel);
    }

    @Deprecated
    @Override
    public InputStream getUnicodeStream(final String columnLabel) throws SQLException {
        return m_resultSet.getUnicodeStream(columnLabel);
    }

    @Override
    public InputStream getBinaryStream(final String columnLabel) throws SQLException {
        return m_resultSet.getBinaryStream(columnLabel);
    }

    @Override
    public SQLWarning getWarnings() throws SQLException {
        return m_resultSet.getWarnings();
    }

    @Override
    public void clearWarnings() throws SQLException {
        m_resultSet.clearWarnings();
    }

    @Override
    public String getCursorName() throws SQLException {
        return m_resultSet.getCursorName();
    }

    @Override
    public ResultSetMetaData getMetaData() throws SQLException {
        return m_resultSet.getMetaData();
    }

    @Override
    public Object getObject(final int columnIndex) throws SQLException {
        return m_resultSet.getObject(columnIndex);
    }

    @Override
    public Object getObject(final String columnLabel) throws SQLException {
        return m_resultSet.getObject(columnLabel);
    }

    @Override
    public int findColumn(final String columnLabel) throws SQLException {
        return m_resultSet.findColumn(columnLabel);
    }

    @Override
    public Reader getCharacterStream(final int columnIndex) throws SQLException {
        return m_resultSet.getCharacterStream(columnIndex);
    }

    @Override
    public Reader getCharacterStream(final String columnLabel) throws SQLException {
        return m_resultSet.getCharacterStream(columnLabel);
    }

    @Override
    public BigDecimal getBigDecimal(final int columnIndex) throws SQLException {
        return m_resultSet.getBigDecimal(columnIndex);
    }

    @Override
    public BigDecimal getBigDecimal(final String columnLabel) throws SQLException {
        return m_resultSet.getBigDecimal(columnLabel);
    }

    @Override
    public boolean isBeforeFirst() throws SQLException {
        return m_resultSet.isBeforeFirst();
    }

    @Override
    public boolean isAfterLast() throws SQLException {
        return m_resultSet.isAfterLast();
    }

    @Override
    public boolean isFirst() throws SQLException {
        return m_resultSet.isFirst();
    }

    @Override
    public boolean isLast() throws SQLException {
        return m_resultSet.isLast();
    }

    @Override
    public void beforeFirst() throws SQLException {
        m_resultSet.beforeFirst();
    }

    @Override
    public void afterLast() throws SQLException {
        m_resultSet.afterLast();
    }

    @Override
    public boolean first() throws SQLException {
        return m_resultSet.first();
    }

    @Override
    public boolean last() throws SQLException {
        return m_resultSet.last();
    }

    @Override
    public int getRow() throws SQLException {
        return m_resultSet.getRow();
    }

    @Override
    public boolean absolute(final int row) throws SQLException {
        return m_resultSet.absolute(row);
    }

    @Override
    public boolean relative(final int rows) throws SQLException {
        return m_resultSet.relative(rows);
    }

    @Override
    public boolean previous() throws SQLException {
        return m_resultSet.previous();
    }

    @Override
    public void setFetchDirection(final int direction) throws SQLException {
        m_resultSet.setFetchDirection(direction);
    }

    @Override
    public int getFetchDirection() throws SQLException {
        return m_resultSet.getFetchDirection();
    }

    @Override
    public void setFetchSize(final int rows) throws SQLException {
        m_resultSet.setFetchSize(rows);
    }

    @Override
    public int getFetchSize() throws SQLException {
        return m_resultSet.getFetchSize();
    }

    @Override
    public int getType() throws SQLException {
        return m_resultSet.getType();
    }

    @Override
    public int getConcurrency() throws SQLException {
        return m_resultSet.getConcurrency();
    }

    @Override
    public boolean rowUpdated() throws SQLException {
        return m_resultSet.rowUpdated();
    }

    @Override
    public boolean rowInserted() throws SQLException {
        return m_resultSet.rowInserted();
    }

    @Override
    public boolean rowDeleted() throws SQLException {
        return m_resultSet.rowDeleted();
    }

    @Override
    public void updateNull(final int columnIndex) throws SQLException {
        m_resultSet.updateNull(columnIndex);
    }

    @Override
    public void updateBoolean(final int columnIndex, final boolean x) throws SQLException {
        m_resultSet.updateBoolean(columnIndex, x);
    }

    @Override
    public void updateByte(final int columnIndex, final byte x) throws SQLException {
        m_resultSet.updateByte(columnIndex, x);
    }

    @Override
    public void updateShort(final int columnIndex, final short x) throws SQLException {
        m_resultSet.updateShort(columnIndex, x);
    }

    @Override
    public void updateInt(final int columnIndex, final int x) throws SQLException {
        m_resultSet.updateInt(columnIndex, x);
    }

    @Override
    public void updateLong(final int columnIndex, final long x) throws SQLException {
        m_resultSet.updateLong(columnIndex, x);
    }

    @Override
    public void updateFloat(final int columnIndex, final float x) throws SQLException {
        m_resultSet.updateFloat(columnIndex, x);
    }

    @Override
    public void updateDouble(final int columnIndex, final double x) throws SQLException {
        m_resultSet.updateDouble(columnIndex, x);
    }

    @Override
    public void updateBigDecimal(final int columnIndex, final BigDecimal x) throws SQLException {
        m_resultSet.updateBigDecimal(columnIndex, x);
    }

    @Override
    public void updateString(final int columnIndex, final String x) throws SQLException {
        m_resultSet.updateString(columnIndex, x);
    }

    @Override
    public void updateBytes(final int columnIndex, final byte[] x) throws SQLException {
        m_resultSet.updateBytes(columnIndex, x);
    }

    @Override
    public void updateDate(final int columnIndex, final Date x) throws SQLException {
        m_resultSet.updateDate(columnIndex, x);
    }

    @Override
    public void updateTime(final int columnIndex, final Time x) throws SQLException {
        m_resultSet.updateTime(columnIndex, x);
    }

    @Override
    public void updateTimestamp(final int columnIndex, final Timestamp x) throws SQLException {
        m_resultSet.updateTimestamp(columnIndex, x);
    }

    @Override
    public void updateAsciiStream(final int columnIndex, final InputStream x, final int length) throws SQLException {
        m_resultSet.updateAsciiStream(columnIndex, x, length);
    }

    @Override
    public void updateBinaryStream(final int columnIndex, final InputStream x, final int length) throws SQLException {
        m_resultSet.updateBinaryStream(columnIndex, x, length);
    }

    @Override
    public void updateCharacterStream(final int columnIndex, final Reader x, final int length) throws SQLException {
        m_resultSet.updateCharacterStream(columnIndex, x, length);
    }

    @Override
    public void updateObject(final int columnIndex, final Object x, final int scaleOrLength) throws SQLException {
        m_resultSet.updateObject(columnIndex, x, scaleOrLength);
    }

    @Override
    public void updateObject(final int columnIndex, final Object x) throws SQLException {
        m_resultSet.updateObject(columnIndex, x);
    }

    @Override
    public void updateNull(final String columnLabel) throws SQLException {
        m_resultSet.updateNull(columnLabel);
    }

    @Override
    public void updateBoolean(final String columnLabel, final boolean x) throws SQLException {
        m_resultSet.updateBoolean(columnLabel, x);
    }

    @Override
    public void updateByte(final String columnLabel, final byte x) throws SQLException {
        m_resultSet.updateByte(columnLabel, x);
    }

    @Override
    public void updateShort(final String columnLabel, final short x) throws SQLException {
        m_resultSet.updateShort(columnLabel, x);
    }

    @Override
    public void updateInt(final String columnLabel, final int x) throws SQLException {
        m_resultSet.updateInt(columnLabel, x);
    }

    @Override
    public void updateLong(final String columnLabel, final long x) throws SQLException {
        m_resultSet.updateLong(columnLabel, x);
    }

    @Override
    public void updateFloat(final String columnLabel, final float x) throws SQLException {
        m_resultSet.updateFloat(columnLabel, x);
    }

    @Override
    public void updateDouble(final String columnLabel, final double x) throws SQLException {
        m_resultSet.updateDouble(columnLabel, x);
    }

    @Override
    public void updateBigDecimal(final String columnLabel, final BigDecimal x) throws SQLException {
        m_resultSet.updateBigDecimal(columnLabel, x);
    }

    @Override
    public void updateString(final String columnLabel, final String x) throws SQLException {
        m_resultSet.updateString(columnLabel, x);
    }

    @Override
    public void updateBytes(final String columnLabel, final byte[] x) throws SQLException {
        m_resultSet.updateBytes(columnLabel, x);
    }

    @Override
    public void updateDate(final String columnLabel, final Date x) throws SQLException {
        m_resultSet.updateDate(columnLabel, x);
    }

    @Override
    public void updateTime(final String columnLabel, final Time x) throws SQLException {
        m_resultSet.updateTime(columnLabel, x);
    }

    @Override
    public void updateTimestamp(final String columnLabel, final Timestamp x) throws SQLException {
        m_resultSet.updateTimestamp(columnLabel, x);
    }

    @Override
    public void updateAsciiStream(final String columnLabel, final InputStream x, final int length) throws SQLException {
        m_resultSet.updateAsciiStream(columnLabel, x, length);
    }

    @Override
    public void updateBinaryStream(final String columnLabel, final InputStream x, final int length)
        throws SQLException {
        m_resultSet.updateBinaryStream(columnLabel, x, length);
    }

    @Override
    public void updateCharacterStream(final String columnLabel, final Reader reader, final int length)
        throws SQLException {
        m_resultSet.updateCharacterStream(columnLabel, reader, length);
    }

    @Override
    public void updateObject(final String columnLabel, final Object x, final int scaleOrLength) throws SQLException {
        m_resultSet.updateObject(columnLabel, x, scaleOrLength);
    }

    @Override
    public void updateObject(final String columnLabel, final Object x) throws SQLException {
        m_resultSet.updateObject(columnLabel, x);
    }

    @Override
    public void insertRow() throws SQLException {
        m_resultSet.insertRow();
    }

    @Override
    public void updateRow() throws SQLException {
        m_resultSet.updateRow();
    }

    @Override
    public void deleteRow() throws SQLException {
        m_resultSet.deleteRow();
    }

    @Override
    public void refreshRow() throws SQLException {
        m_resultSet.refreshRow();
    }

    @Override
    public void cancelRowUpdates() throws SQLException {
        m_resultSet.cancelRowUpdates();
    }

    @Override
    public void moveToInsertRow() throws SQLException {
        m_resultSet.moveToInsertRow();
    }

    @Override
    public void moveToCurrentRow() throws SQLException {
        m_resultSet.moveToCurrentRow();
    }

    @Override
    public Statement getStatement() throws SQLException {
        return m_statement;
    }

    @Override
    public Object getObject(final int columnIndex, final Map<String, Class<?>> map) throws SQLException {
        return m_resultSet.getObject(columnIndex, map);
    }

    @Override
    public Ref getRef(final int columnIndex) throws SQLException {
        return m_resultSet.getRef(columnIndex);
    }

    @Override
    public Blob getBlob(final int columnIndex) throws SQLException {
        return m_resultSet.getBlob(columnIndex);
    }

    @Override
    public Clob getClob(final int columnIndex) throws SQLException {
        return m_resultSet.getClob(columnIndex);
    }

    @Override
    public Array getArray(final int columnIndex) throws SQLException {
        return wrap(m_resultSet.getArray(columnIndex));
    }

    @Override
    public Object getObject(final String columnLabel, final Map<String, Class<?>> map) throws SQLException {
        return m_resultSet.getObject(columnLabel, map);
    }

    @Override
    public Ref getRef(final String columnLabel) throws SQLException {
        return m_resultSet.getRef(columnLabel);
    }

    @Override
    public Blob getBlob(final String columnLabel) throws SQLException {
        return m_resultSet.getBlob(columnLabel);
    }

    @Override
    public Clob getClob(final String columnLabel) throws SQLException {
        return m_resultSet.getClob(columnLabel);
    }

    @Override
    public Array getArray(final String columnLabel) throws SQLException {
        return wrap(m_resultSet.getArray(columnLabel));
    }

    @Override
    public Date getDate(final int columnIndex, final Calendar cal) throws SQLException {
        return m_resultSet.getDate(columnIndex, cal);
    }

    @Override
    public Date getDate(final String columnLabel, final Calendar cal) throws SQLException {
        return m_resultSet.getDate(columnLabel, cal);
    }

    @Override
    public Time getTime(final int columnIndex, final Calendar cal) throws SQLException {
        return m_resultSet.getTime(columnIndex, cal);
    }

    @Override
    public Time getTime(final String columnLabel, final Calendar cal) throws SQLException {
        return m_resultSet.getTime(columnLabel, cal);
    }

    @Override
    public Timestamp getTimestamp(final int columnIndex, final Calendar cal) throws SQLException {
        return m_resultSet.getTimestamp(columnIndex, cal);
    }

    @Override
    public Timestamp getTimestamp(final String columnLabel, final Calendar cal) throws SQLException {
        return m_resultSet.getTimestamp(columnLabel, cal);
    }

    @Override
    public URL getURL(final int columnIndex) throws SQLException {
        return m_resultSet.getURL(columnIndex);
    }

    @Override
    public URL getURL(final String columnLabel) throws SQLException {
        return m_resultSet.getURL(columnLabel);
    }

    @Override
    public void updateRef(final int columnIndex, final Ref x) throws SQLException {
        m_resultSet.updateRef(columnIndex, x);
    }

    @Override
    public void updateRef(final String columnLabel, final Ref x) throws SQLException {
        m_resultSet.updateRef(columnLabel, x);
    }

    @Override
    public void updateBlob(final int columnIndex, final Blob x) throws SQLException {
        m_resultSet.updateBlob(columnIndex, x);
    }

    @Override
    public void updateBlob(final String columnLabel, final Blob x) throws SQLException {
        m_resultSet.updateBlob(columnLabel, x);
    }

    @Override
    public void updateClob(final int columnIndex, final Clob x) throws SQLException {
        m_resultSet.updateClob(columnIndex, x);
    }

    @Override
    public void updateClob(final String columnLabel, final Clob x) throws SQLException {
        m_resultSet.updateClob(columnLabel, x);
    }

    @Override
    public void updateArray(final int columnIndex, final Array x) throws SQLException {
        m_resultSet.updateArray(columnIndex, x);
    }

    @Override
    public void updateArray(final String columnLabel, final Array x) throws SQLException {
        m_resultSet.updateArray(columnLabel, x);
    }

    @Override
    public RowId getRowId(final int columnIndex) throws SQLException {
        return m_resultSet.getRowId(columnIndex);
    }

    @Override
    public RowId getRowId(final String columnLabel) throws SQLException {
        return m_resultSet.getRowId(columnLabel);
    }

    @Override
    public void updateRowId(final int columnIndex, final RowId x) throws SQLException {
        m_resultSet.updateRowId(columnIndex, x);
    }

    @Override
    public void updateRowId(final String columnLabel, final RowId x) throws SQLException {
        m_resultSet.updateRowId(columnLabel, x);
    }

    @Override
    public int getHoldability() throws SQLException {
        return m_resultSet.getHoldability();
    }

    @Override
    public boolean isClosed() throws SQLException {
        return m_resultSet.isClosed();
    }

    @Override
    public void updateNString(final int columnIndex, final String nString) throws SQLException {
        m_resultSet.updateNString(columnIndex, nString);
    }

    @Override
    public void updateNString(final String columnLabel, final String nString) throws SQLException {
        m_resultSet.updateNString(columnLabel, nString);
    }

    @Override
    public void updateNClob(final int columnIndex, final NClob nClob) throws SQLException {
        m_resultSet.updateNClob(columnIndex, nClob);
    }

    @Override
    public void updateNClob(final String columnLabel, final NClob nClob) throws SQLException {
        m_resultSet.updateNClob(columnLabel, nClob);
    }

    @Override
    public NClob getNClob(final int columnIndex) throws SQLException {
        return m_resultSet.getNClob(columnIndex);
    }

    @Override
    public NClob getNClob(final String columnLabel) throws SQLException {
        return m_resultSet.getNClob(columnLabel);
    }

    @Override
    public SQLXML getSQLXML(final int columnIndex) throws SQLException {
        return m_resultSet.getSQLXML(columnIndex);
    }

    @Override
    public SQLXML getSQLXML(final String columnLabel) throws SQLException {
        return m_resultSet.getSQLXML(columnLabel);
    }

    @Override
    public void updateSQLXML(final int columnIndex, final SQLXML xmlObject) throws SQLException {
        m_resultSet.updateSQLXML(columnIndex, xmlObject);
    }

    @Override
    public void updateSQLXML(final String columnLabel, final SQLXML xmlObject) throws SQLException {
        m_resultSet.updateSQLXML(columnLabel, xmlObject);
    }

    @Override
    public String getNString(final int columnIndex) throws SQLException {
        return m_resultSet.getNString(columnIndex);
    }

    @Override
    public String getNString(final String columnLabel) throws SQLException {
        return m_resultSet.getNString(columnLabel);
    }

    @Override
    public Reader getNCharacterStream(final int columnIndex) throws SQLException {
        return m_resultSet.getNCharacterStream(columnIndex);
    }

    @Override
    public Reader getNCharacterStream(final String columnLabel) throws SQLException {
        return m_resultSet.getNCharacterStream(columnLabel);
    }

    @Override
    public void updateNCharacterStream(final int columnIndex, final Reader x, final long length) throws SQLException {
        m_resultSet.updateNCharacterStream(columnIndex, x, length);
    }

    @Override
    public void updateNCharacterStream(final String columnLabel, final Reader reader, final long length)
        throws SQLException {
        m_resultSet.updateNCharacterStream(columnLabel, reader, length);
    }

    @Override
    public void updateAsciiStream(final int columnIndex, final InputStream x, final long length) throws SQLException {
        m_resultSet.updateAsciiStream(columnIndex, x, length);
    }

    @Override
    public void updateBinaryStream(final int columnIndex, final InputStream x, final long length) throws SQLException {
        m_resultSet.updateBinaryStream(columnIndex, x, length);
    }

    @Override
    public void updateCharacterStream(final int columnIndex, final Reader x, final long length) throws SQLException {
        m_resultSet.updateCharacterStream(columnIndex, x, length);
    }

    @Override
    public void updateAsciiStream(final String columnLabel, final InputStream x, final long length)
        throws SQLException {
        m_resultSet.updateAsciiStream(columnLabel, x, length);
    }

    @Override
    public void updateBinaryStream(final String columnLabel, final InputStream x, final long length)
        throws SQLException {
        m_resultSet.updateBinaryStream(columnLabel, x, length);
    }

    @Override
    public void updateCharacterStream(final String columnLabel, final Reader reader, final long length)
        throws SQLException {
        m_resultSet.updateCharacterStream(columnLabel, reader, length);
    }

    @Override
    public void updateBlob(final int columnIndex, final InputStream inputStream, final long length)
        throws SQLException {
        m_resultSet.updateBlob(columnIndex, inputStream, length);
    }

    @Override
    public void updateBlob(final String columnLabel, final InputStream inputStream, final long length)
        throws SQLException {
        m_resultSet.updateBlob(columnLabel, inputStream, length);
    }

    @Override
    public void updateClob(final int columnIndex, final Reader reader, final long length) throws SQLException {
        m_resultSet.updateClob(columnIndex, reader, length);
    }

    @Override
    public void updateClob(final String columnLabel, final Reader reader, final long length) throws SQLException {
        m_resultSet.updateClob(columnLabel, reader, length);
    }

    @Override
    public void updateNClob(final int columnIndex, final Reader reader, final long length) throws SQLException {
        m_resultSet.updateNClob(columnIndex, reader, length);
    }

    @Override
    public void updateNClob(final String columnLabel, final Reader reader, final long length) throws SQLException {
        m_resultSet.updateNClob(columnLabel, reader, length);
    }

    @Override
    public void updateNCharacterStream(final int columnIndex, final Reader x) throws SQLException {
        m_resultSet.updateNCharacterStream(columnIndex, x);
    }

    @Override
    public void updateNCharacterStream(final String columnLabel, final Reader reader) throws SQLException {
        m_resultSet.updateNCharacterStream(columnLabel, reader);
    }

    @Override
    public void updateAsciiStream(final int columnIndex, final InputStream x) throws SQLException {
        m_resultSet.updateAsciiStream(columnIndex, x);
    }

    @Override
    public void updateBinaryStream(final int columnIndex, final InputStream x) throws SQLException {
        m_resultSet.updateBinaryStream(columnIndex, x);
    }

    @Override
    public void updateCharacterStream(final int columnIndex, final Reader x) throws SQLException {
        m_resultSet.updateCharacterStream(columnIndex, x);
    }

    @Override
    public void updateAsciiStream(final String columnLabel, final InputStream x) throws SQLException {
        m_resultSet.updateAsciiStream(columnLabel, x);
    }

    @Override
    public void updateBinaryStream(final String columnLabel, final InputStream x) throws SQLException {
        m_resultSet.updateBinaryStream(columnLabel, x);
    }

    @Override
    public void updateCharacterStream(final String columnLabel, final Reader reader) throws SQLException {
        m_resultSet.updateCharacterStream(columnLabel, reader);
    }

    @Override
    public void updateBlob(final int columnIndex, final InputStream inputStream) throws SQLException {
        m_resultSet.updateBlob(columnIndex, inputStream);
    }

    @Override
    public void updateBlob(final String columnLabel, final InputStream inputStream) throws SQLException {
        m_resultSet.updateBlob(columnLabel, inputStream);
    }

    @Override
    public void updateClob(final int columnIndex, final Reader reader) throws SQLException {
        m_resultSet.updateClob(columnIndex, reader);
    }

    @Override
    public void updateClob(final String columnLabel, final Reader reader) throws SQLException {
        m_resultSet.updateClob(columnLabel, reader);
    }

    @Override
    public void updateNClob(final int columnIndex, final Reader reader) throws SQLException {
        m_resultSet.updateNClob(columnIndex, reader);
    }

    @Override
    public void updateNClob(final String columnLabel, final Reader reader) throws SQLException {
        m_resultSet.updateNClob(columnLabel, reader);
    }

    @Override
    public <T> T getObject(final int columnIndex, final Class<T> type) throws SQLException {
        return m_resultSet.getObject(columnIndex, type);
    }

    @Override
    public <T> T getObject(final String columnLabel, final Class<T> type) throws SQLException {
        return m_resultSet.getObject(columnLabel, type);
    }

    /**
     * Wraps an {@link Array} object.
     *
     * @param array the {@link Array} object to wrap.
     * @return the wrapped {@link Array} object.
     * @throws SQLException if a database access error occurs or called on a closed instance.
     */
    protected abstract Array wrap(Array array) throws SQLException;

}
