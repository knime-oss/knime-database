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

import java.util.List;
import java.util.concurrent.ExecutionException;

import org.hamcrest.Matchers;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.streamable.RowInput;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.session.CloseableDBSession;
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
 * @author Mor Kalla
 */
@SuppressWarnings("javadoc")
public class DBWriterBatchModeDBTest extends AbstractParametrizedDBTest {

    private static final int BATCH_SIZE = 3;

    private static final boolean FAIL_ON_ERROR = false;

    @Rule
    public MockitoRule m_mockitoRule = MockitoJUnit.rule();

    @Rule
    public ExpectedException m_thrown = ExpectedException.none();

    @Mock
    private RowInput m_rowInput;

    @Mock
    private InputData m_inputData;

    public DBWriterBatchModeDBTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @Test
    public void canInsertRowsToDatabase() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DefaultDBTable table = new DefaultDBTable("users", "");
            DBWriterTestHelper.createTable(session, executionMonitor, table);

            final DataTableFromCSV dataTableFromCSV =
                createDataTableMockFromCSV(DB_WRITER_BATCH_CSV_PATH + "insert.csv");
            final InputData inputData = dataTableFromCSV.getInputDataForWriter();
            final UIParameters uiParameters = new UIParameters(BATCH_SIZE, FAIL_ON_ERROR);

            final InsertParameters insertParameters = new InsertParameters(uiParameters, inputData,
                new String[]{"userid", "username"}, createKnimeToExternalMapping());

            final DBWriter dbWriter = session.getAgent(DBWriter.class);

            // when
            dbWriter.insert(executionMonitor, table, insertParameters);

            // then
            int actualRowNumbers = getValidator().queryRowNumbers("users", "");
            Assert.assertThat(actualRowNumbers, Matchers.is(5));

