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

import static org.knime.database.TestResources.DB_WRITER_SINGLE_CSV_PATH;
import static org.knime.database.testing.framework.util.DataTableFromCSV.createDataTableMockFromCSV;
import static org.knime.database.testing.framework.util.ExecutionMonitors.calledOnCurrentThread;
import static org.knime.database.testing.framework.util.ExecutionMonitors.canceledExecutionExceptionAfterASpecifiedNumberOfCalls;

import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.ExecutionException;

import org.hamcrest.Matchers;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.CanceledExecutionException;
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
public class DBWriterSingleModeWithProblemsWithFailOnErrorDBTest extends AbstractParametrizedDBTest {

    private static final int BATCH_SIZE = 1;

    private static final boolean FAIL_ON_ERROR = true;

    @Rule
    public MockitoRule m_mockitoRule = MockitoJUnit.rule();

    @Rule
    public ExpectedException m_thrown = ExpectedException.none();

    @Mock
    private RowInput m_rowInput;

    @Mock
    private ExecutionMonitor m_executionMonitor;

    public DBWriterSingleModeWithProblemsWithFailOnErrorDBTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @Test(expected = SQLException.class)
    public void failInsertRowsToDatabase_whenTherePrimaryKeyDuplication() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DefaultDBTable table = new DefaultDBTable("users", "");
            DBWriterTestHelper.createTable(session, executionMonitor, table);

            final DataTableFromCSV dataTableFromCSV =
                createDataTableMockFromCSV(DB_WRITER_SINGLE_CSV_PATH + "insertWithPrimaryKeyDuplication.csv");
            final InputData inputData = dataTableFromCSV.getInputDataForWriter();
            final UIParameters uiParameters = new UIParameters(BATCH_SIZE, FAIL_ON_ERROR);
            final InsertParameters insertParameters = new InsertParameters(uiParameters, inputData,
                new String[]{"username", "userid"}, createKnimeToExternalMapping());

            final DBWriter dbWriter = session.getAgent(DBWriter.class);

