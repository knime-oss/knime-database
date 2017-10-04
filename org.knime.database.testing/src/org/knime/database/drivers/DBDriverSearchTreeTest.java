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

import org.junit.Before;
import org.junit.Test;
import org.knime.core.util.Version;
import org.knime.database.api.DBType;

@SuppressWarnings("javadoc")
public class DBDriverSearchTreeTest {

	private DBDriverSearchTree m_dBDriverSearchTree;

	@Before
	public void createDBDriverSearchTree() {
		m_dBDriverSearchTree = new DBDriverSearchTree();
	}

	@Test
	public void addValidDRiverWrapper() {
		// The Driver plays no role during these tests, so it can be left empty
		final DBDriverWrapper dBDriverWrapper1   = new DBDriverWrapper( new DriverDefinition( "DEFINITION_NAME_1",   new Version( 1, 1, 0), "DRIVER_CLASS_NAME_1",   new DBType( "DBTYPE_1")), null);
		final DBDriverWrapper dBDriverWrapper1_2 = new DBDriverWrapper( new DriverDefinition( "DEFINITION_NAME_1_2", new Version( 1, 2, 0), "DRIVER_CLASS_NAME_1_2", new DBType( "DBTYPE_1")), null);
		final DBDriverWrapper dBDriverWrapper1_3 = new DBDriverWrapper( new DriverDefinition( "DEFINITION_NAME_1_3", new Version( 1, 3, 0), "DRIVER_CLASS_NAME_1_3", new DBType( "DBTYPE_1")), null);
		final DBDriverWrapper dBDriverWrapper2   = new DBDriverWrapper( new DriverDefinition( "DEFINITION_NAME_2",   new Version( 2, 2, 0), "DRIVER_CLASS_NAME_2",   new DBType( "DBTYPE_2")), null);

		m_dBDriverSearchTree.addDriver(dBDriverWrapper1);
		m_dBDriverSearchTree.addDriver(dBDriverWrapper1_2);
		m_dBDriverSearchTree.addDriver(dBDriverWrapper1_3);
		m_dBDriverSearchTree.addDriver(dBDriverWrapper2);

		assertThat( m_dBDriverSearchTree.getDrivers( dBDriverWrapper1.getDriverDefinition().getDBType()).size(), is( 3));
	}

	@Test
	public void fetchHighestDriverVersionForDbType() {
		// The Driver plays no role during these tests, so it can be left empty
		final DBDriverWrapper dBDriverWrapper1   = new DBDriverWrapper( new DriverDefinition( "DEFINITION_NAME_1",   new Version( 1, 1, 0), "DRIVER_CLASS_NAME_1",   new DBType( "DBTYPE_1")), null);
		final DBDriverWrapper dBDriverWrapper1_2 = new DBDriverWrapper( new DriverDefinition( "DEFINITION_NAME_1_2", new Version( 1, 2, 0), "DRIVER_CLASS_NAME_1_2", new DBType( "DBTYPE_1")), null);
		final DBDriverWrapper dBDriverWrapper1_3 = new DBDriverWrapper( new DriverDefinition( "DEFINITION_NAME_1_3", new Version( 1, 3, 0), "DRIVER_CLASS_NAME_1_3", new DBType( "DBTYPE_1")), null);
		final DBDriverWrapper dBDriverWrapper2   = new DBDriverWrapper( new DriverDefinition( "DEFINITION_NAME_2",   new Version( 2, 2, 0), "DRIVER_CLASS_NAME_2",   new DBType( "DBTYPE_2")), null);

		m_dBDriverSearchTree.addDriver(dBDriverWrapper1);
		m_dBDriverSearchTree.addDriver(dBDriverWrapper1_2);
		m_dBDriverSearchTree.addDriver(dBDriverWrapper1_3);
		m_dBDriverSearchTree.addDriver(dBDriverWrapper2);

		assertThat( m_dBDriverSearchTree.getLatestDriver( dBDriverWrapper1.getDriverDefinition().getDBType()), is( dBDriverWrapper1_3));
	}

	@Test
	public void addInvalidDReaderWrapper() {
		// The Driver plays no role during these tests, so it can be left empty
		final DBDriverWrapper dBDriverWrapperInvalid = new DBDriverWrapper( new DriverDefinition( "", new Version( 1, 1, 0), "DRIVER_CLASS_NAME_1", new DBType( "DBTYPE_1")), null);
		m_dBDriverSearchTree.addDriver( dBDriverWrapperInvalid);

		final DriverDefinition driverDefinition1 = new DriverDefinition( "DEFINITION_NAME_1", new Version( 1, 1, 0), "DRIVER_CLASS_NAME_1", new DBType( "DBTYPE_1"));
		assertThat( m_dBDriverSearchTree.getDrivers( driverDefinition1.getDBType()).size(), is( 0));
	}

	@Test
	public void sameDefinitionName() {
		// The Driver plays no role during these tests, so it can be left empty
		final DriverDefinition driverDefinitionSearched = new DriverDefinition( "DEFINITION_NAME_1", new Version( 1, 1, 0), "DRIVER_CLASS_NAME_1", new DBType( "DBTYPE_1"));
		final DBDriverWrapper dBDriverWrapper1 = new DBDriverWrapper( driverDefinitionSearched, null);
		final DBDriverWrapper dBDriverWrapper2 = new DBDriverWrapper( new DriverDefinition( "DEFINITION_NAME_2", new Version( 2, 2, 0), "DRIVER_CLASS_NAME_2", new DBType( "DBTYPE_2")), null);

		m_dBDriverSearchTree.addDriver(dBDriverWrapper1);
		m_dBDriverSearchTree.addDriver(dBDriverWrapper2);

		assertThat( m_dBDriverSearchTree.getDriver( driverDefinitionSearched), is( dBDriverWrapper1));
	}

