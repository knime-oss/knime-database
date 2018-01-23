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
 *   Oct 9, 2017 (Tobias): created
 */
package org.knime.database.session.impl;

import java.io.Serializable;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;
import java.util.Objects;

import org.knime.core.util.Version;
import org.knime.database.DBType;
import org.knime.database.KNIMEDBProperties;
import org.knime.database.agent.DBAgent;
import org.knime.database.agent.DBAgentFactory;
import org.knime.database.agent.DBAgentParameters;
import org.knime.database.agent.impl.DBAgentRegistry;
import org.knime.database.agent.metadata.DBMetaDataReader;
import org.knime.database.agent.metadata.DBMetadataProvider;
import org.knime.database.agent.reader.DBReader;
import org.knime.database.agent.structuremanipulator.DBStructureManipulator;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.connection.DBConnectionManager;
import org.knime.database.connection.DBConnectionProperties;
import org.knime.database.connection.JdbcProperties;
import org.knime.database.connection.impl.DefaultDBConnectionManager;
import org.knime.database.connection.transaction.TransactionHandler;
import org.knime.database.connection.transaction.impl.DefaultTransactionHandler;
import org.knime.database.datatype.converter.registry.DBTypeConverterRegistry;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBSQLDialectParameters;
import org.knime.database.driver.DBDriverDefinition;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.driver.impl.DefaultDBDriverRegistry;
import org.knime.database.function.aggregation.DBAggregationFunctionSet;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.session.DBSession;
import org.knime.database.session.DBSessionID;
import org.knime.database.session.DBSessionInformation;

/**
 * Default {@link DBSession} implementation that brings together all required modules of a {@link DBSession}.
 *
 * @see DBSessionFactory to create a new {@link DBSession}
 * @author Tobias Koetter, KNIME
 */
public class DefaultDBSession implements CloseableDBSession {

    private final DBSessionInformation m_sessionInfo;

    private final DBConnectionManager m_connectionManager;

    private final DBAgent m_dbAgent;

    /**
     * @param sessionInfo {@link DBSessionInformation}
     */
    DefaultDBSession(final DBSessionInformation sessionInfo) {
        Objects.requireNonNull(sessionInfo, "sessionInfo");
        m_sessionInfo = sessionInfo;

        final DBDriverWrapper driverWrapper =
            DefaultDBDriverRegistry.getInstance().getDriver(m_sessionInfo.getDriverDefinition());

        m_connectionManager = new DefaultDBConnectionManager(m_sessionInfo.getConnectionParameter(),
            m_sessionInfo.getKNIMEDBProperties(), m_sessionInfo.getJDBCProperties(), driverWrapper);

        final TransactionHandler transactionHandler = new DefaultTransactionHandler();

        final DBAgentParameters agentParameters = new DBAgentParameters(sessionInfo.getAttributeValues(),
            m_connectionManager, sessionInfo.getDialectName(), sessionInfo.getKNIMEDBProperties(), transactionHandler);

        final DBAgentFactory providerFactory =
            DBAgentRegistry.getInstance().getProvider(sessionInfo.getDBType(), sessionInfo.getDBVersion());
        m_dbAgent = providerFactory.createAgent(agentParameters);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Version getSupportedDBVersion() {
        return m_sessionInfo.getDBVersion();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBMetaDataReader getDBMetaDataReader() {
        return m_dbAgent.getDBMetaDataReader();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBMetadataProvider getDBMetadataProvider() {
        return m_dbAgent.getDBMetadataProvider();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBReader getDBReader() {
        return m_dbAgent.getDBReader();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBStructureManipulator getDBStructureManipulator() {
        return m_dbAgent.getDBStructureManipulator();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBWriter getDBWriter() {
        return m_dbAgent.getDBWriter();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBSQLDialect getDialect() {
        return m_dbAgent.getDialect();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBSQLDialectParameters getDialectParameters() {
        return m_dbAgent.getDialectParameters();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getDialectName() {
        return m_sessionInfo.getDialectName();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBTypeConverterRegistry getTypeConverterRegistry() {
        return m_dbAgent.getTypeConverterRegistry();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBAggregationFunctionSet getAggregationFunctions() {
        return m_dbAgent.getAggregationFunctions();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBSessionID getID() {
        return m_sessionInfo.getID();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBType getDBType() {
        return m_sessionInfo.getDBType();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Version getDBVersion() {
        return m_dbAgent.getSupportedDBVersion();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBDriverDefinition getDriverDefinition() {
        return m_sessionInfo.getDriverDefinition();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBConnectionProperties getConnectionParameter() {
        return m_sessionInfo.getConnectionParameter();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public KNIMEDBProperties getKNIMEDBProperties() {
        return m_sessionInfo.getKNIMEDBProperties();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public JdbcProperties getJDBCProperties() {
        return m_sessionInfo.getJDBCProperties();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Connection getConnection() throws SQLException {
        return m_connectionManager.getConnection();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, ? extends Serializable> getAttributeValues() {
        return m_sessionInfo.getAttributeValues();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void close() throws Exception {
        m_connectionManager.close();
    }

    /**
     * {@inheritDoc}
     *
     * @throws IllegalStateException
     */
    @Override
    public void validate() throws IllegalStateException {
        final String validationQuery = m_sessionInfo.getKNIMEDBProperties().getValidateConnectionQuery().getQuery();
        try (Connection connection = getConnection();
                Statement statement = connection.createStatement();
                ResultSet rs = statement.executeQuery(validationQuery)) {
            rs.next();
        } catch (Exception e) {
            throw new IllegalStateException(String.format("DB Session %s is invalid. %s", getID(), e.getMessage()), e);
        }
    }

}