            actualRowNumbers = getValidator().queryRowNumbers("users",
                String.format("WHERE %s='Steve'", createUsernameColumn(session)));
            Assert.assertThat(actualRowNumbers, Matchers.is(1));
        }
    }

    @Test
    public void canDeleteFromDatabase_whenRowCountIsGreaterThanBatchSize() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DefaultDBTable table = new DefaultDBTable("users", "");
            DBWriterTestHelper.createTable(session, executionMonitor, table);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);
            DBWriterTestHelper.insertData(executionMonitor, dbWriter, createKnimeToExternalMapping(), table,
                DB_WRITER_BATCH_CSV_PATH + "insert.csv", BATCH_SIZE, FAIL_ON_ERROR);

            final DataTableFromCSV dataTableFromCSV =
                createDataTableMockFromCSV(DB_WRITER_BATCH_CSV_PATH + "deleteRowCountGreaterThanBatchSize.csv");
            final InputData inputData = dataTableFromCSV.getInputDataForWriter();
            final UIParameters uiParameters = new UIParameters(BATCH_SIZE, FAIL_ON_ERROR);
            final DeleteParameters deleteParameters = new DeleteParameters(uiParameters, inputData,
                new String[]{"userid", "username"}, createKnimeToExternalMapping());

            // when
            dbWriter.delete(executionMonitor, table, deleteParameters);

            // then
            int actualRowNumbers = getValidator().queryRowNumbers("users", "");
            Assert.assertThat(actualRowNumbers, Matchers.is(3));
            final String usernameColumn = createUsernameColumn(session);
            actualRowNumbers = getValidator().queryRowNumbers("users",
                String.format("WHERE %s='John' or %s='Tiffany'", usernameColumn, usernameColumn));
            Assert.assertThat(actualRowNumbers, Matchers.is(0));
        }
    }

    @Test
    public void canDeleteFromDatabase_whenRowCountIsLessThanBatchSize() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DefaultDBTable table = new DefaultDBTable("users", "");
            DBWriterTestHelper.createTable(session, executionMonitor, table);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);
            DBWriterTestHelper.insertData(executionMonitor, dbWriter, createKnimeToExternalMapping(), table,
                DB_WRITER_BATCH_CSV_PATH + "insert.csv", BATCH_SIZE, FAIL_ON_ERROR);

            final DataTableFromCSV dataTableFromCSV =
                createDataTableMockFromCSV(DB_WRITER_BATCH_CSV_PATH + "deleteRowCountLessThanBatchSize.csv");
            final InputData inputData = dataTableFromCSV.getInputDataForWriter();
            final UIParameters uiParameters = new UIParameters(BATCH_SIZE, FAIL_ON_ERROR);
            final DeleteParameters deleteParameters = new DeleteParameters(uiParameters, inputData,
                new String[]{"userid", "username"}, createKnimeToExternalMapping());

            // when
            dbWriter.delete(executionMonitor, table, deleteParameters);

            // then
            int actualRowNumbers = getValidator().queryRowNumbers("users", "");
            Assert.assertThat(actualRowNumbers, Matchers.is(4));

            actualRowNumbers =
                getValidator().queryRowNumbers("users", String.format(createUsernameWhere(session, "John")));
            Assert.assertThat(actualRowNumbers, Matchers.is(0));
        }
    }

    @Test(expected = ExecutionException.class)
    public void canDeleteFromDatabase_whenInterruptTheRowPolling() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DefaultDBTable table = new DefaultDBTable("users", "");
            DBWriterTestHelper.createTable(session, executionMonitor, table);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);
            DBWriterTestHelper.insertData(executionMonitor, dbWriter, createKnimeToExternalMapping(), table,
                DB_WRITER_BATCH_CSV_PATH + "insert.csv", BATCH_SIZE, FAIL_ON_ERROR);

            final DataTableFromCSV dataTableFromCSV =
                createDataTableMockFromCSV(DB_WRITER_BATCH_CSV_PATH + "deleteRowCountLessThanBatchSize.csv");

            final List<DataRow> dataRowList = dataTableFromCSV.getDataRows();
            final DataTableSpec dataTableSpec = dataTableFromCSV.getDataTableSpec();

            final UIParameters uiParameters = new UIParameters(BATCH_SIZE, FAIL_ON_ERROR);

            Mockito.when(m_inputData.getRowInput()).thenReturn(m_rowInput);
            Mockito.when(m_inputData.getRowCount()).thenReturn(-1L);

            Mockito.when(m_rowInput.getDataTableSpec()).thenReturn(dataTableSpec);
            Mockito.when(m_rowInput.poll()).thenReturn(dataRowList.get(0)).thenThrow(InterruptedException.class);

            final DeleteParameters deleteParameters = new DeleteParameters(uiParameters, m_inputData,
                new String[]{"userid", "username"}, createKnimeToExternalMapping());
            // when
            try {
                dbWriter.delete(executionMonitor, table, deleteParameters);
            } catch (final ExecutionException e) {
                // then
                final int actualRowNumbers = getValidator().queryRowNumbers("users", "");
                Assert.assertThat(actualRowNumbers, Matchers.is(5));
                throw e;
            }
        }
    }

    @Test
    public void canUpdateDatabase_whenRowCountIsGreaterThanBatchSize() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DefaultDBTable table = new DefaultDBTable("users", "");
            DBWriterTestHelper.createTable(session, executionMonitor, table);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);
            DBWriterTestHelper.insertData(executionMonitor, dbWriter, createKnimeToExternalMapping(), table,
                DB_WRITER_BATCH_CSV_PATH + "insert.csv", BATCH_SIZE, FAIL_ON_ERROR);

            final DataTableFromCSV dataTableFromCSV =
                createDataTableMockFromCSV(DB_WRITER_BATCH_CSV_PATH + "updateRowCountGreaterThanBatchSize.csv");
            final InputData inputData = dataTableFromCSV.getInputDataForWriter();
            final UIParameters uiParameters = new UIParameters(BATCH_SIZE, FAIL_ON_ERROR);

            final UpdateParameters updateParameters = new UpdateParameters(uiParameters, inputData,
                new String[]{"username"}, new String[]{"userid"}, createKnimeToExternalMapping());

            // when
            dbWriter.update(executionMonitor, table, updateParameters);

            // then
            int actualRowNumbers = getValidator().queryRowNumbers("users", "");
            Assert.assertThat(actualRowNumbers, Matchers.is(5));

            actualRowNumbers = getValidator().queryRowNumbers("users", createUsernameWhere(session, "Sarah"));
            Assert.assertThat(actualRowNumbers, Matchers.is(2));

            actualRowNumbers = getValidator().queryRowNumbers("users", createUsernameWhere(session, "William"));
            Assert.assertThat(actualRowNumbers, Matchers.is(1));

            actualRowNumbers = getValidator().queryRowNumbers("users", createUsernameWhere(session, "Emma"));
            Assert.assertThat(actualRowNumbers, Matchers.is(0));
        }
    }

    @Test
    public void canUpdateDatabase_whenRowCountIsLessThanBatchSize() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DefaultDBTable table = new DefaultDBTable("users", "");
            DBWriterTestHelper.createTable(session, executionMonitor, table);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);
            DBWriterTestHelper.insertData(executionMonitor, dbWriter, createKnimeToExternalMapping(), table,
                DB_WRITER_BATCH_CSV_PATH + "insert.csv", BATCH_SIZE, FAIL_ON_ERROR);

            final DataTableFromCSV dataTableFromCSV =
                createDataTableMockFromCSV(DB_WRITER_BATCH_CSV_PATH + "updateRowCountLessThanBatchSize.csv");
            final InputData inputData = dataTableFromCSV.getInputDataForWriter();
            final UIParameters uiParameters = new UIParameters(BATCH_SIZE, FAIL_ON_ERROR);

            final UpdateParameters updateParameters = new UpdateParameters(uiParameters, inputData,
                new String[]{"username"}, new String[]{"userid"}, createKnimeToExternalMapping());

            // when
            dbWriter.update(executionMonitor, table, updateParameters);

            // then
            int actualRowNumbers = getValidator().queryRowNumbers("users", "");
            Assert.assertThat(actualRowNumbers, Matchers.is(5));

            actualRowNumbers = getValidator().queryRowNumbers("users", createUsernameWhere(session, "Sarah"));
            Assert.assertThat(actualRowNumbers, Matchers.is(2));

            actualRowNumbers = getValidator().queryRowNumbers("users", createUsernameWhere(session, "Tiffany"));
            Assert.assertThat(actualRowNumbers, Matchers.is(1));
        }
    }

    @Test
    public void canMergeDatabase() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DefaultDBTable table = new DefaultDBTable("users", "");
            DBWriterTestHelper.createTable(session, executionMonitor, table);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);
            DBWriterTestHelper.insertData(executionMonitor, dbWriter, createKnimeToExternalMapping(), table,
                DB_WRITER_BATCH_CSV_PATH + "insert.csv", BATCH_SIZE, FAIL_ON_ERROR);

            final DataTableFromCSV dataTableFromCSV =
                createDataTableMockFromCSV(DB_WRITER_BATCH_CSV_PATH + "merge.csv");
            final InputData inputData = dataTableFromCSV.getInputDataForWriter();
            final UIParameters uiParameters = new UIParameters(BATCH_SIZE, FAIL_ON_ERROR);

            final MergeParameters mergeParameters = new MergeParameters(uiParameters, inputData,
                new String[]{"username"}, new String[]{"userid"}, createKnimeToExternalMapping());

            // when
            dbWriter.merge(executionMonitor, table, mergeParameters);

            // then
            int actualRowNumbers = getValidator().queryRowNumbers("users", "");
            Assert.assertThat(actualRowNumbers, Matchers.is(6));

            actualRowNumbers = getValidator().queryRowNumbers("users", createUsernameWhere(session, "Sarah"));
            Assert.assertThat(actualRowNumbers, Matchers.is(3));
        }
    }

    @Test
    public void canMergeDatabase_withPrimaryKeyProblemsInTheSameBatch() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DefaultDBTable table = new DefaultDBTable("users", "");
            DBWriterTestHelper.createTable(session, executionMonitor, table);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);
            DBWriterTestHelper.insertData(executionMonitor, dbWriter, createKnimeToExternalMapping(), table,
                DB_WRITER_BATCH_CSV_PATH + "insert.csv", BATCH_SIZE, FAIL_ON_ERROR);

            final DataTableFromCSV dataTableFromCSV =
                createDataTableMockFromCSV(DB_WRITER_BATCH_CSV_PATH + "mergeWithDoubleInsertion.csv");
            final InputData inputData = dataTableFromCSV.getInputDataForWriter();
            final UIParameters uiParameters = new UIParameters(BATCH_SIZE, FAIL_ON_ERROR);

            final MergeParameters mergeParameters = new MergeParameters(uiParameters, inputData,
                new String[]{"username"}, new String[]{"userid"}, createKnimeToExternalMapping());

            // when
            dbWriter.merge(executionMonitor, table, mergeParameters);

            // then
            int actualRowNumbers = getValidator().queryRowNumbers("users", "");
            Assert.assertThat(actualRowNumbers, Matchers.is(6));

            actualRowNumbers = getValidator().queryRowNumbers("users", createUsernameWhere(session, "Sarah"));
            Assert.assertThat(actualRowNumbers, Matchers.is(2));
        }
    }

    private static String createUsernameColumn(final CloseableDBSession session) {
        return session.getDialect().delimit("username");
    }

    private static String createUsernameWhere(final CloseableDBSession session, final String username) {
        return String.format("WHERE %s = '%s'", createUsernameColumn(session), username);
    }

}