            // when
            try {
                dbWriter.insert(executionMonitor, table, insertParameters);
            } catch (final SQLException e) {
                // then
                final int actualRowNumbers = getValidator().queryRowNumbers("users", "");
                Assert.assertThat(actualRowNumbers, Matchers.is(0));
                throw e;
            }
        }
    }

    @Test(expected = SQLException.class)
    public void failOnInsertRowsToDatabase_whenThereIsAnInvalidColumn() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DefaultDBTable table = new DefaultDBTable("users", "");
            DBWriterTestHelper.createTable(session, executionMonitor, table);

            final DataTableFromCSV dataTableFromCSV =
                createDataTableMockFromCSV(DB_WRITER_SINGLE_CSV_PATH + "insertInvalidColumn.csv");
            final InputData inputData = dataTableFromCSV.getInputDataForWriter();
            final UIParameters uiParameters = new UIParameters(BATCH_SIZE, FAIL_ON_ERROR);
            final InsertParameters insertParameters = new InsertParameters(uiParameters, inputData,
                new String[]{"username", "asd", "userid"}, createKnimeToExternalMapping());

            final DBWriter dbWriter = session.getAgent(DBWriter.class);

            // when
            dbWriter.insert(executionMonitor, table, insertParameters);
        }
    }

    @Test(expected = ExecutionException.class)
    public void failDeleteFromDatabase_whenInterruptTheRowPolling() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DefaultDBTable table = new DefaultDBTable("users", "");
            DBWriterTestHelper.createTable(session, executionMonitor, table);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);
            DBWriterTestHelper.insertData(executionMonitor, dbWriter, createKnimeToExternalMapping(), table,
                DB_WRITER_SINGLE_CSV_PATH + "insert.csv", BATCH_SIZE, FAIL_ON_ERROR);

            final DataTableFromCSV dataTableFromCSV =
                createDataTableMockFromCSV(DB_WRITER_SINGLE_CSV_PATH + "delete.csv");

            final List<DataRow> dataRowList = dataTableFromCSV.getDataRows();
            final DataTableSpec dataTableSpec = dataTableFromCSV.getDataTableSpec();
            Mockito.when(m_rowInput.getDataTableSpec()).thenReturn(dataTableSpec);
            Mockito.when(m_rowInput.poll()).thenReturn(dataRowList.get(0), dataRowList.get(1))
                .thenThrow(InterruptedException.class);

            final UIParameters uiParameters = new UIParameters(BATCH_SIZE, FAIL_ON_ERROR);
            final InputData inputData = new InputData(m_rowInput, -1L);

            final DeleteParameters deleteParameters = new DeleteParameters(uiParameters, inputData,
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

    @Test(expected = CanceledExecutionException.class)
    public void failUpdateDatabase_whenUserCancels() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DefaultDBTable table = new DefaultDBTable("users", "");
            DBWriterTestHelper.createTable(session, executionMonitor, table);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);
            DBWriterTestHelper.insertData(executionMonitor, dbWriter, createKnimeToExternalMapping(), table,
                DB_WRITER_SINGLE_CSV_PATH + "insert.csv", BATCH_SIZE, FAIL_ON_ERROR);

            final DataTableFromCSV dataTableFromCSV =
                createDataTableMockFromCSV(DB_WRITER_SINGLE_CSV_PATH + "update.csv");
            final InputData inputData = dataTableFromCSV.getInputDataForWriter();
            final UIParameters uiParameters = new UIParameters(BATCH_SIZE, FAIL_ON_ERROR);

            Mockito.doAnswer(canceledExecutionExceptionAfterASpecifiedNumberOfCalls(calledOnCurrentThread(), 2))
                .when(m_executionMonitor).checkCanceled();

            final UpdateParameters updateParameters = new UpdateParameters(uiParameters, inputData,
                new String[]{"username"}, new String[]{"userid"}, createKnimeToExternalMapping());

            // when
            try {
                dbWriter.update(m_executionMonitor, table, updateParameters);
            } catch (final CanceledExecutionException e) {
                // then
                int actualRowNumbers = getValidator().queryRowNumbers("users", "");
                Assert.assertThat(actualRowNumbers, Matchers.is(5));

                actualRowNumbers = getValidator().queryRowNumbers("users",
                    "WHERE " + session.getDialect().delimit("username") + " = 'Sarah'");
                Assert.assertThat(actualRowNumbers, Matchers.is(1));
                throw e;
            }
        }
    }

    @Test(expected = CanceledExecutionException.class)
    public void failMergeDatabase_whenUserCancels() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DefaultDBTable table = new DefaultDBTable("users", "");
            DBWriterTestHelper.createTable(session, executionMonitor, table);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);
            DBWriterTestHelper.insertData(executionMonitor, dbWriter, createKnimeToExternalMapping(), table,
                DB_WRITER_SINGLE_CSV_PATH + "insert.csv", BATCH_SIZE, FAIL_ON_ERROR);

            final DataTableFromCSV dataTableFromCSV =
                createDataTableMockFromCSV(DB_WRITER_SINGLE_CSV_PATH + "merge.csv");
            final InputData inputData = dataTableFromCSV.getInputDataForWriter();
            final UIParameters uiParameters = new UIParameters(BATCH_SIZE, FAIL_ON_ERROR);

            Mockito.doAnswer(canceledExecutionExceptionAfterASpecifiedNumberOfCalls(calledOnCurrentThread(), 2))
                .when(m_executionMonitor).checkCanceled();

            final MergeParameters mergeParameters = new MergeParameters(uiParameters, inputData,
                new String[]{"username"}, new String[]{"userid"}, createKnimeToExternalMapping());

            // when
            try {
                dbWriter.update(m_executionMonitor, table, mergeParameters);
            } catch (final CanceledExecutionException e) {
                // then
                int actualRowNumbers = getValidator().queryRowNumbers("users", "");
                Assert.assertThat(actualRowNumbers, Matchers.is(5));

                actualRowNumbers = getValidator().queryRowNumbers("users",
                    "WHERE " + session.getDialect().delimit("username") + " = 'Sarah'");
                Assert.assertThat(actualRowNumbers, Matchers.is(1));
                throw e;
            }
        }
    }

}
