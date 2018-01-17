package org.knime.database.stucture;

import static org.mockito.Matchers.any;
import static org.mockito.Matchers.anyBoolean;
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
import org.knime.database.api.SQLQuery;
import org.knime.database.api.agent.KNIMEDBProperties;
import org.knime.database.api.agent.connection.ConnectionProvider;
import org.knime.database.api.agent.session.DBSessionParameters;
import org.knime.database.api.agent.transaction.TransactionHandler;
import org.knime.database.api.statement.DBStatementGenerator;
import org.knime.database.api.statement.DBStatementManipulator;
import org.knime.database.api.statement.DBTableStatementCreator;
import org.knime.database.metadata.model.DBTableName;
import org.knime.database.structure.CreateTableParameters;
import org.knime.database.structure.DBColumn;
import org.knime.database.structure.DBKey;
import org.knime.database.structure.DefaultDBStructureManipulator;
import org.knime.database.structure.DropTableParameters;
import org.knime.database.testing.framework.AbstractTest;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
@SuppressWarnings("javadoc")
public class DefaultDBStructureManipulatorTest extends AbstractTest {

    @Rule
    public MockitoRule m_mockitoRule = MockitoJUnit.rule();

    private DefaultDBStructureManipulator m_structureManipulator;

    private DropTableParameters m_parameters;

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
    private DBStatementManipulator m_statementManipulator;

    @Mock
    private DBStatementGenerator m_statementGenerator;

    @Mock
    private DBTableStatementCreator m_statmentCreator;

    private CreateTableParameters m_createTableParameters;

    @Mock
    private Statement m_statement;

    @Mock
    private SQLQuery m_query;

    @Before
    public void setUp() throws SQLException {
        m_createTableParameters =
            CreateTableParameters.builder(new DBTableName("dummy"), new DBColumn[]{new DBColumn("dummy", "number", false)}, new DBKey[0]).build();
        when(m_connectionProvider.getConnection()).thenReturn(m_connection);
        when(m_statementGenerator.getDBTableStatementCreator()).thenReturn(m_statmentCreator);
        m_parameters = new DropTableParameters(new DBTableName("myTable"), false);
        final DBSessionParameters sessionParameters = new DBSessionParameters(m_connectionProvider, m_knimedbProperties, m_transactionHandler);
        m_structureManipulator = new DefaultDBStructureManipulator(sessionParameters, m_statementManipulator, m_statementGenerator);
    }

    @Test(expected = CanceledExecutionException.class)
    public void shouldThrowException_whenDropTableAndExecutionCanceled() throws CanceledExecutionException, SQLException {
        // given
        doThrow(CanceledExecutionException.class).when(m_executionMonitor).checkCanceled();

        // when
        m_structureManipulator.dropTable(m_executionMonitor, m_parameters);

        // then
        verify(m_executionMonitor).checkCanceled();
    }

    @Test(expected = SQLException.class)
    public void shouldRollback_whenDropTableAndSqlExceptionThrown() throws CanceledExecutionException, SQLException {
        // given
        when(m_statementGenerator.getTableExistsStatement(any(DBTableName.class))).thenReturn(m_query);
        when(m_statementGenerator.getDropTableStatement(any(DBTableName.class), anyBoolean())).thenReturn(m_query);
        when(m_connection.createStatement()).thenReturn(m_statement);
        doThrow(SQLException.class).when(m_connection).commit();

        // when
        m_structureManipulator.dropTable(m_executionMonitor, m_parameters);

        // then
        verify(m_connection).rollback();
    }

    @Test(expected = CanceledExecutionException.class)
    public void shouldThrowException_whenCreateTableAndExecutionCanceled() throws CanceledExecutionException, SQLException {
        // given
        doThrow(CanceledExecutionException.class).when(m_executionMonitor).checkCanceled();

        // when
        m_structureManipulator.createTable(m_executionMonitor, m_createTableParameters);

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
        m_structureManipulator.createTable(m_executionMonitor, m_createTableParameters);

        // then
        verify(m_connection).rollback();
    }

}
