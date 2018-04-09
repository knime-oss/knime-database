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

package org.knime.database.driver;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThat;
import static org.mockito.Mockito.when;

import java.sql.Driver;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.core.util.Version;
import org.knime.database.DBType;
import org.knime.database.connection.impl.DBConnectionManager;
import org.knime.database.driver.DBDriverDefinition.Origin;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

@SuppressWarnings("javadoc")
public class DBDriverRegistryTest {
    private static final DBType DATABASE_TYPE_1 = new DBType("DBTYPE_1");

    private static final DBType DATABASE_TYPE_2 = new DBType("DBTYPE_2");

    private static final URLTemplates EMPTY_URL_TEMPLATES = new URLTemplates();

    private static Map<DBDriverDefinition, DBDriverWrapper> createDriverMap(final DBDriverWrapper... wrappers) {
        final int size = Objects.requireNonNull(wrappers, "wrappers").length;
        switch (size) {
            case 0:
                return Collections.emptyMap();
            case 1:
                final DBDriverWrapper onlyWrapper = wrappers[0];
                return Collections.singletonMap(onlyWrapper.getDriverDefinition(), onlyWrapper);
            default:
                final Map<DBDriverDefinition, DBDriverWrapper> map = new HashMap<>(size);
                for (final DBDriverWrapper wrapper : wrappers) {
                    map.put(wrapper.getDriverDefinition(), wrapper);
                }
                return map;
        }
    }

    @Rule
    public MockitoRule m_mockitoRule = MockitoJUnit.rule();

    @Rule
    public ExpectedException m_expectedException = ExpectedException.none();

    @Mock
    private Driver m_dummyDriverMock;

    private DBDriverRegistry m_registry;

    @Before
    public void createIsolatedRegistry() {
        m_registry = DBDriverRegistry.getEmptyInstance();
    }

    @SuppressWarnings("boxing")
    @Test
    public void canReturnDriversByDBType() {
        // Given
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(1);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(1);
        final DBDriverWrapper wrapper = createDriverWrapper("DEFINITION_NAME_1", "DRIVER_CLASS_NAME_1", DATABASE_TYPE_1);
        m_registry.setUserDrivers(createDriverMap(wrapper));
        // When
        final List<DBDriverWrapper> drivers = m_registry.getDrivers(DATABASE_TYPE_1);
        // Then
        Assert.assertThat(drivers, is(notNullValue()));
        Assert.assertThat(drivers, hasSize(1));
        Assert.assertThat(drivers.get(0), is(equalTo(wrapper)));
    }

    @SuppressWarnings("boxing")
    @Test
    public void canReturnAllDriversForDefaultDBType() {
        // Given
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(1);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(1);
        final DBDriverWrapper wrapper1 = createDriverWrapper("DEFINITION_NAME_1", "DRIVER_CLASS_NAME_1", DATABASE_TYPE_1);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(2);
        final DBDriverWrapper wrapper2 = createDriverWrapper("DEFINITION_NAME_2", "DRIVER_CLASS_NAME_2", DATABASE_TYPE_2);
        m_registry.setUserDrivers(createDriverMap(wrapper1, wrapper2));
        // When
        final List<DBDriverWrapper> drivers = m_registry.getDrivers(DBType.DEFAULT);
        // Then
        Assert.assertThat(drivers, is(notNullValue()));
        Assert.assertThat(drivers, hasSize(2));
        Assert.assertThat(drivers, contains(wrapper1, wrapper2));
    }

    @SuppressWarnings("boxing")
    @Test
    public void addValidDRiverWrapper() {
        // Given
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(1);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(1);
        final DBDriverWrapper wrapper1 = createDriverWrapper("DEFINITION_NAME_1", "DRIVER_CLASS_NAME_1", DATABASE_TYPE_1);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(2);
        final DBDriverWrapper wrapper12 = createDriverWrapper("DEFINITION_NAME_1_2", "DRIVER_CLASS_NAME_1_2", DATABASE_TYPE_1);
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(2);
        final DBDriverWrapper wrapper2 = createDriverWrapper("DEFINITION_NAME_2", "DRIVER_CLASS_NAME_2", DATABASE_TYPE_2);
        // When
        m_registry.setUserDrivers(createDriverMap(wrapper1, wrapper12, wrapper2));
        // Then
        final List<DBDriverWrapper> drivers = m_registry.getDrivers(DATABASE_TYPE_1);
        assertThat(drivers.size(), is(2));
        assertThat(drivers.get(0).getDriverDefinition().getVersion(), is(new Version(1, 1, 0)));
        assertThat(drivers.get(1).getDriverDefinition().getVersion(), is(new Version(1, 2, 0)));
    }