	@Test
	public void notSameDefinitionNameButTypeClassnameMatch() {
		// The Driver plays no role during these tests, so it can be left empty
		final DBDriverWrapper dBDriverWrapper1 = new DBDriverWrapper( new DriverDefinition( "DEFINITION_NAME_1", new Version( 1, 1, 0), "DRIVER_CLASS_NAME_1", new DBType( "DBTYPE_1")), null);
		final DBDriverWrapper dBDriverWrapper2 = new DBDriverWrapper( new DriverDefinition( "DEFINITION_NAME_2", new Version( 2, 2, 0), "DRIVER_CLASS_NAME_2", new DBType( "DBTYPE_2")), null);

		m_dBDriverSearchTree.addDriver(dBDriverWrapper1);
		m_dBDriverSearchTree.addDriver(dBDriverWrapper2);

		final DriverDefinition driverDefinitionSearched = new DriverDefinition( "DEFINITION_NAME_NONEXISTENT", new Version( 1, 1, 0), "DRIVER_CLASS_NAME_1", new DBType( "DBTYPE_1"));

		assertThat( m_dBDriverSearchTree.getDriver( driverDefinitionSearched), is( dBDriverWrapper1));
	}

	@Test
	public void notSameDefinitionNameAndClassnameDoesNotMatch() {
		// The Driver plays no role during these tests, so it can be left empty
		final DBDriverWrapper dBDriverWrapper1 = new DBDriverWrapper( new DriverDefinition( "DEFINITION_NAME_1", new Version( 1, 1, 0), "DRIVER_CLASS_NAME_1", new DBType( "DBTYPE_1")), null);
		final DBDriverWrapper dBDriverWrapper2 = new DBDriverWrapper( new DriverDefinition( "DEFINITION_NAME_2", new Version( 2, 2, 0), "DRIVER_CLASS_NAME_2", new DBType( "DBTYPE_2")), null);

		m_dBDriverSearchTree.addDriver(dBDriverWrapper1);
		m_dBDriverSearchTree.addDriver(dBDriverWrapper2);

		final DriverDefinition driverDefinitionSearched = new DriverDefinition( "DEFINITION_NAME_NONEXISTENT", new Version( 1, 1, 0), "DRIVER_CLASS_NAME_NONEXISTENT", new DBType( "DBTYPE_1"));

		assertNull( m_dBDriverSearchTree.getDriver( driverDefinitionSearched));
	}

	@Test
	public void notSameDefinitionNameAndTypeDoesNotMatch() {
		// The Driver plays no role during these tests, so it can be left empty
		final DBDriverWrapper dBDriverWrapper1 = new DBDriverWrapper( new DriverDefinition( "DEFINITION_NAME_1", new Version( 1, 1, 0), "DRIVER_CLASS_NAME_1", new DBType( "DBTYPE_1")), null);
		final DBDriverWrapper dBDriverWrapper2 = new DBDriverWrapper( new DriverDefinition( "DEFINITION_NAME_2", new Version( 2, 2, 0), "DRIVER_CLASS_NAME_2", new DBType( "DBTYPE_2")), null);

		m_dBDriverSearchTree.addDriver(dBDriverWrapper1);
		m_dBDriverSearchTree.addDriver(dBDriverWrapper2);

		final DriverDefinition driverDefinitionSearched = new DriverDefinition( "DEFINITION_NAME_NONEXISTENT", new Version( 1, 1, 0), "DRIVER_CLASS_NAME_1", new DBType( "DBTYPE_NONEXISTENT"));

		assertNull( m_dBDriverSearchTree.getDriver( driverDefinitionSearched));
	}

	@Test
	public void notSameDefinitionNameAndNotSameVersion() {
		// The Driver plays no role during these tests, so it can be left empty
		final DBDriverWrapper dBDriverWrapper1   = new DBDriverWrapper( new DriverDefinition( "DEFINITION_NAME_1", new Version( 1, 1, 0), "DRIVER_CLASS_NAME_1", new DBType( "DBTYPE_1")), null);
		final DBDriverWrapper dBDriverWrapper1_2 = new DBDriverWrapper( new DriverDefinition( "DEFINITION_NAME_1_2", new Version( 1, 2, 0), "DRIVER_CLASS_NAME_1", new DBType( "DBTYPE_1")), null);
		final DBDriverWrapper dBDriverWrapper2   = new DBDriverWrapper( new DriverDefinition( "DEFINITION_NAME_2", new Version( 2, 2, 0), "DRIVER_CLASS_NAME_2", new DBType( "DBTYPE_2")), null);

		m_dBDriverSearchTree.addDriver(dBDriverWrapper1);
		m_dBDriverSearchTree.addDriver(dBDriverWrapper1_2);
		m_dBDriverSearchTree.addDriver(dBDriverWrapper2);

		//                                                                      not existing name              not existing version   existing               existing
		final DriverDefinition driverDefinitionSearched = new DriverDefinition( "DEFINITION_NAME_NONEXISTENT", new Version( 1, 0, 0), "DRIVER_CLASS_NAME_1", new DBType( "DBTYPE_1"));

		assertThat( m_dBDriverSearchTree.getDriver( driverDefinitionSearched), is( dBDriverWrapper1_2));
	}
}