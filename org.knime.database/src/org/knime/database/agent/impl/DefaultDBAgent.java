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

package org.knime.database.agent.impl;

import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;

import org.knime.core.util.Version;
import org.knime.database.DBType;
import org.knime.database.KNIMEDBProperties;
import org.knime.database.agent.DBAgent;
import org.knime.database.agent.DBAgentParameters;
import org.knime.database.agent.metadata.DBMetaDataReader;
import org.knime.database.agent.metadata.DBMetadataProvider;
import org.knime.database.agent.metadata.impl.DefaultDBMetaDataReader;
import org.knime.database.agent.metadata.impl.DefaultDBMetadata;
import org.knime.database.agent.metadata.impl.DefaultDBMetadataProvider;
import org.knime.database.agent.reader.DBReader;
import org.knime.database.agent.reader.impl.DefaultDBReader;
import org.knime.database.agent.structuremanipulator.DBStructureManipulator;
import org.knime.database.agent.structuremanipulator.impl.DefaultDBStructureManipulator;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.agent.writer.impl.DefaultDBWriter;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.connection.ConnectionProvider;
import org.knime.database.datatype.converter.registry.DBTypeConverterRegistry;
import org.knime.database.datatype.converter.registry.impl.DefaultDBTypeConverterRegistry;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBSQLDialectParameters;
import org.knime.database.dialect.DBSQLDialectRegistry;
import org.knime.database.dialect.impl.SQL92DBSQLDialect;
import org.knime.database.function.aggregation.DBAggregationFunctionSet;
import org.knime.database.function.aggregation.impl.DefaultDBAggregationFunctionRegistry;

/**
 *
 * @author Tobias Koetter, KNIME.com
 */
public class DefaultDBAgent implements DBAgent {

    /**
     * Temporary argument carrier for {@link DBWriter} {@link Function supplier functions}.
     * <p>
     * TODO: To be removed after attributes get added. The only need for this is to pass a single flag.
     * </p>
     *
     * @author Noemi_Balassa
     */
    public static class DBWriterConstructorArguments {
        private final ConnectionProvider m_connectionProvider;

        private final KNIMEDBProperties m_knimedbProperties;

        private final DBTypeConverterRegistry m_typeConverterRegistry;

        private final DBSQLDialect m_dialect;

        private final DBSQLDialectParameters m_dialectParameters;

        /**
         * Constructs a {@link DBWriterConstructorArguments} object.
         *
         * @param connectionProvider
         * @param knimedbProperties
         * @param typeConverterRegistry
         * @param dialect
         * @param dialectParameters
         */
        protected DBWriterConstructorArguments(final ConnectionProvider connectionProvider,
            final KNIMEDBProperties knimedbProperties, final DBTypeConverterRegistry typeConverterRegistry,
            final DBSQLDialect dialect, final DBSQLDialectParameters dialectParameters) {
            m_connectionProvider = Objects.requireNonNull(connectionProvider, "connectionProvider");
            m_knimedbProperties = Objects.requireNonNull(knimedbProperties, "knimedbProperties");
            m_typeConverterRegistry = Objects.requireNonNull(typeConverterRegistry, "typeConverterRegistry");
            m_dialect = Objects.requireNonNull(dialect, "dialect");
            m_dialectParameters = Objects.requireNonNull(dialectParameters, "dialectParameters");
        }

        /**
         * @return the connectionProvider
         */
        public ConnectionProvider getConnectionProvider() {
            return m_connectionProvider;
        }

        /**
         * @return the knimedbProperties
         */
        public KNIMEDBProperties getKnimedbProperties() {
            return m_knimedbProperties;
        }

        /**
         * @return the typeConverterRegistry
         */
        public DBTypeConverterRegistry getTypeConverterRegistry() {
            return m_typeConverterRegistry;
        }

        /**
         * @return the dialect
         */
        public DBSQLDialect getDialect() {
            return m_dialect;
        }

        /**
         * @return the dialectParameters
         */
        public DBSQLDialectParameters getDialectParameters() {
            return m_dialectParameters;
        }
    }

    private final DBType m_dbType;

    private final Version m_supportedDBVersion;

    private final DBMetaDataReader m_metadataReader;

    private final DBMetadataProvider m_metadataProvider;

    private final DBReader m_dbReader;

    private final DBStructureManipulator m_structureManipulator;

    private final DBWriter m_writer;

    private final DBSQLDialect m_dialect;

    private final DBSQLDialectParameters m_dialectParameters;

    private final DBTypeConverterRegistry m_typeConverterRegistry;

    private final DBAggregationFunctionSet m_aggregationFunctions;

