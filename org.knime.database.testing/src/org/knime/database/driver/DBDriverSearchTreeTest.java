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

import java.sql.Driver;
import java.util.List;
import java.util.Properties;

import org.hamcrest.Matchers;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.core.util.Version;
import org.knime.database.DBType;
import org.knime.database.connection.JdbcProperties;
import org.knime.database.connection.impl.DBConnectionManager;
import org.knime.database.driver.impl.DBDriverSearchTree;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

@SuppressWarnings("javadoc")
public class DBDriverSearchTreeTest {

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

    @Test
    public void canReturnDriversByDBType() {
        // given
        final DBType dbType = new DBType("DBTYPE_1");
        final DBDriverWrapper driverWrapper = createDriverWrapper("DEFINITION_NAME_1", new Version(1, 1, 0), "DRIVER_CLASS_NAME_1", dbType);
        m_dBDriverSearchTree.addDriver(driverWrapper);

        // when
        final List<DBDriverWrapper> drivers = m_dBDriverSearchTree.getDrivers(dbType);

        // then
        Assert.assertThat(drivers, Matchers.notNullValue());
        Assert.assertThat(drivers, Matchers.hasSize(1));
        Assert.assertThat(drivers.get(0), Matchers.equalTo(driverWrapper));
    }

    @Test
    public void canReturnAllDriversForDefaultDBType() {
        // given
        final DBType dbType1 = new DBType("DBTYPE_1");
        final DBDriverWrapper driverWrapper1 = createDriverWrapper("DEFINITION_NAME_1", new Version(1, 1, 0), "DRIVER_CLASS_NAME_1", dbType1);

        final DBType dbType2 = new DBType("DBTYPE_2");
        final DBDriverWrapper driverWrapper2 = createDriverWrapper("DEFINITION_NAME_2", new Version(1, 2, 0), "DRIVER_CLASS_NAME_2", dbType2);

        m_dBDriverSearchTree.addDriver(driverWrapper1);
        m_dBDriverSearchTree.addDriver(driverWrapper2);

        // when
        final List<DBDriverWrapper> drivers = m_dBDriverSearchTree.getDrivers(DBType.DEFAULT);

        // then
        Assert.assertThat(drivers, Matchers.notNullValue());
        Assert.assertThat(drivers, Matchers.hasSize(2));
        Assert.assertThat(drivers, Matchers.containsInAnyOrder(driverWrapper1, driverWrapper2));
    }

    @Test
    @SuppressWarnings("boxing")
    public void addValidDRiverWrapper() {

        final DBDriverWrapper dBDriverWrapper1 = createDriverWrapper("DEFINITION_NAME_1", new Version(1, 1, 0), "DRIVER_CLASS_NAME_1", new DBType("DBTYPE_1"));
        final DBDriverWrapper dBDriverWrapper12 =
            createDriverWrapper("DEFINITION_NAME_1_2", new Version(1, 2, 0), "DRIVER_CLASS_NAME_1_2", new DBType("DBTYPE_1"));
        final DBDriverWrapper dBDriverWrapper2 = createDriverWrapper("DEFINITION_NAME_2", new Version(2, 2, 0), "DRIVER_CLASS_NAME_2", new DBType("DBTYPE_2"));

        m_dBDriverSearchTree.addDriver(dBDriverWrapper1);
        m_dBDriverSearchTree.addDriver(dBDriverWrapper12);
        m_dBDriverSearchTree.addDriver(dBDriverWrapper2);

        final List<DBDriverWrapper> drivers = m_dBDriverSearchTree.getDrivers(dBDriverWrapper1.getDriverDefinition().getDBType());

        assertThat(drivers.size(), is(2));
    }

    private DBDriverWrapper createDriverWrapper(final String name, final Version version, final String driverClass, final DBType dbType) {
        final JdbcProperties jdbcProperties = new JdbcProperties(new Properties());
        return new DBDriverWrapper(new DBDriverDefinition(name, version, driverClass, dbType, ""), m_dummyDriverMock, DBConnectionManager.getAttributes(),
            jdbcProperties, new URLTemplates());
    }

