package org.knime.database.sql;

import static java.lang.Boolean.FALSE;
import static java.lang.Boolean.TRUE;
import static org.hamcrest.CoreMatchers.is;
import static org.junit.Assert.assertThat;
import static org.mockito.Mockito.when;

import java.sql.SQLException;

import org.junit.After;
import org.junit.Rule;
import org.junit.Test;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.api.KNIMEDBProperties;
import org.knime.database.api.SQLQuery;
import org.knime.database.api.TransactionHandler;
import org.knime.database.metadata.model.DBSchemaObject;
import org.knime.database.structure.DBTableStatmentCreator;
import org.knime.database.structure.DefaultDBStructureManipulator;
import org.knime.database.test.H2Database;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
@SuppressWarnings("javadoc")
public class DefaultDBStructureManipulatorDBTest {

	private static final String CREATE_TABLE_SCRIPT = "CREATE TABLE PUBLIC.TEST_TABLE\r\n"
			+ "(COL1 INTEGER NOT NULL,\r\n" + "COL2 CHAR(25),\r\n" + "COL3 VARCHAR(25) NOT NULL,\r\n" + "COL4 DATE,\r\n"
			+ "PRIMARY KEY (COL1))";

	@Rule
	public MockitoRule m_mockitoRule = MockitoJUnit.rule();

	private DefaultDBStructureManipulator structureManipulator;

	@Mock
	private TransactionHandler m_transactionHandler;
	@Mock
	private KNIMEDBProperties m_knimedbProperties;

	@Mock
	private ExecutionMonitor m_executionMonitor;
	@Mock
	private DBTableStatmentCreator m_statmentCreator;
	@Mock
	private DBSchemaObject m_dbSchemaObject;

	private H2Database m_database;

	@After
	public void tearDown() throws SQLException {
		if (m_database != null) {
			m_database.dispose();
		}
	}

	@Test
	public void canDropDatabaseTable() throws CanceledExecutionException, SQLException, ClassNotFoundException {
		// given
		m_database = H2Database.builder().withInitialScript(CREATE_TABLE_SCRIPT).build();
		assertThat(m_database.getValidator().hasTable("TEST_TABLE"), is(TRUE));
		structureManipulator = new DefaultDBStructureManipulator(m_database.connect(), m_transactionHandler,
				m_knimedbProperties);

		when(m_dbSchemaObject.getSchemaName()).thenReturn("PUBLIC");
		when(m_dbSchemaObject.getName()).thenReturn("TEST_TABLE");

		// when
		structureManipulator.dropTable(m_executionMonitor, m_dbSchemaObject);

		// then
		assertThat(m_database.getValidator().hasTable("TEST_TABLE"), is(FALSE));
	}

	@Test
	public void canCreateDatabaseTable() throws CanceledExecutionException, SQLException, ClassNotFoundException {
		// given
		m_database = H2Database.builder().build();
		structureManipulator = new DefaultDBStructureManipulator(m_database.connect(), m_transactionHandler,
				m_knimedbProperties);

		when(m_statmentCreator.getCreateTableStatment()).thenReturn(new SQLQuery(CREATE_TABLE_SCRIPT));

		// when
		structureManipulator.createTable(m_executionMonitor, m_statmentCreator);

		// then
		assertThat(m_database.getValidator().hasTable("TEST_TABLE"), is(TRUE));
	}

	//@Test
	public void canCreateTableAsSelect() throws CanceledExecutionException, SQLException, ClassNotFoundException {
		// given
		m_database = H2Database.builder().build();
		structureManipulator = new DefaultDBStructureManipulator(m_database.connect(), m_transactionHandler,
				m_knimedbProperties);

		when(m_statmentCreator.getCreateTableStatment()).thenReturn(new SQLQuery(CREATE_TABLE_SCRIPT));
		// when
		structureManipulator.createTable(m_executionMonitor, m_statmentCreator);

		// then
		assertThat(m_database.getValidator().hasTable("TEST_TABLE"), is(TRUE));
	}

}