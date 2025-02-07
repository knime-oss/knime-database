/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME AG, Zurich, Switzerland
 *  Website: http://www.knime.com; Email: contact@knime.com
 *
 *  This program is free software; you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License, Version 3, as
 *  published by the Free Software Foundation.
 *
 *  This program is distributed in the hope that it will be useful, but
 *  WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with this program; if not, see <http://www.gnu.org/licenses>.
 *
 *  Additional permission under GNU GPL version 3 section 7:
 *
 *  KNIME interoperates with ECLIPSE solely via ECLIPSE's plug-in APIs.
 *  Hence, KNIME and ECLIPSE are both independent programs and are not
 *  derived from each other. Should, however, the interpretation of the
 *  GNU GPL Version 3 ("License") under any applicable laws result in
 *  KNIME and ECLIPSE being a combined program, KNIME AG herewith grants
 *  you the additional permission to use and propagate KNIME together with
 *  ECLIPSE with only the license terms in place for ECLIPSE applying to
 *  ECLIPSE and the GNU GPL Version 3 applying for KNIME, provided the
 *  license terms of ECLIPSE themselves allow for the respective use and
 *  propagation of ECLIPSE together with KNIME.
 *
 *  Additional permission relating to nodes for KNIME that extend the Node
 *  Extension (and in particular that are based on subclasses of NodeModel,
 *  NodeDialog, and NodeView) and that only interoperate with KNIME through
 *  standard APIs ("Nodes"):
 *  Nodes are deemed to be separate and independent programs and to not be
 *  covered works.  Notwithstanding anything to the contrary in the
 *  License, the License does not apply to Nodes, you are not required to
 *  license Nodes under the License, and you are granted a license to
 *  prepare and propagate Nodes, in each case even if such Nodes are
 *  propagated with or for interoperation with KNIME.  The owner of a Node
 *  may freely choose the license terms applicable to such Node, including
 *  when such Node is propagated with or for interoperation with KNIME.
 * ---------------------------------------------------------------------
 */

package org.knime.database.agent.writer;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.knime.database.TestResources.DB_WRITER_BATCH_CSV_PATH;
import static org.knime.database.testing.framework.util.DataTableFromCSV.createDataTableMockFromCSV;

import java.util.List;
import java.util.concurrent.ExecutionException;

