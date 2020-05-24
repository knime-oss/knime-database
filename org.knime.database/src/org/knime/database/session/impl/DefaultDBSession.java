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

package org.knime.database.session.impl;

import static java.util.Objects.requireNonNull;
import static org.apache.commons.lang3.StringUtils.isBlank;
import static org.knime.database.connection.DBConnectionManagerAttributes.ATTRIBUTE_TRANSACTION_ENABLED;

import java.io.Serializable;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.NodeLogger;
import org.knime.database.DBComponentNotFoundException;
import org.knime.database.DBType;
import org.knime.database.VariableContext;
import org.knime.database.agent.DBAgentFactory;
import org.knime.database.agent.DBAgentFactoryParameters;
import org.knime.database.agent.DBAgentRegistry;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.attribute.Attributes;
import org.knime.database.connection.ConnectionProvider;
import org.knime.database.connection.DBConnectionManagerAttributes;
import org.knime.database.connection.impl.DBConnectionManager;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBSQLDialectFactory;
import org.knime.database.dialect.DBSQLDialectFactoryParameters;
import org.knime.database.dialect.DBSQLDialectRegistry;
import org.knime.database.driver.DBDriver;
import org.knime.database.driver.DBDriverDefinition;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.function.aggregation.DBAggregationFunctionSet;
import org.knime.database.function.aggregation.impl.DefaultDBAggregationFunctionRegistry;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.session.DBSession;
import org.knime.database.session.DBSessionID;
import org.knime.database.session.DBSessionInformation;

/**
 * Default {@link DBSession} implementation that brings together all required modules of a {@link DBSession}.
 *
 * @see DBSessionFactory to create a new {@link DBSession}
 * @author Tobias Koetter
 */
