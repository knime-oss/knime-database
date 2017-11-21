/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME.com, Zurich, Switzerland
 *
 * You may not modify, publish, transmit, transfer or sell, reproduce,
 * create derivative works from, distribute, perform, display, or in
 * any way exploit any of the content, in whole or in part, except as
 * otherwise expressly permitted in writing by the copyright owner or
 * as specified in the license file distributed with this product.
 *
 * If you have any questions please contact the copyright holder:
 * website: www.knime.com
 * email: contact@knime.com
 * ---------------------------------------------------------------------
 */

package org.knime.database.common.session;

import java.util.Objects;
import java.util.TimeZone;
import java.util.function.Supplier;

import org.knime.core.data.blob.BinaryObjectCellFactory;
import org.knime.core.util.Version;
import org.knime.database.api.DBMetaDataReader;
import org.knime.database.api.DBMetadataProvider;
import org.knime.database.api.DBReader;
import org.knime.database.api.DBSessionParameters;
import org.knime.database.api.DBSessionProvider;
import org.knime.database.api.DBStatementGenerator;
import org.knime.database.api.DBStatementManipulator;
import org.knime.database.api.DBType;
import org.knime.database.api.DBWriter;
import org.knime.database.api.KNIMEDBProperties;
import org.knime.database.api.impl.DefaultDBMetaDataReader;
import org.knime.database.api.impl.DefaultDBMetadataProvider;
import org.knime.database.api.impl.DefaultDBReader;
import org.knime.database.api.impl.DefaultDBStatementGenerator;
import org.knime.database.api.impl.DefaultDBStatementManipulator;
import org.knime.database.api.impl.writer.DefaultDBWriter;
import org.knime.database.connection.ConnectionProvider;
import org.knime.database.metadata.impl.DefaultDBMetadata;
import org.knime.database.structure.DBStructureManipulator;
import org.knime.database.structure.DefaultDBStructureManipulator;
import org.knime.database.types.DB2KNIMETypeConverterFactory;
import org.knime.database.types.KNIME2DBTypeConverterFactory;
import org.knime.database.types.converter.binary.DBTypeConverterBinary;
import org.knime.database.types.converter.bit.DBTypeConverterBit;
import org.knime.database.types.converter.bit.DBTypeConverterBoolean;
import org.knime.database.types.converter.date.legacy.DBTypeConverterDate;
import org.knime.database.types.converter.date.legacy.DBTypeConverterTime;
import org.knime.database.types.converter.date.newtypes.DBTypeConverterDuration;
import org.knime.database.types.converter.date.newtypes.DBTypeConverterLocalDate;
import org.knime.database.types.converter.date.newtypes.DBTypeConverterLocalDateTime;
import org.knime.database.types.converter.date.newtypes.DBTypeConverterLocalTime;
import org.knime.database.types.converter.date.newtypes.DBTypeConverterPeriod;
import org.knime.database.types.converter.date.newtypes.DBTypeConverterZonedDateTime;
import org.knime.database.types.converter.numeric.DBTypeConverterDecimal;
import org.knime.database.types.converter.numeric.DBTypeConverterDouble;
import org.knime.database.types.converter.numeric.DBTypeConverterFloat;
import org.knime.database.types.converter.numeric.DBTypeConverterInteger;
import org.knime.database.types.converter.numeric.DBTypeConverterLong;
import org.knime.database.types.converter.numeric.DBTypeConverterNumeric;
import org.knime.database.types.converter.numeric.DBTypeConverterReal;
import org.knime.database.types.converter.numeric.DBTypeConverterSmallInt;
import org.knime.database.types.converter.numeric.DBTypeConverterTinyInt;
import org.knime.database.types.registry.DBTypeConverterRegistry;
import org.knime.database.types.registry.DefaultDBTypeConverterRegistry;

/**
 *
 * @author Tobias Koetter, KNIME.com
 */
public class DefaultDBSessionProvider implements DBSessionProvider {

    private final DBType m_dbType;

    private final Version m_supportedDBVersion;

    private final DBMetaDataReader m_dbMetaDataReader;

    private final DBMetadataProvider m_dbMetadataProvider;

    private final DBReader m_dbReader;

    private final DBStructureManipulator m_dbStructureManipulator;

    private final DBWriter m_dbWriter;

    private final DBStatementManipulator m_dbStatementManipulator;

    private final DBStatementGenerator m_dbStatementGenerator;

    private final DBTypeConverterRegistry m_typeConverterRegistry;

