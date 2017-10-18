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

package org.knime.database.api;

import java.sql.SQLException;

import org.hamcrest.Matchers;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.api.impl.DefaultDBMetaDataReader;
import org.knime.database.api.impl.statement.DefaultDBStatementManipulator;
import org.knime.database.test.H2Database;
import org.knime.database.types.registry.DBTypeConverterRegistry;
import org.knime.database.types.registry.DefaultDBTypeConverterRegistry;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

public class DefaultMetaDataReaderDBTest {

	@Rule
	public MockitoRule m_mockitoRule = MockitoJUnit.rule();


	private H2Database m_database;

	@Mock
	private KNIMEDBProperties m_knimeprops;

	@Mock
	private ExecutionMonitor executionMonitor;

	private DBStatementManipulator m_dbStatmentManipulator;

	private DBTypeConverterRegistry m_typeRegistry;

	@Before
	public void setUp() throws SQLException {

	}

	@After
	public void tearDown() throws SQLException {
		if (m_database != null) {
			m_database.dispose();
		}
	}


	@Test
	public void canGetDBDataObject() throws Exception {

		//given
		final String script = "CREATE TABLE users (userid NUMBER(8), username VARCHAR(20))";
		m_database = H2Database.builder().withInitialScript(script).build();
		m_dbStatmentManipulator = new DefaultDBStatementManipulator();
		m_typeRegistry = new DefaultDBTypeConverterRegistry();

		//when
		final DBMetaDataReader metaDataReader = new DefaultDBMetaDataReader( m_database.connectionProvider(),
				m_dbStatmentManipulator, m_knimeprops, m_typeRegistry);

		final SQLQuery query = new SQLQuery("SELECT * FROM users");
		final DBDataObject actual = metaDataReader.getDBDataObject(executionMonitor, query);

		//then
		final DBTableSpec dbTableSpec = actual.getDBTableSpec();
		Assert.assertThat(dbTableSpec.getColumnCount(), Matchers.is(2));
		Assert.assertThat(dbTableSpec.getColumns()[1].getName(), Matchers.is("USERNAME"));

	}

}
