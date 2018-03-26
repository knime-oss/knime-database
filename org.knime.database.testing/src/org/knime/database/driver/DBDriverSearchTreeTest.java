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

import static org.hamcrest.Matchers.is;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThat;
import static org.mockito.Mockito.when;

import java.sql.Driver;
import java.util.List;

import org.hamcrest.Matchers;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.core.util.Version;
import org.knime.database.DBType;
import org.knime.database.connection.impl.DBConnectionManager;
import org.knime.database.driver.impl.DBDriverSearchTree;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

@SuppressWarnings("javadoc")
public class DBDriverSearchTreeTest {
    private static final DBType DATABASE_TYPE_1 = new DBType("DBTYPE_1");

    private static final DBType DATABASE_TYPE_2 = new DBType("DBTYPE_2");

    private static final URLTemplates EMPTY_URL_TEMPLATES = new URLTemplates();

    private DBDriverSearchTree m_dBDriverSearchTree;

    @Rule
    public MockitoRule m_mockitoRule = MockitoJUnit.rule();

    @Rule
    public ExpectedException m_expectedException = ExpectedException.none();

    @Mock
    private Driver m_dummyDriverMock;

    @Before
    public void createDBDriverSearchTree() {
        m_dBDriverSearchTree = new DBDriverSearchTree();
    }

    @SuppressWarnings("boxing")
    @Test
    public void canReturnDriversByDBType() {
        // Given
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(1);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(1);
        final DBDriverWrapper driverWrapper = createDriverWrapper("DEFINITION_NAME_1", "DRIVER_CLASS_NAME_1", DATABASE_TYPE_1);
        m_dBDriverSearchTree.addDriver(driverWrapper);
        // When
        final List<DBDriverWrapper> drivers = m_dBDriverSearchTree.getDrivers(DATABASE_TYPE_1);
        // Then
        Assert.assertThat(drivers, Matchers.notNullValue());
        Assert.assertThat(drivers, Matchers.hasSize(1));
        Assert.assertThat(drivers.get(0), Matchers.equalTo(driverWrapper));
    }

    @SuppressWarnings("boxing")
    @Test
    public void canReturnAllDriversForDefaultDBType() {
        // Given
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(1);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(1);
        final DBDriverWrapper driverWrapper1 = createDriverWrapper("DEFINITION_NAME_1", "DRIVER_CLASS_NAME_1", DATABASE_TYPE_1);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(2);
        final DBDriverWrapper driverWrapper2 = createDriverWrapper("DEFINITION_NAME_2", "DRIVER_CLASS_NAME_2", DATABASE_TYPE_2);
        m_dBDriverSearchTree.addDriver(driverWrapper1);
        m_dBDriverSearchTree.addDriver(driverWrapper2);
        // When
        final List<DBDriverWrapper> drivers = m_dBDriverSearchTree.getDrivers(DBType.DEFAULT);
        // Then
        Assert.assertThat(drivers, Matchers.notNullValue());
        Assert.assertThat(drivers, Matchers.hasSize(2));
        Assert.assertThat(drivers, Matchers.contains(driverWrapper1, driverWrapper2));
    }

    @SuppressWarnings("boxing")
    @Test
    public void addValidDRiverWrapper() {
        // Given
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(1);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(1);
        final DBDriverWrapper dBDriverWrapper1 = createDriverWrapper("DEFINITION_NAME_1", "DRIVER_CLASS_NAME_1", DATABASE_TYPE_1);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(2);
        final DBDriverWrapper dBDriverWrapper12 = createDriverWrapper("DEFINITION_NAME_1_2", "DRIVER_CLASS_NAME_1_2", DATABASE_TYPE_1);
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(2);
        final DBDriverWrapper dBDriverWrapper2 = createDriverWrapper("DEFINITION_NAME_2", "DRIVER_CLASS_NAME_2", DATABASE_TYPE_2);
        // When
        m_dBDriverSearchTree.addDriver(dBDriverWrapper1);
        m_dBDriverSearchTree.addDriver(dBDriverWrapper12);
        m_dBDriverSearchTree.addDriver(dBDriverWrapper2);
        // Then
        final List<DBDriverWrapper> drivers = m_dBDriverSearchTree.getDrivers(DATABASE_TYPE_1);
        assertThat(drivers.size(), is(2));
        assertThat(drivers.get(0).getDriverDefinition().getVersion(), is(new Version(1, 1, 0)));
        assertThat(drivers.get(1).getDriverDefinition().getVersion(), is(new Version(1, 2, 0)));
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
        return new DBDriverWrapper(locator, m_dummyDriverMock);
    }

