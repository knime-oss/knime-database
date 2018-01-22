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

package org.knime.database.writer;

import static org.knime.database.TestResources.DB_WRITER_SINGLE_CSV_PATH;
import static org.knime.database.testing.framework.util.DataTableFromCSV.createDataTableMockFromCSV;

import java.sql.SQLException;
import java.util.Arrays;
import java.util.HashSet;

import org.hamcrest.Matchers;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.streamable.RowInput;
import org.knime.database.agent.metadata.impl.model.DBTableName;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.agent.writer.DeleteParameters;
import org.knime.database.agent.writer.InsertParameters;
import org.knime.database.agent.writer.MergeParameters;
import org.knime.database.agent.writer.UpdateParameters;
import org.knime.database.agent.writer.impl.DefaultRowInput;
import org.knime.database.api.structure.DBStructureManipulator;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.session.DBSession;
import org.knime.database.structure.CreateTableParameters;
import org.knime.database.structure.DBKey;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;
import org.knime.database.testing.framework.util.DataTableFromCSV;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
@SuppressWarnings({"javadoc", "boxing"})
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
        try (final CloseableDBSession session = DBSessionTestHelper.createDBSession(m_database)) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DBTableName table = new DBTableName("users", "");
            createTable(session, executionMonitor, table);

            final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV(DB_WRITER_SINGLE_CSV_PATH + "insert.csv");
            final DefaultRowInput rowInput = new DefaultRowInput(dataTableFromCSV.getDataTableSpec(), dataTableFromCSV.getDataRows());
            final InsertParameters insertParameters = new InsertParameters(BATCH_SIZE, FAIL_ON_ERROR, rowInput);

            final DBWriter dbWriter = session.getDBWriter();

            // when
            dbWriter.insert(executionMonitor, table, insertParameters);

            // then
            int actualRowNumbers = m_database.getValidator().queryRowNumbers("users", "");
            Assert.assertThat(actualRowNumbers, Matchers.is(5));

            actualRowNumbers = m_database.getValidator().queryRowNumbers("users", "WHERE \"username\"='Steve'");
            Assert.assertThat(actualRowNumbers, Matchers.is(1));
        }
    }

    @Test
    public void canDeleteFromDatabase() throws Exception {
        // given
        try (final CloseableDBSession session = DBSessionTestHelper.createDBSession(m_database)) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DBTableName table = new DBTableName("users", "");
            createTable(session, executionMonitor, table);

            DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV(DB_WRITER_SINGLE_CSV_PATH + "insert.csv");
            DefaultRowInput rowInput = new DefaultRowInput(dataTableFromCSV.getDataTableSpec(), dataTableFromCSV.getDataRows());
            final InsertParameters insertParameters = new InsertParameters(BATCH_SIZE, FAIL_ON_ERROR, rowInput);

            final DBWriter dbWriter = session.getDBWriter();

            dbWriter.insert(executionMonitor, table, insertParameters);

            dataTableFromCSV = createDataTableMockFromCSV(DB_WRITER_SINGLE_CSV_PATH + "delete.csv");
            rowInput = new DefaultRowInput(dataTableFromCSV.getDataTableSpec(), dataTableFromCSV.getDataRows());
            final DeleteParameters deleteParameters = new DeleteParameters(BATCH_SIZE, FAIL_ON_ERROR, rowInput, new String[]{"userid", "username"});

            // when
            dbWriter.delete(executionMonitor, table, deleteParameters);

            // then
            int actualRowNumbers = m_database.getValidator().queryRowNumbers("users", "");
            Assert.assertThat(actualRowNumbers, Matchers.is(4));

            actualRowNumbers = m_database.getValidator().queryRowNumbers("users", "WHERE \"username\"='John'");
            Assert.assertThat(actualRowNumbers, Matchers.is(0));
        }
    }

    @Test
    public void canUpdateDatabase() throws Exception {
        // given
        try (final CloseableDBSession session = DBSessionTestHelper.createDBSession(m_database)) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DBTableName table = new DBTableName("users", "");
            createTable(session, executionMonitor, table);

            DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV(DB_WRITER_SINGLE_CSV_PATH + "insert.csv");
            DefaultRowInput rowInput = new DefaultRowInput(dataTableFromCSV.getDataTableSpec(), dataTableFromCSV.getDataRows());
            final InsertParameters insertParameters = new InsertParameters(BATCH_SIZE, FAIL_ON_ERROR, rowInput);

            final DBWriter dbWriter = session.getDBWriter();

            dbWriter.insert(executionMonitor, table, insertParameters);

            dataTableFromCSV = createDataTableMockFromCSV(DB_WRITER_SINGLE_CSV_PATH + "update.csv");
            rowInput = new DefaultRowInput(dataTableFromCSV.getDataTableSpec(), dataTableFromCSV.getDataRows());

            final UpdateParameters updateParameters =
                new UpdateParameters(BATCH_SIZE, FAIL_ON_ERROR, rowInput, new String[]{"username"}, new String[]{"userid"});

            // when
            dbWriter.update(executionMonitor, table, updateParameters);

            // then
            int actualRowNumbers = m_database.getValidator().queryRowNumbers("users", "");
            Assert.assertThat(actualRowNumbers, Matchers.is(5));

            actualRowNumbers = m_database.getValidator().queryRowNumbers("users", "WHERE \"username\" = 'Sarah'");
            Assert.assertThat(actualRowNumbers, Matchers.is(2));
        }
    }

    @Test
    public void canMergeDatabase() throws Exception {
        // given
        try (final CloseableDBSession session = DBSessionTestHelper.createDBSession(m_database)) {

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DBTableName table = new DBTableName("users", "");

            createTable(session, executionMonitor, table);

            DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV(DB_WRITER_SINGLE_CSV_PATH + "insert.csv");
            DefaultRowInput rowInput = new DefaultRowInput(dataTableFromCSV.getDataTableSpec(), dataTableFromCSV.getDataRows());
            final InsertParameters insertParameters = new InsertParameters(BATCH_SIZE, FAIL_ON_ERROR, rowInput);

            final DBWriter dbWriter = session.getDBWriter();

            dbWriter.insert(executionMonitor, table, insertParameters);

            dataTableFromCSV = createDataTableMockFromCSV(DB_WRITER_SINGLE_CSV_PATH + "merge.csv");
            rowInput = new DefaultRowInput(dataTableFromCSV.getDataTableSpec(), dataTableFromCSV.getDataRows());

            final MergeParameters mergeParameters = new MergeParameters(BATCH_SIZE, FAIL_ON_ERROR, rowInput, new String[]{"username"}, new String[]{"userid"});

            // when
            dbWriter.merge(executionMonitor, table, mergeParameters);

            // then
            int actualRowNumbers = m_database.getValidator().queryRowNumbers("users", "");
            Assert.assertThat(actualRowNumbers, Matchers.is(6));

            actualRowNumbers = m_database.getValidator().queryRowNumbers("users", "WHERE \"username\" = 'Sarah'");
            Assert.assertThat(actualRowNumbers, Matchers.is(3));
        }
    }

    private void createTable(final DBSession session, final ExecutionMonitor executionMonitor, final DBTableName table)
        throws CanceledExecutionException, SQLException {

        final org.knime.database.structure.DBColumn userIdColumn = new org.knime.database.structure.DBColumn("userid", "INTEGER", false);
        final org.knime.database.structure.DBColumn userNameColumn = new org.knime.database.structure.DBColumn("username", "varchar(20)", false);
        final org.knime.database.structure.DBColumn[] dbColumns = new org.knime.database.structure.DBColumn[]{userIdColumn, userNameColumn};

        final CreateTableParameters tableParameters =
            CreateTableParameters.builder(table, dbColumns, new DBKey[]{new DBKey("primarykey", new HashSet<>(Arrays.asList(userIdColumn)), true)}).build();

        final DBStructureManipulator structureManipulator = session.getDBStructureManipulator();
        structureManipulator.createTable(executionMonitor, tableParameters);

    }

}