    @SuppressWarnings("boxing")
    @Test
    public void fetchHighestDriverVersionForDbType() {
        // Given
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(1);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(1);
        final DBDriverWrapper wrapper1 = createDriverWrapper("DEFINITION_NAME_1", "DRIVER_CLASS_NAME_1", DATABASE_TYPE_1);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(2);
        final DBDriverWrapper wrapper12 = createDriverWrapper("DEFINITION_NAME_1_2", "DRIVER_CLASS_NAME_1_2", DATABASE_TYPE_1);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(3);
        final DBDriverWrapper wrapper13 = createDriverWrapper("DEFINITION_NAME_1_3", "DRIVER_CLASS_NAME_1_3", DATABASE_TYPE_1);
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(2);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(2);
        final DBDriverWrapper wrapper2 = createDriverWrapper("DEFINITION_NAME_2", "DRIVER_CLASS_NAME_2", DATABASE_TYPE_2);
        m_registry.setUserDrivers(createDriverMap(wrapper1, wrapper12, wrapper13, wrapper2));
        // When
        final DBDriverWrapper latestDriver = m_registry.getLatestDriver(wrapper1.getDriverDefinition().getDBType());
        // Then
        assertThat(latestDriver, is(wrapper13));
    }

    @SuppressWarnings("boxing")
    @Test
    public void addInvalidDBDriverWrapper() {
        // Given
        m_expectedException.expect(IllegalArgumentException.class);
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(1);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(1);
        final DBDriverWrapper invalidWrapper = createDriverWrapper("", "DRIVER_CLASS_NAME_1", DATABASE_TYPE_1);
        // When
        m_registry.setUserDrivers(createDriverMap(invalidWrapper));
        // Then
        assertThat(m_registry.getDrivers(DATABASE_TYPE_1), is(empty()));
    }

    @SuppressWarnings("boxing")
    @Test
    public void sameDefinitionName() {
        // Given
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(1);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(1);
        final DBDriverWrapper wrapper1 = createDriverWrapper("DEFINITION_NAME_1", "DRIVER_CLASS_NAME_1", DATABASE_TYPE_1);
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(2);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(2);
        final DBDriverWrapper wrapper2 = createDriverWrapper("DEFINITION_NAME_1", "DRIVER_CLASS_NAME_2", DATABASE_TYPE_2);
        m_registry.setUserDrivers(createDriverMap(wrapper1, wrapper2));
        // When
        final DBDriverWrapper driverFound = m_registry.getDriver(wrapper1.getDriverDefinition());
        // Then
        assertThat(driverFound, is(wrapper1));
    }

    @SuppressWarnings("boxing")
    @Test
    public void notSameDefinitionNameButTypeClassnameMatch() {
        // Given
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(1);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(1);
        final DBDriverWrapper wrapper1 = createDriverWrapper("DEFINITION_NAME_1", "DRIVER_CLASS_NAME_1", DATABASE_TYPE_1);
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(2);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(2);
        final DBDriverWrapper wrapper2 = createDriverWrapper("DEFINITION_NAME_2", "DRIVER_CLASS_NAME_2", DATABASE_TYPE_2);
        m_registry.setUserDrivers(createDriverMap(wrapper1, wrapper2));
        // When
        final DBDriverDefinition driverDefinitionSearched =
            new DBDriverDefinition("DEFINITION_NAME_NONEXISTENT", new Version(1, 1, 0), "DRIVER_CLASS_NAME_1", DATABASE_TYPE_1, "", Origin.USER);
        final DBDriverWrapper driver = m_registry.getDriver(driverDefinitionSearched);
        // Then
        assertThat(driver, is(wrapper1));
    }

