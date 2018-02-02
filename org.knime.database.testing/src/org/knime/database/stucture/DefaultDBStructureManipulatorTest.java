package org.knime.database.stucture;

import static org.mockito.Matchers.any;
import static org.mockito.Matchers.anyBoolean;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.eq;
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
import org.knime.database.KNIMEDBProperties;
import org.knime.database.SQLQuery;
import org.knime.database.agent.DBAgentParameters;
import org.knime.database.agent.structuremanipulator.DropTableParameters;
import org.knime.database.agent.structuremanipulator.impl.DefaultDBStructureManipulator;
import org.knime.database.connection.ConnectionProvider;
import org.knime.database.connection.transaction.TransactionHandler;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBDataDefinitionLanguage;
import org.knime.database.dialect.DBDataManipulationLanguage;
import org.knime.database.dialect.DBDialect;
import org.knime.database.dialect.DBDialectParameters;
import org.knime.database.dialect.DBKey;
import org.knime.database.model.impl.DefaultDBTable;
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
    private DBDialect m_dialect;

    @Mock
    private DBDataDefinitionLanguage m_ddlDialect;

    @Mock
    private DBDataManipulationLanguage m_dmlDialect;

    @Mock
    private DBDialectParameters m_dialectParameters;

    private CreateTableParameters m_createTableParameters;

    @Mock
    private Statement m_statement;

    @Mock
    private SQLQuery m_query;

    @Before
    public void setUp() throws SQLException {
        m_createTableParameters =
            CreateTableParameters.builder(new DefaultDBTable("dummy"), new DBColumn[]{new DBColumn("dummy", "number", false)}, new DBKey[0]).build();
        when(m_connectionProvider.getConnection()).thenReturn(m_connection);
        when(m_dialect.dataDefinition()).thenReturn(m_ddlDialect);
        when(m_dialect.dataManipulation()).thenReturn(m_dmlDialect);
        m_parameters = new DropTableParameters(new DefaultDBTable("myTable"), false);
        final DBAgentParameters sessionParameters =
            new DBAgentParameters(m_connectionProvider, DBDialect.NAME_DEFAULT, m_knimedbProperties, m_transactionHandler);
        m_structureManipulator = new DefaultDBStructureManipulator(sessionParameters, m_dialect, m_dialectParameters);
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
        when(m_dmlDialect.getTableExistsStatement(any(DefaultDBTable.class), eq(m_dialectParameters))).thenReturn(m_query);
        when(m_ddlDialect.getDropTableStatement(any(DefaultDBTable.class), anyBoolean(), eq(m_dialectParameters))).thenReturn(m_query);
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
        when(m_ddlDialect.getCreateTableStatment(m_createTableParameters, m_dialectParameters)).thenReturn(m_query);
        doThrow(SQLException.class).when(m_connection).commit();

        // when
        m_structureManipulator.createTable(m_executionMonitor, m_createTableParameters);

        // then
        verify(m_connection).rollback();
    }

}
