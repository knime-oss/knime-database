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

package org.knime.database;

import static org.knime.database.agent.metadata.DBMetadataReader.FALLBACK_SQL_TYPE;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.Reader;
import java.io.Writer;
import java.math.BigDecimal;
import java.sql.Blob;
import java.sql.Clob;
import java.sql.Date;
import java.sql.JDBCType;
import java.sql.NClob;
import java.sql.RowId;
import java.sql.SQLType;
import java.sql.SQLXML;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.util.function.Supplier;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import org.apache.commons.io.IOUtils;
import org.eclipse.core.runtime.Plugin;
import org.eclipse.core.runtime.preferences.InstanceScope;
import org.knime.base.data.filter.row.dialog.OperatorPanel;
import org.knime.base.data.filter.row.dialog.OperatorValidation;
import org.knime.base.data.filter.row.dialog.panel.SingleDateTimeFieldPanel;
import org.knime.base.data.filter.row.dialog.panel.TwoDateTimeFieldsPanel;
import org.knime.base.data.filter.row.dialog.registry.OperatorValue;
import org.knime.base.data.filter.row.dialog.validation.SingleDateTimeOperandValidation;
import org.knime.base.data.filter.row.dialog.validation.TwoDateTimeOperandsValidation;
import org.knime.core.data.convert.map.ConsumerRegistry;
import org.knime.core.data.convert.map.MappingFramework;
import org.knime.core.data.convert.map.ProducerRegistry;
import org.knime.core.node.NodeLogger;
import org.knime.database.agent.rowfilter.DBOperators;
import org.knime.database.agent.rowfilter.function.DBOperatorFunction;
import org.knime.database.agent.rowfilter.function.DBOperatorFunctionBetween;
import org.knime.database.agent.rowfilter.function.DBOperatorFunctionIsNotNull;
import org.knime.database.agent.rowfilter.function.DBOperatorFunctionIsNull;
import org.knime.database.agent.rowfilter.function.DBOperatorUnaryFunction;
import org.knime.database.agent.rowfilter.impl.BooleanDBOperandValidation;
import org.knime.database.agent.rowfilter.panel.DBSingleFieldPanel;
import org.knime.database.agent.rowfilter.panel.DBTwoFieldsPanel;
import org.knime.database.agent.rowfilter.registry.DBOperatorRegistry;
import org.knime.database.datatype.mapping.DBCellValueConsumerFactory;
import org.knime.database.datatype.mapping.DBCellValueProducerFactory;
import org.knime.database.datatype.mapping.DBDestination;
import org.knime.database.datatype.mapping.DBSource;
import org.knime.kerberos.api.KerberosProvider;
import org.osgi.framework.BundleContext;
import org.osgi.service.prefs.BackingStoreException;
import org.w3c.dom.Document;

/**
 * KNIME Database plug-in.
 *
 * @author Noemi Balassa
 */