    /**
     * Constructor for class DefaultDBAgent.
     *
     * @param dbType
     * @param supportedDBVersion
     * @param metadataReader
     * @param metadataProvider
     * @param reader
     * @param structureManipulator
     * @param writer
     * @param dialect
     * @param dialectParameters
     * @param typeConverterRegistry
     * @param aggregationFunctions
     */
    protected DefaultDBAgent(final DBType dbType, final Version supportedDBVersion,
        final DBMetaDataReader metadataReader, final DBMetadataProvider metadataProvider, final DBReader reader,
        final DBStructureManipulator structureManipulator, final DBWriter writer, final DBSQLDialect dialect,
        final DBSQLDialectParameters dialectParameters, final DBTypeConverterRegistry typeConverterRegistry,
        final DBAggregationFunctionSet aggregationFunctions) {
        m_dbType = Objects.requireNonNull(dbType, "dbType");
        m_supportedDBVersion = Objects.requireNonNull(supportedDBVersion, "supportedDBVersion");
        m_metadataReader = Objects.requireNonNull(metadataReader, "metadataReader");
        m_metadataProvider = Objects.requireNonNull(metadataProvider, "metadataProvider");
        m_dbReader = Objects.requireNonNull(reader, "reader");
        m_structureManipulator = Objects.requireNonNull(structureManipulator, "structureManipulator");
        m_writer = Objects.requireNonNull(writer, "writer");
        m_dialect = Objects.requireNonNull(dialect, "dialect");
        m_dialectParameters = Objects.requireNonNull(dialectParameters, "dialectParameters");
        m_typeConverterRegistry = Objects.requireNonNull(typeConverterRegistry, "typeConverterRegistry");
        m_aggregationFunctions = Objects.requireNonNull(aggregationFunctions, "aggregationFunctions");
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
        return m_metadataReader;
    }

    @Override
    public DBMetadataProvider getDBMetadataProvider() {
        return m_metadataProvider;
    }

    @Override
    public DBReader getDBReader() {
        return m_dbReader;
    }

    @Override
    public DBStructureManipulator getDBStructureManipulator() {
        return m_structureManipulator;
    }

    @Override
    public DBWriter getDBWriter() {
        return m_writer;
    }

    @Override
    public DBSQLDialect getDialect() {
        return m_dialect;
    }

    @Override
    public DBSQLDialectParameters getDialectParameters() {
        return m_dialectParameters;
    }

    @Override
    public DBTypeConverterRegistry getTypeConverterRegistry() {
        return m_typeConverterRegistry;
    }

    @Override
    public DBAggregationFunctionSet getAggregationFunctions() {
        return m_aggregationFunctions;
    }

    /**
     * @param dbType
     * @param supportedDBVersion
     * @param agentParameters
     * @return a Builder for {@link DBAgent}
     */
    public static Builder builder(final DBType dbType, final Version supportedDBVersion,
        final DBAgentParameters agentParameters) {
        return new Builder(dbType, supportedDBVersion, agentParameters);
    }

    /**
     * Builder for the {@link DefaultDBAgent}
     */
    public static class Builder {

        private final DBType m_dbType;

        private final Version m_supportedDBVersion;

        private final DBAgentParameters m_agentParameters;

        private DBMetaDataReader m_metadataReader;

        private DBMetadataProvider m_metadataProvider;

        private Function<DBMetaDataReader, DBMetadataProvider> m_metadataProviderSupplier;

        private DBReader m_reader;

        private DBStructureManipulator m_structureManipulator;

        private DBWriter m_writer;

        private Function<DBWriterConstructorArguments, DBWriter> m_writerSupplier;

        private DBAggregationFunctionSet m_aggregationFunctions;

        private DBSQLDialect m_dialect;

        private DBSQLDialectParameters m_dialectParameters;

        private DBTypeConverterRegistry m_typeConverterRegistry;

        /**
         * Constructor
         *
         * @param dbType
         * @param supportedDBVersion
         * @param agentParameters
         */
        protected Builder(final DBType dbType, final Version supportedDBVersion,
            final DBAgentParameters agentParameters) {
            m_dbType = Objects.requireNonNull(dbType, "dbType");
            m_supportedDBVersion = Objects.requireNonNull(supportedDBVersion, "supportedDBVersion");
            m_agentParameters = Objects.requireNonNull(agentParameters, "agentParameters");
        }

        /**
         * @param metadataReader
         * @return this
         */
        public Builder withDbMetaDataReader(final DBMetaDataReader metadataReader) {
            m_metadataReader = metadataReader;
            return this;
        }

        /**
         * @param metadataProvider
         * @return this
         */
        public Builder withDbMetadataProvider(final DBMetadataProvider metadataProvider) {
            m_metadataProvider = metadataProvider;
            return this;
        }

