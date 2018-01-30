package org.knime.database.stucture;

import static java.lang.Boolean.FALSE;
import static java.lang.Boolean.TRUE;
import static org.hamcrest.CoreMatchers.is;
import static org.junit.Assert.assertThat;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.HashSet;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.KNIMEDBProperties;
import org.knime.database.SQLQuery;
import org.knime.database.agent.DBAgentParameters;
import org.knime.database.agent.structuremanipulator.DBStructureManipulator;
import org.knime.database.agent.structuremanipulator.impl.DefaultDBStructureManipulator;
import org.knime.database.agent.structuremanipulator.impl.DropTableParameters;
import org.knime.database.connection.ConnectionProvider;
import org.knime.database.connection.transaction.TransactionHandler;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBKey;
import org.knime.database.dialect.DBStatementGenerator;
import org.knime.database.dialect.DBStatementManipulator;
import org.knime.database.dialect.impl.DefaultDBStatementGenerator;
import org.knime.database.dialect.impl.DefaultDBStatementManipulator;
import org.knime.database.dialect.impl.pivot.DefaultPivotStatementGenerator;
import org.knime.database.dialect.pivot.PivotStatementGenerator;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.testing.framework.AbstractDBTest;
import org.knime.database.testing.framework.DBValidator;
import org.knime.database.testing.framework.db.H2Database;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
@SuppressWarnings({"javadoc", "boxing"})
public class DefaultDBStructureManipulatorDBTest extends AbstractDBTest {

    private static final String CREATE_TABLE_SCRIPT =
        "CREATE TABLE PUBLIC.TEST_TABLE (COL1 INTEGER NOT NULL, COL2 CHAR(25), " + "COL3 VARCHAR(25) NOT NULL, COL4 DATE, PRIMARY KEY (COL1))";

    @Rule
    public MockitoRule m_mockitoRule = MockitoJUnit.rule();

    @Mock
    private KNIMEDBProperties m_knimedbProperties;

    @Mock
    private TransactionHandler m_transactionHandler;

    @Mock
    private ExecutionMonitor m_executionMonitor;

    private DBStatementManipulator m_statementManipulator;

    private DBStatementGenerator m_statementGenerator;

    @Before
    public void setUp() {
        m_statementManipulator = new DefaultDBStatementManipulator(KNIMEDBProperties.DEFAULT_PROPERTIES);
        final PivotStatementGenerator pivotStatementGenerator = new DefaultPivotStatementGenerator();
        m_statementGenerator = new DefaultDBStatementGenerator(m_statementManipulator, pivotStatementGenerator);
    }

    private DefaultDBStructureManipulator createStructureManipulator(final ConnectionProvider connectionProvider) {
        final DBAgentParameters sessionParameters = new DBAgentParameters(connectionProvider, m_knimedbProperties, m_transactionHandler);
        return new DefaultDBStructureManipulator(sessionParameters, m_statementManipulator, m_statementGenerator);
    }

    @Test
    public void canDropTable() throws CanceledExecutionException, SQLException {
        // given
        m_database = H2Database.builder().withInitialScript(CREATE_TABLE_SCRIPT).build();
        assertThat(m_database.getValidator().hasTable("TEST_TABLE"), is(TRUE));

        final DBStructureManipulator structureManipulator = createStructureManipulator(m_database.connectionProvider());
        final DefaultDBTable table = new DefaultDBTable("TEST_TABLE", "PUBLIC");
        final DropTableParameters parameters = new DropTableParameters(table, false);

        // when
        structureManipulator.dropTable(m_executionMonitor, parameters);

        // then
        assertThat(m_database.getValidator().hasTable("TEST_TABLE"), is(FALSE));
    }

    @Test
    public void canCreateTable() throws Exception {
        // given
        m_database = H2Database.builder().build();
        assertThat(m_database.getValidator().hasTable("TEST_TABLE"), is(FALSE));

        final DefaultDBStructureManipulator structureManipulator = createStructureManipulator(m_database.connectionProvider());

        final DefaultDBTable table = new DefaultDBTable("TEST_TABLE", "PUBLIC");
        final DBColumn[] columns = new DBColumn[]{new DBColumn("user_name", "VARCHAR(250)", true)};
        final DBKey[] keys = new DBKey[]{};

        final CreateTableParameters tableParameters = CreateTableParameters.builder(table, columns, keys).build();

        // when
        structureManipulator.createTable(m_executionMonitor, tableParameters);

        // then
        m_database.getValidator().hasTable("TEST_TABLE");
        m_database.getValidator().verifyMetadata(metadata -> {
            try (final ResultSet rs = metadata.getColumns(null, null, "TEST_TABLE", null)) {
                assertThat(rs.next(), is(TRUE));
                assertThat(rs.getString(DBValidator.COLUMN_NAME), is("user_name"));
                assertThat(rs.getString(DBValidator.TYPE_NAME), is("VARCHAR"));
                assertThat(rs.getInt(DBValidator.COLUMN_SIZE), is(250));
                assertThat(rs.getBoolean(DBValidator.NULLABLE), is(FALSE));
                assertThat(rs.next(), is(FALSE));
            }
        });
    }