public class DatabasePlugin extends Plugin {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DatabasePlugin.class);

    private static DatabasePlugin plugin;

    /**
     * Gets the shared instance.
     *
     * @return the shared instance.
     */
    public static DatabasePlugin getInstance() {
        return plugin;
    }

    private static void registerConsumers() {
        //for details see https://docs.oracle.com/javase/1.5.0/docs/guide/jdbc/getstart/mapping.html and
        //https://jcp.org/en/jsr/detail?id=221
        final ConsumerRegistry<SQLType, DBDestination> reg = MappingFramework.forDestinationType(DBDestination.class);
        reg.unregisterAllConsumers();
        //the following types are in the same order as the JDBCType values
        reg.register(new DBCellValueConsumerFactory<>(Boolean.class, JDBCType.BIT, (ps, parameters, v) -> {
            ps.setBoolean(parameters.getColumnIndex(), v);
        }));
        reg.register(new DBCellValueConsumerFactory<>(Integer.class, JDBCType.TINYINT, (ps, parameters, v) -> {
            //narrowing primitive conversion that may loose information about the overall magnitude precision and range
            ps.setByte(parameters.getColumnIndex(), v.byteValue());
        }));
        reg.register(new DBCellValueConsumerFactory<>(Integer.class, JDBCType.SMALLINT, (ps, parameters, v) -> {
            //narrowing primitive conversion that may loose information about the overall magnitude precision and range
            ps.setShort(parameters.getColumnIndex(), v.shortValue());
        }));
        reg.register(new DBCellValueConsumerFactory<>(Integer.class, JDBCType.INTEGER, (ps, parameters, v) -> {
            ps.setInt(parameters.getColumnIndex(), v);
        }));
        reg.register(new DBCellValueConsumerFactory<>(Long.class, JDBCType.BIGINT, (ps, parameters, v) -> {
            ps.setLong(parameters.getColumnIndex(), v);
        }));
        reg.register(new DBCellValueConsumerFactory<>(Double.class, JDBCType.FLOAT, (ps, parameters, v) -> {
            //Java doc: The recommended Java mapping for the FLOAT type is as a Java double.
            ps.setDouble(parameters.getColumnIndex(), v);
        }));
        reg.register(new DBCellValueConsumerFactory<>(Double.class, JDBCType.REAL, (ps, parameters, v) -> {
            //narrowing primitive conversion that may loose information about the overall magnitude precision and range
            ps.setFloat(parameters.getColumnIndex(), v.floatValue());
        }));
        reg.register(new DBCellValueConsumerFactory<>(Double.class, JDBCType.DOUBLE, (ps, parameters, v) -> {
            ps.setDouble(parameters.getColumnIndex(), v);
        }));
        reg.register(new DBCellValueConsumerFactory<>(Double.class, JDBCType.NUMERIC, (ps, parameters, v) -> {
            ps.setBigDecimal(parameters.getColumnIndex(), BigDecimal.valueOf(v));
        }));
        reg.register(new DBCellValueConsumerFactory<>(Double.class, JDBCType.DECIMAL, (ps, parameters, v) -> {
            ps.setBigDecimal(parameters.getColumnIndex(), BigDecimal.valueOf(v));
        }));
        reg.register(new DBCellValueConsumerFactory<>(String.class, JDBCType.CHAR, (ps, parameters, v) -> {
            ps.setString(parameters.getColumnIndex(), v);
        }));
        reg.register(new DBCellValueConsumerFactory<>(String.class, JDBCType.VARCHAR, (ps, parameters, v) -> {
            ps.setString(parameters.getColumnIndex(), v);
        }));
        reg.register(new DBCellValueConsumerFactory<>(String.class, JDBCType.LONGVARCHAR, (ps, parameters, v) -> {
            ps.setString(parameters.getColumnIndex(), v);
        }));
        reg.register(new DBCellValueConsumerFactory<>(LocalDate.class, JDBCType.DATE, (ps, parameters, v) -> {
            ps.setDate(parameters.getColumnIndex(), Date.valueOf(v));
        }));
        reg.register(new DBCellValueConsumerFactory<>(LocalTime.class, JDBCType.TIME, (ps, parameters, v) -> {
            ps.setTime(parameters.getColumnIndex(), Time.valueOf(v));
        }));
        reg.register(new DBCellValueConsumerFactory<>(LocalDateTime.class, JDBCType.TIMESTAMP, (ps, parameters, v) -> {
            ps.setTimestamp(parameters.getColumnIndex(), Timestamp.valueOf(v));
        }));
        reg.register(new DBCellValueConsumerFactory<>(InputStream.class, JDBCType.BINARY, (ps, parameters, v) -> {
            ps.setBytes(parameters.getColumnIndex(), IOUtils.toByteArray(v));
        }));
        reg.register(new DBCellValueConsumerFactory<>(InputStream.class, JDBCType.VARBINARY, (ps, parameters, v) -> {
            ps.setBytes(parameters.getColumnIndex(), IOUtils.toByteArray(v));
        }));
        reg.register(
            new DBCellValueConsumerFactory<>(InputStream.class, JDBCType.LONGVARBINARY, (ps, parameters, v) -> {
                ps.setBinaryStream(parameters.getColumnIndex(), v);
            }));
        //NULL
        //OTHER
        //JAVA_OBJECT
        //DISTINCT
        //STRUCT
        //ARRAY
        reg.register(new DBCellValueConsumerFactory<>(InputStream.class, JDBCType.BLOB, (ps, parameters, v) -> {
            //https://docs.oracle.com/javase/tutorial/jdbc/basics/blob.html
            final Blob blob = ps.getConnection().createBlob();
            try (OutputStream blobWriter = blob.setBinaryStream(1);) {
                IOUtils.copy(v, blobWriter);
                v.close();
                ps.setBlob(parameters.getColumnIndex(), blob);
            }
        }));
        reg.register(new DBCellValueConsumerFactory<>(String.class, JDBCType.CLOB, (ps, parameters, v) -> {
            //https://docs.oracle.com/javase/tutorial/jdbc/basics/blob.html
            final Clob clob = ps.getConnection().createClob();
            try (Writer clobWriter = clob.setCharacterStream(1);) {
                clobWriter.write(v);
                ps.setClob(parameters.getColumnIndex(), clob);
            }
        }));
        //REF
        //DATALINK
        reg.register(new DBCellValueConsumerFactory<>(Boolean.class, JDBCType.BOOLEAN, (ps, parameters, v) -> {
            ps.setBoolean(parameters.getColumnIndex(), v);
        }));
        //ROWID
        //National Character Unicode variable-length character strings
        reg.register(new DBCellValueConsumerFactory<>(String.class, JDBCType.NCHAR, (ps, parameters, v) -> {
            ps.setNString(parameters.getColumnIndex(), v);
        }));
        reg.register(new DBCellValueConsumerFactory<>(String.class, JDBCType.NVARCHAR, (ps, parameters, v) -> {
            ps.setNString(parameters.getColumnIndex(), v);
        }));
        reg.register(new DBCellValueConsumerFactory<>(String.class, JDBCType.LONGNVARCHAR, (ps, parameters, v) -> {
            ps.setNString(parameters.getColumnIndex(), v);
        }));
        reg.register(new DBCellValueConsumerFactory<>(String.class, JDBCType.NCLOB, (ps, parameters, v) -> {
            //https://docs.oracle.com/javase/tutorial/jdbc/basics/blob.html
            final NClob clob = ps.getConnection().createNClob();
            try (Writer clobWriter = clob.setCharacterStream(1);) {
                clobWriter.write(v);
                ps.setNClob(parameters.getColumnIndex(), clob);
            }
        }));
        reg.register(new DBCellValueConsumerFactory<>(Document.class, JDBCType.SQLXML, (ps, parameters, v) -> {
            //https://docs.oracle.com/javase/tutorial/jdbc/basics/sqlxml.html
            final SQLXML xml = ps.getConnection().createSQLXML();
            xml.setString(v.toString());
            ps.setSQLXML(parameters.getColumnIndex(), xml);
        }));
        //REF_CURSOR
        //TIMESTAMP_WITH_TIMEZONE
        reg.register(new DBCellValueConsumerFactory<>(ZonedDateTime.class, JDBCType.TIMESTAMP_WITH_TIMEZONE,
            (ps, parameters, v) -> {
                ps.setObject(parameters.getColumnIndex(), v.toOffsetDateTime());
            }));
    }

    private static void registerProducers() {
        //for details see https://docs.oracle.com/javase/6/docs/technotes/guides/jdbc/getstart/mapping.html
        // Register the specific producers
        final ProducerRegistry<SQLType, DBSource> reg = MappingFramework.forSourceType(DBSource.class);
        reg.unregisterAllProducers();
        //BIT
        reg.register(new DBCellValueProducerFactory<>(JDBCType.BIT, Boolean.class, (rs, parameters) -> {
            final boolean value = rs.getBoolean(parameters.getColumnIndex());
            return rs.wasNull() ? null : value;
        }));
        //TINYINT
        reg.register(new DBCellValueProducerFactory<>(JDBCType.TINYINT, Integer.class, (rs, parameters) -> {
            final int value = rs.getInt(parameters.getColumnIndex());
            return rs.wasNull() ? null : value;
        }));
        //SMALLINT
        reg.register(new DBCellValueProducerFactory<>(JDBCType.SMALLINT, Integer.class, (rs, parameters) -> {
            final int value = rs.getInt(parameters.getColumnIndex());
            return rs.wasNull() ? null : value;
        }));
        //INTEGER
        reg.register(new DBCellValueProducerFactory<>(JDBCType.INTEGER, Integer.class, (rs, parameters) -> {
            final int value = rs.getInt(parameters.getColumnIndex());
            return rs.wasNull() ? null : value;
        }));
        //INTEGER AS LONG FOR UNSIGNED TYPES e.g. MySQL int unsigned
        reg.register(new DBCellValueProducerFactory<>(JDBCType.INTEGER, Long.class, (rs, parameters) -> {
            final long value = rs.getLong(parameters.getColumnIndex());
            return rs.wasNull() ? null : value;
        }));
        //BIGINT
        reg.register(new DBCellValueProducerFactory<>(JDBCType.BIGINT, Long.class, (rs, parameters) -> {
            final long value = rs.getLong(parameters.getColumnIndex());
            return rs.wasNull() ? null : value;
        }));
        //FLOAT
        reg.register(new DBCellValueProducerFactory<>(JDBCType.FLOAT, Double.class, (rs, parameters) -> {
            final double value = rs.getDouble(parameters.getColumnIndex());
            return rs.wasNull() ? null : value;
        }));
        //some databases allow to define the precision of the float type to be single-precision e.g. MySQL which is why
        //we add this producer as well (see https://dev.mysql.com/doc/refman/8.0/en/floating-point-types.html)
        reg.register(new DBCellValueProducerFactory<>(JDBCType.FLOAT, Float.class, (rs, parameters) -> {
            final float value = rs.getFloat(parameters.getColumnIndex());
            return rs.wasNull() ? null : value;
        }));
        //REAL
        //The recommended Java mapping for the REAL type is as a Java float.
        //see https://docs.oracle.com/javase/6/docs/technotes/guides/jdbc/getstart/mapping.html
        reg.register(new DBCellValueProducerFactory<>(JDBCType.REAL, Float.class, (rs, parameters) -> {
            final float value = rs.getFloat(parameters.getColumnIndex());
            return rs.wasNull() ? null : value;
        }));
        reg.register(new DBCellValueProducerFactory<>(JDBCType.REAL, Double.class, (rs, parameters) -> {
            final double value = rs.getFloat(parameters.getColumnIndex());
            return rs.wasNull() ? null : value;
        }));
        //DOUBLE
        reg.register(new DBCellValueProducerFactory<>(JDBCType.DOUBLE, Double.class, (rs, parameters) -> {
            final double value = rs.getDouble(parameters.getColumnIndex());
            return rs.wasNull() ? null : value;
        }));
        //NUMERIC
        reg.register(new DBCellValueProducerFactory<>(JDBCType.NUMERIC, Double.class, (rs, parameters) -> {
            final BigDecimal value = rs.getBigDecimal(parameters.getColumnIndex());
            //narrowing primitive conversion that may loose information about the overall magnitude precision and range
            return value == null ? null : value.doubleValue();
        }));
        //DECIMAL
        reg.register(new DBCellValueProducerFactory<>(JDBCType.DECIMAL, Double.class, (rs, parameters) -> {
            final BigDecimal value = rs.getBigDecimal(parameters.getColumnIndex());
            //narrowing primitive conversion that may loose information about the overall magnitude precision and range
            return value == null ? null : value.doubleValue();
        }));
        //CHAR
        reg.register(new DBCellValueProducerFactory<>(JDBCType.CHAR, String.class, (rs, parameters) -> {
            //if missing it will anyway return null
            return rs.getString(parameters.getColumnIndex());
        }));
        //VARCHAR
        reg.register(new DBCellValueProducerFactory<>(JDBCType.VARCHAR, String.class, (rs, parameters) -> {
            //if missing it will anyway return null
            return rs.getString(parameters.getColumnIndex());
        }));
        //LONGVARCHAR
        reg.register(new DBCellValueProducerFactory<>(JDBCType.LONGVARCHAR, String.class, (rs, parameters) -> {
            try (Reader stream = rs.getCharacterStream(parameters.getColumnIndex())) {
                if (stream == null) {
                    return null;
                }
                return IOUtils.toString(stream);
            }
        }));
        //DATE
        reg.register(new DBCellValueProducerFactory<>(JDBCType.DATE, LocalDate.class, (rs, parameters) -> {
            final Date value = rs.getDate(parameters.getColumnIndex());
            return value == null ? null : value.toLocalDate();
        }));
        //TIME
        reg.register(new DBCellValueProducerFactory<>(JDBCType.TIME, LocalTime.class, (rs, parameters) -> {
            final Time value = rs.getTime(parameters.getColumnIndex());
            return value == null ? null : value.toLocalTime();
        }));
        //TIMESTAMP
        reg.register(new DBCellValueProducerFactory<>(JDBCType.TIMESTAMP, LocalDateTime.class, (rs, parameters) -> {
            final Timestamp value = rs.getTimestamp(parameters.getColumnIndex());
            return value == null ? null : value.toLocalDateTime();
        }));
        //BINARY
        reg.register(new DBCellValueProducerFactory<>(JDBCType.BINARY, InputStream.class, (rs, parameters) -> {
            final byte[] bytes = rs.getBytes(parameters.getColumnIndex());
            return bytes == null ? null : new ByteArrayInputStream(bytes);
        }));
        //VARBINARY
        reg.register(new DBCellValueProducerFactory<>(JDBCType.VARBINARY, InputStream.class, (rs, parameters) -> {
            final byte[] bytes = rs.getBytes(parameters.getColumnIndex());
            return bytes == null ? null : new ByteArrayInputStream(bytes);
        }));
        //LONGVARBINARY
        reg.register(new DBCellValueProducerFactory<>(JDBCType.LONGVARBINARY, InputStream.class, (rs, parameters) -> {
            //if missing it will anyway return null
            return rs.getBinaryStream(parameters.getColumnIndex());
        }));

        //NULL -> offer all Java types when reading from DB see problem with SQLite (AP-14942)
        reg.register(new DBCellValueProducerFactory<>(JDBCType.NULL, String.class, (rs, parameters) -> {
            final Object value = rs.getObject(parameters.getColumnIndex());
            return value == null || rs.wasNull() ? null : value.toString();
        }));
        reg.register(new DBCellValueProducerFactory<>(JDBCType.NULL, Double.class, (rs, parameters) -> {
            final double value = rs.getDouble(parameters.getColumnIndex());
            return rs.wasNull() ? null : value;
        }));
        reg.register(new DBCellValueProducerFactory<>(JDBCType.NULL, Long.class, (rs, parameters) -> {
            final long value = rs.getLong(parameters.getColumnIndex());
            return rs.wasNull() ? null : value;
        }));
        reg.register(new DBCellValueProducerFactory<>(JDBCType.NULL, Integer.class, (rs, parameters) -> {
            final int value = rs.getInt(parameters.getColumnIndex());
            return rs.wasNull() ? null : value;
        }));
        reg.register(new DBCellValueProducerFactory<>(JDBCType.NULL, Boolean.class, (rs, parameters) -> {
            final boolean value = rs.getBoolean(parameters.getColumnIndex());
            return rs.wasNull() ? null : value;
        }));
        reg.register(new DBCellValueProducerFactory<>(JDBCType.NULL, InputStream.class, (rs, parameters) -> {
            final byte[] bytes = rs.getBytes(parameters.getColumnIndex());
            return bytes == null ? null : new ByteArrayInputStream(bytes);
        }));
        reg.register(new DBCellValueProducerFactory<>(JDBCType.NULL, LocalDate.class, (rs, parameters) -> {
            final Date value = rs.getDate(parameters.getColumnIndex());
            return value == null ? null : value.toLocalDate();
        }));
        reg.register(new DBCellValueProducerFactory<>(JDBCType.NULL, LocalTime.class, (rs, parameters) -> {
            final Time value = rs.getTime(parameters.getColumnIndex());
            return value == null ? null : value.toLocalTime();
        }));
        reg.register(new DBCellValueProducerFactory<>(JDBCType.NULL, LocalDateTime.class, (rs, parameters) -> {
            final Timestamp value = rs.getTimestamp(parameters.getColumnIndex());
            return value == null ? null : value.toLocalDateTime();
        }));


        //OTHER -> DEFAULT mapping for non-standard JDBC types -> offer all Java types when reading from DB
        assert FALLBACK_SQL_TYPE.equals(JDBCType.OTHER);
        reg.register(new DBCellValueProducerFactory<>(JDBCType.OTHER, String.class, (rs, parameters) -> {
            final Object value = rs.getObject(parameters.getColumnIndex());
            return value == null || rs.wasNull() ? null : value.toString();
        }));
        reg.register(new DBCellValueProducerFactory<>(FALLBACK_SQL_TYPE, Double.class, (rs, parameters) -> {
            final double value = rs.getDouble(parameters.getColumnIndex());
            return rs.wasNull() ? null : value;
        }));
        reg.register(new DBCellValueProducerFactory<>(FALLBACK_SQL_TYPE, Long.class, (rs, parameters) -> {
            final long value = rs.getLong(parameters.getColumnIndex());
            return rs.wasNull() ? null : value;
        }));
        reg.register(new DBCellValueProducerFactory<>(FALLBACK_SQL_TYPE, Integer.class, (rs, parameters) -> {
            final int value = rs.getInt(parameters.getColumnIndex());
            return rs.wasNull() ? null : value;
        }));
        reg.register(new DBCellValueProducerFactory<>(FALLBACK_SQL_TYPE, Boolean.class, (rs, parameters) -> {
            final boolean value = rs.getBoolean(parameters.getColumnIndex());
            return rs.wasNull() ? null : value;
        }));
        reg.register(new DBCellValueProducerFactory<>(FALLBACK_SQL_TYPE, InputStream.class, (rs, parameters) -> {
            final byte[] bytes = rs.getBytes(parameters.getColumnIndex());
            return bytes == null ? null : new ByteArrayInputStream(bytes);
        }));
        reg.register(new DBCellValueProducerFactory<>(FALLBACK_SQL_TYPE, LocalDate.class, (rs, parameters) -> {
            final Date value = rs.getDate(parameters.getColumnIndex());
            return value == null ? null : value.toLocalDate();
        }));
        reg.register(new DBCellValueProducerFactory<>(FALLBACK_SQL_TYPE, LocalTime.class, (rs, parameters) -> {
            final Time value = rs.getTime(parameters.getColumnIndex());
            return value == null ? null : value.toLocalTime();
        }));
        reg.register(new DBCellValueProducerFactory<>(FALLBACK_SQL_TYPE, LocalDateTime.class, (rs, parameters) -> {
            final Timestamp value = rs.getTimestamp(parameters.getColumnIndex());
            return value == null ? null : value.toLocalDateTime();
        }));


        //JAVA_OBJECT
        reg.register(new DBCellValueProducerFactory<>(JDBCType.JAVA_OBJECT, String.class, (rs, parameters) -> {
            final Object value = rs.getObject(parameters.getColumnIndex());
            return value == null || rs.wasNull() ? null : value.toString();
        }));

        //DISTINCT
        reg.register(new DBCellValueProducerFactory<>(JDBCType.DISTINCT, String.class, (rs, parameters) -> {
            final Object value = rs.getObject(parameters.getColumnIndex());
            return value == null || rs.wasNull() ? null : value.toString();
        }));
        //STRUCT
        reg.register(new DBCellValueProducerFactory<>(JDBCType.STRUCT, String.class, (rs, parameters) -> {
            final Object value = rs.getObject(parameters.getColumnIndex());
            return value == null || rs.wasNull() ? null : value.toString();
        }));
        //ARRAY
        reg.register(new DBCellValueProducerFactory<>(JDBCType.ARRAY, String.class, (rs, parameters) -> {
            final Object value = rs.getObject(parameters.getColumnIndex());
            return value == null || rs.wasNull() ? null : value.toString();
        }));
        //BLOB
        reg.register(new DBCellValueProducerFactory<>(JDBCType.BLOB, InputStream.class, (rs, parameters) -> {
            final Blob blob = rs.getBlob(parameters.getColumnIndex());
            return blob == null || rs.wasNull() ? null : blob.getBinaryStream();
        }));
        //CLOB
        reg.register(new DBCellValueProducerFactory<>(JDBCType.CLOB, String.class, (rs, parameters) -> {
            final Clob clob = rs.getClob(parameters.getColumnIndex());
            if (clob == null || rs.wasNull()) {
                return null;
            }
            try (Reader stream = clob.getCharacterStream()) {
                return IOUtils.toString(stream);
            }
        }));
        //REF
        reg.register(new DBCellValueProducerFactory<>(JDBCType.REF, String.class, (rs, parameters) -> {
            final Object value = rs.getObject(parameters.getColumnIndex());
            return value == null || rs.wasNull() ? null : value.toString();
        }));
        //DATALINK
        reg.register(new DBCellValueProducerFactory<>(JDBCType.DATALINK, String.class, (rs, parameters) -> {
            final Object value = rs.getString(parameters.getColumnIndex());
            return value == null || rs.wasNull() ? null : value.toString();
        }));
        //BOOLEAN
        reg.register(new DBCellValueProducerFactory<>(JDBCType.BOOLEAN, Boolean.class, (rs, parameters) -> {
            final boolean value = rs.getBoolean(parameters.getColumnIndex());
            return rs.wasNull() ? null : value;
        }));
        //ROWID
        reg.register(new DBCellValueProducerFactory<>(JDBCType.ROWID, String.class, (rs, parameters) -> {
            final RowId value = rs.getRowId(parameters.getColumnIndex());
            return value == null || rs.wasNull() ? null : value.toString();
        }));
        //NCHAR
        reg.register(new DBCellValueProducerFactory<>(JDBCType.NCHAR, String.class, (rs, parameters) -> {
            //if missing it will anyway return null
            return rs.getNString(parameters.getColumnIndex());
        }));
        //NVARCHAR
        reg.register(new DBCellValueProducerFactory<>(JDBCType.NVARCHAR, String.class, (rs, parameters) -> {
            //if missing it will anyway return null
            return rs.getNString(parameters.getColumnIndex());
        }));
        //LONGNVARCHAR
        reg.register(new DBCellValueProducerFactory<>(JDBCType.LONGNVARCHAR, String.class, (rs, parameters) -> {
            try (Reader stream = rs.getNCharacterStream(parameters.getColumnIndex())) {
                return stream == null ? null : IOUtils.toString(stream);
            }
        }));
        //NCLOB
        reg.register(new DBCellValueProducerFactory<>(JDBCType.NCLOB, String.class, (rs, parameters) -> {
            final NClob clob = rs.getNClob(parameters.getColumnIndex());
            if (clob == null || rs.wasNull()) {
                return null;
            }
            try (Reader stream = clob.getCharacterStream()) {
                return IOUtils.toString(stream);
            }
        }));
        //SQLXML
        reg.register(new DBCellValueProducerFactory<>(JDBCType.SQLXML, Document.class, (rs, parameters) -> {
            final SQLXML xml = rs.getSQLXML(parameters.getColumnIndex());
            if (xml == null || rs.wasNull()) {
                return null;
            }
            try (InputStream binaryStream = xml.getBinaryStream()) {
                final DocumentBuilder parser = DocumentBuilderFactory.newInstance().newDocumentBuilder();
                return parser.parse(binaryStream);
            }
        }));
        //REF_CURSOR
        reg.register(new DBCellValueProducerFactory<>(JDBCType.REF_CURSOR, String.class, (rs, parameters) -> {
            final Object value = rs.getString(parameters.getColumnIndex());
            return value == null || rs.wasNull() ? null : value.toString();
        }));
        //TIME_WITH_TIMEZONE
        reg.register(new DBCellValueProducerFactory<>(JDBCType.TIME_WITH_TIMEZONE, String.class, (rs, parameters) -> {
            final Object value = rs.getString(parameters.getColumnIndex());
            return value == null || rs.wasNull() ? null : value.toString();
        }));
        //TIMESTAMP_WITH_TIMEZONE
        reg.register(new DBCellValueProducerFactory<>(JDBCType.TIMESTAMP_WITH_TIMEZONE, ZonedDateTime.class,
            (rs, parameters) -> {
                final OffsetDateTime odt = rs.getObject(parameters.getColumnIndex(), OffsetDateTime.class);
                return odt == null || rs.wasNull() ? null : odt.toZonedDateTime();
            }));
    }

    /**
     * Registers the mappings from Java types to database types.
     */
    private static void registerTypeMappings() {
        registerConsumers();
        registerProducers();
    }

    /**
     * Registers the operators for database Row Filter component.
     */
    private static void registerRowFilterOperators() {
        // Functions
        final DBOperatorRegistry operatorRegistry = DBOperatorRegistry.getDefaultInstance();

        final OperatorValidation oneOperandValidation = new SingleDateTimeOperandValidation();
        final OperatorValidation boolOpValidation = new BooleanDBOperandValidation();
        final OperatorValidation twoOperandsValidation = new TwoDateTimeOperandsValidation();

        final Supplier<OperatorPanel> oneFieldPanel = DBSingleFieldPanel::new;
        final Supplier<OperatorPanel> twoFieldsPanel = DBTwoFieldsPanel::new;
        final Supplier<OperatorPanel> oneDateTimeFieldPanel = SingleDateTimeFieldPanel::new;
        final Supplier<OperatorPanel> twoDateTimeFieldPanel = TwoDateTimeFieldsPanel::new;

        final DBOperatorFunction unaryFunction = new DBOperatorUnaryFunction();

        // EQUAL
        operatorRegistry.addBooleanOperator(DBOperators.EQUAL,
            OperatorValue.builder(unaryFunction).withValidation(boolOpValidation).withPanel(oneFieldPanel).build());
        operatorRegistry.addNumericOperator(DBOperators.EQUAL,
            OperatorValue.builder(unaryFunction).withValidation(oneOperandValidation).withPanel(oneFieldPanel).build());
        operatorRegistry.addStringOperator(DBOperators.EQUAL,
            OperatorValue.builder(unaryFunction).withValidation(oneOperandValidation).withPanel(oneFieldPanel).build());
        operatorRegistry.addDateTimeOperator(DBOperators.EQUAL, OperatorValue.builder(unaryFunction)
            .withValidation(oneOperandValidation).withPanel(oneDateTimeFieldPanel).build());

        // NOT EQUAL
        operatorRegistry.addBooleanOperator(DBOperators.NOT_EQUAL,
            OperatorValue.builder(unaryFunction).withValidation(boolOpValidation).withPanel(oneFieldPanel).build());
        operatorRegistry.addNumericOperator(DBOperators.NOT_EQUAL,
            OperatorValue.builder(unaryFunction).withValidation(oneOperandValidation).withPanel(oneFieldPanel).build());
        operatorRegistry.addStringOperator(DBOperators.NOT_EQUAL,
            OperatorValue.builder(unaryFunction).withValidation(oneOperandValidation).withPanel(oneFieldPanel).build());
        operatorRegistry.addDateTimeOperator(DBOperators.NOT_EQUAL, OperatorValue.builder(unaryFunction)
            .withValidation(oneOperandValidation).withPanel(oneDateTimeFieldPanel).build());

        // LIKE
        operatorRegistry.addStringOperator(DBOperators.LIKE,
            OperatorValue.builder(unaryFunction).withValidation(oneOperandValidation).withPanel(oneFieldPanel).build());

        // NOT LIKE
        operatorRegistry.addStringOperator(DBOperators.NOT_LIKE,
            OperatorValue.builder(unaryFunction).withValidation(oneOperandValidation).withPanel(oneFieldPanel).build());

        // IS NOT NULL
        operatorRegistry.addDefaultOperator(DBOperators.IS_NOT_NULL,
            OperatorValue.<DBOperatorFunction> builder(new DBOperatorFunctionIsNotNull()).build());

        // IS NULL
        operatorRegistry.addDefaultOperator(DBOperators.IS_NULL,
            OperatorValue.<DBOperatorFunction> builder(new DBOperatorFunctionIsNull()).build());

        // GREATER
        operatorRegistry.addNumericOperator(DBOperators.GREATER,
            OperatorValue.builder(unaryFunction).withValidation(oneOperandValidation).withPanel(oneFieldPanel).build());
        operatorRegistry.addDateTimeOperator(DBOperators.GREATER, OperatorValue.builder(unaryFunction)
            .withValidation(oneOperandValidation).withPanel(oneDateTimeFieldPanel).build());

        // GREATER OR EQUAL
        operatorRegistry.addNumericOperator(DBOperators.GREATER_OR_EQUAL,
            OperatorValue.builder(unaryFunction).withValidation(oneOperandValidation).withPanel(oneFieldPanel).build());
        operatorRegistry.addDateTimeOperator(DBOperators.GREATER_OR_EQUAL, OperatorValue.builder(unaryFunction)
            .withValidation(oneOperandValidation).withPanel(oneDateTimeFieldPanel).build());

        // LESS
        operatorRegistry.addNumericOperator(DBOperators.LESS,
            OperatorValue.builder(unaryFunction).withValidation(oneOperandValidation).withPanel(oneFieldPanel).build());
        operatorRegistry.addDateTimeOperator(DBOperators.LESS, OperatorValue.builder(unaryFunction)
            .withValidation(oneOperandValidation).withPanel(oneDateTimeFieldPanel).build());

        // LESS OR EQUAL
        operatorRegistry.addNumericOperator(DBOperators.LESS_OR_EQUAL,
            OperatorValue.builder(unaryFunction).withValidation(oneOperandValidation).withPanel(oneFieldPanel).build());
        operatorRegistry.addDateTimeOperator(DBOperators.LESS_OR_EQUAL, OperatorValue.builder(unaryFunction)
            .withValidation(oneOperandValidation).withPanel(oneDateTimeFieldPanel).build());

        // BETWEEN
        final DBOperatorFunction betweenFunction = new DBOperatorFunctionBetween();
        operatorRegistry.addNumericOperator(DBOperators.BETWEEN, OperatorValue.builder(betweenFunction)
            .withValidation(twoOperandsValidation).withPanel(twoFieldsPanel).build());
        operatorRegistry.addDateTimeOperator(DBOperators.BETWEEN, OperatorValue.builder(betweenFunction)
            .withValidation(twoOperandsValidation).withPanel(twoDateTimeFieldPanel).build());

        /* TODO: AP-10402: Support "IN" operation in DB Row Filter node
        // IN
        final OperatorValidation multipleOperandValidation = new MultipleOperandsValidation();
        final DBOperatorFunction inFunction = new DBOperatorFunctionIn();
        operatorRegistry.addNumericOperator(DBOperators.IN, OperatorValue.builder(inFunction)
            .withValidation(multipleOperandValidation).withPanel(oneFieldPanel).build());
        operatorRegistry.addStringOperator(DBOperators.IN, OperatorValue.builder(inFunction)
            .withValidation(multipleOperandValidation).withPanel(oneFieldPanel).build());
        operatorRegistry.addDateTimeOperator(DBOperators.IN, OperatorValue.builder(inFunction)
            .withValidation(multipleOperandValidation).withPanel(oneFieldPanel).build());*/
    }

    private static void setInstance(final DatabasePlugin instance) {
        plugin = instance;
    }

    /**
     * Constructs a {@link DatabasePlugin} object.
     */
    public DatabasePlugin() {
        setInstance(this);
    }

    @Override
    public void start(final BundleContext context) throws Exception {
        registerTypeMappings();
        registerRowFilterOperators();

        // ensure Kerberos debug logging is properly initialized
        KerberosProvider.ensureInitialized();
    }

    @Override
    public void stop(final BundleContext context) throws Exception {
        plugin = null;
        // This plug-in does not extend AbstractUIPlugin, thus the preferences need to be explicitly saved.
        try {
            InstanceScope.INSTANCE.getNode(getBundle().getSymbolicName()).flush();
        } catch (final BackingStoreException exception) {
            // The message is inspired by the built-in Eclipse message.
            LOGGER.error("Problems saving the database plug-in preferences.", exception);
        } finally {
            super.stop(context);
        }
    }
}