    @SuppressWarnings("boxing")
    @Test
    public void fetchHighestDriverVersionForDbType() {
        // Given
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(1);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(1);
        final DBDriverWrapper dBDriverWrapper1 = createDriverWrapper("DEFINITION_NAME_1", "DRIVER_CLASS_NAME_1", DATABASE_TYPE_1);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(2);
        final DBDriverWrapper dBDriverWrapper12 = createDriverWrapper("DEFINITION_NAME_1_2", "DRIVER_CLASS_NAME_1_2", DATABASE_TYPE_1);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(3);
        final DBDriverWrapper dBDriverWrapper13 = createDriverWrapper("DEFINITION_NAME_1_3", "DRIVER_CLASS_NAME_1_3", DATABASE_TYPE_1);
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(2);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(2);
        final DBDriverWrapper dBDriverWrapper2 = createDriverWrapper("DEFINITION_NAME_2", "DRIVER_CLASS_NAME_2", DATABASE_TYPE_2);
        m_dBDriverSearchTree.addDriver(dBDriverWrapper1);
        m_dBDriverSearchTree.addDriver(dBDriverWrapper12);
        m_dBDriverSearchTree.addDriver(dBDriverWrapper13);
        m_dBDriverSearchTree.addDriver(dBDriverWrapper2);
        // When
        final DBDriverWrapper latestDriver = m_dBDriverSearchTree.getLatestDriver(dBDriverWrapper1.getDriverDefinition().getDBType());
        // Then
        assertThat(latestDriver, is(dBDriverWrapper13));
    }

    @SuppressWarnings("boxing")
    @Test
    public void addInvalidDBDriverWrapper() {
        // Given
        m_expectedException.expect(IllegalArgumentException.class);
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(1);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(1);
        final DBDriverWrapper dBDriverWrapperInvalid = createDriverWrapper("", "DRIVER_CLASS_NAME_1", DATABASE_TYPE_1);
        // When
        m_dBDriverSearchTree.addDriver(dBDriverWrapperInvalid);
        // Then
        assertThat(m_dBDriverSearchTree.getDrivers(DATABASE_TYPE_1), Matchers.empty());
    }

    @SuppressWarnings("boxing")
    @Test
    public void sameDefinitionName() {
        // Given
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(1);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(1);
        final DBDriverWrapper dBDriverWrapper1 = createDriverWrapper("DEFINITION_NAME_1", "DRIVER_CLASS_NAME_1", DATABASE_TYPE_1);
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(2);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(2);
        final DBDriverWrapper dBDriverWrapper2 = createDriverWrapper("DEFINITION_NAME_1", "DRIVER_CLASS_NAME_2", DATABASE_TYPE_2);
        m_dBDriverSearchTree.addDriver(dBDriverWrapper1);
        m_dBDriverSearchTree.addDriver(dBDriverWrapper2);
        // When
        final DBDriverWrapper driverFound = m_dBDriverSearchTree.getDriver(dBDriverWrapper1.getDriverDefinition());
        // Then
        assertThat(driverFound, is(dBDriverWrapper1));
    }