    @Test
    public void fetchHighestDriverVersionForDbType() {

        final DBDriverWrapper dBDriverWrapper1 = createDriverWrapper("DEFINITION_NAME_1", new Version(1, 1, 0), "DRIVER_CLASS_NAME_1", new DBType("DBTYPE_1"));
        final DBDriverWrapper dBDriverWrapper12 =
            createDriverWrapper("DEFINITION_NAME_1_2", new Version(1, 2, 0), "DRIVER_CLASS_NAME_1_2", new DBType("DBTYPE_1"));
        final DBDriverWrapper dBDriverWrapper13 =
            createDriverWrapper("DEFINITION_NAME_1_3", new Version(1, 3, 0), "DRIVER_CLASS_NAME_1_3", new DBType("DBTYPE_1"));
        final DBDriverWrapper dBDriverWrapper2 = createDriverWrapper("DEFINITION_NAME_2", new Version(2, 2, 0), "DRIVER_CLASS_NAME_2", new DBType("DBTYPE_2"));

        m_dBDriverSearchTree.addDriver(dBDriverWrapper1);
        m_dBDriverSearchTree.addDriver(dBDriverWrapper12);
        m_dBDriverSearchTree.addDriver(dBDriverWrapper13);
        m_dBDriverSearchTree.addDriver(dBDriverWrapper2);

        final DBDriverWrapper latestDriver = m_dBDriverSearchTree.getLatestDriver(dBDriverWrapper1.getDriverDefinition().getDBType());

        assertThat(latestDriver, is(dBDriverWrapper13));
    }

    @Test
    public void addInvalidDBDriverWrapper() {
        m_expectedException.expect(IllegalArgumentException.class);

        final DBDriverWrapper dBDriverWrapperInvalid = createDriverWrapper("", new Version(1, 1, 0), "DRIVER_CLASS_NAME_1", new DBType("DBTYPE_1"));
        m_dBDriverSearchTree.addDriver(dBDriverWrapperInvalid);

        final DBDriverDefinition driverDefinition1 =
            new DBDriverDefinition("DEFINITION_NAME_1", new Version(1, 1, 0), "DRIVER_CLASS_NAME_1", new DBType("DBTYPE_1"), "");
        final List<DBDriverWrapper> drivers = m_dBDriverSearchTree.getDrivers(driverDefinition1.getDBType());

        assertThat(drivers, Matchers.empty());
    }

    @Test
    public void sameDefinitionName() {
        final DBDriverWrapper dBDriverWrapper1 = createDriverWrapper("DEFINITION_NAME_1", new Version(1, 1, 0), "DRIVER_CLASS_NAME_1", new DBType("DBTYPE_1"));
        final DBDriverDefinition driverDefinitionSearched = dBDriverWrapper1.getDriverDefinition();

        final DBDriverWrapper dBDriverWrapper2 = createDriverWrapper("DEFINITION_NAME_2", new Version(2, 2, 0), "DRIVER_CLASS_NAME_2", new DBType("DBTYPE_2"));

        m_dBDriverSearchTree.addDriver(dBDriverWrapper1);
        m_dBDriverSearchTree.addDriver(dBDriverWrapper2);

        final DBDriverWrapper driverFound = m_dBDriverSearchTree.getDriver(driverDefinitionSearched);

        assertThat(driverFound, is(dBDriverWrapper1));
    }

