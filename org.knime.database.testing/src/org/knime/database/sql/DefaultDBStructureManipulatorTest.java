package org.knime.database.sql;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.api.KNIMEDBProperties;
import org.knime.database.api.SQLDialect;
import org.knime.database.api.SQLQuery;
import org.knime.database.api.TransactionHandler;
import org.knime.database.api.impl.DefaultDBSchemaObject;
import org.knime.database.api.impl.DefaultDBStatementManipulator;
import org.knime.database.connection.ConnectionProvider;
import org.knime.database.metadata.model.DBSchemaObject;
import org.knime.database.structure.CreateTableParameters;
import org.knime.database.structure.DBTableStatmentCreator;
import org.knime.database.structure.DefaultDBStructureManipulator;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
@SuppressWarnings("javadoc")
public class DefaultDBStructureManipulatorTest {

	@Rule
	public MockitoRule m_mockitoRule = MockitoJUnit.rule();

	@InjectMocks
	private DefaultDBStructureManipulator structureManipulator;

	@Mock
	private ConnectionProvider m_connectionProvider;
	@Mock
	private Connection m_connection;
	@Mock
	private TransactionHandler m_transactionHandler;
	@Mock
	private KNIMEDBProperties m_knimedbProperties;

	@Mock
	private ExecutionMonitor m_executionMonitor;
	@Mock
	private DBTableStatmentCreator m_statmentCreator;
	@Mock
	private SQLDialect dialect;
	@Mock
	private CreateTableParameters m_createTableParameters;

	private DBSchemaObject m_dbSchemaObject;

	@Mock
	private Statement m_statement;
	@Mock
	private SQLQuery m_query;

	@Before
	public void setUp() throws SQLException {
		when(m_connectionProvider.getConnection()).thenReturn(m_connection);
		m_dbSchemaObject = new DefaultDBSchemaObject("myTable");
		structureManipulator = new DefaultDBStructureManipulator(m_connectionProvider, m_knimedbProperties,
				m_transactionHandler, dialect, m_statmentCreator, new DefaultDBStatementManipulator());
	}

	@Test(expected = CanceledExecutionException.class)
	public void shouldThrowException_whenDropTableAndExecutionCanceled()
			throws CanceledExecutionException, SQLException {
		// given
		doThrow(CanceledExecutionException.class).when(m_executionMonitor).checkCanceled();

		// when
		structureManipulator.dropTable(m_executionMonitor, m_dbSchemaObject);

		// then
		verify(m_executionMonitor).checkCanceled();
	}

	@Test(expected = SQLException.class)
	public void shouldRollback_whenDropTableAndSqlExceptionThrown() throws CanceledExecutionException, SQLException {
		// given
		when(m_connection.createStatement()).thenReturn(m_statement);
		when(m_statmentCreator.getCreateTableStatment(m_createTableParameters)).thenReturn(m_query);
		doThrow(SQLException.class).when(m_connection).commit();

		// when
		structureManipulator.dropTable(m_executionMonitor, m_dbSchemaObject);

		// then
		verify(m_connection).rollback();
	}

	@Test(expected = CanceledExecutionException.class)
	public void shouldThrowException_whenCreateTableAndExecutionCanceled()
			throws CanceledExecutionException, SQLException {
		// given
		doThrow(CanceledExecutionException.class).when(m_executionMonitor).checkCanceled();

		// when
		structureManipulator.createTable(m_executionMonitor, m_createTableParameters);

		// then
		verify(m_executionMonitor).checkCanceled();
	}

	@Test(expected = SQLException.class)
	public void shouldRollback_whenCreateTableAndSqlExceptionThrown() throws CanceledExecutionException, SQLException {
		// given
		when(m_connection.createStatement()).thenReturn(m_statement);
		when(m_statmentCreator.getCreateTableStatment(m_createTableParameters)).thenReturn(m_query);
		doThrow(SQLException.class).when(m_connection).commit();

		// when
		structureManipulator.createTable(m_executionMonitor, m_createTableParameters);

		// then
		verify(m_connection).rollback();
	}

}