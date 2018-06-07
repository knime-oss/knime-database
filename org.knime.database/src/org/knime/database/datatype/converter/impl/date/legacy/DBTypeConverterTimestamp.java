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
 *   01.05.2017 (koetter): created
 */
package org.knime.database.datatype.converter.impl.date.legacy;

import java.io.IOException;
import java.sql.JDBCType;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Optional;
import java.util.TimeZone;

import org.knime.core.data.blob.BinaryObjectCellFactory;
import org.knime.core.data.date.DateAndTimeCell;
import org.knime.core.data.date.DateAndTimeValue;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.datatype.converter.DB2KNIMETypeConverter;
import org.knime.database.datatype.converter.DB2KNIMETypeConverterFactory;
import org.knime.database.datatype.converter.DataConverterFactory;
import org.knime.database.datatype.converter.KNIME2DBTypeConverterFactory;
import org.knime.database.datatype.converter.impl.helper.AbstractBidirectionalDBTypeConverter;

/**
 *
 * @author Tobias Koetter, KNIME.com
 */
public final class DBTypeConverterTimestamp
    extends AbstractBidirectionalDBTypeConverter<DateAndTimeValue, DateAndTimeCell, Timestamp> {

    /** Factory for the parent class. */
    public static final class Factory implements DataConverterFactory {

        /** Default instance. */
        private static final DBTypeConverterTimestamp INSTANCE = new DBTypeConverterTimestamp(TimeZone.getDefault());

        @Override
        public Optional<KNIME2DBTypeConverterFactory> getKnime2DBFactory() {
            return Optional.of(INSTANCE);
        }

        @Override
        public Optional<DB2KNIMETypeConverterFactory> getDB2KnimeFactory() {
            return Optional.of(INSTANCE);
        }
    }

    private TimeZone m_tz;

    /**
     * @param tz the {@link TimeZone} to compute offsets
     */
    private DBTypeConverterTimestamp(final TimeZone tz) {
        super("timestampConverterLegacy", "Timestamp converter (legacy)", DateAndTimeCell.TYPE, JDBCType.TIMESTAMP, -1,
            true);
        m_tz = tz;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DB2KNIMETypeConverter getConverter(final AttributeValueRepository attributeValues,
        final BinaryObjectCellFactory cellFactory, final ResultSetMetaData meta, final int colIdx) throws SQLException {
        //FIXME
        // return new DBTypeConverterTimestamp(properties.getTimeZone());
        return this;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected Timestamp readObject(final ResultSet rs, final int columnIndex) throws SQLException, IOException {
        return rs.getTimestamp(columnIndex);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected DateAndTimeCell convertValue(final Timestamp o) {
        final long corrDate = o.getTime() + m_tz.getOffset(o.getTime());
        return new DateAndTimeCell(corrDate, true, false, false);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void writeNonNullValue(final PreparedStatement stmt, final int parameterIndex,
        final DateAndTimeValue value) throws SQLException {
        final long corrDate = value.getUTCTimeInMillis() - m_tz.getOffset(value.getUTCTimeInMillis());
        final java.sql.Timestamp timestamp = new java.sql.Timestamp(corrDate);
        stmt.setTimestamp(parameterIndex, timestamp);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isDeprecated() {
        return true;
    }
}
