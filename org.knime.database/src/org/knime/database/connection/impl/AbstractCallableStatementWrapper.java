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
import java.sql.CallableStatement;
import java.sql.Clob;
import java.sql.Connection;
import java.sql.Date;
import java.sql.NClob;
import java.sql.Ref;
import java.sql.RowId;
import java.sql.SQLException;
import java.sql.SQLXML;
import java.sql.Time;
import java.sql.Timestamp;
import java.util.Calendar;
import java.util.Map;

/**
 * {@link CallableStatement} wrapper that delegates every call to the wrapped instance.
 *
 * @author Noemi Balassa
 */
public abstract class AbstractCallableStatementWrapper extends AbstractPreparedStatementWrapper
    implements CallableStatement {

    private final CallableStatement m_statement;

    /**
     * Constructs an {@link AbstractCallableStatementWrapper}.
     *
     * @param connection the {@link Connection} object that constructs the statement.
     * @param statement the {@link CallableStatement} object to wrap.
     */
    protected AbstractCallableStatementWrapper(final Connection connection, final CallableStatement statement) {
        super(connection, statement);
        m_statement = statement;
    }

    @Override
    public void registerOutParameter(final int parameterIndex, final int sqlType) throws SQLException {
        m_statement.registerOutParameter(parameterIndex, sqlType);
    }

    @Override
    public void registerOutParameter(final int parameterIndex, final int sqlType, final int scale) throws SQLException {
        m_statement.registerOutParameter(parameterIndex, sqlType, scale);
    }

    @Override
    public boolean wasNull() throws SQLException {
        return m_statement.wasNull();
    }

    @Override
    public String getString(final int parameterIndex) throws SQLException {
        return m_statement.getString(parameterIndex);
    }

    @Override
    public boolean getBoolean(final int parameterIndex) throws SQLException {
        return m_statement.getBoolean(parameterIndex);
    }

    @Override
    public byte getByte(final int parameterIndex) throws SQLException {
        return m_statement.getByte(parameterIndex);
    }

    @Override
    public short getShort(final int parameterIndex) throws SQLException {
        return m_statement.getShort(parameterIndex);
    }

    @Override
    public int getInt(final int parameterIndex) throws SQLException {
        return m_statement.getInt(parameterIndex);
    }

    @Override
    public long getLong(final int parameterIndex) throws SQLException {
        return m_statement.getLong(parameterIndex);
    }

    @Override
    public float getFloat(final int parameterIndex) throws SQLException {
        return m_statement.getFloat(parameterIndex);
    }

    @Override
    public double getDouble(final int parameterIndex) throws SQLException {
        return m_statement.getDouble(parameterIndex);
    }

    @Deprecated
    @Override
    public BigDecimal getBigDecimal(final int parameterIndex, final int scale) throws SQLException {
        return m_statement.getBigDecimal(parameterIndex, scale);
    }

    @Override
    public byte[] getBytes(final int parameterIndex) throws SQLException {
        return m_statement.getBytes(parameterIndex);
    }

    @Override
    public Date getDate(final int parameterIndex) throws SQLException {
        return m_statement.getDate(parameterIndex);
    }

    @Override
    public Time getTime(final int parameterIndex) throws SQLException {
        return m_statement.getTime(parameterIndex);
    }

    @Override
    public Timestamp getTimestamp(final int parameterIndex) throws SQLException {
        return m_statement.getTimestamp(parameterIndex);
    }

    @Override
    public Object getObject(final int parameterIndex) throws SQLException {
        return m_statement.getObject(parameterIndex);
    }

    @Override
    public BigDecimal getBigDecimal(final int parameterIndex) throws SQLException {
        return m_statement.getBigDecimal(parameterIndex);
    }

    @Override
    public Object getObject(final int parameterIndex, final Map<String, Class<?>> map) throws SQLException {
        return m_statement.getObject(parameterIndex, map);
    }

    @Override
    public Ref getRef(final int parameterIndex) throws SQLException {
        return m_statement.getRef(parameterIndex);
    }

    @Override
    public Blob getBlob(final int parameterIndex) throws SQLException {
        return m_statement.getBlob(parameterIndex);
    }

    @Override
    public Clob getClob(final int parameterIndex) throws SQLException {
        return m_statement.getClob(parameterIndex);
    }

    @Override
    public Array getArray(final int parameterIndex) throws SQLException {
        return m_statement.getArray(parameterIndex);
    }

    @Override
    public Date getDate(final int parameterIndex, final Calendar cal) throws SQLException {
        return m_statement.getDate(parameterIndex, cal);
    }

    @Override
    public Time getTime(final int parameterIndex, final Calendar cal) throws SQLException {
        return m_statement.getTime(parameterIndex, cal);
    }

    @Override
    public Timestamp getTimestamp(final int parameterIndex, final Calendar cal) throws SQLException {
        return m_statement.getTimestamp(parameterIndex, cal);
    }

    @Override
    public void registerOutParameter(final int parameterIndex, final int sqlType, final String typeName)
        throws SQLException {
        m_statement.registerOutParameter(parameterIndex, sqlType, typeName);
    }

    @Override
    public void registerOutParameter(final String parameterName, final int sqlType) throws SQLException {
        m_statement.registerOutParameter(parameterName, sqlType);
    }

    @Override
    public void registerOutParameter(final String parameterName, final int sqlType, final int scale)
        throws SQLException {
        m_statement.registerOutParameter(parameterName, sqlType, scale);
    }

    @Override
    public void registerOutParameter(final String parameterName, final int sqlType, final String typeName)
        throws SQLException {
        m_statement.registerOutParameter(parameterName, sqlType, typeName);
    }

    @Override
    public URL getURL(final int parameterIndex) throws SQLException {
        return m_statement.getURL(parameterIndex);
    }

    @Override
    public void setURL(final String parameterName, final URL val) throws SQLException {
        m_statement.setURL(parameterName, val);
    }

    @Override
    public void setNull(final String parameterName, final int sqlType) throws SQLException {
        m_statement.setNull(parameterName, sqlType);
    }

    @Override
    public void setBoolean(final String parameterName, final boolean x) throws SQLException {
        m_statement.setBoolean(parameterName, x);
    }

    @Override
    public void setByte(final String parameterName, final byte x) throws SQLException {
        m_statement.setByte(parameterName, x);
    }

    @Override
    public void setShort(final String parameterName, final short x) throws SQLException {
        m_statement.setShort(parameterName, x);
    }

    @Override
    public void setInt(final String parameterName, final int x) throws SQLException {
        m_statement.setInt(parameterName, x);
    }

    @Override
    public void setLong(final String parameterName, final long x) throws SQLException {
        m_statement.setLong(parameterName, x);
    }

    @Override
    public void setFloat(final String parameterName, final float x) throws SQLException {
        m_statement.setFloat(parameterName, x);
    }

    @Override
    public void setDouble(final String parameterName, final double x) throws SQLException {
        m_statement.setDouble(parameterName, x);
    }

    @Override
    public void setBigDecimal(final String parameterName, final BigDecimal x) throws SQLException {
        m_statement.setBigDecimal(parameterName, x);
    }

    @Override
    public void setString(final String parameterName, final String x) throws SQLException {
        m_statement.setString(parameterName, x);
    }

    @Override
    public void setBytes(final String parameterName, final byte[] x) throws SQLException {
        m_statement.setBytes(parameterName, x);
    }

    @Override
    public void setDate(final String parameterName, final Date x) throws SQLException {
        m_statement.setDate(parameterName, x);
    }

    @Override
    public void setTime(final String parameterName, final Time x) throws SQLException {
        m_statement.setTime(parameterName, x);
    }

    @Override
    public void setTimestamp(final String parameterName, final Timestamp x) throws SQLException {
        m_statement.setTimestamp(parameterName, x);
    }

    @Override
    public void setAsciiStream(final String parameterName, final InputStream x, final int length) throws SQLException {
        m_statement.setAsciiStream(parameterName, x, length);
    }

    @Override
    public void setBinaryStream(final String parameterName, final InputStream x, final int length) throws SQLException {
        m_statement.setBinaryStream(parameterName, x, length);
    }

    @Override
    public void setObject(final String parameterName, final Object x, final int targetSqlType, final int scale)
        throws SQLException {
        m_statement.setObject(parameterName, x, targetSqlType, scale);
    }

    @Override
    public void setObject(final String parameterName, final Object x, final int targetSqlType) throws SQLException {
        m_statement.setObject(parameterName, x, targetSqlType);
    }

    @Override
    public void setObject(final String parameterName, final Object x) throws SQLException {
        m_statement.setObject(parameterName, x);
    }

    @Override
    public void setCharacterStream(final String parameterName, final Reader reader, final int length)
        throws SQLException {
        m_statement.setCharacterStream(parameterName, reader, length);
    }

    @Override
    public void setDate(final String parameterName, final Date x, final Calendar cal) throws SQLException {
        m_statement.setDate(parameterName, x, cal);
    }

    @Override
    public void setTime(final String parameterName, final Time x, final Calendar cal) throws SQLException {
        m_statement.setTime(parameterName, x, cal);
    }

    @Override
    public void setTimestamp(final String parameterName, final Timestamp x, final Calendar cal) throws SQLException {
        m_statement.setTimestamp(parameterName, x, cal);
    }

    @Override
    public void setNull(final String parameterName, final int sqlType, final String typeName) throws SQLException {
        m_statement.setNull(parameterName, sqlType, typeName);
    }

    @Override
    public String getString(final String parameterName) throws SQLException {
        return m_statement.getString(parameterName);
    }

    @Override
    public boolean getBoolean(final String parameterName) throws SQLException {
        return m_statement.getBoolean(parameterName);
    }

    @Override
    public byte getByte(final String parameterName) throws SQLException {
        return m_statement.getByte(parameterName);
    }

    @Override
    public short getShort(final String parameterName) throws SQLException {
        return m_statement.getShort(parameterName);
    }

    @Override
    public int getInt(final String parameterName) throws SQLException {
        return m_statement.getInt(parameterName);
    }

    @Override
    public long getLong(final String parameterName) throws SQLException {
        return m_statement.getLong(parameterName);
    }

    @Override
    public float getFloat(final String parameterName) throws SQLException {
        return m_statement.getFloat(parameterName);
    }

    @Override
    public double getDouble(final String parameterName) throws SQLException {
        return m_statement.getDouble(parameterName);
    }

    @Override
    public byte[] getBytes(final String parameterName) throws SQLException {
        return m_statement.getBytes(parameterName);
    }

    @Override
    public Date getDate(final String parameterName) throws SQLException {
        return m_statement.getDate(parameterName);
    }

    @Override
    public Time getTime(final String parameterName) throws SQLException {
        return m_statement.getTime(parameterName);
    }

    @Override
    public Timestamp getTimestamp(final String parameterName) throws SQLException {
        return m_statement.getTimestamp(parameterName);
    }

    @Override
    public Object getObject(final String parameterName) throws SQLException {
        return m_statement.getObject(parameterName);
    }

    @Override
    public BigDecimal getBigDecimal(final String parameterName) throws SQLException {
        return m_statement.getBigDecimal(parameterName);
    }

    @Override
    public Object getObject(final String parameterName, final Map<String, Class<?>> map) throws SQLException {
        return m_statement.getObject(parameterName, map);
    }

    @Override
    public Ref getRef(final String parameterName) throws SQLException {
        return m_statement.getRef(parameterName);
    }

    @Override
    public Blob getBlob(final String parameterName) throws SQLException {
        return m_statement.getBlob(parameterName);
    }

    @Override
    public Clob getClob(final String parameterName) throws SQLException {
        return m_statement.getClob(parameterName);
    }

    @Override
    public Array getArray(final String parameterName) throws SQLException {
        return m_statement.getArray(parameterName);
    }

    @Override
    public Date getDate(final String parameterName, final Calendar cal) throws SQLException {
        return m_statement.getDate(parameterName, cal);
    }

    @Override
    public Time getTime(final String parameterName, final Calendar cal) throws SQLException {
        return m_statement.getTime(parameterName, cal);
    }

    @Override
    public Timestamp getTimestamp(final String parameterName, final Calendar cal) throws SQLException {
        return m_statement.getTimestamp(parameterName, cal);
    }

    @Override
    public URL getURL(final String parameterName) throws SQLException {
        return m_statement.getURL(parameterName);
    }

    @Override
    public RowId getRowId(final int parameterIndex) throws SQLException {
        return m_statement.getRowId(parameterIndex);
    }

    @Override
    public RowId getRowId(final String parameterName) throws SQLException {
        return m_statement.getRowId(parameterName);
    }

    @Override
    public void setRowId(final String parameterName, final RowId x) throws SQLException {
        m_statement.setRowId(parameterName, x);
    }

    @Override
    public void setNString(final String parameterName, final String value) throws SQLException {
        m_statement.setNString(parameterName, value);
    }

    @Override
    public void setNCharacterStream(final String parameterName, final Reader value, final long length)
        throws SQLException {
        m_statement.setNCharacterStream(parameterName, value, length);
    }

    @Override
    public void setNClob(final String parameterName, final NClob value) throws SQLException {
        m_statement.setNClob(parameterName, value);
    }

    @Override
    public void setClob(final String parameterName, final Reader reader, final long length) throws SQLException {
        m_statement.setClob(parameterName, reader, length);
    }

    @Override
    public void setBlob(final String parameterName, final InputStream inputStream, final long length)
        throws SQLException {
        m_statement.setBlob(parameterName, inputStream, length);
    }

    @Override
    public void setNClob(final String parameterName, final Reader reader, final long length) throws SQLException {
        m_statement.setNClob(parameterName, reader, length);
    }

    @Override
    public NClob getNClob(final int parameterIndex) throws SQLException {
        return m_statement.getNClob(parameterIndex);
    }

    @Override
    public NClob getNClob(final String parameterName) throws SQLException {
        return m_statement.getNClob(parameterName);
    }

    @Override
    public void setSQLXML(final String parameterName, final SQLXML xmlObject) throws SQLException {
        m_statement.setSQLXML(parameterName, xmlObject);
    }

    @Override
    public SQLXML getSQLXML(final int parameterIndex) throws SQLException {
        return m_statement.getSQLXML(parameterIndex);
    }

    @Override
    public SQLXML getSQLXML(final String parameterName) throws SQLException {
        return m_statement.getSQLXML(parameterName);
    }

    @Override
    public String getNString(final int parameterIndex) throws SQLException {
        return m_statement.getNString(parameterIndex);
    }

    @Override
    public String getNString(final String parameterName) throws SQLException {
        return m_statement.getNString(parameterName);
    }

    @Override
    public Reader getNCharacterStream(final int parameterIndex) throws SQLException {
        return m_statement.getNCharacterStream(parameterIndex);
    }

    @Override
    public Reader getNCharacterStream(final String parameterName) throws SQLException {
        return m_statement.getNCharacterStream(parameterName);
    }

    @Override
    public Reader getCharacterStream(final int parameterIndex) throws SQLException {
        return m_statement.getCharacterStream(parameterIndex);
    }

    @Override
    public Reader getCharacterStream(final String parameterName) throws SQLException {
        return m_statement.getCharacterStream(parameterName);
    }

    @Override
    public void setBlob(final String parameterName, final Blob x) throws SQLException {
        m_statement.setBlob(parameterName, x);
    }

    @Override
    public void setClob(final String parameterName, final Clob x) throws SQLException {
        m_statement.setClob(parameterName, x);
    }

    @Override
    public void setAsciiStream(final String parameterName, final InputStream x, final long length) throws SQLException {
        m_statement.setAsciiStream(parameterName, x, length);
    }

    @Override
    public void setBinaryStream(final String parameterName, final InputStream x, final long length)
        throws SQLException {
        m_statement.setBinaryStream(parameterName, x, length);
    }

    @Override
    public void setCharacterStream(final String parameterName, final Reader reader, final long length)
        throws SQLException {
        m_statement.setCharacterStream(parameterName, reader, length);
    }

    @Override
    public void setAsciiStream(final String parameterName, final InputStream x) throws SQLException {
        m_statement.setAsciiStream(parameterName, x);
    }

    @Override
    public void setBinaryStream(final String parameterName, final InputStream x) throws SQLException {
        m_statement.setBinaryStream(parameterName, x);
    }

    @Override
    public void setCharacterStream(final String parameterName, final Reader reader) throws SQLException {
        m_statement.setCharacterStream(parameterName, reader);
    }

    @Override
    public void setNCharacterStream(final String parameterName, final Reader value) throws SQLException {
        m_statement.setNCharacterStream(parameterName, value);
    }

    @Override
    public void setClob(final String parameterName, final Reader reader) throws SQLException {
        m_statement.setClob(parameterName, reader);
    }

    @Override
    public void setBlob(final String parameterName, final InputStream inputStream) throws SQLException {
        m_statement.setBlob(parameterName, inputStream);
    }

    @Override
    public void setNClob(final String parameterName, final Reader reader) throws SQLException {
        m_statement.setNClob(parameterName, reader);
    }

    @Override
    public <T> T getObject(final int parameterIndex, final Class<T> type) throws SQLException {
        return m_statement.getObject(parameterIndex, type);
    }

    @Override
    public <T> T getObject(final String parameterName, final Class<T> type) throws SQLException {
        return m_statement.getObject(parameterName, type);
    }

}
