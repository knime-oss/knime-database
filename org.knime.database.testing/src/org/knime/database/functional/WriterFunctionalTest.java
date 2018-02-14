package org.knime.database.functional;

import static org.knime.database.TestResources.DB_WRITER_NO_CAT_CSV_PATH;
import static org.knime.database.testing.framework.util.DataTableFromCSV.createDataTableMockFromCSV;

import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.hamcrest.Matchers;
import org.junit.Assert;
import org.junit.Ignore;
import org.junit.Test;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.blob.BinaryObjectCellFactory;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.streamable.RowInput;
import org.knime.database.DBDataObject;
import org.knime.database.DBType;
import org.knime.database.SQLQuery;
import org.knime.database.agent.metadata.DBMetaDataReader;
import org.knime.database.agent.reader.DBReader;
import org.knime.database.agent.reader.ReaderFunction;
import org.knime.database.agent.structuremanipulator.DBStructureManipulator;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.agent.writer.DeleteParameters;
import org.knime.database.agent.writer.InsertParameters;
import org.knime.database.agent.writer.MergeParameters;
import org.knime.database.agent.writer.UpdateParameters;
import org.knime.database.agent.writer.impl.DefaultRowInput;
import org.knime.database.datatype.converter.DB2KNIMETypeConverterFactory;
import org.knime.database.datatype.converter.impl.character.DBTypeConverterString;
import org.knime.database.datatype.converter.impl.numeric.DBTypeConverterInteger;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBUniqueConstraint;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.session.DBSession;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;
import org.knime.database.testing.framework.util.DataTableFromCSV;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
@SuppressWarnings({"javadoc", "boxing"})
public class WriterFunctionalTest extends AbstractParametrizedDBTest {

    public WriterFunctionalTest(final String testName, final Database<?> database) {
        super(testName, database);
    }

