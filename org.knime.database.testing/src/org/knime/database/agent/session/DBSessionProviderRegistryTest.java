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

import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Collection;

import org.hamcrest.Matchers;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.knime.core.util.Version;
import org.knime.database.api.DBType;
import org.knime.database.api.agent.KNIMEDBProperties;
import org.knime.database.api.agent.connection.ConnectionProvider;
import org.knime.database.api.agent.session.DBSessionParameters;
import org.knime.database.api.agent.session.DBSessionProviderFactory;
import org.knime.database.api.agent.transaction.TransactionHandler;
import org.knime.database.testing.framework.AbstractTest;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

public class DBSessionProviderRegistryTest extends AbstractTest {

    private static final DBType UNKNOWN_DB_TYPE = new DBType("UNKNOWN");

    @Rule
    public MockitoRule m_mockitoRule = MockitoJUnit.rule();

    @InjectMocks
    private DBSessionParameters m_sessionProviderParameters;

    @Mock
    private ConnectionProvider m_connectionProvider;

    @Mock
    private KNIMEDBProperties m_knimedbProperties;

    @Mock
    private TransactionHandler m_transactionHandler;

    private DBSessionProviderRegistry m_registry;

    @Before
    public void setUp() {
        m_registry = new DBSessionProviderRegistry();
    }

    @Test
    public void canRegisterExtensions() {
        // given
        final DBSessionProviderRegistry registry = DBSessionProviderRegistry.getInstance();

        // when
        final Collection<DBType> dbTypes = registry.getRegisteredDBTypes();

        // then
        assertFalse(dbTypes.isEmpty());
        for (final DBType dbType : dbTypes) {
            final Collection<DBSessionProviderFactory> providerFactories = registry.getProviders(dbType);
            assertNotNull(providerFactories);
            assertFalse(providerFactories.isEmpty());
            assertNotNull(registry.getDefaultProvider(dbType));
        }
    }

    @Test
    public void canAddProvider() {
        // given
        final DBSessionProviderFactory providerFactory = mock(DBSessionProviderFactory.class);
        final Version version = new Version(1, 0, 0);
        when(providerFactory.getDBType()).thenReturn(DBType.H2);
        when(providerFactory.getSupportedDBVersion()).thenReturn(version);

        // when
        m_registry.addProvider(providerFactory);

        // then
        final Collection<DBSessionProviderFactory> providerFactories = m_registry.getProviders(DBType.H2);
        assertThat(providerFactories, Matchers.contains(providerFactory));
    }

    @Test
    public void canAddProvidersInOrderWithSameDBTypeAndDiferentVersions() {
        // given
        final DBSessionProviderFactory providerFactory1 = mock(DBSessionProviderFactory.class);
        final Version version1 = new Version(1, 0, 0);
        when(providerFactory1.getDBType()).thenReturn(DBType.H2);
        when(providerFactory1.getSupportedDBVersion()).thenReturn(version1);

        final DBSessionProviderFactory providerFactory2 = mock(DBSessionProviderFactory.class);
        final Version version2 = new Version(2, 0, 0);
        when(providerFactory2.getDBType()).thenReturn(DBType.H2);
        when(providerFactory2.getSupportedDBVersion()).thenReturn(version2);

        final DBSessionProviderFactory providerFactory3 = mock(DBSessionProviderFactory.class);
        final Version version3 = new Version(1, 5, 0);
        when(providerFactory3.getDBType()).thenReturn(DBType.H2);
        when(providerFactory3.getSupportedDBVersion()).thenReturn(version3);

        // when
        m_registry.addProvider(providerFactory1);
        m_registry.addProvider(providerFactory2);
        m_registry.addProvider(providerFactory3);

        // then
        final Collection<DBSessionProviderFactory> sessionProviders = m_registry.getProviders(DBType.H2);
        assertThat(sessionProviders, Matchers.contains(providerFactory1, providerFactory3, providerFactory2));
    }

    @Test
    public void whenCallProviderFactoriesWithNotExistingDBType_thenReturnEmptyCollections() {
        // when
        final Collection<DBSessionProviderFactory> providerFactories = m_registry.getProviders(UNKNOWN_DB_TYPE);

        // then
        assertThat(providerFactories, empty());
    }

    @Test
    public void shouldReturnDefaultProvider_whenDBTypeIsNotExists() {
        // when
        final DBSessionProviderFactory providerFactorie = m_registry.getProvider(UNKNOWN_DB_TYPE, new Version(1, 2, 3));

        // then
        assertThat(providerFactorie, notNullValue());
        assertThat(providerFactorie.getDBType(), Matchers.equalTo(DBType.DEFAULT));
    }

}
