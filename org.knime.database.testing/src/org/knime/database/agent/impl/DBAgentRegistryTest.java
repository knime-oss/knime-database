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

import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Collection;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.hamcrest.Matchers;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.knime.core.util.Version;
import org.knime.database.DBType;
import org.knime.database.agent.DBAgentFactory;
import org.knime.database.testing.framework.AbstractTest;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

@SuppressWarnings("javadoc")
public class DBAgentRegistryTest extends AbstractTest {

    private static final DBType UNKNOWN_DB_TYPE = new DBType("UNKNOWN");

    @Rule
    public MockitoRule m_mockitoRule = MockitoJUnit.rule();

    private final DBAgentRegistry m_registry = DBAgentRegistry.getInstance();

    @Test
    public void canRegisterExtensions() {
        // when
        final DBAgentRegistry registry = DBAgentRegistry.getInstance();

        // then
        final Collection<DBType> dbTypes = registry.getRegisteredDBTypes();
        assertFalse(dbTypes.isEmpty());
        for (final DBType dbType : dbTypes) {
            final Collection<DBAgentFactory> agentFactories = registry.getProviders(dbType);
            assertNotNull(agentFactories);
            assertFalse(agentFactories.isEmpty());
            assertNotNull(registry.getDefaultProvider(dbType));
        }
    }

    @Test
    @SuppressWarnings("boxing")
    public void canRetrieveRegisteredDBTypes() {
        // when
        final Collection<DBType> dbTypes = m_registry.getRegisteredDBTypes();

        // then
        Assert.assertThat(dbTypes, notNullValue());
        Assert.assertThat(dbTypes.size(), greaterThan(1));
        final Set<String> types = dbTypes.stream().map(DBType::getName).collect(Collectors.toSet());
        Assert.assertThat(types, hasItems("h2", "sqlite"));
    }

    @Test
    public void canRetrieveRegisteredDBTypeByName() {
        // when
        final Optional<DBType> dbType = m_registry.getRegisteredDBType("h2");

        // then
        Assert.assertThat(dbType, notNullValue());
        Assert.assertThat(dbType.get(), notNullValue());
        Assert.assertThat(dbType.get().getName(), Matchers.equalTo("h2"));
    }

    @Test
    public void canRegisterNewAgentFactory() {
        // given
        final DBAgentFactory agentFactory = mock(DBAgentFactory.class);
        final DBType dbType = new DBType("new_db_type");
        when(agentFactory.getDBType()).thenReturn(dbType);
        final Version version = new Version(1, 0, 0);
        when(agentFactory.getSupportedDBVersion()).thenReturn(version);

        // when
        m_registry.registerFactory(agentFactory);

        // then
        final Collection<DBAgentFactory> agentFactories = m_registry.getProviders(dbType);
        assertThat(agentFactories, Matchers.contains(agentFactory));
    }

    @Test
    public void canRegisterAgentFactoriesInOrder_withSameDBTypeAndDifferentVersions() {
        // given
        final DBType dbType = new DBType("reg_in_order");
        final DBAgentFactory agentFactory1 = mock(DBAgentFactory.class);
        final Version version1 = new Version(1, 0, 0);
        when(agentFactory1.getDBType()).thenReturn(dbType);
        when(agentFactory1.getSupportedDBVersion()).thenReturn(version1);

        final DBAgentFactory agentFactory2 = mock(DBAgentFactory.class);
        final Version version2 = new Version(2, 0, 0);
        when(agentFactory2.getDBType()).thenReturn(dbType);
        when(agentFactory2.getSupportedDBVersion()).thenReturn(version2);

        final DBAgentFactory agentFactory3 = mock(DBAgentFactory.class);
        final Version version3 = new Version(1, 5, 0);
        when(agentFactory3.getDBType()).thenReturn(dbType);
        when(agentFactory3.getSupportedDBVersion()).thenReturn(version3);

        // when
        m_registry.registerFactory(agentFactory1);
        m_registry.registerFactory(agentFactory2);
        m_registry.registerFactory(agentFactory3);

        // then
        final Collection<DBAgentFactory> agentFactories = m_registry.getProviders(dbType);
        assertThat(agentFactories, Matchers.contains(agentFactory1, agentFactory3, agentFactory2));
    }

    @Test
    public void shouldReturnEmptyCollection_whenSearcAgentFactoriesForNonExistingDBType() {
        // when
        final Collection<DBAgentFactory> agentFactories = m_registry.getProviders(UNKNOWN_DB_TYPE);

        // then
        assertThat(agentFactories, empty());
    }

    @Test
    public void shouldReturnDefault_whenSearcAgentFactoryForNonExistingDBType() {
        // when
        final DBAgentFactory providerFactorie = m_registry.getProvider(UNKNOWN_DB_TYPE, new Version(1, 2, 3));

        // then
        assertThat(providerFactorie, notNullValue());
        assertThat(providerFactorie.getDBType(), Matchers.equalTo(DBType.DEFAULT));
    }

}
