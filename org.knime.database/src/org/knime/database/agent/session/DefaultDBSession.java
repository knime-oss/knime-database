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
 *   Oct 9, 2017 (Tobias): created
 */
package org.knime.database.agent.session;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;

import org.knime.core.util.Version;
import org.knime.database.agent.connection.DefaultDBConnectionManager;
import org.knime.database.agent.driver.DefaultDriverRegistry;
import org.knime.database.agent.transaction.DefaultTransactionHandler;
import org.knime.database.api.DBDialect;
import org.knime.database.api.DBType;
import org.knime.database.api.agent.KNIMEDBProperties;
import org.knime.database.api.agent.connection.DBConnectionManager;
import org.knime.database.api.agent.connection.DBConnectionProperties;
import org.knime.database.api.agent.connection.JdbcProperties;
import org.knime.database.api.agent.driver.DBDriverWrapper;
import org.knime.database.api.agent.driver.DriverDefinition;
import org.knime.database.api.agent.session.CloseableDBSession;
import org.knime.database.api.agent.session.DBSession;
import org.knime.database.api.agent.session.DBSessionID;
import org.knime.database.api.agent.session.DBSessionInformation;
import org.knime.database.api.agent.session.DBSessionParameters;
import org.knime.database.api.agent.session.DBSessionProvider;
import org.knime.database.api.agent.session.DBSessionProviderFactory;
import org.knime.database.api.agent.transaction.TransactionHandler;
import org.knime.database.api.aggregation.DBAggregationFunctionRegistry;
import org.knime.database.api.metadata.DBMetaDataReader;
import org.knime.database.api.metadata.DBMetadataProvider;
import org.knime.database.api.reader.DBReader;
import org.knime.database.api.statement.DBStatementGenerator;
import org.knime.database.api.statement.DBStatementManipulator;
import org.knime.database.api.structure.DBStructureManipulator;
import org.knime.database.api.writer.DBWriter;
import org.knime.database.types.registry.DBTypeConverterRegistry;

/**
 * Default {@link DBSession} implementation that brings together all required modules of a {@link DBSession}.
 *
 * @see DBSessionFactory to create a new {@link DBSession}
 * @author Tobias Koetter, KNIME
 */
public class DefaultDBSession implements CloseableDBSession {

    private final DBSessionInformation m_sessionInfo;

    private final DBConnectionManager m_connectionManager;

    private final DBSessionProvider m_dbSessionProvider;

    /**
     * @param sessionInfo {@link DBSessionInformation}
     */
    DefaultDBSession(final DBSessionInformation sessionInfo) {
        Objects.requireNonNull("sessionInfo must not be null");
        m_sessionInfo = sessionInfo;

        final DBDriverWrapper driverWrapper =
            DefaultDriverRegistry.getInstance().getDriver(m_sessionInfo.getDriverDefinition());

        m_connectionManager = new DefaultDBConnectionManager(m_sessionInfo.getConnectionParameter(),
            m_sessionInfo.getKNIMEDBProperties(), m_sessionInfo.getJDBCProperties(), driverWrapper);

        final TransactionHandler transactionHandler = new DefaultTransactionHandler();

        final DBSessionParameters sessionProviderParameters =
            new DBSessionParameters(m_connectionManager, sessionInfo.getKNIMEDBProperties(), transactionHandler);

        final DBSessionProviderFactory providerFactory =
            DBSessionProviderRegistry.getInstance().getProvider(sessionInfo.getDBType(), sessionInfo.getDBVersion());
        m_dbSessionProvider = providerFactory.createSessionProvider(sessionProviderParameters);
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
        return m_dbSessionProvider.getDBMetaDataReader();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBMetadataProvider getDBMetadataProvider() {
        return m_dbSessionProvider.getDBMetadataProvider();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBReader getDBReader() {
        return m_dbSessionProvider.getDBReader();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBStructureManipulator getDBStructureManipulator() {
        return m_dbSessionProvider.getDBStructureManipulator();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBWriter getDBWriter() {
        return m_dbSessionProvider.getDBWriter();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBStatementManipulator getDBStatementManipulator() {
        return m_dbSessionProvider.getDBStatementManipulator();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBStatementGenerator getDBStatementGenerator() {
        return m_dbSessionProvider.getDBStatementGenerator();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBTypeConverterRegistry getTypeConverterRegistry() {
        return m_dbSessionProvider.getTypeConverterRegistry();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBAggregationFunctionRegistry getAggregationFunctionRegistry() {
        return m_dbSessionProvider.getAggregationFunctionRegistry();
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
    public DBDialect getDBDialect() {
        return m_sessionInfo.getDBDialect();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Version getDBVersion() {
        return m_dbSessionProvider.getSupportedDBVersion();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DriverDefinition getDriverDefinition() {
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
        try (final Connection connection = getConnection();
                final Statement statement = connection.createStatement();
                final ResultSet rs = statement.executeQuery(validationQuery)) {
            rs.next();
        } catch (Exception e) {
            throw new IllegalStateException(String.format("DB Session %s is invalid. %s", getID(), e.getMessage()), e);
        }
    }

}
