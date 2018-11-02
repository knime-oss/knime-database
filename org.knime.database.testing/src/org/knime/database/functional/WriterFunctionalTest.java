package org.knime.database.functional;

import static org.knime.database.TestResources.DB_WRITER_NO_CAT_CSV_PATH;
import static org.knime.database.testing.framework.util.DataTableFromCSV.createDataTableMockFromCSV;

import java.io.IOException;
import java.sql.JDBCType;
import java.sql.SQLException;
import java.sql.SQLType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.stream.Collectors;

import org.hamcrest.Matchers;
import org.junit.Assert;
import org.junit.Ignore;
import org.junit.Test;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.LongCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.streamable.RowInput;
import org.knime.core.util.Pair;
import org.knime.database.DBDataObject;
import org.knime.database.SQLQuery;
import org.knime.database.agent.ddl.DBStructureManipulator;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.agent.reader.DBReader;
import org.knime.database.agent.reader.ReaderFunction;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.agent.writer.DeleteParameters;
import org.knime.database.agent.writer.InputData;
import org.knime.database.agent.writer.InsertParameters;
import org.knime.database.agent.writer.MergeParameters;
import org.knime.database.agent.writer.UIParameters;
import org.knime.database.agent.writer.UpdateParameters;
import org.knime.database.agent.writer.impl.DefaultRowInput;
import org.knime.database.datatype.mapping.DBTypeMappingProvider;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBUniqueConstraint;
import org.knime.database.extension.msaccess.MSAccess;
import org.knime.database.extension.mysql.MySQL;
import org.knime.database.extension.oracle.Oracle;
import org.knime.database.extension.postgres.Postgres;
import org.knime.database.extension.sqlite.SQLite;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.session.DBSession;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;
import org.knime.database.testing.framework.util.DataTableFromCSV;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;

/**
 *
 * @author Mor Kalla
 */
@SuppressWarnings("javadoc")
public class WriterFunctionalTest extends AbstractParametrizedDBTest {

    public WriterFunctionalTest(final String testName, final Database<?> database) {
        super(testName, database);
    }