    @Test
    public void notSameDefinitionNameButTypeClassnameMatch() {
        final DBDriverWrapper dBDriverWrapper1 = createDriverWrapper("DEFINITION_NAME_1", new Version(1, 1, 0), "DRIVER_CLASS_NAME_1", new DBType("DBTYPE_1"));
        final DBDriverWrapper dBDriverWrapper2 = createDriverWrapper("DEFINITION_NAME_2", new Version(2, 2, 0), "DRIVER_CLASS_NAME_2", new DBType("DBTYPE_2"));

        m_dBDriverSearchTree.addDriver(dBDriverWrapper1);
        m_dBDriverSearchTree.addDriver(dBDriverWrapper2);

        final DBDriverDefinition driverDefinitionSearched =
            new DBDriverDefinition("DEFINITION_NAME_NONEXISTENT", new Version(1, 1, 0), "DRIVER_CLASS_NAME_1", new DBType("DBTYPE_1"), "");
        final DBDriverWrapper driver = m_dBDriverSearchTree.getDriver(driverDefinitionSearched);

        assertThat(driver, is(dBDriverWrapper1));
    }

    @Test
    public void notSameDefinitionNameAndClassnameDoesNotMatch() {
        final DBDriverWrapper dBDriverWrapper1 = createDriverWrapper("DEFINITION_NAME_1", new Version(1, 1, 0), "DRIVER_CLASS_NAME_1", new DBType("DBTYPE_1"));
        final DBDriverWrapper dBDriverWrapper2 = createDriverWrapper("DEFINITION_NAME_2", new Version(2, 2, 0), "DRIVER_CLASS_NAME_2", new DBType("DBTYPE_2"));

        m_dBDriverSearchTree.addDriver(dBDriverWrapper1);
        m_dBDriverSearchTree.addDriver(dBDriverWrapper2);

        final DBDriverDefinition driverDefinitionSearched =
            new DBDriverDefinition("DEFINITION_NAME_NONEXISTENT", new Version(1, 1, 0), "DRIVER_CLASS_NAME_NONEXISTENT", new DBType("DBTYPE_1"), "");

        final DBDriverWrapper driverFound = m_dBDriverSearchTree.getDriver(driverDefinitionSearched);

        assertNull(driverFound);
    }

    @Test
    public void notSameDefinitionNameAndTypeDoesNotMatch() {
        final DBDriverWrapper dBDriverWrapper1 = createDriverWrapper("DEFINITION_NAME_1", new Version(1, 1, 0), "DRIVER_CLASS_NAME_1", new DBType("DBTYPE_1"));
        final DBDriverWrapper dBDriverWrapper2 = createDriverWrapper("DEFINITION_NAME_2", new Version(2, 2, 0), "DRIVER_CLASS_NAME_2", new DBType("DBTYPE_2"));

        m_dBDriverSearchTree.addDriver(dBDriverWrapper1);
        m_dBDriverSearchTree.addDriver(dBDriverWrapper2);

        final DBDriverDefinition driverDefinitionSearched =
            new DBDriverDefinition("DEFINITION_NAME_NONEXISTENT", new Version(1, 1, 0), "DRIVER_CLASS_NAME_1", new DBType("DBTYPE_NONEXISTENT"), "");

        final DBDriverWrapper driverFound = m_dBDriverSearchTree.getDriver(driverDefinitionSearched);

        assertNull(driverFound);
    }

    @Test
    public void notSameDefinitionNameAndNotSameVersion() {
        final DBDriverWrapper dBDriverWrapper1 = createDriverWrapper("DEFINITION_NAME_1", new Version(1, 0, 0), "DRIVER_CLASS_NAME_1", new DBType("DBTYPE_1"));
        final DBDriverWrapper dBDriverWrapper12 =
            createDriverWrapper("DEFINITION_NAME_1_2", new Version(1, 2, 0), "DRIVER_CLASS_NAME_1", new DBType("DBTYPE_1"));

        m_dBDriverSearchTree.addDriver(dBDriverWrapper1);
        m_dBDriverSearchTree.addDriver(dBDriverWrapper12);

        final DBDriverDefinition driverDefinitionSearched =
            new DBDriverDefinition("DEFINITION_NAME_NONEXISTENT", new Version(1, 1, 0), "DRIVER_CLASS_NAME_1", new DBType("DBTYPE_1"), "");

        final DBDriverWrapper driverFound = m_dBDriverSearchTree.getDriver(driverDefinitionSearched);

        assertThat(driverFound, is(dBDriverWrapper12));
    }
}