        /**
         * @param metadataProviderSupplier
         * @return this
         */
        public Builder
            withMetadataProvider(final Function<DBMetaDataReader, DBMetadataProvider> metadataProviderSupplier) {
            m_metadataProviderSupplier = metadataProviderSupplier;
            return this;
        }

        /**
         * @param reader
         * @return this
         */
        public Builder withDbReader(final DBReader reader) {
            m_reader = reader;
            return this;
        }

        /**
         * @param structureManipulator
         * @return this
         */
        public Builder withDbStructureManipulator(final DBStructureManipulator structureManipulator) {
            m_structureManipulator = structureManipulator;
            return this;
        }

        /**
         * @param writer
         * @return this
         */
        public Builder withDbWriter(final DBWriter writer) {
            m_writer = writer;
            return this;
        }

        /**
         * @param writerSupplier
         * @return this
         */
        public Builder withWriter(final Function<DBWriterConstructorArguments, DBWriter> writerSupplier) {
            m_writerSupplier = writerSupplier;
            return this;
        }

        /**
         * @param aggregationFunctions
         * @return this
         */
        public Builder withDbAggregationFunctionRegistry(final DBAggregationFunctionSet aggregationFunctions) {
            m_aggregationFunctions = aggregationFunctions;
            return this;
        }

        /**
         * @param dialect
         * @return this
         */
        public Builder withDbDialect(final DBSQLDialect dialect) {
            m_dialect = dialect;
            return this;
        }

        /**
         * @param dialectParameters
         * @return this
         */
        public Builder withDialectParameters(final DBSQLDialectParameters dialectParameters) {
            m_dialectParameters = dialectParameters;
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
         * @return instance of {@link DBAgent}
         */
        public DBAgent build() {
            final ConnectionProvider connectionProvider = m_agentParameters.getConnectionProvider();
            final KNIMEDBProperties knimedbProperties = m_agentParameters.getKnimedbProperties();

            final DBReader reader =
                getOrCompute(m_reader, () -> new DefaultDBReader(connectionProvider, knimedbProperties));

            final DBSQLDialect dialect = getOrCompute(m_dialect, this::findDialect);

            final DBSQLDialectParameters dialectParameters = getOrCompute(m_dialectParameters,
                () -> new DBSQLDialectParameters(
                    AttributeValueRepository.builder().withAttributeCollections(dialect.getAttributes())
                        .withMappings(m_agentParameters.getAttributeValues()).build()));

            final DBStructureManipulator structureManipulator = getOrCompute(m_structureManipulator,
                () -> new DefaultDBStructureManipulator(m_agentParameters, dialect, dialectParameters));

            final DBTypeConverterRegistry typeConverterRegistry =
                getOrCompute(m_typeConverterRegistry, () -> DefaultDBTypeConverterRegistry.getInstance());

            final DBAggregationFunctionSet aggregationFunctionSet = getOrCompute(m_aggregationFunctions,
                () -> DefaultDBAggregationFunctionRegistry.getInstance().getAggregationFunctions(m_dbType));

            final DBMetaDataReader metadataReader =
                getOrCompute(m_metadataReader, () -> new DefaultDBMetaDataReader(connectionProvider, dialect,
                    dialectParameters, typeConverterRegistry));

            final DBMetadataProvider metaDataProvider =
                getOrCompute(m_metadataProvider,
                    () -> getOrCompute(m_metadataProviderSupplier,
                        () -> mdReader -> new DefaultDBMetadataProvider(
                            executionMonitor -> new DefaultDBMetadata(mdReader, executionMonitor)))
                                .apply(metadataReader));

            final DBWriterConstructorArguments writerConstructorArguments = new DBWriterConstructorArguments(
                connectionProvider, knimedbProperties, typeConverterRegistry, dialect, dialectParameters);
            final DBWriter writer = getOrCompute(m_writer,
                () -> getOrCompute(m_writerSupplier, () -> arguments -> new DefaultDBWriter(connectionProvider,
                    knimedbProperties, typeConverterRegistry, dialect, dialectParameters))
                        .apply(writerConstructorArguments));

            return new DefaultDBAgent(m_dbType, m_supportedDBVersion, metadataReader, metaDataProvider, reader,
                structureManipulator, writer, dialect, dialectParameters, typeConverterRegistry,
                aggregationFunctionSet);
        }

        /**
         * Finds a {@link DBSQLDialect} according to the arguments received from the session being created.
         *
         * @return a {@link DBSQLDialect} implementation.
         */
        protected DBSQLDialect findDialect() {
            final String dialectName = m_agentParameters.getDialectName();
            return DBSQLDialect.NAME_DEFAULT.equals(dialectName)
                ? DBSQLDialectRegistry.getInstance().getDefaultDialectFor(m_dbType)
                : DBSQLDialectRegistry.getInstance().getDialect(dialectName).orElse(SQL92DBSQLDialect.getInstance());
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
