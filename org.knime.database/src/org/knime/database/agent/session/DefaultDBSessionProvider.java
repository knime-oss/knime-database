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

package org.knime.database.agent.session;

import java.util.Objects;
import java.util.function.Supplier;

import org.knime.core.util.Version;
import org.knime.database.aggregation.DefaultDBAggregationFunctionRegistry;
import org.knime.database.api.DBType;
import org.knime.database.api.agent.KNIMEDBProperties;
import org.knime.database.api.agent.connection.ConnectionProvider;
import org.knime.database.api.agent.session.DBSessionParameters;
import org.knime.database.api.agent.session.DBSessionProvider;
import org.knime.database.api.aggregation.DBAggregationFunctionRegistry;
import org.knime.database.api.metadata.DBMetaDataReader;
import org.knime.database.api.metadata.DBMetadataProvider;
import org.knime.database.api.reader.DBReader;
import org.knime.database.api.statement.DBStatementGenerator;
import org.knime.database.api.statement.DBStatementManipulator;
import org.knime.database.api.statement.pivot.PivotStatementGenerator;
import org.knime.database.api.structure.DBStructureManipulator;
import org.knime.database.api.writer.DBWriter;
import org.knime.database.metadata.DefaultDBMetaDataReader;
import org.knime.database.metadata.DefaultDBMetadata;
import org.knime.database.metadata.DefaultDBMetadataProvider;
import org.knime.database.reader.DefaultDBReader;
import org.knime.database.statement.DefaultDBStatementGenerator;
import org.knime.database.statement.DefaultDBStatementManipulator;
import org.knime.database.statement.pivot.DefaultPivotStatementGenerator;
import org.knime.database.structure.DefaultDBStructureManipulator;
import org.knime.database.types.registry.DBTypeConverterRegistry;
import org.knime.database.types.registry.DefaultDBTypeConverterRegistry;
import org.knime.database.writer.DefaultDBWriter;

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

    private final DBAggregationFunctionRegistry m_aggregationFunctionRegistry;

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
     * @param aggregationFunctionRegistry
     */
    protected DefaultDBSessionProvider(final DBType dbType, final Version supportedDBVersion,
        final DBMetaDataReader dbMetaDataReader, final DBMetadataProvider dbMetadataProvider, final DBReader dbReader,
        final DBStructureManipulator dbStructureManipulator, final DBWriter dbWriter,
        final DBStatementManipulator dbStatementManipulator, final DBStatementGenerator dbStatementGenerator,
        final DBTypeConverterRegistry typeConverterRegistry,
        final DBAggregationFunctionRegistry aggregationFunctionRegistry) {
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
        m_aggregationFunctionRegistry = aggregationFunctionRegistry;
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
    public DBStatementManipulator getDBStatementManipulator() {
        return m_dbStatementManipulator;
    }

    @Override
    public DBStatementGenerator getDBStatementGenerator() {
        return m_dbStatementGenerator;
    }

    @Override
    public DBTypeConverterRegistry getTypeConverterRegistry() {
        return m_typeConverterRegistry;
    }

    @Override
    public DBAggregationFunctionRegistry getAggregationFunctionRegistry() {
        return m_aggregationFunctionRegistry;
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

        private DBAggregationFunctionRegistry m_dbAggregationFunctionRegistry;

        private DBStatementManipulator m_dbStatementManipulator;

        private DBStatementGenerator m_dbStatementGenerator;

        private PivotStatementGenerator m_pivotStatementGenerator;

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
         * @param dbAggregationFunctionRegistry
         * @return this
         */
        public Builder
            withDbAggregationFunctionRegistry(final DBAggregationFunctionRegistry dbAggregationFunctionRegistry) {
            m_dbAggregationFunctionRegistry = dbAggregationFunctionRegistry;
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
                getOrCompute(m_dbStatementManipulator, () -> new DefaultDBStatementManipulator(knimedbProperties));

            final PivotStatementGenerator pivotStatementGenerator =
                getOrCompute(m_pivotStatementGenerator, DefaultPivotStatementGenerator::new);

            final DBStatementGenerator statementGenerator = getOrCompute(m_dbStatementGenerator,
                () -> new DefaultDBStatementGenerator(statementManipulator, pivotStatementGenerator));

            final DBStructureManipulator dbStructureManipulator = getOrCompute(m_dbStructureManipulator,
                () -> new DefaultDBStructureManipulator(m_sessionParameters, statementManipulator, statementGenerator));

            final DBTypeConverterRegistry typeConverterRegistry =
                getOrCompute(m_typeConverterRegistry, DefaultDBTypeConverterRegistry::new);

            final DBAggregationFunctionRegistry aggregationFunctionRegistry =
                getOrCompute(m_dbAggregationFunctionRegistry,
                    () -> new DefaultDBAggregationFunctionRegistry(statementManipulator));

            final DBMetaDataReader dbMetaDataReader = getOrCompute(m_dbMetaDataReader,
                () -> new DefaultDBMetaDataReader(connectionProvider, statementManipulator, typeConverterRegistry));

            final DBMetadataProvider dbMetaDataProvider =
                getOrCompute(m_dbMetadataProvider, () -> new DefaultDBMetadataProvider(
                    executionMonitor -> new DefaultDBMetadata(dbMetaDataReader, executionMonitor)));

            final DBWriter dbWriter = getOrCompute(m_dbWriter, () -> new DefaultDBWriter(connectionProvider,
                knimedbProperties, typeConverterRegistry, statementGenerator));

            return new DefaultDBSessionProvider(m_dbType, m_supportedDBVersion, dbMetaDataReader, dbMetaDataProvider,
                dbReader, dbStructureManipulator, dbWriter, statementManipulator, statementGenerator,
                typeConverterRegistry, aggregationFunctionRegistry);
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