    @SuppressWarnings("boxing")
    @Test
    public void notSameDefinitionNameButTypeClassnameMatch() {
        // Given
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(1);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(1);
        final DBDriverWrapper dBDriverWrapper1 = createDriverWrapper("DEFINITION_NAME_1", "DRIVER_CLASS_NAME_1", DATABASE_TYPE_1);
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(2);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(2);
        final DBDriverWrapper dBDriverWrapper2 = createDriverWrapper("DEFINITION_NAME_2", "DRIVER_CLASS_NAME_2", DATABASE_TYPE_2);
        m_dBDriverSearchTree.addDriver(dBDriverWrapper1);
        m_dBDriverSearchTree.addDriver(dBDriverWrapper2);
        // When
        final DBDriverDefinition driverDefinitionSearched =
            new DBDriverDefinition("DEFINITION_NAME_NONEXISTENT", new Version(1, 1, 0), "DRIVER_CLASS_NAME_1", DATABASE_TYPE_1, "");
        final DBDriverWrapper driver = m_dBDriverSearchTree.getDriver(driverDefinitionSearched);
        // Then
        assertThat(driver, is(dBDriverWrapper1));
    }

    @SuppressWarnings("boxing")
    @Test
    public void notSameDefinitionNameAndClassnameDoesNotMatch() {
        // Given
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(1);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(1);
        final DBDriverWrapper dBDriverWrapper1 = createDriverWrapper("DEFINITION_NAME_1", "DRIVER_CLASS_NAME_1", DATABASE_TYPE_1);
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(2);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(2);
        final DBDriverWrapper dBDriverWrapper2 = createDriverWrapper("DEFINITION_NAME_2", "DRIVER_CLASS_NAME_2", DATABASE_TYPE_2);
        m_dBDriverSearchTree.addDriver(dBDriverWrapper1);
        m_dBDriverSearchTree.addDriver(dBDriverWrapper2);
        // When
        final DBDriverDefinition driverDefinitionSearched =
            new DBDriverDefinition("DEFINITION_NAME_NONEXISTENT", new Version(1, 1, 0), "DRIVER_CLASS_NAME_NONEXISTENT", DATABASE_TYPE_1, "");
        final DBDriverWrapper driverFound = m_dBDriverSearchTree.getDriver(driverDefinitionSearched);
        // Then
        assertNull(driverFound);
    }

    @SuppressWarnings("boxing")
    @Test
    public void notSameDefinitionNameAndTypeDoesNotMatch() {
        // Given
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(1);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(1);
        final DBDriverWrapper dBDriverWrapper1 = createDriverWrapper("DEFINITION_NAME_1", "DRIVER_CLASS_NAME_1", DATABASE_TYPE_1);
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(2);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(2);
        final DBDriverWrapper dBDriverWrapper2 = createDriverWrapper("DEFINITION_NAME_2", "DRIVER_CLASS_NAME_2", DATABASE_TYPE_2);
        m_dBDriverSearchTree.addDriver(dBDriverWrapper1);
        m_dBDriverSearchTree.addDriver(dBDriverWrapper2);
        // When
        final DBDriverDefinition driverDefinitionSearched =
            new DBDriverDefinition("DEFINITION_NAME_NONEXISTENT", new Version(1, 1, 0), "DRIVER_CLASS_NAME_1", new DBType("DBTYPE_NONEXISTENT"), "");
        final DBDriverWrapper driverFound = m_dBDriverSearchTree.getDriver(driverDefinitionSearched);
        // Then
        assertNull(driverFound);
    }

    @SuppressWarnings("boxing")
    @Test
    public void notSameDefinitionNameAndNotSameVersion() {
        // Given
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(1);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(0);
        final DBDriverWrapper dBDriverWrapper1 = createDriverWrapper("DEFINITION_NAME_1", "DRIVER_CLASS_NAME_1", DATABASE_TYPE_1);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(2);
        final DBDriverWrapper dBDriverWrapper12 = createDriverWrapper("DEFINITION_NAME_1_2", "DRIVER_CLASS_NAME_1", DATABASE_TYPE_1);
        m_dBDriverSearchTree.addDriver(dBDriverWrapper1);
        m_dBDriverSearchTree.addDriver(dBDriverWrapper12);
        final DBDriverDefinition driverDefinitionSearched =
            new DBDriverDefinition("DEFINITION_NAME_NONEXISTENT", new Version(1, 1, 0), "DRIVER_CLASS_NAME_1", DATABASE_TYPE_1, "");
        final DBDriverWrapper driverFound = m_dBDriverSearchTree.getDriver(driverDefinitionSearched);
        assertThat(driverFound, is(dBDriverWrapper12));
    }
}