    /**
     * Constructor for class DefaultDBSessionProvider.
     *
     * @param dbType
     * @param supportedDBVersion
     * @param dbMetaDataReader
     * @param dbMetadataProvider
     * @param dbReader
     * @param dbStructureManipulator
     * @param dbWriter
     * @param dbStatementManipulator
     * @param dbStatementGenerator
     * @param typeConverterRegistry
     */
    protected DefaultDBSessionProvider(final DBType dbType, final Version supportedDBVersion,
        final DBMetaDataReader dbMetaDataReader, final DBMetadataProvider dbMetadataProvider, final DBReader dbReader,
        final DBStructureManipulator dbStructureManipulator, final DBWriter dbWriter,
        final DBStatementManipulator dbStatementManipulator, final DBStatementGenerator dbStatementGenerator,
        final DBTypeConverterRegistry typeConverterRegistry) {
        m_dbType = dbType;
        m_supportedDBVersion = supportedDBVersion;
        m_dbMetaDataReader = dbMetaDataReader;
        m_dbMetadataProvider = dbMetadataProvider;
        m_dbReader = dbReader;
        m_dbStructureManipulator = dbStructureManipulator;
        m_dbWriter = dbWriter;
        m_dbStatementManipulator = dbStatementManipulator;
        m_dbStatementGenerator = dbStatementGenerator;
        m_typeConverterRegistry = typeConverterRegistry;
    }

    @Override
    public DBType getDBType() {
        return m_dbType;
    }

    @Override
    public Version getSupportedDBVersion() {
        return m_supportedDBVersion;
    }

    @Override
    public DBMetaDataReader getDBMetaDataReader() {
        return m_dbMetaDataReader;
    }

    @Override
    public DBMetadataProvider getDBMetadataProvider() {
        return m_dbMetadataProvider;
    }

    @Override
    public DBReader getDBReader() {
        return m_dbReader;
    }

    @Override
    public DBStructureManipulator getDBStructureManipulator() {
        return m_dbStructureManipulator;
    }

    @Override
    public DBWriter getDBWriter() {
        return m_dbWriter;
    }

    @Override
    public DBStatementManipulator getDBStatmentManipulator() {
        return m_dbStatementManipulator;
    }

    @Override
    public DBStatementGenerator getDBStatmentGenerator() {
        return m_dbStatementGenerator;
    }

    @Override
    public DBTypeConverterRegistry getTypeConverterRegistry() {
        return m_typeConverterRegistry;
    }


    /**
     * @param dbType
     * @param supportedDBVersion
     * @param sessionParameters
     * @return a Builder for DBSession
     */
    public static Builder builder(final DBType dbType, final Version supportedDBVersion,
        final DBSessionParameters sessionParameters) {
        return new Builder(dbType, supportedDBVersion, sessionParameters);
    }

    /**
     * Builder for the {@link DefaultDBSessionProvider}
     */
    public static class Builder {

        /**
         * Database type
         */
        protected final DBType m_dbType;

        /**
         * Session version
         */
        protected final Version m_supportedDBVersion;

        private final DBSessionParameters m_sessionParameters;

        private DBMetaDataReader m_dbMetaDataReader;

        private DBMetadataProvider m_dbMetadataProvider;

        private DBReader m_dbReader;

        private DBStructureManipulator m_dbStructureManipulator;

        private DBWriter m_dbWriter;

        private DBStatementManipulator m_dbStatementManipulator;

        private DBStatementGenerator m_dbStatementGenerator;

        private DBTypeConverterRegistry m_typeConverterRegistry;

        /**
         * Constructor
         *
         * @param dbType
         * @param supportedDBVersion
         * @param sessionParameters
         */
        protected Builder(final DBType dbType, final Version supportedDBVersion,
            final DBSessionParameters sessionParameters) {
            Objects.requireNonNull(dbType, "dbType must not be null");
            Objects.requireNonNull(supportedDBVersion, "supportedDBVersion must not be null");
            Objects.requireNonNull(sessionParameters, "sessionParameters must not be null");
            m_dbType = dbType;
            m_supportedDBVersion = supportedDBVersion;
            m_sessionParameters = sessionParameters;
        }

        /**
         * @param dbMetaDataReader
         * @return this
         */
        public Builder withDbMetaDataReader(final DBMetaDataReader dbMetaDataReader) {
            m_dbMetaDataReader = dbMetaDataReader;
            return this;
        }

        /**
         * @param dbMetadataProvider
         * @return this
         */
        public Builder withDbMetadataProvider(final DBMetadataProvider dbMetadataProvider) {
            m_dbMetadataProvider = dbMetadataProvider;
            return this;
        }

        /**
         * @param dbReader
         * @return this
         */
        public Builder withDbReader(final DBReader dbReader) {
            m_dbReader = dbReader;
            return this;
        }

        /**
         * @param dbStructureManipulator
         * @return this
         */
        public Builder withDbStructureManipulator(final DBStructureManipulator dbStructureManipulator) {
            m_dbStructureManipulator = dbStructureManipulator;
            return this;
        }

        /**
         * @param dbWriter
         * @return this
         */
        public Builder withDbWriter(final DBWriter dbWriter) {
            m_dbWriter = dbWriter;
            return this;
        }

