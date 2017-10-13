package org.knime.database.sql;

import static java.lang.Boolean.FALSE;
import static java.lang.Boolean.TRUE;
import static org.hamcrest.CoreMatchers.is;
import static org.junit.Assert.assertThat;

import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Collection;

import org.junit.After;
import org.junit.Rule;
import org.junit.Test;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.api.DBStatementManipulator;
import org.knime.database.api.DataTableFromCSV;
import org.knime.database.api.KNIMEDBProperties;
import org.knime.database.api.TransactionHandler;
import org.knime.database.api.impl.DefaultDBSchemaObject;
import org.knime.database.api.impl.DefaultDBStatementManipulator;
import org.knime.database.metadata.model.DBSchemaObject;
import org.knime.database.structure.CreateTableParameters;
import org.knime.database.structure.DBColumn;
import org.knime.database.structure.DBKey;
import org.knime.database.structure.DBStructureManipulator;
import org.knime.database.structure.DBTableStatmentCreator;
import org.knime.database.structure.DefaultDBStructureManipulator;
import org.knime.database.structure.DefaultDBTableStatmentCreator;
import org.knime.database.structure.DefaultSqlDialect;
import org.knime.database.structure.SqlDialect;
import org.knime.database.test.H2Database;
import org.knime.database.types.KNIME2DBTypeConverterFactory;
import org.knime.database.types.converter.DefaultKNIME2DBTypeConverter;
import org.knime.database.types.converter.numeric.DBTypeConverterInteger;
import org.knime.database.types.registry.DBTypeConverterRegistry;
import org.knime.database.types.registry.DefaultDBTypeConverterRegistry;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

