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
        assertThat(dbTypes, hasSize(10)); // Also checked in DBTypeRegistryTest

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
