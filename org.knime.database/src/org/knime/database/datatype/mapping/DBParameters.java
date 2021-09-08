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

package org.knime.database.datatype.mapping;

import static java.util.Objects.requireNonNull;

import org.apache.commons.lang3.tuple.Pair;
import org.knime.core.data.convert.map.Destination;
import org.knime.core.data.convert.map.Source;
import org.knime.database.agent.writer.impl.FillProperties;
import org.knime.database.session.DBSession;

/**
 * The parameters passed to database consumers and producers of KNIME cell values.
 *
 * @param <D> DBDestination implementation
 * @param <S> DBSource implementation
 *
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 */
public class DBParameters<D extends DBDestination, S extends DBSource>
    implements Destination.ConsumerParameters<D>, Source.ProducerParameters<S> {

    /**
     * Creates an array of {@link DBParameters} objects with column indices starting from 1.
     *
     * @param parameterCount the number of parameters to create
     * @param session the current session.
     * @return array with default parameters from 1 to {@code parameterCount}
     */
    public static DBParameters<DBDestination, DBSource>[] createDefault(final int parameterCount,
        final DBSession session) {
        if (parameterCount < 0) {
            throw new IllegalArgumentException("parameterCount must not be less than 0");
        }
        @SuppressWarnings("unchecked")
        final DBParameters<DBDestination, DBSource>[] dbParameter = new DBParameters[parameterCount];
        for (int i = 1; i <= parameterCount; i++) {
            dbParameter[i - 1] = new DBParameters<>(i, session);
        }
        return dbParameter;
    }

    /**
     * Creates an array of {@link DBParameters} objects for the given column names.
     *
     * @param columnNames the name of the columns in the order they are used
     * @param session the current session.
     * @param checkMissing <code>true</code> if missing values should be checked and rejected
     * @return array with parameters for the given column names
     * @since 4.5
     */
    public static DBParameters<DBDestination, DBSource>[] createDefault(final String[] columnNames,
        final DBSession session, final boolean checkMissing) {
        if (columnNames == null) {
            throw new IllegalArgumentException("column names must not be null");
        }
        @SuppressWarnings("unchecked")
        final DBParameters<DBDestination, DBSource>[] dbParameter = new DBParameters[columnNames.length];
        for (int i = 0; i < columnNames.length; i++) {
            dbParameter[i] = new DBParameters<>(i + 1, columnNames[i], checkMissing, checkMissing, session);
        }
        return dbParameter;
    }

    /**
     * Creates an array of {@link DBParameters} objects with column indices starting from 1.
     *
     * @param fillProperties the {@link FillProperties}
     * @param session the current session.
     * @return array with default parameters from 1 to {@code parameterCount}
     * @since 4.5
     */
    public static DBParameters<DBDestination, DBSource>[] createDefault(final FillProperties fillProperties,
        final DBSession session) {
        final boolean checkMissing = fillProperties.checkMissing();
        final Pair<String, Boolean>[] pairs = fillProperties.getColumnMapping();
        final int parameterCount = pairs.length;
        @SuppressWarnings("unchecked")
        final DBParameters<DBDestination, DBSource>[] dbParameter = new DBParameters[parameterCount];

        for (int i = 1; i <= parameterCount; i++) {
            final Pair<String, Boolean> pair = pairs[i - 1];
            dbParameter[i - 1] = new DBParameters<>(i, pair.getLeft(), pair.getRight(), checkMissing, session);
        }

        return dbParameter;
    }

    private final int m_columnIndex;

    private final DBSession m_session;

    private final String m_columnName;

    private final boolean m_isWhereColumn;

    private final boolean m_checkMissing;

    /**
     * Constructs a {@link DBParameters}.
     *
     * @param columnIndex the index of the column to read from or write to
     * @param session the current session.
     */
    public DBParameters(final int columnIndex, final DBSession session) {
        if (columnIndex <= 0) {
            throw new IllegalArgumentException("Column index must be greater then zero");
        }
        m_columnIndex = columnIndex;
        m_session = requireNonNull(session, "session");
        m_columnName = null;
        m_isWhereColumn = false;
        m_checkMissing = false;
    }

    /**
     * Constructs a {@link DBParameters}.
     *
     * @param columnIndex the index of the column to read from or write to
     * @param columnName the column name
     * @param isWhereCol flag whether this column is a where column or not
     * @param checkMissing flag whether missing values should be checked for where columns
     * @param session the current session.
     * @since 4.5
     */
    public DBParameters(final int columnIndex, final String columnName, final boolean isWhereCol,
        final boolean checkMissing, final DBSession session) {
        if (columnIndex <= 0) {
            throw new IllegalArgumentException("Column index must be greater then zero");
        }
        m_columnIndex = columnIndex;
        m_session = requireNonNull(session, "session");
        m_columnName = columnName;
        m_isWhereColumn = isWhereCol;
        m_checkMissing = checkMissing;
    }

    /**
     * Gets the index of the column to read from or write to.
     *
     * @return the columnIndex
     */
    public int getColumnIndex() {
        return m_columnIndex;
    }

    /**
     * Gets the session.
     *
     * @return a {@link DBSession} object.
     */
    public DBSession getSession() {
        return m_session;
    }

    @Override
    public String toString() {
        return "DBParameters(" + m_columnIndex + ")";
    }

    /**
     * Gets the name of the column or <code>null</code> if unknown.
     *
     * @return the column name or <code>null</code> if unknown
     * @since 4.5
     */
    public String getColumnName() {
        return m_columnName;
    }

    /**
     * Returns true or false whether the column is a where column or not.
     *
     * @return true if the column is a where column
     * @since 4.5
     * @see #checkMissing()
     */
    public boolean isWhereColumn() {
        return m_isWhereColumn;
    }

    /**
     * Returns <code>true</code> if a missing value check should be done for WHERE columns.
     * @return <code>true</code> if a check for missing value columns should be done
     * @see #isWhereColumn()
     * @since 4.5
     */
    public boolean checkMissing() {
        return m_checkMissing;
    }

}
