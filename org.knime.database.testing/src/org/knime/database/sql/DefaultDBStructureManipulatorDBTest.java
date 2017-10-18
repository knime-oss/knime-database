package org.knime.database.sql;

import static java.lang.Boolean.FALSE;
import static java.lang.Boolean.TRUE;
import static org.hamcrest.CoreMatchers.is;
import static org.junit.Assert.assertThat;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.HashSet;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.api.DBStatementManipulator;
import org.knime.database.api.KNIMEDBProperties;
import org.knime.database.api.SQLDialect;
import org.knime.database.api.TransactionHandler;
import org.knime.database.api.impl.DefaultDBSchemaObject;
import org.knime.database.api.impl.DefaultDBStatementManipulator;
import org.knime.database.connection.ConnectionProvider;
import org.knime.database.dialect.DefaultDialect;
import org.knime.database.metadata.model.DBSchemaObject;
import org.knime.database.structure.CreateTableParameters;
import org.knime.database.structure.DBColumn;
import org.knime.database.structure.DBKey;
import org.knime.database.structure.DBStructureManipulator;
import org.knime.database.structure.DBTableStatmentCreator;
import org.knime.database.structure.DefaultDBStructureManipulator;
import org.knime.database.structure.DefaultDBTableStatmentCreator;
import org.knime.database.test.DBValidator;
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

	private static final String CREATE_TABLE_SCRIPT = "CREATE TABLE PUBLIC.TEST_TABLE (COL1 INTEGER NOT NULL, COL2 CHAR(25), "
			+ "COL3 VARCHAR(25) NOT NULL, COL4 DATE, PRIMARY KEY (COL1))";

	@Rule
	public MockitoRule m_mockitoRule = MockitoJUnit.rule();

	@Mock
	private KNIMEDBProperties m_knimedbProperties;
	@Mock
	private TransactionHandler m_transactionHandler;
	@Mock
	private ExecutionMonitor m_executionMonitor;

	private SQLDialect m_dialect;

	private DBStatementManipulator m_statementManipulator;

	private DBTableStatmentCreator m_statmentCreator;

	private H2Database m_database;

	@Before
	public void setUp() {
		m_dialect = new DefaultDialect();
		m_statementManipulator = new DefaultDBStatementManipulator();
		m_statmentCreator = new DefaultDBTableStatmentCreator(m_dialect, m_statementManipulator);
	}

	@After
	public void tearDown() throws SQLException {
		if (m_database != null) {
			m_database.dispose();
		}
	}

	private DefaultDBStructureManipulator createStructureManipulator(final ConnectionProvider connectionProvider) {
		return new DefaultDBStructureManipulator(connectionProvider, m_knimedbProperties, m_transactionHandler,
				m_dialect, m_statmentCreator, m_statementManipulator);
	}

	@Test
	public void canDropTable() throws CanceledExecutionException, SQLException {
		// given
		m_database = H2Database.builder().withInitialScript(CREATE_TABLE_SCRIPT).build();
		assertThat(m_database.getValidator().hasTable("TEST_TABLE"), is(TRUE));

		final DBStructureManipulator structureManipulator = createStructureManipulator(m_database.connectionProvider());
		final DBSchemaObject dbSchemaObject = new DefaultDBSchemaObject("TEST_TABLE", "PUBLIC");

		// when
		structureManipulator.dropTable(m_executionMonitor, dbSchemaObject);

		// then
		assertThat(m_database.getValidator().hasTable("TEST_TABLE"), is(FALSE));
	}

	@Test
	public void canCreateTable() throws Exception {
		// given
		m_database = H2Database.builder().build();
		final DefaultDBStructureManipulator structureManipulator = createStructureManipulator(
				m_database.connectionProvider());

		assertThat(m_database.getValidator().hasTable("TEST_TABLE"), is(FALSE));

		final DBSchemaObject dbSchemaObject = new DefaultDBSchemaObject("TEST_TABLE", "PUBLIC");
		final DBColumn[] columns = new DBColumn[] { new DBColumn("user_name", "VARCHAR(250)", true) };
		final DBKey[] keys = new DBKey[] {};

		final CreateTableParameters tableParameters = CreateTableParameters.builder(dbSchemaObject, columns, keys)
				.build();

		// when
		structureManipulator.createTable(m_executionMonitor, tableParameters);

		// then
		m_database.getValidator().hasTable("TEST_TABLE");
		m_database.getValidator().verifyMetadata(metadata -> {
			try (final ResultSet rs = metadata.getColumns(null, null, "TEST_TABLE", null)) {
				rs.next();
				assertThat(rs.getString(DBValidator.COLUMN_NAME), is("USER_NAME"));
				assertThat(rs.getString(DBValidator.TYPE_NAME), is("VARCHAR"));
				assertThat(rs.getInt(DBValidator.COLUMN_SIZE), is(250));
				assertThat(rs.getBoolean(DBValidator.NULLABLE), is(FALSE));
			}
		});
	}

	@Test
	public void canCreateTableWithPK() throws Exception {
		// given
		m_database = H2Database.builder().build();
		final DefaultDBStructureManipulator structureManipulator = createStructureManipulator(
				m_database.connectionProvider());

		assertThat(m_database.getValidator().hasTable("TEST_TABLE"), is(FALSE));

		final DBSchemaObject dbSchemaObject = new DefaultDBSchemaObject("TEST_TABLE", "PUBLIC");
		final DBColumn[] columns = new DBColumn[] { new DBColumn("user_name", "VARCHAR(250)", true) };
		final DBKey[] keys = { new DBKey("pk", new HashSet<>(Arrays.asList(columns)), true) };
		final CreateTableParameters tableParameters = CreateTableParameters.builder(dbSchemaObject, columns, keys)
				.build();

		// when
		structureManipulator.createTable(m_executionMonitor, tableParameters);

		// then
		m_database.getValidator().hasTable("TEST_TABLE");
		m_database.getValidator().verifyMetadata(metadata -> {
			try (final ResultSet rs = metadata.getPrimaryKeys(null, null, "TEST_TABLE")) {
				rs.next();
				assertThat(rs.getString(DBValidator.PK_NAME), is("PK"));
				assertThat(rs.getString(DBValidator.TABLE_NAME), is("TEST_TABLE"));
				assertThat(rs.getString(DBValidator.COLUMN_NAME), is("USER_NAME"));
			}
		});
	}

}