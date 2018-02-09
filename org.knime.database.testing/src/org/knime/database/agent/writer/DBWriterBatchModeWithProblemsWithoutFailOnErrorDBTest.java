/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME.com, Zurich, Switzerland
 *
 * You may not modify, publish, transmit, transfer or sell, reproduce,
 * create derivative works from, distribute, perform, display, or in
 * any way exploit any of the content, in whole or in part, except as
 * otherwise expressly permitted in writing by the copyright owner or
 * as specified in the license file distributed with this product.
 *
 * If you have any questions please contact the copyright holder:
 * website: www.knime.com
 * email: contact@knime.com
 * ---------------------------------------------------------------------
 */

package org.knime.database.agent.writer;

import static org.knime.database.TestResources.DB_WRITER_BATCH_CSV_PATH;
import static org.knime.database.testing.framework.util.DataTableFromCSV.createDataTableMockFromCSV;

import java.io.IOException;
import java.sql.SQLException;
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
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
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
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
@SuppressWarnings({"javadoc", "boxing", "unchecked"})
public class DBWriterBatchModeWithProblemsWithoutFailOnErrorDBTest extends AbstractParametrizedDBTest {

    private static final int BATCH_SIZE = 3;

    private static final boolean FAIL_ON_ERROR = false;

    @Rule
    public MockitoRule m_mockitoRule = MockitoJUnit.rule();

    @Rule
    public ExpectedException m_thrown = ExpectedException.none();

    @Mock
    private RowInput m_rowInput;

    @Mock
    private ExecutionMonitor m_executionMonitor;

    public DBWriterBatchModeWithProblemsWithoutFailOnErrorDBTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @Test
    @SuppressWarnings("unused")
    public void canInsertRowsToDatabase_whenTherePrimaryKeyDuplication() throws Exception {
        // given
        try (final CloseableDBSession session = DBSessionTestHelper.createDBSession(m_database)) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DefaultDBTable table = new DefaultDBTable("users", "");
            createTable(session, executionMonitor, table);

            final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV(DB_WRITER_BATCH_CSV_PATH + "insertWithPrimaryKeyDuplication.csv");
            final DefaultRowInput rowInput = new DefaultRowInput(dataTableFromCSV.getDataTableSpec(), dataTableFromCSV.getDataRows());
            final InsertParameters insertParameters = new InsertParameters(BATCH_SIZE, FAIL_ON_ERROR, rowInput);

            final DBWriter dbWriter = session.getDBWriter();

            // when
            dbWriter.insert(executionMonitor, table, insertParameters);

            // then
            final int actualRowNumbers = m_database.getValidator().queryRowNumbers("users", "");

            final Map<Integer, List<String>> readedData = readData(session, executionMonitor, "SELECT \"userid\", \"username\" FROM \"users\"");
            final List<Integer> userIdColumnData = readedData.get(0).stream().map(Integer::parseInt).collect(Collectors.toList());
            final List<String> userNameColumnData = readedData.get(1);

            if (DBType.POSTGRES.equals(m_type)) {
                Assert.assertThat(actualRowNumbers, Matchers.is(1));
            } else if (DBType.SQL_LITE.equals(m_type) || DBType.ORACLE.equals(m_type)) {
                Assert.assertThat(actualRowNumbers, Matchers.is(4));
            } else {
                Assert.assertThat(actualRowNumbers, Matchers.is(5));
            }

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

        // final DBColumn[] columns = dbDataOBject.getDBTableSpec().getColumns();
        // final DBTypeConverterRegistry typeConverterRegistry =
        // session.getTypeConverterRegistry();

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

    @Test
    public void canInsertRowsToDatabase_whenThereIsAnInvalidColumn() throws Exception {
        // given
        try (final CloseableDBSession session = DBSessionTestHelper.createDBSession(m_database)) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DefaultDBTable table = new DefaultDBTable("users", "");
            createTable(session, executionMonitor, table);

            final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV(DB_WRITER_BATCH_CSV_PATH + "insertInvalidColumn.csv");
            final DefaultRowInput rowInput = new DefaultRowInput(dataTableFromCSV.getDataTableSpec(), dataTableFromCSV.getDataRows());
            final InsertParameters insertParameters = new InsertParameters(BATCH_SIZE, FAIL_ON_ERROR, rowInput);

            final DBWriter dbWriter = session.getDBWriter();

            // when
            dbWriter.insert(executionMonitor, table, insertParameters);

            // then
            final int actualRowNumbers = m_database.getValidator().queryRowNumbers("users", "");
            Assert.assertThat(actualRowNumbers, Matchers.is(0));
        }
    }

