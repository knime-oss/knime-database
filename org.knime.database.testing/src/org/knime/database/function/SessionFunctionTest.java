package org.knime.database.function;

import static org.knime.database.api.DataTableFromCSV.createDataTableMockFromCSV;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import org.junit.Test;
import org.junit.runners.Parameterized.Parameters;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.streamable.RowInput;
import org.knime.database.api.DBSession;
import org.knime.database.api.DBWriter;
import org.knime.database.api.DataTableFromCSV;
import org.knime.database.api.InsertParameters;
import org.knime.database.api.impl.DefaultDBSchemaObject;
import org.knime.database.api.impl.writer.DefaultRowInput;
import org.knime.database.structure.CreateTableParameters;
import org.knime.database.structure.DBColumn;
import org.knime.database.structure.DBKey;
import org.knime.database.structure.DBStructureManipulator;
import org.knime.database.structure.DBTableStatmentCreator;
import org.knime.database.test.AbstractParametrizedDBTest;
import org.knime.database.test.DBSessionTestHelper;
import org.knime.database.test.Database;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
@SuppressWarnings("javadoc")
public class SessionFunctionTest extends AbstractParametrizedDBTest {

	@Parameters(name = "{index}: {0}")
	public static Iterable<Object[]> data() throws SQLException {
		return generateData();
	}

	public SessionFunctionTest(final String testName, final Database<?> database) {
		super(testName, database);
	}

	@Test
	public void canWorkInFlow() throws Exception {
		try (final DBSession session = DBSessionTestHelper.createDBSession(m_database)) {

			// DBSessionInformation

			final ExecutionMonitor executionMonitor = new ExecutionMonitor();

			final CreateTableParameters tableParameters = CreateTableParameters
					.builder(new DefaultDBSchemaObject("sample_table"),
							new DBColumn[] { new DBColumn("sample_column", "varchar(255)", false) }, new DBKey[0])
					.build();
			final DBTableStatmentCreator dbTableStatmentCreator = session.getDBStatmentGenerator()
					.getDBTableStatmentCreatorBy(tableParameters);
			final DBStructureManipulator structureManipulator = session.getDBStructureManipulator();
			structureManipulator.createTable(executionMonitor, dbTableStatmentCreator);

			final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV("src\\csv\\insertDuplicateErrors.csv");
			final List<DataRow> dataRowList = dataTableFromCSV.getDataRows();
			final DataTableSpec dataTableSpec = dataTableFromCSV.getDataTableSpec();

			final RowInput dataTableRowInput = new DefaultRowInput(dataTableSpec, dataRowList);

			final Optional<Long> rowCount = Optional.of(new Long(dataRowList.size()));
			final InsertParameters insertParameters = new InsertParameters(3, false, rowCount, dataTableRowInput);

			final DBWriter dbWriter = session.getDBWriter();

			// dbWriter.insert(executionMonitor, table, insertParameters);

			// Mockito.when(m_rowInput.getDataTableSpec()).thenReturn(dataTableSpec);
			// Mockito.when(m_rowInput.poll()).thenAnswer(AdditionalAnswers.returnsElementsOf(dataRowList));
			// Mockito.when(m_dbSchemaObject.getName()).thenReturn("users");
			// Mockito.when(m_dbSchemaObject.getSchemaName()).thenReturn("schemaName");

		}
	}

}
