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
 *   2017. szept. 20. (Mor_Kalla): created
 */
package org.knime.database.datatype.converter.impl.date.newtypes;

import java.io.IOException;
import java.sql.JDBCType;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Optional;

import org.knime.core.data.time.localdatetime.LocalDateTimeCell;
import org.knime.core.data.time.localdatetime.LocalDateTimeCellFactory;
import org.knime.core.data.time.localdatetime.LocalDateTimeValue;
import org.knime.database.datatype.converter.DB2KNIMETypeConverterFactory;
import org.knime.database.datatype.converter.DataConverterFactory;
import org.knime.database.datatype.converter.KNIME2DBTypeConverterFactory;
import org.knime.database.datatype.converter.impl.helper.AbstractBidirectionalDBTypeConverter;

/**
 *
 * @author Mor_Kalla
 */
public final class DBTypeConverterLocalDateTime
    extends AbstractBidirectionalDBTypeConverter<LocalDateTimeValue, LocalDateTimeCell, Timestamp> {

    /** Factory for the parent class. */
    public static final class Factory implements DataConverterFactory {

        /** Default instance. */
        private static final DBTypeConverterLocalDateTime INSTANCE = new DBTypeConverterLocalDateTime();

        @Override
        public Optional<KNIME2DBTypeConverterFactory> getKnime2DBFactory() {
            return Optional.of(INSTANCE);
        }

        @Override
        public Optional<DB2KNIMETypeConverterFactory> getDB2KnimeFactory() {
            return Optional.of(INSTANCE);
        }
    }

    /***/
    private DBTypeConverterLocalDateTime() {
        super("localDateTimeConverter", "LocalDateTime converter", LocalDateTimeCellFactory.TYPE, JDBCType.TIMESTAMP);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void writeNonNullValue(final PreparedStatement stmt, final int parameterIndex,
        final LocalDateTimeValue localDateTimeValue) throws SQLException {
        final LocalDateTime localDateTime = localDateTimeValue.getLocalDateTime();
        stmt.setTimestamp(parameterIndex, Timestamp.valueOf(localDateTime));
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
    protected LocalDateTimeCell convertValue(final Timestamp timestamp) throws SQLException, IOException {
        return (LocalDateTimeCell)LocalDateTimeCellFactory.create(timestamp.toLocalDateTime());
    }

}