    @Test
    public void canInsertToDatabase() throws Exception {

        // given
        try (final CloseableDBSession session = DBSessionTestHelper.createDBSession(m_database)) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DefaultDBTable table = new DefaultDBTable("user1", "");
            final org.knime.database.dialect.DBColumn userIdColumn = new org.knime.database.dialect.DBColumn("userid", "INTEGER", false);
            final org.knime.database.dialect.DBColumn userNameColumn = new org.knime.database.dialect.DBColumn("username", "varchar(20)", false);
            final org.knime.database.dialect.DBColumn[] dbColumns = new org.knime.database.dialect.DBColumn[]{userIdColumn, userNameColumn};

            final CreateTableParameters tableParameters = CreateTableParameters
                .builder(table, dbColumns, new DBUniqueConstraint[]{new DBUniqueConstraint("primarykey", new HashSet<>(Arrays.asList(userIdColumn)), true)})
                .build();
            final DBStructureManipulator structureManipulator = session.getDBStructureManipulator();
            structureManipulator.createTable(executionMonitor, tableParameters);

            final ExecuteParameters executeParameters = makeDataFromCSVFile(DB_WRITER_NO_CAT_CSV_PATH + "insertDuplicateErrors.csv");
            final InsertParameters insertParameters = new InsertParameters(3, false, executeParameters.getRowInput());

            final DBWriter dbWriter = session.getDBWriter();

            // when
            dbWriter.insert(executionMonitor, table, insertParameters);

            // then
            final Map<Integer, List<String>> readedData = readData(session, executionMonitor, "SELECT \"userid\", \"username\" FROM \"user1\"");
            final List<Integer> userIdColumnData = readedData.get(0).stream().map(Integer::parseInt).collect(Collectors.toList());
            final List<String> userNameColumnData = readedData.get(1);

            if (DBType.SQL_LITE.equals(m_type) || DBType.ORACLE.equals(m_type)) {

                Assert.assertThat(userIdColumnData, Matchers.contains(1, 2, 3, 4, 5, 7, 8));
                Assert.assertThat(userNameColumnData, Matchers.contains("John", "Sarah", "Monica", "Steve", "Tiffany", "Monica", "Sarah"));

            } else if (DBType.POSTGRES.equals(m_type)) {

                Assert.assertThat(userIdColumnData, Matchers.contains(1, 2, 3, 7, 8));
                Assert.assertThat(userNameColumnData, Matchers.contains("John", "Sarah", "Monica", "Monica", "Sarah"));

            } else {

                Assert.assertThat(userIdColumnData, Matchers.contains(1, 2, 3, 4, 5, 6, 7, 8));
                Assert.assertThat(userNameColumnData, Matchers.contains("John", "Sarah", "Monica", "Steve", "Tiffany", "John", "Monica", "Sarah"));

            }

        }
    }

    @Test
    public void canUpdateDatabase() throws Exception {

        // given
        try (final CloseableDBSession session = DBSessionTestHelper.createDBSession(m_database)) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DefaultDBTable table = new DefaultDBTable("user1", "");
            final org.knime.database.dialect.DBColumn userIdColumn = new org.knime.database.dialect.DBColumn("userid", "INTEGER", false);
            final org.knime.database.dialect.DBColumn userNameColumn = new org.knime.database.dialect.DBColumn("username", "varchar(20)", false);
            final org.knime.database.dialect.DBColumn[] dbColumns = new org.knime.database.dialect.DBColumn[]{userIdColumn, userNameColumn};

            final CreateTableParameters tableParameters = CreateTableParameters
                .builder(table, dbColumns, new DBUniqueConstraint[]{new DBUniqueConstraint("primarykey", new HashSet<>(Arrays.asList(userIdColumn)), true)})
                .build();
            final DBStructureManipulator structureManipulator = session.getDBStructureManipulator();
            structureManipulator.createTable(executionMonitor, tableParameters);

            ExecuteParameters executeParameters = makeDataFromCSVFile(DB_WRITER_NO_CAT_CSV_PATH + "insertDuplicateErrors.csv");
            final InsertParameters insertParameters = new InsertParameters(3, false, executeParameters.getRowInput());

            final DBWriter dbWriter = session.getDBWriter();
            dbWriter.insert(executionMonitor, table, insertParameters);

            executeParameters = makeDataFromCSVFile(DB_WRITER_NO_CAT_CSV_PATH + "update.csv");
            final UpdateParameters updateParameters =
                new UpdateParameters(3, false, executeParameters.getRowInput(), new String[]{"username"}, new String[]{"userid"});

            // when
            dbWriter.update(executionMonitor, table, updateParameters);

            // then
            final Map<Integer, List<String>> readedData = readData(session, executionMonitor, "SELECT \"userid\", \"username\" FROM \"user1\"");
            final List<Integer> userIdColumnData = readedData.get(0).stream().map(Integer::parseInt).collect(Collectors.toList());
            final List<String> userNameColumnData = readedData.get(1);

            if (DBType.SQL_LITE.equals(m_type) || DBType.ORACLE.equals(m_type)) {

                Assert.assertThat(userIdColumnData, Matchers.contains(1, 2, 3, 4, 5, 7, 8));
                Assert.assertThat(userNameColumnData, Matchers.contains("John", "Sarah", "Monica", "Steve", "Tiffany", "Emma", "Mia"));

            } else if (DBType.POSTGRES.equals(m_type)) {

                Assert.assertThat(userIdColumnData, Matchers.contains(1, 2, 3, 7, 8));
                Assert.assertThat(userNameColumnData, Matchers.contains("John", "Sarah", "Monica", "Emma", "Mia"));

            } else {

                Assert.assertThat(userIdColumnData, Matchers.contains(1, 2, 3, 4, 5, 6, 7, 8));
                Assert.assertThat(userNameColumnData, Matchers.contains("John", "Sarah", "Monica", "Steve", "Tiffany", "William", "Emma", "Mia"));

            }

        }
    }

    @Test
    public void canDeleteFromDatabase() throws Exception {

        // given
        try (final CloseableDBSession session = DBSessionTestHelper.createDBSession(m_database)) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DefaultDBTable table = new DefaultDBTable("user1", "");
            final org.knime.database.dialect.DBColumn userIdColumn = new org.knime.database.dialect.DBColumn("userid", "INTEGER", false);
            final org.knime.database.dialect.DBColumn userNameColumn = new org.knime.database.dialect.DBColumn("username", "varchar(20)", false);
            final org.knime.database.dialect.DBColumn[] dbColumns = new org.knime.database.dialect.DBColumn[]{userIdColumn, userNameColumn};

            final CreateTableParameters tableParameters = CreateTableParameters
                .builder(table, dbColumns, new DBUniqueConstraint[]{new DBUniqueConstraint("primarykey", new HashSet<>(Arrays.asList(userIdColumn)), true)})
                .build();

            final DBStructureManipulator structureManipulator = session.getDBStructureManipulator();
            structureManipulator.createTable(executionMonitor, tableParameters);

            ExecuteParameters executeParameters = makeDataFromCSVFile(DB_WRITER_NO_CAT_CSV_PATH + "insertDuplicateErrors.csv");
            final InsertParameters insertParameters = new InsertParameters(3, false, executeParameters.getRowInput());

            final DBWriter dbWriter = session.getDBWriter();
            dbWriter.insert(executionMonitor, table, insertParameters);

            executeParameters = makeDataFromCSVFile(DB_WRITER_NO_CAT_CSV_PATH + "delete.csv");
            final DeleteParameters deleteParameters = new DeleteParameters(2, false, executeParameters.getRowInput(), new String[]{"username", "userid"});

            // when
            dbWriter.delete(executionMonitor, table, deleteParameters);

            // then
            final Map<Integer, List<String>> readedData = readData(session, executionMonitor, "SELECT \"userid\", \"username\" FROM \"user1\"");
            final List<Integer> userIdColumnData = readedData.get(0).stream().map(Integer::parseInt).collect(Collectors.toList());
            final List<String> userNameColumnData = readedData.get(1);

            Assert.assertThat(userIdColumnData, Matchers.contains(1, 2, 3, 8));
            Assert.assertThat(userNameColumnData, Matchers.contains("John", "Sarah", "Monica", "Sarah"));

        }
    }

    @Test
    @Ignore
    public void canMergeInDatabase() throws Exception {

        // given
        try (final CloseableDBSession session = DBSessionTestHelper.createDBSession(m_database)) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DefaultDBTable table = new DefaultDBTable("user1", "");
            final org.knime.database.dialect.DBColumn userIdColumn = new org.knime.database.dialect.DBColumn("userid", "INTEGER", false);
            final org.knime.database.dialect.DBColumn userNameColumn = new org.knime.database.dialect.DBColumn("username", "varchar(20)", false);
            final org.knime.database.dialect.DBColumn[] dbColumns = new org.knime.database.dialect.DBColumn[]{userIdColumn, userNameColumn};

            final CreateTableParameters tableParameters = CreateTableParameters
                .builder(table, dbColumns, new DBUniqueConstraint[]{new DBUniqueConstraint("primarykey", new HashSet<>(Arrays.asList(userIdColumn)), true)})
                .build();

            final DBStructureManipulator structureManipulator = session.getDBStructureManipulator();
            structureManipulator.createTable(executionMonitor, tableParameters);

            ExecuteParameters executeParameters = makeDataFromCSVFile(DB_WRITER_NO_CAT_CSV_PATH + "insertDuplicateErrors.csv");
            final InsertParameters insertParameters = new InsertParameters(3, false, executeParameters.getRowInput());

            final DBWriter dbWriter = session.getDBWriter();
            dbWriter.insert(executionMonitor, table, insertParameters);

            executeParameters = makeDataFromCSVFile(DB_WRITER_NO_CAT_CSV_PATH + "merge.csv");
            final MergeParameters mergeParameters =
                new MergeParameters(2, false, executeParameters.getRowInput(), new String[]{"username"}, new String[]{"userid"});

            // when
            dbWriter.merge(executionMonitor, table, mergeParameters);

            // then
            final Map<Integer, List<String>> readedData;
            if (DBType.POSTGRES.equals(m_type)) {
                readedData = readData(session, executionMonitor, "SELECT \"userid\", \"username\" FROM \"user1\" ORDER BY \"userid\"");
            } else {
                readedData = readData(session, executionMonitor, "SELECT \"userid\", \"username\" FROM \"user1\"");
            }
            final List<Integer> userIdColumnData = readedData.get(0).stream().map(Integer::parseInt).collect(Collectors.toList());
            final List<String> userNameColumnData = readedData.get(1);

            Assert.assertThat(userIdColumnData, Matchers.contains(1, 2, 3, 4, 5, 6, 7, 8, 11));
            Assert.assertThat(userNameColumnData, Matchers.contains("John", "Sarah", "Monica", "Emma", "Tiffany", "Gabriel", "Mia", "Sarah", "Chris"));

        }
    }

    private Map<Integer, List<String>> readData(final DBSession session, final ExecutionMonitor executionMonitor, final String sqlSelectStmt)
        throws CanceledExecutionException, SQLException, IOException {

        final DBReader dbReader = session.getDBReader();

        final String correctedStmt = DBType.MY_SQL.equals(m_type) ? sqlSelectStmt.replace("\"", "`") : sqlSelectStmt;

        final SQLQuery sqlQuery = new SQLQuery(correctedStmt);
        final BinaryObjectCellFactory blobFactory = new BinaryObjectCellFactory();

        final DBMetaDataReader metaDataReader = session.getDBMetaDataReader();
        final DBDataObject dbDataOBject = metaDataReader.getDBDataObject(executionMonitor, sqlQuery);

        final int columnCount = dbDataOBject.getDBTableSpec().getColumnCount();
        final DB2KNIMETypeConverterFactory[] converterFactories = new DB2KNIMETypeConverterFactory[columnCount];

        final Map<Integer, List<String>> readDataMap = new HashMap<>();

        // TODO
        // now these tests are running with fixed converters, it was an oracle problem
        // with default numeric,
        // need to change back when the database specific converters are ready

        // original:
        // for (int i=0;i < columnCount; i++) {
        // //TODO decide if we using only the default
        // converterFactories[i] =
        // typeConverterRegistry.getConverters(columns[i].getColumnType())[0];
        // readDataMap.put(i, new ArrayList<>());
        // }

        converterFactories[0] = new DBTypeConverterInteger.Factory().getDB2KnimeFactory().get();
        converterFactories[1] = new DBTypeConverterString.Factory().getDB2KnimeFactory().get();

        readDataMap.put(0, new ArrayList<>());
        readDataMap.put(1, new ArrayList<>());

        final ReaderFunction<Map<Integer, List<String>>> function = dbRowOutput -> {
            while (dbRowOutput.hasNext()) {
                final DataRow dataRow = dbRowOutput.next();
                for (int i = 0; i < columnCount; i++) {
                    readDataMap.get(i).add(dataRow.getCell(i).toString());
                }
            }
            return readDataMap;
        };

        return dbReader.readTable(function, executionMonitor, sqlQuery, blobFactory, converterFactories);
    }

    private ExecuteParameters makeDataFromCSVFile(final String path) throws IOException {

        final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV(path);
        final List<DataRow> dataRowList = dataTableFromCSV.getDataRows();
        final DataTableSpec dataTableSpec = dataTableFromCSV.getDataTableSpec();

        final DefaultRowInput rowInput = new DefaultRowInput(dataTableSpec, dataRowList);

        return new ExecuteParameters(rowInput);
    }

    private class ExecuteParameters {

        private final RowInput m_rowInput;

        /**
         * Constructor for class ExecuteParameters.
         *
         * @param rowInput
         * @param rowCount
         */
        public ExecuteParameters(final RowInput rowInput) {
            m_rowInput = rowInput;
        }

        /**
         * @return the rowInput
         */
        public RowInput getRowInput() {
            return m_rowInput;
        }

    }

}
