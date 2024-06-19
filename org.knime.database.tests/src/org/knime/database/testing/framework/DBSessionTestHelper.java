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

package org.knime.database.testing.framework;

import static java.lang.Boolean.TRUE;
import static java.util.Collections.emptyList;
import static java.util.Collections.emptyMap;
import static java.util.Collections.unmodifiableMap;

import java.io.Serializable;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication.AuthenticationType;
import org.knime.core.node.workflow.FlowVariable;
import org.knime.core.node.workflow.ICredentials;
import org.knime.core.node.workflow.VariableType;
import org.knime.database.DBType;
import org.knime.database.VariableContext;
import org.knime.database.attribute.Attribute;
import org.knime.database.connection.DBConnectionController;
import org.knime.database.connection.DBConnectionManagerAttributes;
import org.knime.database.connection.UserDBConnectionController;
import org.knime.database.driver.DBDriverDefinition;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.session.DBSessionCache;
import org.knime.database.session.DBSessionID;
import org.knime.database.session.DBSessionInformation;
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
            return emptyList();
        }

        @Override
        @Deprecated
        public Map<String, FlowVariable> getInputFlowVariables() {
            return emptyMap();
        }

        @Override
        public Map<String, FlowVariable> getInputFlowVariables(final VariableType<?>[] types) {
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

    private static final Map<String, Serializable> SESSION_ATTRIBUTES;
    static {
        final Map<String, Serializable> sessionAttributes = new HashMap<>();
        sessionAttributes.put(DBConnectionManagerAttributes.ATTRIBUTE_JDBC_LOGGER_ENABLED.getId(), TRUE);
        sessionAttributes.put(DBConnectionManagerAttributes.ATTRIBUTE_JDBC_LOGGER_LOG_ERRORS.getId(), TRUE);
        SESSION_ATTRIBUTES = unmodifiableMap(sessionAttributes);
    }

    /**
     * Creates an initial {@linkplain Map mapping} of {@linkplain Attribute attribute} values to be used in tests.
     *
     * @return a {@link Map} object.
     */
    public static Map<String, Serializable> createAttributeValues() {
        return new HashMap<>(SESSION_ATTRIBUTES);
    }

    private DBSessionTestHelper() {
        throw new UnsupportedOperationException();
    }

    /**
     * Creates a closable database session.
     *
     * @param database the {@link Database} object
     * @param monitor the {@link ExecutionMonitor} object
     * @return the {@link CloseableDBSession} object
     * @throws Exception if cannot create a database session object
     */
    public static CloseableDBSession createDBSession(final Database<?> database, final ExecutionMonitor monitor)
        throws Exception {
        return createDBSession(database, SESSION_ATTRIBUTES, monitor);
    }

    /**
     * Creates a closable database session with the given attributes.
     *
     * @param database the {@link Database} object
     * @param attributeValues the {@linkplain Map mapping} of {@linkplain Attribute attribute} values.
     * @param monitor the {@link ExecutionMonitor} object
     * @return the {@link CloseableDBSession} object
     * @throws Exception if cannot create a database session object
     * @see #createAttributeValues()
     */
    public static CloseableDBSession createDBSession(final Database<?> database,
        final Map<String, ? extends Serializable> attributeValues, final ExecutionMonitor monitor) throws Exception {

        final DBType type = database.getType();

        final String dialect = database.getDialect();

        final DBDriverWrapper driver = database.getDriver();

        final DBDriverDefinition driverDefinition = driver.getDriverDefinition();

        final DBConnectionController connectionController = new UserDBConnectionController(database.getUrl(),
            AuthenticationType.USER_PWD, database.getUser(), database.getPassword(), null, null);

        final DBSessionInformation sessionInfo = new DefaultDBSessionInformation(type, dialect,
            createSessionID(database, attributeValues), driverDefinition, connectionController, attributeValues);

        final CloseableDBSession session = (CloseableDBSession)Mockito
            .spy(DBSessionCache.getInstance().getOrCreate(sessionInfo, EMPTY_VARIABLE_CONTEXT, monitor));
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
