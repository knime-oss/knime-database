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

package org.knime.database.connection.wrappers;

import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Wrapper;
import java.util.Map;
import java.util.Objects;

/**
 * {@link Array} wrapper that delegates every call to the wrapped instance.
 *
 * @author Noemi Balassa
 */
public abstract class AbstractArrayWrapper implements Array, Wrapper {

    private final Array m_array;

    /**
     * Constructs an {@link AbstractArrayWrapper}.
     *
     * @param array the {@link Array} object to wrap.
     */
    protected AbstractArrayWrapper(final Array array) {
        m_array = Objects.requireNonNull(array, "array");
    }

    @Override
    public String getBaseTypeName() throws SQLException {
        return m_array.getBaseTypeName();
    }

    @Override
    public int getBaseType() throws SQLException {
        return m_array.getBaseType();
    }

    @Override
    public Object getArray() throws SQLException {
        return m_array.getArray();
    }

    @Override
    public Object getArray(final Map<String, Class<?>> map) throws SQLException {
        return m_array.getArray(map);
    }

    @Override
    public Object getArray(final long index, final int count) throws SQLException {
        return m_array.getArray(index, count);
    }

    @Override
    public Object getArray(final long index, final int count, final Map<String, Class<?>> map) throws SQLException {
        return m_array.getArray(index, count, map);
    }

    @Override
    public ResultSet getResultSet() throws SQLException {
        return wrap(m_array.getResultSet());
    }

    @Override
    public ResultSet getResultSet(final Map<String, Class<?>> map) throws SQLException {
        return wrap(m_array.getResultSet(map));
    }

    @Override
    public ResultSet getResultSet(final long index, final int count) throws SQLException {
        return wrap(m_array.getResultSet(index, count));
    }

    @Override
    public ResultSet getResultSet(final long index, final int count, final Map<String, Class<?>> map)
        throws SQLException {
        return wrap(m_array.getResultSet(index, count, map));
    }

    @Override
    public void free() throws SQLException {
        m_array.free();
    }

    @Override
    public boolean isWrapperFor(final Class<?> iface) throws SQLException {
        return iface.isInstance(this) || m_array instanceof Wrapper && ((Wrapper)m_array).isWrapperFor(iface);
    }

    @Override
    public <T> T unwrap(final Class<T> iface) throws SQLException {
        if (iface.isInstance(this)) {
            return iface.cast(this);
        }
        if (m_array instanceof Wrapper) {
            return ((Wrapper)m_array).unwrap(iface);
        }
        throw new SQLException("No wrapped " + iface.getTypeName() + " could be found.");
    }

    /**
     * Wraps a {@link ResultSet} object.
     *
     * @param resultSet the {@link ResultSet} object to wrap.
     * @return the wrapped {@link ResultSet} object.
     * @throws SQLException if a database access error occurs.
     */
    protected abstract ResultSet wrap(ResultSet resultSet) throws SQLException;

}