import org.hamcrest.Matchers;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.streamable.RowInput;
import org.knime.database.SQLCommand;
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

    private static int counter = 0;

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
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {
            final DefaultDBTable table = createNewTable();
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
            int actualRowNumbers = getValidator().queryRowNumbers(table.getName(), "");
            assertThat(actualRowNumbers, Matchers.is(5));

            actualRowNumbers = getValidator().queryRowNumbers(table.getName(),
                String.format("WHERE %s='Steve'", createUsernameColumn(session)));
            assertThat(actualRowNumbers, Matchers.is(1));
        }
    }

    @Test
    public void canManipulateRowsInDatabase() throws Exception {
        // given
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {
            final DefaultDBTable table = createNewTable();
            DBWriterTestHelper.createTable(session, executionMonitor, table);

            final DataTableFromCSV dataTableFromCSV =
                createDataTableMockFromCSV(DB_WRITER_BATCH_CSV_PATH + "insert.csv");
            final InputData inputData = dataTableFromCSV.getInputDataForWriter();

            final UIParameters uiParameters = new UIParameters(BATCH_SIZE, FAIL_ON_ERROR);
            final SQLCommand sqlCommand = new SQLCommand(
                "INSERT INTO " + session.getDialect().createFullName(table) + " VALUES(?,?)");
            final ParameterizedWriteParameters insertParameters = new ParameterizedWriteParameters(sqlCommand,
                List.of("userid", "username"), uiParameters, inputData, createKnimeToExternalMapping());

            final DBWriter dbWriter = session.getAgent(DBWriter.class);

            // when
            dbWriter.manipulate(executionMonitor, insertParameters);

            // then
            int actualRowNumbers = getValidator().queryRowNumbers(table.getName(), "");
            assertThat(actualRowNumbers, Matchers.is(5));

            actualRowNumbers = getValidator().queryRowNumbers(table.getName(),
                String.format("WHERE %s='Steve'", createUsernameColumn(session)));
            assertThat(actualRowNumbers, Matchers.is(1));
        }
    }

    @Test
    public void canDeleteFromDatabase_whenRowCountIsGreaterThanBatchSize() throws Exception {
        // given
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {
            final DefaultDBTable table = createNewTable();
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
            int actualRowNumbers = getValidator().queryRowNumbers(table.getName(), "");
            assertThat(actualRowNumbers, Matchers.is(3));
            final String usernameColumn = createUsernameColumn(session);
            actualRowNumbers = getValidator().queryRowNumbers(table.getName(),
                String.format("WHERE %s='John' or %s='Tiffany'", usernameColumn, usernameColumn));
            assertThat(actualRowNumbers, Matchers.is(0));
        }
    }

    @Test
    public void canDeleteFromDatabase_whenRowCountIsLessThanBatchSize() throws Exception {
        // given
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {
            final DefaultDBTable table = createNewTable();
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
            int actualRowNumbers = getValidator().queryRowNumbers(table.getName(), "");
            assertThat(actualRowNumbers, Matchers.is(4));

            actualRowNumbers =
                getValidator().queryRowNumbers(table.getName(), String.format(createUsernameWhere(session, "John")));
            assertThat(actualRowNumbers, Matchers.is(0));
        }
    }

    @Test(expected = ExecutionException.class)
    public void canDeleteFromDatabase_whenInterruptTheRowPolling() throws Exception {
        // given
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {
            final DefaultDBTable table = createNewTable();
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
                final int actualRowNumbers = getValidator().queryRowNumbers(table.getName(), "");
                assertThat(actualRowNumbers, Matchers.is(5));
                throw e;
            }
        }
    }

    @Test
    public void canUpdateDatabase_whenRowCountIsGreaterThanBatchSize() throws Exception {
        // given
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {
            final DefaultDBTable table = createNewTable();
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
            int actualRowNumbers = getValidator().queryRowNumbers(table.getName(), "");
            assertThat(actualRowNumbers, Matchers.is(5));

            actualRowNumbers = getValidator().queryRowNumbers(table.getName(), createUsernameWhere(session, "Sarah"));
            assertThat(actualRowNumbers, Matchers.is(2));

            actualRowNumbers = getValidator().queryRowNumbers(table.getName(), createUsernameWhere(session, "William"));
            assertThat(actualRowNumbers, Matchers.is(1));

            actualRowNumbers = getValidator().queryRowNumbers(table.getName(), createUsernameWhere(session, "Emma"));
            assertThat(actualRowNumbers, Matchers.is(0));
        }
    }

    @Test
    public void canUpdateDatabase_whenRowCountIsLessThanBatchSize() throws Exception {
        // given
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {
            final DefaultDBTable table = createNewTable();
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
            int actualRowNumbers = getValidator().queryRowNumbers(table.getName(), "");
            assertThat(actualRowNumbers, Matchers.is(5));

            actualRowNumbers = getValidator().queryRowNumbers(table.getName(), createUsernameWhere(session, "Sarah"));
            assertThat(actualRowNumbers, Matchers.is(2));

            actualRowNumbers = getValidator().queryRowNumbers(table.getName(), createUsernameWhere(session, "Tiffany"));
            assertThat(actualRowNumbers, Matchers.is(1));
        }
    }

    @Test
    public void canMergeDatabase() throws Exception {
        // given
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {
            final DefaultDBTable table = createNewTable();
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
            int actualRowNumbers = getValidator().queryRowNumbers(table.getName(), "");
            assertThat(actualRowNumbers, Matchers.is(6));

            actualRowNumbers = getValidator().queryRowNumbers(table.getName(), createUsernameWhere(session, "Sarah"));
            assertThat(actualRowNumbers, Matchers.is(3));
        }
    }

    @Test
    public void canMergeDatabase_withAdditionalColumns() throws Exception {
        //AP-16598
        // given
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {
            final DefaultDBTable table = createNewTable();
            DBWriterTestHelper.createTable(session, executionMonitor, table);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);
            DBWriterTestHelper.insertData(executionMonitor, dbWriter, createKnimeToExternalMapping(), table,
                DB_WRITER_BATCH_CSV_PATH + "insert.csv", BATCH_SIZE, FAIL_ON_ERROR);

            final DataTableFromCSV dataTableFromCSV =
                createDataTableMockFromCSV(DB_WRITER_BATCH_CSV_PATH + "mergeAdditionalColumns.csv");
            final InputData inputData = dataTableFromCSV.getInputDataForWriter();
            final UIParameters uiParameters = new UIParameters(BATCH_SIZE, FAIL_ON_ERROR);

            final MergeParameters mergeParameters = new MergeParameters(uiParameters, inputData,
                new String[]{"username"}, new String[]{"userid"}, createKnimeToExternalMapping());

            // when
            dbWriter.merge(executionMonitor, table, mergeParameters);

            // then
            int actualRowNumbers = getValidator().queryRowNumbers(table.getName(), "");
            assertThat(actualRowNumbers, Matchers.is(9));

            actualRowNumbers = getValidator().queryRowNumbers(table.getName(), createUsernameWhere(session, "Sarah"));
            assertThat(actualRowNumbers, Matchers.is(7));
        }
    }

    @Test
    public void canMergeDatabase_withPrimaryKeyProblemsInTheSameBatch() throws Exception {
        // given
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {
            final DefaultDBTable table = createNewTable();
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
            int actualRowNumbers = getValidator().queryRowNumbers(table.getName(), "");
            assertThat(actualRowNumbers, Matchers.is(6));

            actualRowNumbers = getValidator().queryRowNumbers(table.getName(), createUsernameWhere(session, "Sarah"));
            assertThat(actualRowNumbers, Matchers.is(2));
        }
    }

    private static String createUsernameColumn(final CloseableDBSession session) {
        return session.getDialect().delimit("username");
    }

    private static String createUsernameWhere(final CloseableDBSession session, final String username) {
        return String.format("WHERE %s = '%s'", createUsernameColumn(session), username);
    }

    private static DefaultDBTable createNewTable() {
        //SQLIte has a problem with cleaning-up so we create a new table name every time this method is
        //called just in case
        return new DefaultDBTable("users_" + counter++, "");
    }

}
