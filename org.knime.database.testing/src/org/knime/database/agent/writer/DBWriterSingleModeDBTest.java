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

import org.hamcrest.Matchers;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.streamable.RowInput;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;
import org.knime.database.testing.framework.util.DataTableFromCSV;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

/**
 *
 * @author Mor Kalla
 */
@SuppressWarnings("javadoc")
public class DBWriterSingleModeDBTest extends AbstractParametrizedDBTest {

    private static final int BATCH_SIZE = 1;

    private static final boolean FAIL_ON_ERROR = false;

    @Rule
    public MockitoRule m_mockitoRule = MockitoJUnit.rule();

    @Rule
    public ExpectedException m_thrown = ExpectedException.none();

    @Mock
    private RowInput m_rowInput;

    public DBWriterSingleModeDBTest(final String testsetName, final Database<?> database) {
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
                createDataTableMockFromCSV(DB_WRITER_SINGLE_CSV_PATH + "insert.csv");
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

            actualRowNumbers = getValidator().queryRowNumbers("users", createUsernameWhere(session, "Steve"));
            Assert.assertThat(actualRowNumbers, Matchers.is(1));
        }
    }

    @Test
    public void canDeleteFromDatabase() throws Exception {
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
            final InputData inputData = dataTableFromCSV.getInputDataForWriter();
            final UIParameters uiParameters = new UIParameters(BATCH_SIZE, FAIL_ON_ERROR);
            final DeleteParameters deleteParameters = new DeleteParameters(uiParameters, inputData,
                new String[]{"userid", "username"}, createKnimeToExternalMapping());

            // when
            dbWriter.delete(executionMonitor, table, deleteParameters);

            // then
            int actualRowNumbers = getValidator().queryRowNumbers("users", "");
            Assert.assertThat(actualRowNumbers, Matchers.is(4));

            actualRowNumbers = getValidator().queryRowNumbers("users", createUsernameWhere(session, "John"));
            Assert.assertThat(actualRowNumbers, Matchers.is(0));
        }
    }

    @Test
    public void canUpdateDatabase() throws Exception {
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

            final UpdateParameters updateParameters = new UpdateParameters(uiParameters, inputData,
                new String[]{"username"}, new String[]{"userid"}, createKnimeToExternalMapping());

            // when
            dbWriter.update(executionMonitor, table, updateParameters);

            // then
            int actualRowNumbers = getValidator().queryRowNumbers("users", "");
            Assert.assertThat(actualRowNumbers, Matchers.is(5));

            actualRowNumbers = getValidator().queryRowNumbers("users", createUsernameWhere(session, "Sarah"));
            Assert.assertThat(actualRowNumbers, Matchers.is(2));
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
                DB_WRITER_SINGLE_CSV_PATH + "insert.csv", BATCH_SIZE, FAIL_ON_ERROR);

            final DataTableFromCSV dataTableFromCSV =
                createDataTableMockFromCSV(DB_WRITER_SINGLE_CSV_PATH + "merge.csv");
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

    private static String createUsernameColumn(final CloseableDBSession session) {
        return session.getDialect().delimit("username");
    }

    private static String createUsernameWhere(final CloseableDBSession session, final String username) {
        return String.format("WHERE %s = '%s'", createUsernameColumn(session), username);
    }
}