    @Test
    public void canInsertToDatabase() throws Exception {

        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DefaultDBTable table = new DefaultDBTable("user1", "");
            final DBColumn userIdColumn = new DBColumn("userid", "INTEGER", false);
            final DBColumn userNameColumn = new DBColumn("username", "varchar(20)", false);
            final DBColumn[] dbColumns = new DBColumn[]{userIdColumn, userNameColumn};

            final CreateTableParameters tableParameters = CreateTableParameters
                .builder(table, dbColumns,
                    new DBUniqueConstraint[]{
                        new DBUniqueConstraint("primarykey", new HashSet<>(Arrays.asList(userIdColumn)), true)})
                .build();
            final DBStructureManipulator structureManipulator = session.getAgent(DBStructureManipulator.class);
            structureManipulator.createTable(executionMonitor, tableParameters);

            final ExecuteParameters executeParameters =
                makeDataFromCSVFile(DB_WRITER_NO_CAT_CSV_PATH + "insertDuplicateErrors.csv");

            final UIParameters uiParameters = new UIParameters(3, false);
            final InputData inputData = new InputData(executeParameters.getRowInput(), -1L);
            final InsertParameters insertParameters =
                new InsertParameters(uiParameters, inputData, new String[]{"userid", "username"});

            final DBWriter dbWriter = session.getAgent(DBWriter.class);

            // when
            dbWriter.insert(executionMonitor, table, insertParameters);

            // then
            final Map<Integer, List<String>> readedData =
                readData(session, executionMonitor, createSelectColumnsQuery(session.getDialect()));
            // FIXME (AP-10101): The double parsing is only necessary with the new mapping framework.
            final List<Integer> userIdColumnData =
                readedData.get(0).stream().map(Double::parseDouble).map(Double::intValue).collect(Collectors.toList());
            final List<String> userNameColumnData = readedData.get(1);

            if (SQLite.DB_TYPE.equals(getType()) || Oracle.DB_TYPE.equals(getType())
                || MSAccess.DB_TYPE.equals(getType())) {

                Assert.assertThat(userIdColumnData, Matchers.contains(1, 2, 3, 4, 5, 7, 8));
                Assert.assertThat(userNameColumnData,
                    Matchers.contains("John", "Sarah", "Monica", "Steve", "Tiffany", "Monica", "Sarah"));

            } else if (Postgres.DB_TYPE.equals(getType())) {

                Assert.assertThat(userIdColumnData, Matchers.contains(1, 2, 3, 7, 8));
                Assert.assertThat(userNameColumnData, Matchers.contains("John", "Sarah", "Monica", "Monica", "Sarah"));

            } else {

                Assert.assertThat(userIdColumnData, Matchers.contains(1, 2, 3, 4, 5, 6, 7, 8));
                Assert.assertThat(userNameColumnData,
                    Matchers.contains("John", "Sarah", "Monica", "Steve", "Tiffany", "John", "Monica", "Sarah"));

            }

        }
    }

    @Test
    public void canUpdateDatabase() throws Exception {

        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();
            final DefaultDBTable table = new DefaultDBTable("user1", "");
            createTableAndInsertData(session, executionMonitor, table);

            final DBWriter dbWriter = session.getAgent(DBWriter.class);
            final ExecuteParameters executeParameters = makeDataFromCSVFile(DB_WRITER_NO_CAT_CSV_PATH + "update.csv");

            final UIParameters uiParameters = new UIParameters(3, false);
            final InputData inputData = new InputData(executeParameters.getRowInput(), -1L);
            final UpdateParameters updateParameters =
                new UpdateParameters(uiParameters, inputData, new String[]{"username"}, new String[]{"userid"});

            // when
            dbWriter.update(executionMonitor, table, updateParameters);

            // then
            final Map<Integer, List<String>> readedData =
                readData(session, executionMonitor, createSelectColumnsQuery(session.getDialect()));
            // FIXME (AP-10101): The double parsing is only necessary with the new mapping framework.
            final List<Integer> userIdColumnData =
                readedData.get(0).stream().map(Double::parseDouble).map(Double::intValue).collect(Collectors.toList());
            final List<String> userNameColumnData = readedData.get(1);

            if (SQLite.DB_TYPE.equals(getType()) || Oracle.DB_TYPE.equals(getType())
                || MSAccess.DB_TYPE.equals(getType())) {

                Assert.assertThat(userIdColumnData, Matchers.contains(1, 2, 3, 4, 5, 7, 8));
                Assert.assertThat(userNameColumnData,
                    Matchers.contains("John", "Sarah", "Monica", "Steve", "Tiffany", "Emma", "Mia"));

            } else if (Postgres.DB_TYPE.equals(getType())) {

                Assert.assertThat(userIdColumnData, Matchers.contains(1, 2, 3, 7, 8));
                Assert.assertThat(userNameColumnData, Matchers.contains("John", "Sarah", "Monica", "Emma", "Mia"));

            } else {

                Assert.assertThat(userIdColumnData, Matchers.contains(1, 2, 3, 4, 5, 6, 7, 8));
                Assert.assertThat(userNameColumnData,
                    Matchers.contains("John", "Sarah", "Monica", "Steve", "Tiffany", "William", "Emma", "Mia"));

            }

        }
    }

    private static void createTableAndInsertData(final CloseableDBSession session,
        final ExecutionMonitor executionMonitor, final DefaultDBTable table)
        throws CanceledExecutionException, InvalidSettingsException, SQLException, IOException, ExecutionException {
        final DBColumn userIdColumn = new DBColumn("userid", "INTEGER", false);
        final DBColumn userNameColumn = new DBColumn("username", "varchar(20)", false);
        final DBColumn[] dbColumns = new DBColumn[]{userIdColumn, userNameColumn};

        final CreateTableParameters tableParameters =
            CreateTableParameters
                .builder(table, dbColumns,
                    new DBUniqueConstraint[]{
                        new DBUniqueConstraint("primarykey", new HashSet<>(Arrays.asList(userIdColumn)), true)})
                .build();
        final DBStructureManipulator structureManipulator = session.getAgent(DBStructureManipulator.class);
        structureManipulator.createTable(executionMonitor, tableParameters);

        final ExecuteParameters executeParameters =
            makeDataFromCSVFile(DB_WRITER_NO_CAT_CSV_PATH + "insertDuplicateErrors.csv");
        final UIParameters uiParameters = new UIParameters(3, false);
        final InputData inputData = new InputData(executeParameters.getRowInput(), -1L);

        final InsertParameters insertParameters =
            new InsertParameters(uiParameters, inputData, new String[]{"userid", "username"});

        final DBWriter dbWriter = session.getAgent(DBWriter.class);
        dbWriter.insert(executionMonitor, table, insertParameters);
    }

    @Test
    public void canDeleteFromDatabase() throws Exception {

        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DefaultDBTable table = new DefaultDBTable("user1", "");
            createTableAndInsertData(session, executionMonitor, table);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);

            final ExecuteParameters executeParameters = makeDataFromCSVFile(DB_WRITER_NO_CAT_CSV_PATH + "delete.csv");
            final UIParameters uiParameters = new UIParameters(2, false);
            final InputData inputData = new InputData(executeParameters.getRowInput(), -1L);

            final DeleteParameters deleteParameters =
                new DeleteParameters(uiParameters, inputData, new String[]{"username", "userid"});

            // when
            dbWriter.delete(executionMonitor, table, deleteParameters);

            // then
            final Map<Integer, List<String>> readedData =
                readData(session, executionMonitor, createSelectColumnsQuery(session.getDialect()));
            // FIXME (AP-10101): The double parsing is only necessary with the new mapping framework.
            final List<Integer> userIdColumnData =
                readedData.get(0).stream().map(Double::parseDouble).map(Double::intValue).collect(Collectors.toList());
            final List<String> userNameColumnData = readedData.get(1);

            Assert.assertThat(userIdColumnData, Matchers.contains(1, 2, 3, 8));
            Assert.assertThat(userNameColumnData, Matchers.contains("John", "Sarah", "Monica", "Sarah"));

        }
    }

    @Test
    @Ignore
    public void canMergeInDatabase() throws Exception {

        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DefaultDBTable table = new DefaultDBTable("user1", "");
            createTableAndInsertData(session, executionMonitor, table);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);

            final ExecuteParameters executeParameters = makeDataFromCSVFile(DB_WRITER_NO_CAT_CSV_PATH + "merge.csv");
            final UIParameters uiParameters = new UIParameters(2, false);
            final InputData inputData = new InputData(executeParameters.getRowInput(), -1L);
            final MergeParameters mergeParameters =
                new MergeParameters(uiParameters, inputData, new String[]{"username"}, new String[]{"userid"});

            // when
            dbWriter.merge(executionMonitor, table, mergeParameters);

            // then
            final Map<Integer, List<String>> readedData;
            if (Postgres.DB_TYPE.equals(getType())) {
                readedData = readData(session, executionMonitor,
                    "SELECT \"userid\", \"username\" FROM \"user1\" ORDER BY \"userid\"");
            } else {
                readedData = readData(session, executionMonitor, createSelectColumnsQuery(session.getDialect()));
            }
            final List<Integer> userIdColumnData =
                readedData.get(0).stream().map(Integer::parseInt).collect(Collectors.toList());
            final List<String> userNameColumnData = readedData.get(1);

            Assert.assertThat(userIdColumnData, Matchers.contains(1, 2, 3, 4, 5, 6, 7, 8, 11));
            Assert.assertThat(userNameColumnData,
                Matchers.contains("John", "Sarah", "Monica", "Emma", "Tiffany", "Gabriel", "Mia", "Sarah", "Chris"));

        }
    }

    private Map<Integer, List<String>> readData(final DBSession session, final ExecutionMonitor executionMonitor,
        final String sqlSelectStmt)
        throws CanceledExecutionException, InvalidSettingsException, SQLException, IOException {

        final DBReader dbReader = session.getAgent(DBReader.class);

        final String correctedStmt = MySQL.DB_TYPE.equals(getType()) ? sqlSelectStmt.replace("\"", "`") : sqlSelectStmt;

        final SQLQuery sqlQuery = new SQLQuery(correctedStmt);

        final DBDataObject dbDataOBject =
            session.getAgent(DBMetadataReader.class).getDBDataObject(executionMonitor, sqlQuery,
                DBTypeMappingRegistry.getInstance().getDBTypeMapping(session.getDBType())
                .newDefaultExternalToKnimeMappingConfiguration());

        final int columnCount = dbDataOBject.getDBTableSpec().getColumnCount();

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

        return dbReader.read(function, executionMonitor, sqlQuery,
            createOutputDataTypeMappingConfiguration(DBTypeMappingRegistry.getDefault()));
    }

    private static ExecuteParameters makeDataFromCSVFile(final String path) throws IOException {

        final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV(path);
        final List<DataRow> dataRowList = dataTableFromCSV.getDataRows();
        final DataTableSpec dataTableSpec = dataTableFromCSV.getDataTableSpec();

        final DefaultRowInput rowInput = new DefaultRowInput(dataTableSpec, dataRowList);

        return new ExecuteParameters(rowInput);
    }

    private static String createSelectColumnsQuery(final DBSQLDialect dialect) {
        return String.format("SELECT %s, %s FROM %s", dialect.delimit("userid"), dialect.delimit("username"),
            dialect.delimit("user1"));
    }

    private static class ExecuteParameters {

        private final RowInput m_rowInput;

        /**
         * Constructor for class ExecuteParameters.
         *
         * @param rowInput
         */
        ExecuteParameters(final RowInput rowInput) {
            m_rowInput = rowInput;
        }

        /**
         * @return the rowInput
         */
        public RowInput getRowInput() {
            return m_rowInput;
        }

    }

    private DataTypeMappingConfiguration<SQLType>
        createOutputDataTypeMappingConfiguration(final DBTypeMappingProvider typeMappingRegistry) {
        //AP-10372: it seams that UCanAccess crates a SMALLINT column instead of an INTEGER one
        return MSAccess.DB_TYPE.equals(getType())
            ? DBTypeMappingRegistry.getDefault().newExternalToKnimeMappingConfiguration(
                new Pair<>(JDBCType.VARCHAR, StringCell.TYPE), new Pair<>(JDBCType.INTEGER, LongCell.TYPE),
                new Pair<>(JDBCType.SMALLINT, IntCell.TYPE))
            : typeMappingRegistry.newDefaultExternalToKnimeMappingConfiguration();
    }

}
