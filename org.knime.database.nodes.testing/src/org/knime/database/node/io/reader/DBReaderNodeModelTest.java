/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME AG, Zurich, Switzerland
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

package org.knime.database.node.io.reader;

import static org.hamcrest.Matchers.arrayWithSize;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.Assert.assertThat;

import java.sql.JDBCType;

import org.hamcrest.Matchers;
import org.junit.Assert;
import org.junit.Test;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.BufferedDataTable;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.api.DBDataObject;
import org.knime.database.node.AbstractDBNodeModelTest;
import org.knime.database.node.DBDataHelper;
import org.knime.database.node.DBHelper;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;

@SuppressWarnings("javadoc")
public class DBReaderNodeModelTest extends AbstractDBNodeModelTest<DBReaderNodeModel> {

	@Override
	protected NodeFactory<DBReaderNodeModel> createNodeFactory() {
		return new DBReaderNodeFactory();
	}

	@Test
	public void canCreateNode() throws Throwable {
		// when
		createNodeWithInputPorts();

		// then
		Assert.assertNotNull(m_nodeModel);
	}

	@Test
	public void canConnectToInPort() throws Throwable {
		// given
		registerDBSession();
		createNodeWithInputPorts();

		// when
		final PortObjectSpec[] portObjectSpec = connectToInPort(new PortObjectSpec[] { createDataPortObjectSpec() });

		// then
	}

	@Test
	public void canConfigureNode() throws Throwable {
		// given
		canConnectToInPort();

		final NodeSettings settings = new NodeSettings("node_settings");
		openConfigureDialog(settings);

		// when
		final PortObjectSpec[] actualPortSpec = applyConfiureDialog(settings,
				new PortObjectSpec[] { createDataPortObjectSpec() });

		// then
		assertThat(actualPortSpec, arrayWithSize(1));
		assertThat(actualPortSpec[0], Matchers.instanceOf(DataTableSpec.class));
	}

	private DBDataPortObjectSpec createDataPortObjectSpec() {
		return new DBDataPortObjectSpec(SESSION_ID, getDBDataObject());
	}

	@Test
	@SuppressWarnings("boxing")
	public void canExecuteNode() throws Throwable {
		// given
		canConfigureNode();

		DBHelper.execute("CREATE TABLE user_table (userid INTEGER, username varchar(20));"
				+ "insert into user_table values (1, 'John');");

		// when
		final PortObject[] actualPorts = executeNode(
				new PortObject[] { null, new DBDataPortObject(SESSION_ID, getDBDataObject()) });

		// then
		assertThat(actualPorts, arrayWithSize(2));
		final BufferedDataTable dataTable = (BufferedDataTable) actualPorts[1];
		assertThat(dataTable.size(), equalTo(1L));
		final DataRow row1 = dataTable.iterator().next();
		assertThat(((IntCell) row1.getCell(0)).getIntValue(), equalTo(1));
		assertThat(((StringCell) row1.getCell(1)).getStringValue(), equalTo("John"));
	}

	private DBDataObject getDBDataObject() {
		return DBDataHelper.createDBDataObject("SELECT * FROM PUBLIC.USER_TABLE", new String[] { "USERID", "USERNAME" },
				new DataType[] { IntCell.TYPE, StringCell.TYPE },
				new JDBCType[] { JDBCType.INTEGER, JDBCType.VARCHAR });
	}

}
