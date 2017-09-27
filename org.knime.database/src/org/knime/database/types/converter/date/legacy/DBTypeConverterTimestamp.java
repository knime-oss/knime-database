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
 *   01.05.2017 (koetter): created
 */
package org.knime.database.types.converter.date.legacy;

import java.io.IOException;
import java.sql.JDBCType;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.TimeZone;

import org.knime.core.data.blob.BinaryObjectCellFactory;
import org.knime.core.data.date.DateAndTimeCell;
import org.knime.core.data.date.DateAndTimeValue;
import org.knime.database.api.KNIMEDBProperties;
import org.knime.database.types.DB2KNIMETypeConverter;
import org.knime.database.types.DBTypeConverterFactory;
import org.knime.database.types.converter.helper.AbstractBidirectionalDBTypeConverter;

/**
 *
 * @author Tobias Koetter, KNIME.com
 */
public class DBTypeConverterTimestamp
extends AbstractBidirectionalDBTypeConverter<DateAndTimeValue, DateAndTimeCell, Timestamp> {

    /**Default instance.*/
    public static final DBTypeConverterTimestamp INSTANCE = new DBTypeConverterTimestamp(TimeZone.getDefault());

    private TimeZone m_tz;

    /**
     * @param tz the {@link TimeZone} to compute offsets
     */
    public DBTypeConverterTimestamp(final TimeZone tz) {
        super("Timestamp converter (legacy)", DBTypeConverterFactory.V_3_3_0, DateAndTimeCell.TYPE, JDBCType.TIMESTAMP);
        m_tz = tz;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DB2KNIMETypeConverter getConverter(final KNIMEDBProperties properties,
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
        if (!value.hasTime() && !value.hasMillis()) {
            java.sql.Date date = new java.sql.Date(corrDate);
            stmt.setDate(parameterIndex, date);
        } else if (!value.hasDate()) {
            java.sql.Time time = new java.sql.Time(corrDate);
            stmt.setTime(parameterIndex, time);
        } else {
            java.sql.Timestamp timestamp = new java.sql.Timestamp(corrDate);
            stmt.setTimestamp(parameterIndex, timestamp);
        }
    }
}