    @Test(expected = ExecutionException.class)
    public void canDeleteFromDatabase_whenInterruptTheRowPolling() throws Exception {
        // given
        try (final CloseableDBSession session = DBSessionTestHelper.createDBSession(m_database)) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DefaultDBTable table = new DefaultDBTable("users", "");
            createTable(session, executionMonitor, table);

            DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV(DB_WRITER_BATCH_CSV_PATH + "insert.csv");
            final DefaultRowInput rowInput = new DefaultRowInput(dataTableFromCSV.getDataTableSpec(), dataTableFromCSV.getDataRows());
            final InsertParameters insertParameters = new InsertParameters(BATCH_SIZE, FAIL_ON_ERROR, rowInput);

            final DBWriter dbWriter = session.getDBWriter();

            dbWriter.insert(executionMonitor, table, insertParameters);

            dataTableFromCSV = createDataTableMockFromCSV(DB_WRITER_BATCH_CSV_PATH + "deleteRowCountLessThanBatchSize.csv");

            final List<DataRow> dataRowList = dataTableFromCSV.getDataRows();
            final DataTableSpec dataTableSpec = dataTableFromCSV.getDataTableSpec();
            Mockito.when(m_rowInput.getDataTableSpec()).thenReturn(dataTableSpec);
            Mockito.when(m_rowInput.poll()).thenReturn(dataRowList.get(0)).thenThrow(InterruptedException.class);

            final DeleteParameters deleteParameters = new DeleteParameters(BATCH_SIZE, FAIL_ON_ERROR, m_rowInput, new String[]{"userid", "username"});
            // when
            try {
                dbWriter.delete(executionMonitor, table, deleteParameters);
            } catch (final ExecutionException e) {
                // then
                final int actualRowNumbers = m_database.getValidator().queryRowNumbers("users", "");
                Assert.assertThat(actualRowNumbers, Matchers.is(5));
                throw e;
            }
        }
    }

    @Test(expected = CanceledExecutionException.class)
    public void canUpdateDatabase_whenUserCancels() throws Exception {
        // given
        try (final CloseableDBSession session = DBSessionTestHelper.createDBSession(m_database)) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DefaultDBTable table = new DefaultDBTable("users", "");
            createTable(session, executionMonitor, table);

            DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV(DB_WRITER_BATCH_CSV_PATH + "insert.csv");
            DefaultRowInput rowInput = new DefaultRowInput(dataTableFromCSV.getDataTableSpec(), dataTableFromCSV.getDataRows());
            final InsertParameters insertParameters = new InsertParameters(BATCH_SIZE, FAIL_ON_ERROR, rowInput);

            final DBWriter dbWriter = session.getDBWriter();

            dbWriter.insert(executionMonitor, table, insertParameters);

            dataTableFromCSV = createDataTableMockFromCSV(DB_WRITER_BATCH_CSV_PATH + "update.csv");
            rowInput = new DefaultRowInput(dataTableFromCSV.getDataTableSpec(), dataTableFromCSV.getDataRows());

            Mockito.doNothing().doNothing().doThrow(CanceledExecutionException.class).when(m_executionMonitor).checkCanceled();

            final UpdateParameters updateParameters =
                new UpdateParameters(BATCH_SIZE, FAIL_ON_ERROR, rowInput, new String[]{"username"}, new String[]{"userid"});

            // when
            try {
                dbWriter.update(m_executionMonitor, table, updateParameters);
            } catch (final CanceledExecutionException e) {
                // then
                int actualRowNumbers = m_database.getValidator().queryRowNumbers("users", "");
                Assert.assertThat(actualRowNumbers, Matchers.is(5));

                actualRowNumbers = m_database.getValidator().queryRowNumbers("users", "WHERE \"username\" = 'Sarah'");
                Assert.assertThat(actualRowNumbers, Matchers.is(1));
                throw e;
            }
        }
    }

    private void createTable(final DBSession session, final ExecutionMonitor executionMonitor, final DefaultDBTable table)
        throws CanceledExecutionException, SQLException {
        final org.knime.database.dialect.DBColumn userIdColumn = new org.knime.database.dialect.DBColumn("userid", "INTEGER", false);
        final org.knime.database.dialect.DBColumn userNameColumn = new org.knime.database.dialect.DBColumn("username", "varchar(20)", false);
        final org.knime.database.dialect.DBColumn[] dbColumns = new org.knime.database.dialect.DBColumn[]{userIdColumn, userNameColumn};

        final CreateTableParameters tableParameters = CreateTableParameters
            .builder(table, dbColumns, new DBUniqueConstraint[]{new DBUniqueConstraint("primarykey", new HashSet<>(Arrays.asList(userIdColumn)), true)})
            .build();

        final DBStructureManipulator structureManipulator = session.getDBStructureManipulator();
        structureManipulator.createTable(executionMonitor, tableParameters);
    }

}
