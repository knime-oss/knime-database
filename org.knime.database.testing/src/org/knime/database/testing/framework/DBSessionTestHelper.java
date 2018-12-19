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

package org.knime.database.testing.framework;

import static java.lang.Boolean.TRUE;

import java.io.Serializable;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import org.knime.core.node.workflow.FlowVariable;
import org.knime.core.node.workflow.ICredentials;
import org.knime.database.DBType;
import org.knime.database.VariableContext;
import org.knime.database.attribute.Attribute;
import org.knime.database.connection.DBConnectionParameters;
import org.knime.database.connection.impl.DBConnectionManagerAttributes;
import org.knime.database.driver.DBDriverDefinition;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.session.DBSessionID;
import org.knime.database.session.DBSessionInformation;
import org.knime.database.session.impl.DBSessionCache;
import org.knime.database.session.impl.DefaultDBSessionInformation;
import org.mockito.Mockito;

/**
 * Helper class to create a database session object for an integration testing needs.
 *
 * @author Viktor Buria
 */
public final class DBSessionTestHelper {

    /**
     * Empty variable context implementation to be used in tests.
     */
    public static final VariableContext EMPTY_VARIABLE_CONTEXT = new VariableContext() {

        @Override
        public ICredentials getCredentials(final String id) {
            throw new IllegalArgumentException("No credentials. Requested ID: " + id);
        }

        @Override
        public Collection<String> getCredentialsIds() {
            return Collections.emptyList();
        }

        @Override
        public Map<String, FlowVariable> getInputFlowVariables() {
            return Collections.emptyMap();
        }

    };

    private static class TestDBSessionID extends DBSessionID {
        private final Map<String, ? extends Serializable> m_attributeValues;

        TestDBSessionID(final String sessionId, final Map<String, ? extends Serializable> attributeValues) {
            super(sessionId);
            m_attributeValues = Objects.requireNonNull(attributeValues, "attributeValues");
        }

        @Override
        public boolean equals(final Object obj) {
            if (obj == this) {
                return true;
            }
            if (obj == null || obj.getClass() != getClass()) {
                return false;
            }
            final TestDBSessionID other = (TestDBSessionID)obj;
            return Objects.deepEquals(new Object[]{getID(), m_attributeValues},
                new Object[]{other.getID(), other.m_attributeValues});
        }

        @Override
        public int hashCode() {
            return Objects.hash(getID(), m_attributeValues);
        }
    }

    private static final Map<String, Serializable> SESSION_ATTRIBUTES = new HashMap<>();
    static {
        SESSION_ATTRIBUTES.put(DBConnectionManagerAttributes.ATTRIBUTE_JDBC_LOGGER_ENABLED.getId(), TRUE);
        SESSION_ATTRIBUTES.put(DBConnectionManagerAttributes.ATTRIBUTE_JDBC_LOGGER_LOG_ERRORS.getId(), TRUE);
    }

    private static final DBSessionCache SESSION_CACHE = DBSessionCache.getInstance();

    private DBSessionTestHelper() {
        throw new UnsupportedOperationException();
    }

    /**
     * Creates a closable database session.
     * 
     * @param database the {@link Database} object
     * @return the {@link CloseableDBSession} object
     * @throws Exception if cannot create a database session object
     */
    public static CloseableDBSession createDBSession(final Database<?> database) throws Exception {
        return createDBSession(database, SESSION_ATTRIBUTES);
    }

    /**
     * Creates a closable database session with the given attributes.
     * 
     * @param database the {@link Database} object
     * @param attributeValues the {@linkplain Map mapping} of {@linkplain Attribute attribute} values.
     * @return the {@link CloseableDBSession} object
     * @throws Exception if cannot create a database session object
     */
    public static CloseableDBSession createDBSession(final Database<?> database,
        final Map<String, ? extends Serializable> attributeValues) throws Exception {

        final DBType type = database.getType();

        final String dialect = database.getDialect();

        final DBDriverWrapper driver = database.getDriver();

        final DBDriverDefinition driverDefinition = driver.getDriverDefinition();

        final DBConnectionParameters connectionParameters =
            new DBConnectionParameters(database.getUrl(), database.getUser(), database.getPassword());

        final DBSessionInformation sessionInfo = new DefaultDBSessionInformation(type, dialect,
            createSessionID(database, attributeValues), driverDefinition, connectionParameters, attributeValues);

        final CloseableDBSession session =
            (CloseableDBSession)Mockito.spy(SESSION_CACHE.getOrCreate(sessionInfo, EMPTY_VARIABLE_CONTEXT));
        Mockito.doNothing().when(session).close();

        return session;
    }

    private static String createSessionID(final Database<?> database) {
        return database.getId() + database.getUrl() + database.getUser();
    }

    private static DBSessionID createSessionID(final Database<?> database,
        final Map<String, ? extends Serializable> attributeValues) {
        return new TestDBSessionID(createSessionID(database), attributeValues);
    }

}