        /**
         * @param dbStatementManipulator
         * @return this
         */
        public Builder withDbStatementManipulator(final DBStatementManipulator dbStatementManipulator) {
            m_dbStatementManipulator = dbStatementManipulator;
            return this;
        }

        /**
         * @param dbStatementGenerator
         * @return this
         */
        public Builder withDbStatementGenerator(final DBStatementGenerator dbStatementGenerator) {
            m_dbStatementGenerator = dbStatementGenerator;
            return this;
        }

        /**
         * @param typeConverterRegistry
         * @return this
         */
        public Builder withTypeConverterRegistry(final DBTypeConverterRegistry typeConverterRegistry) {
            m_typeConverterRegistry = typeConverterRegistry;
            return this;
        }

        /**
         * @return instance of {@link DBSessionProvider}
         */
        public DBSessionProvider build() {
            final ConnectionProvider connectionProvider = m_sessionParameters.getConnectionProvider();
            final KNIMEDBProperties knimedbProperties = m_sessionParameters.getKnimedbProperties();

            final DBReader dbReader =
                getOrCompute(m_dbReader, () -> new DefaultDBReader(connectionProvider, knimedbProperties));

            final DBStatementManipulator statementManipulator =
                getOrCompute(m_dbStatementManipulator, () -> new DefaultDBStatementManipulator());

            final DBStatementGenerator statementGenerator =
                getOrCompute(m_dbStatementGenerator, () -> new DefaultDBStatementGenerator(statementManipulator));

            final DBStructureManipulator dbStructureManipulator = getOrCompute(m_dbStructureManipulator,
                () -> new DefaultDBStructureManipulator(m_sessionParameters, statementManipulator, statementGenerator));

            final DBTypeConverterRegistry typeConverterRegistry =
                getOrCompute(m_typeConverterRegistry, () -> new DefaultDBTypeConverterRegistry());

//            typeConverterRegistry.add( new KNIME2DBTypeConverterFactory[] {
//                                        new DBTypeConverterInteger(),
//                                        new DBTypeConverterBoolean(),
//                                        new DBTypeConverterDuration(),
//                                        new DBTypeConverterLocalDate(),
//                                        new DBTypeConverterLocalDateTime(),
//                                        new DBTypeConverterLocalTime(),
//                                        new DBTypeConverterZonedDateTime(TimeZone.getDefault()),
//                                        new DBTypeConverterPeriod(),
//                                        new DBTypeConverterDouble(),
//                                        new DBTypeConverterLong(),
//                                        new DBTypeConverterBinary(null)
//                                    } );
//
//            TimeZone tz = TimeZone.getTimeZone("00:00");
//
//            typeConverterRegistry.add(new DB2KNIMETypeConverterFactory[] {
//                new DBTypeConverterBinary(new BinaryObjectCellFactory()),
//                new DBTypeConverterBit(),
//                new DBTypeConverterDate(tz),
//                new DBTypeConverterDecimal(),
//                new DBTypeConverterFloat(),
//                new DBTypeConverterNumeric(),
//                new DBTypeConverterReal(),
//                new DBTypeConverterSmallInt(),
//                new DBTypeConverterTinyInt(),
//                new DBTypeConverterTime(tz),
//                new DBTypeConverterDuration(),
//                new DBTypeConverterLocalDate(),
//                new DBTypeConverterLocalDateTime(),
//                new DBTypeConverterLocalTime(),
//                new DBTypeConverterPeriod(),
//                new DBTypeConverterZonedDateTime(tz)
//            });
//
            final DBMetaDataReader dbMetaDataReader =
                getOrCompute(m_dbMetaDataReader, () -> new DefaultDBMetaDataReader(connectionProvider,
                    statementManipulator, knimedbProperties, typeConverterRegistry));

            final DBMetadataProvider dbMetaDataProvider =
                getOrCompute(m_dbMetadataProvider, () -> new DefaultDBMetadataProvider(
                    executionMonitor -> new DefaultDBMetadata(dbMetaDataReader, executionMonitor)));

            final DBWriter dbWriter = getOrCompute(m_dbWriter, () -> new DefaultDBWriter(connectionProvider,
                knimedbProperties, typeConverterRegistry, statementGenerator));

            return new DefaultDBSessionProvider(m_dbType, m_supportedDBVersion, dbMetaDataReader, dbMetaDataProvider,
                dbReader, dbStructureManipulator, dbWriter, statementManipulator, statementGenerator,
                typeConverterRegistry);
        }

        /**
         * Return provided "value" if it is not null otherwise create new object by Supplier interface
         *
         * @param value provided value
         * @param supplier create new object when the value is null
         * @return value or create new one
         */
        protected <T> T getOrCompute(final T value, final Supplier<T> supplier) {
            return value == null ? supplier.get() : value;
        }

    }

}
