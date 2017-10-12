package org.knime.database.sql;

import static java.lang.Boolean.TRUE;
import static org.hamcrest.CoreMatchers.is;
import static org.junit.Assert.assertThat;
import static org.mockito.Mockito.when;

import java.sql.SQLException;

import org.junit.After;
import org.junit.Ignore;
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
import org.knime.database.test.Database;
import org.knime.database.test.OracleDatabase;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
@SuppressWarnings("javadoc")
public class OracleDBStructureManipulatorDBTest {

	private static final String CREATE_TABLE_SCRIPT =
			"CREATE TABLE knime01.admin_emp (\r\n" +
			"         empno      NUMBER(5) PRIMARY KEY,\r\n" +
			"         ename      VARCHAR2(15) NOT NULL,\r\n" +
			"         job        VARCHAR2(10),\r\n" +
			"         mgr        NUMBER(5),\r\n" +
			"         hiredate   DATE DEFAULT (sysdate),\r\n" +
			"         photo      BLOB,\r\n" +
			"         sal        NUMBER(7,2),\r\n" +
			"         hrly_rate  NUMBER(7,2) GENERATED ALWAYS AS (sal/2080),\r\n" +
			"         comm       NUMBER(7,2),\r\n" +
			"         deptno     NUMBER(3) NOT NULL)";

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

	private Database<?> m_database;

	@After
	public void tearDown() throws SQLException {
		if (m_database != null) {
			m_database.dispose();
		}
	}

	@Test
	@Ignore("Dockerized local DEV environment is required")
	public void canCreateDatabaseTable() throws CanceledExecutionException, SQLException {
		// given
		m_database = OracleDatabase.builder().build();
		structureManipulator = new DefaultDBStructureManipulator(m_database.connectionProvider(), m_knimedbProperties,
				m_transactionHandler);

		when(m_statmentCreator.getCreateTableStatment()).thenReturn(new SQLQuery(CREATE_TABLE_SCRIPT));

		// when
		structureManipulator.createTable(m_executionMonitor, m_statmentCreator);

		// then
		assertThat(m_database.getValidator().hasTable("ADMIN_EMP"), is(TRUE));
	}

}