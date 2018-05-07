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

package org.knime.database.agent;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThat;
import static org.junit.Assert.assertTrue;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;

import org.junit.Rule;
import org.junit.Test;
import org.knime.database.DBType;
import org.knime.database.DBTypeRegistry;
import org.knime.database.TestResources;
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

    @Rule
    public MockitoRule m_mockitoRule = MockitoJUnit.rule();

    @Test
    public void canRegisterExtensions() {
        // given
        final Collection<DBType> dbTypes = DBTypeRegistry.getInstance().getRegisteredDBTypes();
        assertThat(dbTypes, hasSize(8)); // Also checked in DBTypeRegistryTest

        // when
        final DBAgentRegistry registry = DBAgentRegistry.getInstance();

        // then
        assertFalse(dbTypes.isEmpty());
        assertNotNull(registry.getDefaultFactory(DBReader.class));
        for (final DBType dbType : dbTypes) {
            final Map<Class<?>, DBAgentFactory> agentFactories = registry.getFactories(dbType);
            assertNotNull(agentFactories);
            assertFalse(agentFactories.isEmpty());
            final DBAgentFactory readerFactory = agentFactories.get(DBReader.class);
            assertNotNull(readerFactory);
            assertThat(registry.getFactory(dbType, DBReader.class), is(readerFactory));
        }
    }

    @Test
    public void shouldReturnDefaultCollection_whenRequestingAgentFactoriesForNonExistingDBType() {
        // when
        final DBAgentRegistry registry = DBAgentRegistry.getInstance();
        final Map<Class<?>, DBAgentFactory> agentFactories = registry.getFactories(TestResources.DATABASE_TYPE_UNKNOWN);

        // then
        assertNotNull(agentFactories);
        assertFalse(agentFactories.isEmpty());
    }

    @Test
    public void shouldReturnDefault_whenRequestingAgentFactoryForNonExistingDBType() {
        // when
        final DBAgentRegistry registry = DBAgentRegistry.getInstance();
        final DBAgentFactory factory = registry.getFactory(TestResources.DATABASE_TYPE_UNKNOWN, DBReader.class);

        // then
        assertThat(factory, notNullValue());
        assertThat(factory, is(registry.getDefaultFactory(DBReader.class)));
    }

    @Test
    public void shouldReturnNull_whenRequestingClass() {
        // given
        final DBAgentRegistry registry = DBAgentRegistry.getInstance();
        final Optional<DBType> dbType = DBTypeRegistry.getInstance().getRegisteredDBType("postgres");
        assertTrue(dbType.isPresent());

        // when
        final DBAgentFactory factory = registry.getFactory(dbType.get(), DefaultDBReader.class);

        // then
        assertThat(factory, nullValue());
    }

    @Test
    public void shouldReturnNull_whenRequestingUnknownInterface() {
        // given
        final DBAgentRegistry registry = DBAgentRegistry.getInstance();
        final Optional<DBType> dbType = DBTypeRegistry.getInstance().getRegisteredDBType("postgres");
        assertTrue(dbType.isPresent());

        // when
        final DBAgentFactory factory = registry.getFactory(dbType.get(), NotAnAgentInterface.class);

        // then
        assertThat(factory, nullValue());
    }
}
