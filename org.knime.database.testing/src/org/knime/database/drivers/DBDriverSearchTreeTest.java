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

package org.knime.database.drivers;

import static org.hamcrest.Matchers.is;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThat;

import java.sql.Connection;
import java.sql.Driver;
import java.sql.DriverPropertyInfo;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.util.List;
import java.util.Properties;
import java.util.logging.Logger;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.util.Version;
import org.knime.database.api.DBType;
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
	@SuppressWarnings("boxing")
	public void addValidDRiverWrapper() {

		final DBDriverWrapper dBDriverWrapper1 = new DBDriverWrapper(new DriverDefinition("DEFINITION_NAME_1",
				new Version(1, 1, 0), "DRIVER_CLASS_NAME_1", new DBType("DBTYPE_1")), m_dummyDriverMock);
		final DBDriverWrapper dBDriverWrapper1_2 = new DBDriverWrapper(new DriverDefinition("DEFINITION_NAME_1_2",
				new Version(1, 2, 0), "DRIVER_CLASS_NAME_1_2", new DBType("DBTYPE_1")), m_dummyDriverMock);
		final DBDriverWrapper dBDriverWrapper2 = new DBDriverWrapper(new DriverDefinition("DEFINITION_NAME_2",
				new Version(2, 2, 0), "DRIVER_CLASS_NAME_2", new DBType("DBTYPE_2")), m_dummyDriverMock);

		m_dBDriverSearchTree.addDriver(dBDriverWrapper1);
		m_dBDriverSearchTree.addDriver(dBDriverWrapper1_2);
		m_dBDriverSearchTree.addDriver(dBDriverWrapper2);

		final List<DBDriverWrapper> drivers = m_dBDriverSearchTree
				.getDrivers(dBDriverWrapper1.getDriverDefinition().getDBType());

		assertThat(drivers.size(), is(2));
	}

	@Test
	public void fetchHighestDriverVersionForDbType() {

		final DBDriverWrapper dBDriverWrapper1 = new DBDriverWrapper(new DriverDefinition("DEFINITION_NAME_1",
				new Version(1, 1, 0), "DRIVER_CLASS_NAME_1", new DBType("DBTYPE_1")), m_dummyDriverMock);
		final DBDriverWrapper dBDriverWrapper1_2 = new DBDriverWrapper(new DriverDefinition("DEFINITION_NAME_1_2",
				new Version(1, 2, 0), "DRIVER_CLASS_NAME_1_2", new DBType("DBTYPE_1")), m_dummyDriverMock);
		final DBDriverWrapper dBDriverWrapper1_3 = new DBDriverWrapper(new DriverDefinition("DEFINITION_NAME_1_3",
				new Version(1, 3, 0), "DRIVER_CLASS_NAME_1_3", new DBType("DBTYPE_1")), m_dummyDriverMock);
		final DBDriverWrapper dBDriverWrapper2 = new DBDriverWrapper(new DriverDefinition("DEFINITION_NAME_2",
				new Version(2, 2, 0), "DRIVER_CLASS_NAME_2", new DBType("DBTYPE_2")), m_dummyDriverMock);

		m_dBDriverSearchTree.addDriver(dBDriverWrapper1);
		m_dBDriverSearchTree.addDriver(dBDriverWrapper1_2);
		m_dBDriverSearchTree.addDriver(dBDriverWrapper1_3);
		m_dBDriverSearchTree.addDriver(dBDriverWrapper2);

		DBDriverWrapper latestDriver = m_dBDriverSearchTree
				.getLatestDriver(dBDriverWrapper1.getDriverDefinition().getDBType());

		assertThat(latestDriver, is(dBDriverWrapper1_3));
	}

	@Test
	public void addInvalidDBDriverWrapper() {
		m_expectedException.expect(IllegalArgumentException.class);
		
		final DBDriverWrapper dBDriverWrapperInvalid = new DBDriverWrapper(
				new DriverDefinition("", new Version(1, 1, 0), "DRIVER_CLASS_NAME_1", new DBType("DBTYPE_1")), m_dummyDriverMock);
		m_dBDriverSearchTree.addDriver(dBDriverWrapperInvalid);

		final DriverDefinition driverDefinition1 = new DriverDefinition("DEFINITION_NAME_1", new Version(1, 1, 0),
				"DRIVER_CLASS_NAME_1", new DBType("DBTYPE_1"));
		final List<DBDriverWrapper> drivers = m_dBDriverSearchTree.getDrivers(driverDefinition1.getDBType());

		assertThat(drivers.size(), is(0));
	}

	@Test
	public void sameDefinitionName() {

		final DriverDefinition driverDefinitionSearched = new DriverDefinition("DEFINITION_NAME_1",
				new Version(1, 1, 0), "DRIVER_CLASS_NAME_1", new DBType("DBTYPE_1"));
		final DBDriverWrapper dBDriverWrapper1 = new DBDriverWrapper(driverDefinitionSearched, m_dummyDriverMock);
		final DBDriverWrapper dBDriverWrapper2 = new DBDriverWrapper(new DriverDefinition("DEFINITION_NAME_2",
				new Version(2, 2, 0), "DRIVER_CLASS_NAME_2", new DBType("DBTYPE_2")), m_dummyDriverMock);

		m_dBDriverSearchTree.addDriver(dBDriverWrapper1);
		m_dBDriverSearchTree.addDriver(dBDriverWrapper2);

		DBDriverWrapper driverFound = m_dBDriverSearchTree.getDriver(driverDefinitionSearched);

		assertThat(driverFound, is(dBDriverWrapper1));
	}

	@Test
	public void notSameDefinitionNameButTypeClassnameMatch() {
		final DBDriverWrapper dBDriverWrapper1 = new DBDriverWrapper(new DriverDefinition("DEFINITION_NAME_1",
				new Version(1, 1, 0), "DRIVER_CLASS_NAME_1", new DBType("DBTYPE_1")), m_dummyDriverMock);
		final DBDriverWrapper dBDriverWrapper2 = new DBDriverWrapper(new DriverDefinition("DEFINITION_NAME_2",
				new Version(2, 2, 0), "DRIVER_CLASS_NAME_2", new DBType("DBTYPE_2")), m_dummyDriverMock);

		m_dBDriverSearchTree.addDriver(dBDriverWrapper1);
		m_dBDriverSearchTree.addDriver(dBDriverWrapper2);

		final DriverDefinition driverDefinitionSearched = new DriverDefinition("DEFINITION_NAME_NONEXISTENT",
				new Version(1, 1, 0), "DRIVER_CLASS_NAME_1", new DBType("DBTYPE_1"));
		final DBDriverWrapper driver = m_dBDriverSearchTree.getDriver(driverDefinitionSearched);

		assertThat(driver, is(dBDriverWrapper1));
	}

	@Test
	public void notSameDefinitionNameAndClassnameDoesNotMatch() {
		final DBDriverWrapper dBDriverWrapper1 = new DBDriverWrapper(new DriverDefinition("DEFINITION_NAME_1",
				new Version(1, 1, 0), "DRIVER_CLASS_NAME_1", new DBType("DBTYPE_1")), m_dummyDriverMock);
		final DBDriverWrapper dBDriverWrapper2 = new DBDriverWrapper(new DriverDefinition("DEFINITION_NAME_2",
				new Version(2, 2, 0), "DRIVER_CLASS_NAME_2", new DBType("DBTYPE_2")), m_dummyDriverMock);

		m_dBDriverSearchTree.addDriver(dBDriverWrapper1);
		m_dBDriverSearchTree.addDriver(dBDriverWrapper2);

		final DriverDefinition driverDefinitionSearched = new DriverDefinition("DEFINITION_NAME_NONEXISTENT",
				new Version(1, 1, 0), "DRIVER_CLASS_NAME_NONEXISTENT", new DBType("DBTYPE_1"));

		DBDriverWrapper driverFound = m_dBDriverSearchTree.getDriver(driverDefinitionSearched);

		assertNull(driverFound);
	}

	@Test
	public void notSameDefinitionNameAndTypeDoesNotMatch() {
		final DBDriverWrapper dBDriverWrapper1 = new DBDriverWrapper(new DriverDefinition("DEFINITION_NAME_1",
				new Version(1, 1, 0), "DRIVER_CLASS_NAME_1", new DBType("DBTYPE_1")), m_dummyDriverMock);
		final DBDriverWrapper dBDriverWrapper2 = new DBDriverWrapper(new DriverDefinition("DEFINITION_NAME_2",
				new Version(2, 2, 0), "DRIVER_CLASS_NAME_2", new DBType("DBTYPE_2")), m_dummyDriverMock);

		m_dBDriverSearchTree.addDriver(dBDriverWrapper1);
		m_dBDriverSearchTree.addDriver(dBDriverWrapper2);

		final DriverDefinition driverDefinitionSearched = new DriverDefinition("DEFINITION_NAME_NONEXISTENT",
				new Version(1, 1, 0), "DRIVER_CLASS_NAME_1", new DBType("DBTYPE_NONEXISTENT"));

		DBDriverWrapper driverFound = m_dBDriverSearchTree.getDriver(driverDefinitionSearched);

		assertNull(driverFound);
	}

	@Test
	public void notSameDefinitionNameAndNotSameVersion() {
		final DBDriverWrapper dBDriverWrapper1 = new DBDriverWrapper(new DriverDefinition("DEFINITION_NAME_1",
				new Version(1, 0, 0), "DRIVER_CLASS_NAME_1", new DBType("DBTYPE_1")), m_dummyDriverMock);
		final DBDriverWrapper dBDriverWrapper1_2 = new DBDriverWrapper(new DriverDefinition("DEFINITION_NAME_1_2",
				new Version(1, 2, 0), "DRIVER_CLASS_NAME_1", new DBType("DBTYPE_1")), m_dummyDriverMock);

		m_dBDriverSearchTree.addDriver(dBDriverWrapper1);
		m_dBDriverSearchTree.addDriver(dBDriverWrapper1_2);

		final DriverDefinition driverDefinitionSearched = new DriverDefinition("DEFINITION_NAME_NONEXISTENT",
				new Version(1, 1, 0), "DRIVER_CLASS_NAME_1", new DBType("DBTYPE_1"));

		DBDriverWrapper driverFound = m_dBDriverSearchTree.getDriver(driverDefinitionSearched);

		assertThat(driverFound, is(dBDriverWrapper1_2));
	}
}