import schemacrawler.schema.Catalog;
import schemacrawler.schema.Schema;
import schemacrawler.schema.Table;
import schemacrawler.schemacrawler.ExcludeAll;
import schemacrawler.schemacrawler.RegularExpressionInclusionRule;
import schemacrawler.schemacrawler.SchemaCrawlerException;
import schemacrawler.schemacrawler.SchemaCrawlerOptions;
import schemacrawler.schemacrawler.SchemaInfoLevelBuilder;
import schemacrawler.utility.SchemaCrawlerUtility;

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

	@Mock
	private TransactionHandler m_transactionHandler;
	@Mock
	private KNIMEDBProperties m_knimedbProperties;

	@Mock
	private ExecutionMonitor m_executionMonitor;

	private H2Database m_database;

	@After
	public void tearDown() throws SQLException {
		if (m_database != null) {
			m_database.dispose();
		}
	}

	@Test
	public void canDropDatabaseTable() throws CanceledExecutionException, SQLException {
		// given
		m_database = H2Database.builder().withInitialScript(CREATE_TABLE_SCRIPT).build();
		assertThat(m_database.getValidator().hasTable("TEST_TABLE"), is(TRUE));

		final DBStructureManipulator structureManipulator = new DefaultDBStructureManipulator(
				m_database.connectionProvider(), m_knimedbProperties, m_transactionHandler);

		final DBSchemaObject dbSchemaObject = new DefaultDBSchemaObject("TEST_TABLE", "PUBLIC");
		// when
		structureManipulator.dropTable(m_executionMonitor, dbSchemaObject);
		// then
		assertThat(m_database.getValidator().hasTable("TEST_TABLE"), is(FALSE));
	}

	// @Test
	public void canCreateDatabaseTable() throws CanceledExecutionException, SQLException, SchemaCrawlerException {
		// given
		m_database = H2Database.builder().build();
		final DefaultDBStructureManipulator structureManipulator = new DefaultDBStructureManipulator(
				m_database.connectionProvider(), m_knimedbProperties, m_transactionHandler);

		final SqlDialect dialect = new DefaultSqlDialect();
		final DBStatementManipulator statementManipulator = new DefaultDBStatementManipulator();

		final DBSchemaObject dbSchemaObject = new DefaultDBSchemaObject("TEST_TABLE", "PUBLIC");
		final DBColumn[] columns = new DBColumn[] { new DBColumn("user_name", "VARCHAR(250)", true) };
		final DBKey[] keys = new DBKey[] {};
		final boolean temporary = false;
		final boolean ifNotExists = false;
		final CreateTableParameters tableParameters = new CreateTableParameters(dbSchemaObject, columns, keys,
				temporary, ifNotExists);
		final String additionalSQLStatement = null;

		final DBTableStatmentCreator statmentCreator = new DefaultDBTableStatmentCreator(dialect, statementManipulator,
				tableParameters, additionalSQLStatement);

		// when
		structureManipulator.createTable(m_executionMonitor, statmentCreator);

		// thenp
		final Connection connection = m_database.connect();
		final SchemaCrawlerOptions options = new SchemaCrawlerOptions();
		options.setSchemaInfoLevel(SchemaInfoLevelBuilder.standard());
		options.setRoutineInclusionRule(new ExcludeAll());
		options.setSchemaInclusionRule(new RegularExpressionInclusionRule(".*PUBLIC"));

		// Get the schema definition
		final Catalog catalog = SchemaCrawlerUtility.getCatalog(connection, options);

		final Schema schema = first(catalog.getSchemas());
		final Table table = first(catalog.getTables(schema));
		table.getColumns().forEach(column -> {
			assertThat(column.getName(), is("USER_NAME"));
			assertThat(column.getType().getName(), is("VARCHAR"));
		});
	}

	// @Test
	public void canCreateDatabaseTable2()
			throws CanceledExecutionException, SQLException, SchemaCrawlerException, IOException {
		// given
		m_database = H2Database.builder().build();
		final DefaultDBStructureManipulator structureManipulator = new DefaultDBStructureManipulator(
				m_database.connectionProvider(), m_knimedbProperties, m_transactionHandler);

		final SqlDialect dialect = new DefaultSqlDialect();
		final DBStatementManipulator statementManipulator = new DefaultDBStatementManipulator();

		final DBSchemaObject dbSchemaObject = new DefaultDBSchemaObject("TEST_TABLE", "PUBLIC");

		final DataTableFromCSV dataTableFromCSV = DataTableFromCSV
				.createDataTableMockFromCSV("src/org/knime/database/sql/insert.csv");

		final DBTypeConverterRegistry converterRegistry = new DefaultDBTypeConverterRegistry();
		final KNIME2DBTypeConverterFactory[] knime2DBConverterFactories = { new DBTypeConverterInteger(),
				new DefaultKNIME2DBTypeConverter() };
		converterRegistry.add(knime2DBConverterFactories);

		// dataTableFromCSV.get

		final DBColumn[] columns = new DBColumn[] { new DBColumn("user_name", "VARCHAR(250)", true) };
		final DBKey[] keys = new DBKey[] {};
		final boolean temporary = false;
		final boolean ifNotExists = false;
		final CreateTableParameters tableParameters = new CreateTableParameters(dbSchemaObject, columns, keys,
				temporary, ifNotExists);
		final String additionalSQLStatement = null;

		final DBTableStatmentCreator statmentCreator = new DefaultDBTableStatmentCreator(dialect, statementManipulator,
				tableParameters, additionalSQLStatement);

		// when
		structureManipulator.createTable(m_executionMonitor, statmentCreator);

		// thenp
		final Connection connection = m_database.connect();
		final SchemaCrawlerOptions options = new SchemaCrawlerOptions();
		options.setSchemaInfoLevel(SchemaInfoLevelBuilder.standard());
		options.setRoutineInclusionRule(new ExcludeAll());
		options.setSchemaInclusionRule(new RegularExpressionInclusionRule(".*PUBLIC"));

		// Get the schema definition
		final Catalog catalog = SchemaCrawlerUtility.getCatalog(connection, options);

		final Schema schema = first(catalog.getSchemas());
		final Table table = first(catalog.getTables(schema));
		table.getColumns().forEach(column -> {
			assertThat(column.getName(), is("USER_NAME"));
			assertThat(column.getType().getName(), is("VARCHAR"));
		});
	}

	public static <T> T first(final Collection<T> collection) {
		return collection.iterator().next();
	}

	// @Test
	/*
	 * public void canCreateTableAsSelect() throws CanceledExecutionException,
	 * SQLException { // given m_database = H2Database.builder().build();
	 * structureManipulator = new
	 * DefaultDBStructureManipulator(m_database.connect(), m_transactionHandler,
	 * m_knimedbProperties);
	 *
	 * when(m_statmentCreator.getCreateTableStatment()).thenReturn(new
	 * SQLQuery(CREATE_TABLE_SCRIPT)); // when
	 * structureManipulator.createTable(m_executionMonitor, m_statmentCreator);
	 *
	 * // then assertThat(m_database.getValidator().hasTable("TEST_TABLE"),
	 * is(TRUE)); }
	 */

}