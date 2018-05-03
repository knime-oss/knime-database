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

import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThat;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.hamcrest.Matchers;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.knime.database.DBType;
import org.knime.database.agent.DBAgentFactory;
import org.knime.database.agent.DBAgentRegistry;
import org.knime.database.agent.reader.DBReader;
import org.knime.database.agent.reader.impl.DefaultDBReader;
import org.knime.database.testing.framework.AbstractTest;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

@SuppressWarnings("javadoc")
public class DBAgentRegistryTest extends AbstractTest {

    private interface NotAnAgentInterface {
        // Only for testing.
    }

    private static final DBType UNKNOWN_DB_TYPE = new DBType("UNKNOWN");

    @Rule
    public MockitoRule m_mockitoRule = MockitoJUnit.rule();

    @Test
    public void canRegisterExtensions() {
        // when
        final DBAgentRegistry registry = DBAgentRegistry.getInstance();

        // then
        final Collection<DBType> dbTypes = registry.getRegisteredDBTypes();
        assertFalse(dbTypes.isEmpty());
        for (final DBType dbType : dbTypes) {
            final Map<Class<?>, DBAgentFactory> agentFactories = registry.getFactories(dbType);
            assertNotNull(agentFactories);
            assertFalse(agentFactories.isEmpty());
            assertNotNull(registry.getDefaultFactory(DBReader.class));
        }
    }

    @Test
    @SuppressWarnings("boxing")
    public void canRetrieveRegisteredDBTypes() {
        // when
        final DBAgentRegistry registry = DBAgentRegistry.getInstance();
        final Collection<DBType> dbTypes = registry.getRegisteredDBTypes();

        // then
        Assert.assertThat(dbTypes, notNullValue());
        Assert.assertThat(dbTypes.size(), greaterThan(1));
        final Set<String> types = dbTypes.stream().map(DBType::getName).collect(Collectors.toSet());
        Assert.assertThat(types, hasItems("mysql", "oracle", "sqlite"));
    }

    @Test
    public void canRetrieveRegisteredDBTypeByName() {
        // when
        final DBAgentRegistry registry = DBAgentRegistry.getInstance();
        final Optional<DBType> dbType = registry.getRegisteredDBType("postgres");

        // then
        Assert.assertThat(dbType, notNullValue());
        Assert.assertTrue(dbType.isPresent());
        Assert.assertThat(dbType.get().getName(), Matchers.equalTo("postgres"));
    }

    @Test
    public void shouldReturnDefaultCollection_whenRequestingAgentFactoriesForNonExistingDBType() {
        // when
        final DBAgentRegistry registry = DBAgentRegistry.getInstance();
        final Map<Class<?>, DBAgentFactory> agentFactories = registry.getFactories(UNKNOWN_DB_TYPE);

        // then
        assertNotNull(agentFactories);
        assertFalse(agentFactories.isEmpty());
    }

    @Test
    public void shouldReturnDefault_whenRequestingAgentFactoryForNonExistingDBType() {
        // when
        final DBAgentRegistry registry = DBAgentRegistry.getInstance();
        final DBAgentFactory factory = registry.getFactory(UNKNOWN_DB_TYPE, DBReader.class);

        // then
        assertThat(factory, notNullValue());
        assertThat(factory, is(registry.getDefaultFactory(DBReader.class)));
    }

    @Test
    public void shouldReturnNull_whenRequestingClass() {
        // given
        final DBAgentRegistry registry = DBAgentRegistry.getInstance();
        final Optional<DBType> dbType = registry.getRegisteredDBType("postgres");
        Assert.assertTrue(dbType.isPresent());

        // when
        final DBAgentFactory factory = registry.getFactory(dbType.get(), DefaultDBReader.class);

        // then
        assertThat(factory, nullValue());
    }

    @Test
    public void shouldReturnNull_whenRequestingUnknownInterface() {
        // given
        final DBAgentRegistry registry = DBAgentRegistry.getInstance();
        final Optional<DBType> dbType = registry.getRegisteredDBType("postgres");
        Assert.assertTrue(dbType.isPresent());

        // when
        final DBAgentFactory factory = registry.getFactory(dbType.get(), NotAnAgentInterface.class);

        // then
        assertThat(factory, nullValue());
    }
}
