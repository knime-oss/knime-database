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

import java.sql.Connection;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;

import org.hamcrest.Matchers;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.api.impl.DefaultDBMetaDataReader;
import org.knime.database.test.H2Database;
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
	public void canReadQueryMetaData() throws Exception {

		//given
		final String script = "CREATE TABLE users (userid NUMBER(8), username VARCHAR(20))";
		m_database = H2Database.builder().withInitialScript(script).build();
		final Connection connection = m_database.connect();

		//when
		final DBMetaDataReader metaDataReader = new DefaultDBMetaDataReader(connection, m_knimeprops);

		final SQLQuery query = new SQLQuery("SELECT * FROM users");
		final ResultSetMetaData actual = metaDataReader.readQueryMetaData(executionMonitor, query);

		//then
		Assert.assertThat(actual.getColumnCount(), Matchers.is(2));
		Assert.assertThat(actual.getColumnName(2), Matchers.is("USERNAME"));

	}

}