    @SuppressWarnings("boxing")
    @Test
    public void notSameDefinitionNameAndClassnameDoesNotMatch() {
        // Given
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(1);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(1);
        final DBDriverWrapper wrapper1 = createDriverWrapper("DEFINITION_NAME_1", "DRIVER_CLASS_NAME_1", DATABASE_TYPE_1);
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(2);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(2);
        final DBDriverWrapper wrapper2 = createDriverWrapper("DEFINITION_NAME_2", "DRIVER_CLASS_NAME_2", DATABASE_TYPE_2);
        m_registry.setUserDrivers(createDriverMap(wrapper1, wrapper2));
        // When
        final DBDriverDefinition driverDefinitionSearched =
            new DBDriverDefinition("DEFINITION_NAME_NONEXISTENT", new Version(1, 1, 0), "DRIVER_CLASS_NAME_NONEXISTENT", DATABASE_TYPE_1, "", Origin.USER);
        final DBDriverWrapper driverFound = m_registry.getDriver(driverDefinitionSearched);
        // Then
        assertNull(driverFound);
    }

    @SuppressWarnings("boxing")
    @Test
    public void notSameDefinitionNameAndTypeDoesNotMatch() {
        // Given
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(1);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(1);
        final DBDriverWrapper wrapper1 = createDriverWrapper("DEFINITION_NAME_1", "DRIVER_CLASS_NAME_1", DATABASE_TYPE_1);
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(2);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(2);
        final DBDriverWrapper wrapper2 = createDriverWrapper("DEFINITION_NAME_2", "DRIVER_CLASS_NAME_2", DATABASE_TYPE_2);
        m_registry.setUserDrivers(createDriverMap(wrapper1, wrapper2));
        // When
        final DBDriverDefinition driverDefinitionSearched = new DBDriverDefinition("DEFINITION_NAME_NONEXISTENT", new Version(1, 1, 0), "DRIVER_CLASS_NAME_1",
            new DBType("DBTYPE_NONEXISTENT"), "", Origin.USER);
        final DBDriverWrapper driverFound = m_registry.getDriver(driverDefinitionSearched);
        // Then
        assertNull(driverFound);
    }

    @SuppressWarnings("boxing")
    @Test
    public void notSameDefinitionNameAndNotSameVersion() {
        // Given
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(1);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(0);
        final DBDriverWrapper wrapper1 = createDriverWrapper("DEFINITION_NAME_1", "DRIVER_CLASS_NAME_1", DATABASE_TYPE_1);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(2);
        final DBDriverWrapper wrapper12 = createDriverWrapper("DEFINITION_NAME_1_2", "DRIVER_CLASS_NAME_1", DATABASE_TYPE_1);
        m_registry.setUserDrivers(createDriverMap(wrapper1, wrapper12));
        final DBDriverDefinition driverDefinitionSearched =
            new DBDriverDefinition("DEFINITION_NAME_NONEXISTENT", new Version(1, 1, 0), "DRIVER_CLASS_NAME_1", DATABASE_TYPE_1, "", Origin.USER);
        final DBDriverWrapper driverFound = m_registry.getDriver(driverDefinitionSearched);
        assertThat(driverFound, is(wrapper12));
    }

    private DBDriverWrapper createDriverWrapper(final String name, final String driverClassName, final DBType dbType) {
        final DBDriverLocator locator = new AbstractDriverLocator(DBConnectionManager.getAttributes()) {
            @Override
            public URLTemplates getURLTemplates() {
                return EMPTY_URL_TEMPLATES;
            }

            @Override
            public DBType getDBType() {
                return dbType;
            }

            @Override
            public String getDriverName() {
                return name;
            }

            @Override
            public String[] getDriverFiles() {
                return null;
            }

            @Override
            public String getDriverClassName() {
                return driverClassName;
            }
        };
        return new DBDriverWrapper(locator, m_dummyDriverMock, Origin.USER);
    }
}