public class DefaultDBSession implements CloseableDBSession {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DefaultDBSession.class);

    private static final String[] EMPTY_STRING_ARRAY = new String[0];

    /**
     * Creates a {@link DefaultDBSession} with an associated transaction, based on an existing instance.
     *
     * @param session the session to be associated with a transaction.
     * @param monitor the {@link ExecutionMonitor} for propagating progress information and detecting cancellation.
     * @return a {@link DefaultDBSession} object with its own unique identifier.
     * @throws CanceledExecutionException if the execution of the operation has been canceled.
     * @throws SQLException if an error occurs during the initialization of the transaction.
     */
    static DefaultDBSession createWithTransaction(final DefaultDBSession session, final ExecutionMonitor monitor)
        throws CanceledExecutionException, SQLException {
        final DBConnectionManager connectionManager =
            requireNonNull(session, "session").m_connectionManager.createGlobalTransactionManager(monitor);
        try {
            return new DefaultDBSession(session, connectionManager);
        } catch (final Throwable throwable) {
            try (DBConnectionManager connectionManagerToClose = connectionManager) {
                throw throwable;
            }
        }
    }

    private static DBSQLDialectFactory getDialectFactory(final String dialectId, final DBType dbType) {
        final DBSQLDialectRegistry dialectRegistry = DBSQLDialectRegistry.getInstance();
        return DBSQLDialect.ID_DEFAULT.equals(dialectId) ? dialectRegistry.getDefaultFactoryFor(dbType)
            : dialectRegistry.getFactory(dbType, dialectId).orElse(dialectRegistry.getDefaultFactoryFor(dbType));
    }

    private final Map<Class<?>, Object> m_agents = new ConcurrentHashMap<>();

    private final DBAggregationFunctionSet m_aggregationFunctions;

    private final AttributeValueRepository m_attributeValues;

    private final DBConnectionManager m_connectionManager;

    private final DBSQLDialect m_dialect;

    private final DBDriverWrapper m_driverWrapper;

    private final Optional<DBSessionID> m_parentId;

    private final DBSessionInformation m_sessionInfo;

    private final String[] m_sqlFunctions;

    private final String[] m_sqlKeywords;

    private volatile boolean m_initialized;

    /**
     * Constructs a {@link DefaultDBSession}.
     *
     * @param sessionInfo {@link DBSessionInformation}
     * @param variableContext the provider of the currently available variables.
     * @param monitor the {@link ExecutionMonitor} for propagating progress information and detecting cancellation.
     * @throws CanceledExecutionException if the execution of the operation has been canceled.
     * @throws SQLException if an error occurs during the initialization of the database connection.
     */
    DefaultDBSession(final DBSessionInformation sessionInfo, final VariableContext variableContext,
        final ExecutionMonitor monitor) throws CanceledExecutionException, SQLException {
        m_sessionInfo = requireNonNull(sessionInfo, "sessionInfo");
        requireNonNull(variableContext, "variableContext");
        requireNonNull(monitor, "monitor");

        final DBType dbType = sessionInfo.getDBType();

        final DBDriverRegistry driverRegistry = DBDriverRegistry.getInstance();
        final DBDriverWrapper driverWrapper =
            driverRegistry.getDriver(sessionInfo.getDriverDefinition().getId()).orElseThrow(() -> {
                final DBDriverDefinition definition = sessionInfo.getDriverDefinition();
                LOGGER.error("No database driver is available for the ID \"" + definition.getId()
                    + "\". The last definition stored in the session: " + definition);
                return new IllegalArgumentException(
                    "Database driver could not be found: \"" + definition.getId() + '"');
            });
        final DBDriverDefinition driverDefinition = driverWrapper.getDriverDefinition();
        if (!DBType.DEFAULT.equals(dbType) && !dbType.equals(driverDefinition.getDBType())) {
            LOGGER.error("Database driver \"" + driverDefinition.getId()
                + "\" is not compatible with the database type \"" + dbType.getName()
                + "\". The last compatible definition stored in the session: " + sessionInfo.getDriverDefinition());
            throw new IllegalArgumentException("Database driver \"" + driverDefinition.getId()
                + "\" is not compatible with the database type \"" + dbType.getName() + "\".");
        }
        m_driverWrapper = driverWrapper;

        final Map<String, ? extends Serializable> attributeValues = sessionInfo.getAttributeValues();
        final AttributeValueRepository.Builder attributeValueRepositoryBuilder = AttributeValueRepository.builder()
            .withAttributeCollection(driverWrapper.getAttributes()).withMappings(attributeValues);

        final String driverId = driverWrapper.getDriverDefinition().getId();
        final Map<String, Set<String>> lowerCaseReservedAttributeEntryKeys =
            driverRegistry.getLowerCaseReservedDriverAttributeEntryKeys(driverId);
        if (!lowerCaseReservedAttributeEntryKeys.isEmpty()) {
            if (Attributes.isEntryKeyCaseInsensitivelyMatching(attributeValues, lowerCaseReservedAttributeEntryKeys)) {
                LOGGER.errorWithFormat("Reserved attribute entry keys found: ", Attributes
                    .getCaseInsensitivelyMatchingEntryKeys(attributeValues, lowerCaseReservedAttributeEntryKeys));
                throw new IllegalStateException("An attribute value contains a reserved key.");
            }
        }

        driverRegistry.getAdditionalDriverAttributeValues(driverId).ifPresent(mappings -> {
            if (LOGGER.isDebugEnabled()) {
                LOGGER.debugWithFormat("Additional driver attributes: %s", mappings.keySet().toString());
            }
            attributeValueRepositoryBuilder.withMappings(mappings);
        });

        final DefaultDBSessionReference sessionReference = new DefaultDBSessionReference(this);
        // During construction the same reference can be used repeatedly.
        final DBSQLDialectFactory dialectFactory = getDialectFactory(sessionInfo.getDialectId(), dbType);
        m_dialect = dialectFactory.createDialect(new DBSQLDialectFactoryParameters(sessionReference));
        attributeValueRepositoryBuilder.withAttributeCollection(dialectFactory.getAttributes());

        m_aggregationFunctions = DefaultDBAggregationFunctionRegistry.getInstance().getAggregationFunctions(dbType);
        DBAgentRegistry.getInstance().getFactories(dbType).forEach((agentType,
            factory) -> attributeValueRepositoryBuilder.withAttributeCollection(factory.getAttributes(agentType)));

        m_attributeValues = attributeValueRepositoryBuilder.build();


        m_connectionManager = new DBConnectionManager(sessionInfo.getConnectionController(),
            attributeValueRepositoryBuilder.build(), driverWrapper, variableContext, monitor);
        String[] sqlKeywords;
        String[] sqlFunctions;
        try (Connection connection = m_connectionManager.getConnection(monitor)) {
            //fetch meta data only once since it might be expensive
            final DatabaseMetaData metaData = connection.getMetaData();
            sqlKeywords = fetchSQLKeywords(metaData);
            sqlFunctions = fetchSQLFunctions(metaData);
            checkTransactionAvailability(metaData);
        } catch (CanceledExecutionException | SQLException e) {
            LOGGER.debug("Exception fetching database metadata", e);
            sqlKeywords = EMPTY_STRING_ARRAY;
            sqlFunctions = EMPTY_STRING_ARRAY;
        }
        m_sqlKeywords = sqlKeywords;
        m_sqlFunctions = sqlFunctions;

        m_parentId = Optional.empty();
        sessionReference.enable();
        m_initialized = true;

        LOGGER.debugWithFormat("Database session information:%s", sessionInfo);
        LOGGER.debugWithFormat("Attribute details of database session %s:\n%s", sessionInfo.getID(), m_attributeValues);
    }

    private DefaultDBSession(final DefaultDBSession session, final DBConnectionManager connectionManager) {
        m_aggregationFunctions = requireNonNull(session, "session").m_aggregationFunctions;
        m_connectionManager = requireNonNull(connectionManager, "connectionManager");
        final DBSessionInformation sessionInformation = session.m_sessionInfo;
        m_sessionInfo = new DefaultDBSessionInformation(sessionInformation.getDBType(),
            sessionInformation.getDialectId(), sessionInformation.getDriverDefinition(),
            sessionInformation.getConnectionController(), sessionInformation.getAttributeValues());
        final DBType dbType = sessionInformation.getDBType();
        final DefaultDBSessionReference sessionReference = new DefaultDBSessionReference(this);
        m_dialect = getDialectFactory(sessionInformation.getDialectId(), dbType)
            .createDialect(new DBSQLDialectFactoryParameters(sessionReference));
        m_attributeValues = session.m_attributeValues;
        m_driverWrapper = session.m_driverWrapper;
        m_parentId = Optional.of(sessionInformation.getID());
        m_sqlFunctions = session.m_sqlFunctions;
        m_sqlKeywords = session.m_sqlKeywords;
        sessionReference.enable();
        m_initialized = true;
    }

    @Override
    public void close() throws SQLException {
        LOGGER.debug("Closing the connection manager of the session: " + m_sessionInfo);
        m_connectionManager.close();
    }

    @Override
    public <T> T getAgent(final Class<T> type) {
        if (!requireNonNull(type, "type").isInterface()) {
            throw new IllegalArgumentException("type is not an interface: " + type.getTypeName());
        }
        return type.cast(m_agents.computeIfAbsent(type, this::createAgent));
    }

    @Override
    public DBAggregationFunctionSet getAggregationFunctions() {
        return m_aggregationFunctions;
    }

    @Override
    public String[] getSQLKeywords() {
        return m_sqlKeywords;
    }

    @Override
    public String[] getSQLFunctions() {
        return m_sqlFunctions;
    }

    @Override
    public AttributeValueRepository getAttributeValues() {
        return m_attributeValues;
    }

    @Override
    public ConnectionProvider getConnectionProvider() {
        return m_connectionManager;
    }

    /**
     * {@inheritDoc}
     *
     * @see DBSessionInformation#getDBType()
     */
    @Override
    public DBType getDBType() {
        return m_sessionInfo.getDBType();
    }

    @Override
    public DBSQLDialect getDialect() {
        return m_dialect;
    }

    @Override
    public DBDriver getDriver() {
        return m_driverWrapper;
    }

    @Override
    public DBSessionID getID() {
        return m_sessionInfo.getID();
    }

    @Override
    public Optional<DBSessionID> getParentId() {
        return m_parentId;
    }

    @Override
    public DBSessionInformation getSessionInformation() {
        return m_sessionInfo;
    }

    @Override
    public boolean hasAgent(final Class<?> type) {
        if (!requireNonNull(type, "type").isInterface()) {
            throw new IllegalArgumentException("type is not an interface: " + type.getTypeName());
        }
        return m_agents.get(type) != null
            || DBAgentRegistry.getInstance().getFactory(m_sessionInfo.getDBType(), type) != null;
    }

    @Override
    public void validate(final ExecutionMonitor monitor) throws IllegalStateException {
        if (m_connectionManager.supportsReconnect()) {
            //if the DBConnectionManager supports reconnecting it always validates the connection by himself
            //before returning it. So we do not need to validate it here again.
            return;
        }

        final String validationQuery = m_attributeValues.get(DBConnectionManagerAttributes.ATTRIBUTE_VALIDATION_QUERY);
        Throwable error = null;
        boolean valid = false;
        try (Connection connection = m_connectionManager.getConnection(monitor)) {
            if (isBlank(validationQuery)) {
                valid = connection.isValid(0);
            } else {
                try (Statement statement = connection.createStatement();
                        ResultSet rs = statement.executeQuery(validationQuery)) {
                    rs.next();
                    valid = true;
                }
            }
        } catch (Throwable throwable) {
            error = throwable;
        }
        if (!valid) {
            if (error == null) {
                throw new IllegalStateException(String.format("DB Session %s is invalid.", m_sessionInfo.getID()));
            } else {
                throw new IllegalStateException(
                    String.format("DB Session %s is invalid. %s", m_sessionInfo.getID(), error.getMessage()), error);
            }
        }
    }

    /**
     * Gets whether this session is initialized or not.
     *
     * @return {@code true} iff this session's initialization successfully completed.
     */
    boolean isInitialized() {
        return m_initialized;
    }

    private static String[] fetchSQLKeywords(final DatabaseMetaData metaData) {
        try {
            return metaData.getSQLKeywords().split(",");
        } catch (Exception e) {
            LOGGER.warn("Couldn't fetch SQL keywords from database. ", e);
            return EMPTY_STRING_ARRAY;
        }
    }

    private static String[] fetchSQLFunctions(final DatabaseMetaData metaData) {
        try {
            return (metaData.getNumericFunctions() + "," + metaData.getStringFunctions() + ","
                + metaData.getSystemFunctions() + "," + metaData.getTimeDateFunctions()).split(",");
        } catch (Exception e) {
            LOGGER.warn("Couldn't fetch SQL functions from database. ", e);
            return EMPTY_STRING_ARRAY;
        }
    }

    private void checkTransactionAvailability(final DatabaseMetaData metaData) {
        try {
            if (m_attributeValues.get(ATTRIBUTE_TRANSACTION_ENABLED)
                && !metaData.supportsTransactions()) {
                LOGGER.warn("According to the database connection metadata, transactions are not supported. If you"
                    + " encounter database node execution errors, please consider disabling the transaction operations"
                    + " in the database connector's advanced settings.");
            }
        } catch (final Throwable throwable) {
            LOGGER.error("An error occurred during transaction availability checking.", throwable);
        }
    }

    private <T> T createAgent(final Class<T> type) {
        final DBAgentFactory factory = DBAgentRegistry.getInstance().getFactory(m_sessionInfo.getDBType(), type);
        if (factory == null) {
            throw new DBComponentNotFoundException(
                "No agent factory is registered for " + m_sessionInfo.getDBType() + " and " + type.toString() + '.');
        }
        // The new reference is initially disabled to prevent deadlocks and cycles.
        final DefaultDBSessionReference sessionReference = new DefaultDBSessionReference(this);
        final T agent = factory.createAgent(new DBAgentFactoryParameters<>(type, sessionReference));
        sessionReference.enable();
        return agent;
    }

}
