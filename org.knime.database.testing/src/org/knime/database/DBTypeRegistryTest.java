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

package org.knime.database;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThat;
import static org.junit.Assert.assertTrue;

import java.util.Collection;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.database.testing.framework.AbstractTest;

@SuppressWarnings("javadoc")
public class DBTypeRegistryTest extends AbstractTest {
    
    
    @Rule
    public ExpectedException m_expectedException = ExpectedException.none();

    @Test
    public void canRegisterExtensions() {
        // when
        final Collection<DBType> dbTypes = DBTypeRegistry.getInstance().getRegisteredDBTypes();
        // then
        assertThat(dbTypes, hasSize(9));
        final Set<String> dbTypeIds = dbTypes.stream().map(DBType::getId).collect(Collectors.toSet());
        assertThat(dbTypeIds, containsInAnyOrder("default", "h2", "mssqlserver", "mysql", "postgres", "sqlite", "db2",
            "oracle", "msaccess"));
    }

    @Test
    public void canRetrieveRegisteredDBTypeById() {
        // when
        final Optional<DBType> dbType = DBTypeRegistry.getInstance().getRegisteredDBType("postgres");
        // then
        assertThat(dbType, is(notNullValue()));
        assertTrue(dbType.isPresent());
        assertThat(dbType.get().getId(), is(equalTo("postgres")));
        assertThat(dbType.get().getName(), is(equalTo("PostgreSQL")));
    }

    @Test
    public void shouldReturnEmpty_whenAskedForRegisteredWithUnegisteredId() {
        // when
        final Optional<DBType> dbType = DBTypeRegistry.getInstance().getRegisteredDBType("Not a registered ID.");
        // then
        assertFalse(dbType.isPresent());
    }

    @Test
    public void shouldReturnNonEmpty_whenAskedForRegisteredOrUnregisteredWithRegisteredId() {
        // when
        final DBType dbType = DBTypeRegistry.getInstance().getRegisteredOrUnregisteredDBType("postgres");
        // then
        assertThat(dbType, is(notNullValue()));
        assertThat(dbType.getId(), is(equalTo("postgres")));
        assertThat(dbType.getName(), is(equalTo("PostgreSQL")));
        assertTrue(dbType == DBTypeRegistry.getInstance().getRegisteredDBType("postgres").get());
    }

    @Test
    public void shouldReturnNonEmpty_whenAskedForRegisteredOrUnregisteredWithUnregisteredId() {
        // when
        final DBType dbType = DBTypeRegistry.getInstance().getRegisteredOrUnregisteredDBType("Not a registered ID.");
        // then
        assertThat(dbType, is(notNullValue()));
        assertThat(dbType.getId(), is(equalTo("Not a registered ID.")));
        assertThat(dbType.getName(), is(equalTo("Not a registered ID.")));
        assertThat(dbType.getDescription(), is(nullValue()));
    }

    @Test
    public void shouldReturnNonEmpty_whenAskedForUnregisteredWithUnregisteredId() {
        // when
        final DBType dbType = DBTypeRegistry.getInstance().getUnregisteredDBType("Not a registered ID.");
        // then
        assertThat(dbType, is(notNullValue()));
        assertThat(dbType.getId(), is(equalTo("Not a registered ID.")));
        assertThat(dbType.getName(), is(equalTo("Not a registered ID.")));
        assertThat(dbType.getDescription(), is(nullValue()));
    }

    @Test
    public void shouldThrowException_whenAskedForUnregisteredWithRegisteredId() {
        m_expectedException.expect(IllegalArgumentException.class);
        m_expectedException.expectMessage(is(
            "id has already been registered. Use getRegisteredDBType to acquire the corresponding DBType object: postgres"));
        // when
        DBTypeRegistry.getInstance().getUnregisteredDBType("postgres");
    }
}