    @Test
    public void canCreateTableWithPK() throws Exception {
        // given
        m_database = H2Database.builder().build();
        assertThat(m_database.getValidator().hasTable("TEST_TABLE"), is(FALSE));

        final DefaultDBStructureManipulator structureManipulator = createStructureManipulator(m_database.connectionProvider());

        final DefaultDBTable table = new DefaultDBTable("TEST_TABLE", "PUBLIC");
        final DBColumn[] columns = new DBColumn[]{new DBColumn("user_name", "VARCHAR(250)", true)};
        final DBKey[] keys = {new DBKey("pk", new HashSet<>(Arrays.asList(columns)), true)};
        final CreateTableParameters tableParameters = CreateTableParameters.builder(table, columns, keys).build();

        // when
        structureManipulator.createTable(m_executionMonitor, tableParameters);

        // then
        assertThat(m_database.getValidator().hasTable("TEST_TABLE"), is(TRUE));
        m_database.getValidator().verifyMetadata(metadata -> {
            try (final ResultSet rs = metadata.getPrimaryKeys(null, null, "TEST_TABLE")) {
                assertThat(rs.next(), is(TRUE));
                assertThat(rs.getString(DBValidator.PK_NAME), is("pk"));
                assertThat(rs.getString(DBValidator.TABLE_NAME), is("TEST_TABLE"));
                assertThat(rs.getString(DBValidator.COLUMN_NAME), is("user_name"));
                assertThat(rs.next(), is(FALSE));
            }
        });
    }

    @Test
    public void canCreateTemporaryTable() throws Exception {
        // given
        m_database = H2Database.builder().build();
        assertThat(m_database.getValidator().hasTable("TEST_TABLE"), is(FALSE));

        final DefaultDBStructureManipulator structureManipulator = createStructureManipulator(m_database.connectionProvider());

        final DefaultDBTable table = new DefaultDBTable("TEMP_TABLE", "PUBLIC");
        final DBColumn[] columns = new DBColumn[]{new DBColumn("user_name", "VARCHAR(250)", true)};
        final DBKey[] keys = new DBKey[0];
        final CreateTableParameters tableParameters = CreateTableParameters.builder(table, columns, keys).withTemporary(true).build();

        // when
        structureManipulator.createTable(m_executionMonitor, tableParameters);

        // then
        assertThat(m_database.getValidator().hasTable("TEMP_TABLE"), is(TRUE));
    }

    @Test
    public void canCreateTableWithIfNotExists() throws Exception {
        // given
        m_database = H2Database.builder().withInitialScript(CREATE_TABLE_SCRIPT).build();
        assertThat(m_database.getValidator().hasTable("TEST_TABLE"), is(TRUE));

        final DefaultDBStructureManipulator structureManipulator = createStructureManipulator(m_database.connectionProvider());

        final DefaultDBTable table = new DefaultDBTable("TEMP_TABLE", "PUBLIC");
        final DBColumn[] columns = new DBColumn[]{new DBColumn("user_name", "VARCHAR(250)", true)};
        final DBKey[] keys = new DBKey[0];
        final CreateTableParameters tableParameters = CreateTableParameters.builder(table, columns, keys).withIfNotExists(true).build();

        // when
        structureManipulator.createTable(m_executionMonitor, tableParameters);

        // then
        assertThat(m_database.getValidator().hasTable("TEMP_TABLE"), is(TRUE));
    }

    @Test
    public void canCreateTableWithAdditionalSQLStatement() throws Exception {
        // given
        m_database = H2Database.builder().build();
        assertThat(m_database.getValidator().hasTable("TEST_TABLE"), is(FALSE));

        final DefaultDBStructureManipulator structureManipulator = createStructureManipulator(m_database.connectionProvider());

        final DefaultDBTable table = new DefaultDBTable("TEMP_TABLE", "PUBLIC");
        final DBColumn[] columns = new DBColumn[]{new DBColumn("user_name", "VARCHAR(250)", true)};
        final DBKey[] keys = new DBKey[0];
        final CreateTableParameters tableParameters = CreateTableParameters.builder(table, columns, keys).withAdditionalSQLStatement("; SELECT 1").build();

        // when
        structureManipulator.createTable(m_executionMonitor, tableParameters);

        // then
        assertThat(m_database.getValidator().hasTable("TEMP_TABLE"), is(TRUE));
    }

    @Test
    public void canCreateTableAsSelect() throws Exception {
        // given
        m_database = H2Database.builder().withInitialScript(CREATE_TABLE_SCRIPT).build();
        assertThat(m_database.getValidator().hasTable("TEST_TABLE"), is(TRUE));

        final DefaultDBStructureManipulator structureManipulator = createStructureManipulator(m_database.connectionProvider());

        final DefaultDBTable table = new DefaultDBTable("CREATE_AS_SELECT_TABLE", "PUBLIC");
        final SQLQuery query = new SQLQuery("SELECT COL1, COL2 FROM PUBLIC.TEST_TABLE");

        // when
        structureManipulator.createTableAsSelect(m_executionMonitor, table, query);

        // then
        assertThat(m_database.getValidator().hasTable("CREATE_AS_SELECT_TABLE"), is(TRUE));
        m_database.getValidator().verifyMetadata(metadata -> {
            try (final ResultSet rs = metadata.getColumns(null, null, "CREATE_AS_SELECT_TABLE", null)) {
                assertThat(rs.next(), is(TRUE));
                assertThat(rs.getString(DBValidator.COLUMN_NAME), is("COL1"));
                assertThat(rs.getString(DBValidator.TYPE_NAME), is("INTEGER"));
                assertThat(rs.getBoolean(DBValidator.NULLABLE), is(TRUE));
                assertThat(rs.next(), is(TRUE));
                assertThat(rs.getString(DBValidator.COLUMN_NAME), is("COL2"));
                assertThat(rs.getString(DBValidator.TYPE_NAME), is("CHAR"));
                assertThat(rs.getBoolean(DBValidator.NULLABLE), is(TRUE));
                assertThat(rs.next(), is(FALSE));
            }
            try (final ResultSet rs = metadata.getPrimaryKeys(null, null, "CREATE_AS_SELECT_TABLE")) {
                assertThat(rs.next(), is(FALSE));
            }
        });
    }

}
