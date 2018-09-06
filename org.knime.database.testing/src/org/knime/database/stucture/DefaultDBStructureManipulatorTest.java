package org.knime.database.stucture;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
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
import org.knime.database.SQLCommand;
import org.knime.database.SQLQuery;
import org.knime.database.agent.ddl.DefaultDBCreateTableTypeMapping;
import org.knime.database.agent.ddl.DropTableParameters;
import org.knime.database.agent.ddl.impl.DefaultDBStructureManipulator;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.connection.ConnectionProvider;
import org.knime.database.connection.transaction.TransactionHandler;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBUniqueConstraint;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.testing.framework.AbstractTest;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

/**
 *
 * @author Viktor Buria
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
    private ExecutionMonitor m_executionMonitor;

    @Mock
    private DBSQLDialect m_dialect;

    @Mock
    private DBSQLDialect.DataDefinitionLanguage m_ddlDialect;

    @Mock
    private DBSQLDialect.DataManipulationLanguage m_dmlDialect;

    @Mock
    private AttributeValueRepository m_attributeValues;

    private CreateTableParameters m_createTableParameters;

    @Mock
    private Statement m_statement;

    @Mock
    private SQLQuery m_query;

    @Mock
    private SQLCommand m_command;

    @Before
    public void setUp() throws SQLException {
        m_createTableParameters = CreateTableParameters.builder(new DefaultDBTable("dummy"),
            new DBColumn[]{new DBColumn("dummy", "number", false)}, new DBUniqueConstraint[0]).build();
        when(m_connectionProvider.getConnection(m_executionMonitor)).thenReturn(m_connection);
        when(m_dialect.dataDefinition()).thenReturn(m_ddlDialect);
        when(m_dialect.dataManipulation()).thenReturn(m_dmlDialect);
        m_parameters = new DropTableParameters(new DefaultDBTable("myTable"), false);
        m_structureManipulator = new DefaultDBStructureManipulator(m_attributeValues, m_connectionProvider, m_dialect,
            new DefaultDBCreateTableTypeMapping());
    }

    @Test(expected = CanceledExecutionException.class)
    public void shouldThrowException_whenDropTableAndExecutionCanceled()
        throws CanceledExecutionException, SQLException {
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
        when(m_dmlDialect.getTableExistsStatement(any(DefaultDBTable.class))).thenReturn(m_query);
        when(m_ddlDialect.getDropTableStatement(any(DefaultDBTable.class), anyBoolean())).thenReturn(m_command);
        when(m_connection.createStatement()).thenReturn(m_statement);
        doThrow(SQLException.class).when(m_connection).commit();

        // when
        m_structureManipulator.dropTable(m_executionMonitor, m_parameters);

        // then
        verify(m_connection).rollback();
    }

    @Test(expected = CanceledExecutionException.class)
    public void shouldThrowException_whenCreateTableAndExecutionCanceled()
        throws CanceledExecutionException, SQLException {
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
        when(m_ddlDialect.getCreateTableStatement(m_createTableParameters)).thenReturn(m_command);
        doThrow(SQLException.class).when(m_connection).commit();

        // when
        m_structureManipulator.createTable(m_executionMonitor, m_createTableParameters);

        // then
        verify(m_connection).rollback();
    }

}
