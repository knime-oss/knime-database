/*
 * ------------------------------------------------------------------------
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
 * ------------------------------------------------------------------------
 */

package org.knime.database.functional;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.knime.database.TestResources.DB_WRITER_NO_CAT_CSV_PATH;
import static org.knime.database.testing.framework.util.DBTestHelper.EXECUTION_MONITOR;
import static org.knime.database.testing.framework.util.DBTestHelper.FILE_STORE_FACTORY_CREATOR;
import static org.knime.database.testing.framework.util.DBTestHelper.getIntegerFor;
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

import org.junit.Ignore;
import org.junit.Test;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.streamable.RowInput;
import org.knime.database.DBDataObject;
import org.knime.database.SQLQuery;
import org.knime.database.TestResources;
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
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBUniqueConstraint;
import org.knime.database.extension.msaccess.MSAccess;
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
import org.knime.database.testing.framework.util.DefaultRowInput;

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
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            final DefaultDBTable table = new DefaultDBTable("user1", "");
            final DBColumn userIdColumn = new DBColumn("userid", getIntegerFor(session), false);
            final DBColumn userNameColumn = new DBColumn("username", "varchar(20)", false);
            final DBColumn[] dbColumns = new DBColumn[]{userIdColumn, userNameColumn};

            final CreateTableParameters tableParameters = CreateTableParameters
                .builder(table, dbColumns,
                    new DBUniqueConstraint[]{
                        new DBUniqueConstraint("primarykey", new HashSet<>(Arrays.asList(userIdColumn)), true)})
                .build();
            final DBStructureManipulator structureManipulator = session.getAgent(DBStructureManipulator.class);
            structureManipulator.createTable(EXECUTION_MONITOR, tableParameters);

            final ExecuteParameters executeParameters =
                makeDataFromCSVFile(DB_WRITER_NO_CAT_CSV_PATH + "insertDuplicateErrors.csv");

            final UIParameters uiParameters = new UIParameters(3, false);
            final InputData inputData = new InputData(executeParameters.getRowInput(), -1L);
            final InsertParameters insertParameters = new InsertParameters(uiParameters, inputData,
                new String[]{"userid", "username"}, createKnimeToExternalMapping());

            final DBWriter dbWriter = session.getAgent(DBWriter.class);

            // when
            dbWriter.insert(EXECUTION_MONITOR, table, insertParameters);

            // then
            final Map<Integer, List<String>> readedData =
                readData(session, createSelectColumnsQuery(session.getDialect()));
            // FIXME (AP-10101): The double parsing is only necessary with the new mapping framework.
            final List<Integer> userIdColumnData =
                readedData.get(0).stream().map(Double::parseDouble).map(Double::intValue).collect(Collectors.toList());
            final List<String> userNameColumnData = readedData.get(1);

            if (SQLite.DB_TYPE.equals(getType()) || Oracle.DB_TYPE.equals(getType())
                || MSAccess.DB_TYPE.equals(getType())) {

                assertThat(userIdColumnData, contains(1, 2, 3, 4, 5, 7, 8));
                assertThat(userNameColumnData,
                    contains("John", "Sarah", "Monica", "Steve", "Tiffany", "Monica", "Sarah"));

            } else if (Postgres.DB_TYPE.equals(getType())) {

                assertThat(userIdColumnData, contains(1, 2, 3, 7, 8));
                assertThat(userNameColumnData, contains("John", "Sarah", "Monica", "Monica", "Sarah"));

            } else if (TestResources.SNOWFLAKE_DB_TYPE.equals(getType().getId())) {
                //Snowflake supports but does not enforce constraints:
                //https://docs.snowflake.com/en/sql-reference/constraints-overview.html
                assertThat(userIdColumnData, containsInAnyOrder(1, 2, 3, 4, 4, 4, 4, 4, 4, 4, 5, 6, 7, 8));
                assertThat(userNameColumnData, containsInAnyOrder("John", "John", "Monica", "Monica", "Sarah", "Sarah",
                    "Steve", "Steve", "Steve", "Steve", "Steve", "Steve", "Steve", "Tiffany"));

            } else {

                assertThat(userIdColumnData, contains(1, 2, 3, 4, 5, 6, 7, 8));
                assertThat(userNameColumnData,
                    contains("John", "Sarah", "Monica", "Steve", "Tiffany", "John", "Monica", "Sarah"));

            }

        }
    }

    @Test
    public void canUpdateDatabase() throws Exception {

        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            final DefaultDBTable table = new DefaultDBTable("user1", "");
            createTableAndInsertData(session, table);

            final DBWriter dbWriter = session.getAgent(DBWriter.class);
            final ExecuteParameters executeParameters = makeDataFromCSVFile(DB_WRITER_NO_CAT_CSV_PATH + "update.csv");

            final UIParameters uiParameters = new UIParameters(3, false);
            final InputData inputData = new InputData(executeParameters.getRowInput(), -1L);
            final UpdateParameters updateParameters = new UpdateParameters(uiParameters, inputData,
                new String[]{"username"}, new String[]{"userid"}, createKnimeToExternalMapping());

            // when
            dbWriter.update(EXECUTION_MONITOR, table, updateParameters);

            // then
            final Map<Integer, List<String>> readedData =
                readData(session, createSelectColumnsQuery(session.getDialect()));
            // FIXME (AP-10101): The double parsing is only necessary with the new mapping framework.
            final List<Integer> userIdColumnData =
                readedData.get(0).stream().map(Double::parseDouble).map(Double::intValue).collect(Collectors.toList());
            final List<String> userNameColumnData = readedData.get(1);

            if (SQLite.DB_TYPE.equals(getType()) || Oracle.DB_TYPE.equals(getType())
                || MSAccess.DB_TYPE.equals(getType())) {

                assertThat(userIdColumnData, contains(1, 2, 3, 4, 5, 7, 8));
                assertThat(userNameColumnData,
                    contains("John", "Sarah", "Monica", "Steve", "Tiffany", "Emma", "Mia"));

            } else if (Postgres.DB_TYPE.equals(getType())) {

                assertThat(userIdColumnData, contains(1, 2, 3, 7, 8));
                assertThat(userNameColumnData, contains("John", "Sarah", "Monica", "Emma", "Mia"));

            } else if (TestResources.SNOWFLAKE_DB_TYPE.equals(getType().getId())) {
                //Snowflake supports but does not enforce constraints:
                //https://docs.snowflake.com/en/sql-reference/constraints-overview.html
                assertThat(userIdColumnData, containsInAnyOrder(1, 2, 3, 4, 4, 4, 4, 4, 4, 4, 5, 6, 7, 8));
                assertThat(userNameColumnData, containsInAnyOrder("Emma", "John", "Mia", "Monica", "Sarah", "Steve",
                    "Steve", "Steve", "Steve", "Steve", "Steve", "Steve", "Tiffany", "William"));

            } else {

                assertThat(userIdColumnData, contains(1, 2, 3, 4, 5, 6, 7, 8));
                assertThat(userNameColumnData,
                    contains("John", "Sarah", "Monica", "Steve", "Tiffany", "William", "Emma", "Mia"));

            }

        }
    }

    private void createTableAndInsertData(final CloseableDBSession session, final DefaultDBTable table)
        throws CanceledExecutionException, InvalidSettingsException, SQLException, IOException, ExecutionException {
        final DBColumn userIdColumn = new DBColumn("userid", getIntegerFor(session), false);
        final DBColumn userNameColumn = new DBColumn("username", "varchar(20)", false);
        final DBColumn[] dbColumns = new DBColumn[]{userIdColumn, userNameColumn};

        final CreateTableParameters tableParameters =
            CreateTableParameters
                .builder(table, dbColumns,
                    new DBUniqueConstraint[]{
                        new DBUniqueConstraint("primarykey", new HashSet<>(Arrays.asList(userIdColumn)), true)})
                .build();
        final DBStructureManipulator structureManipulator = session.getAgent(DBStructureManipulator.class);
        structureManipulator.createTable(EXECUTION_MONITOR, tableParameters);

        final ExecuteParameters executeParameters =
            makeDataFromCSVFile(DB_WRITER_NO_CAT_CSV_PATH + "insertDuplicateErrors.csv");
        final UIParameters uiParameters = new UIParameters(3, false);
        final InputData inputData = new InputData(executeParameters.getRowInput(), -1L);

        final InsertParameters insertParameters = new InsertParameters(uiParameters, inputData,
            new String[]{"userid", "username"}, createKnimeToExternalMapping());

        final DBWriter dbWriter = session.getAgent(DBWriter.class);
        dbWriter.insert(EXECUTION_MONITOR, table, insertParameters);
    }

    @Test
    public void canDeleteFromDatabase() throws Exception {

        // given
        final ExecutionMonitor exec = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), exec)) {
            final DefaultDBTable table = new DefaultDBTable("user1", "");
            createTableAndInsertData(session, table);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);

            final ExecuteParameters executeParameters = makeDataFromCSVFile(DB_WRITER_NO_CAT_CSV_PATH + "delete.csv");
            final UIParameters uiParameters = new UIParameters(2, false);
            final InputData inputData = new InputData(executeParameters.getRowInput(), -1L);

            final DeleteParameters deleteParameters = new DeleteParameters(uiParameters, inputData,
                new String[]{"username", "userid"}, createKnimeToExternalMapping());

            // when
            dbWriter.delete(exec, table, deleteParameters);

            // then
            final Map<Integer, List<String>> readedData =
                readData(session, createSelectColumnsQuery(session.getDialect()));
            // FIXME (AP-10101): The double parsing is only necessary with the new mapping framework.
            final List<Integer> userIdColumnData =
                readedData.get(0).stream().map(Double::parseDouble).map(Double::intValue).collect(Collectors.toList());
            final List<String> userNameColumnData = readedData.get(1);

            assertThat(userIdColumnData, containsInAnyOrder(1, 2, 3, 8));
            assertThat(userNameColumnData, containsInAnyOrder("John", "Sarah", "Monica", "Sarah"));

        }
    }

    @Test
    @Ignore
    public void canMergeInDatabase() throws Exception {

        // given
        final ExecutionMonitor exec = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), exec)) {
            final DefaultDBTable table = new DefaultDBTable("user1", "");
            createTableAndInsertData(session, table);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);

            final ExecuteParameters executeParameters = makeDataFromCSVFile(DB_WRITER_NO_CAT_CSV_PATH + "merge.csv");
            final UIParameters uiParameters = new UIParameters(2, false);
            final InputData inputData = new InputData(executeParameters.getRowInput(), -1L);
            final MergeParameters mergeParameters = new MergeParameters(uiParameters, inputData,
                new String[]{"username"}, new String[]{"userid"}, createKnimeToExternalMapping());

            // when
            dbWriter.merge(exec, table, mergeParameters);

            // then
            final Map<Integer, List<String>> readedData =
                readData(session, createSelectColumnsQuery(session.getDialect()));

            final List<Integer> userIdColumnData =
                readedData.get(0).stream().map(Integer::parseInt).collect(Collectors.toList());
            final List<String> userNameColumnData = readedData.get(1);

            assertThat(userIdColumnData, contains(1, 2, 3, 4, 5, 6, 7, 8, 11));
            assertThat(userNameColumnData,
                contains("John", "Sarah", "Monica", "Emma", "Tiffany", "Gabriel", "Mia", "Sarah", "Chris"));

        }
    }

    private Map<Integer, List<String>> readData(final DBSession session, final String sqlSelectStmt)
        throws CanceledExecutionException, InvalidSettingsException, SQLException, IOException {

        final DBReader dbReader = session.getAgent(DBReader.class);

        final SQLQuery sqlQuery = new SQLQuery(sqlSelectStmt);

        final DBDataObject dbDataOBject = session.getAgent(DBMetadataReader.class).getDBDataObject(EXECUTION_MONITOR,
            sqlQuery, createExternalToKnimeMapping());

        final int columnCount = dbDataOBject.getDBTableSpec().getColumnCount();

        final Map<Integer, List<String>> readDataMap = new HashMap<>();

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

        return dbReader.read(EXECUTION_MONITOR, FILE_STORE_FACTORY_CREATOR, function, sqlQuery,
            createExternalToKnimeMapping());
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

}
