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

package org.knime.database.agent.reader;

import static org.hamcrest.Matchers.any;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.Assert.assertThat;
import static org.junit.Assume.assumeThat;
import static org.knime.database.testing.framework.util.DBTestHelper.EXECUTION_MONITOR;
import static org.knime.database.testing.framework.util.DBTestHelper.FILE_STORE_FACTORY_CREATOR;
import static org.knime.database.testing.framework.util.DBTestHelper.getIntegerFor;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import java.sql.SQLException;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutionException;

import org.apache.commons.lang3.exception.ExceptionUtils;
import org.hamcrest.Description;
import org.hamcrest.TypeSafeMatcher;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.streamable.RowInput;
import org.knime.core.node.streamable.RowOutput;
import org.knime.database.SQLQuery;
import org.knime.database.agent.reader.impl.DefaultDBReader;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.impl.SQL92DBSQLDialect;
import org.knime.database.extension.msaccess.MSAccess;
import org.knime.database.extension.mysql.MySQL;
import org.knime.database.extension.postgres.Postgres;
import org.knime.database.extension.sqlite.SQLite;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.session.DBSession;
import org.knime.database.session.DBSessionReference;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;
import org.knime.database.testing.framework.util.DBTestHelper;
import org.knime.database.testing.framework.util.DataTableBuilder;
import org.knime.database.testing.framework.util.DefaultRowInput;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

@SuppressWarnings({"javadoc"})
public class DefaultDBReaderTest extends AbstractParametrizedDBTest {

    public DefaultDBReaderTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @Rule
    public MockitoRule m_mockitoRule = MockitoJUnit.rule();

    @Rule
    public ExpectedException m_expectedException = ExpectedException.none();

    private static DBReader createParametrizedReader(final DBSession session) {
        return new DefaultDBReader(new DBSessionReference() {
            @Override
            public boolean isReferentInitialized() {
                return true;
            }

            @Override
            public DBSession get() {
                return session;
            }
        });
    }

    private static SQLQuery createQueryForTest(final DBSession session) {
        final DBSQLDialect dialect = session.getDialect();

        final String as = session.getAttributeValues().get(SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_TABLE_REFERENCE_KEYWORD);

        return new SQLQuery("SELECT * FROM (SELECT * FROM " + dialect.delimit("EMPLOYEE") + ") " + as
            + " tmp WHERE tmp." + dialect.delimit("name") + " = ?");
    }

    private void createDBTableAndData(final DBSession session)
        throws CanceledExecutionException, InvalidSettingsException, SQLException, ExecutionException {
        // create table
        final DefaultDBTable table = new DefaultDBTable("EMPLOYEE");
        final DBColumn[] columns =
            {new DBColumn("name", "varchar(10)", true), new DBColumn("age", getIntegerFor(session), true)};
        DBTestHelper.createTable(session, table, columns);

        // insert data
        final DataTableBuilder tableBuilder = new DataTableBuilder();
        tableBuilder.withColumn("name", StringCell.TYPE).withColumn("age", IntCell.TYPE);
        tableBuilder.addRow("Steve", 25);
        tableBuilder.addRow("John", 40);
        tableBuilder.addRow("Mark", 35);
        DBTestHelper.insertData(session, createKnimeToExternalMapping(), table, tableBuilder.getRowInput(),
            new String[]{"name", "age"});
    }

    private static DataTableBuilder prepareInputDataBuilder() {
        final DataTableBuilder inputDataBuilder = new DataTableBuilder();
        inputDataBuilder.withColumn("input_name", StringCell.TYPE);
        inputDataBuilder.withColumn("input_age", IntCell.TYPE);
        inputDataBuilder.addRow("John", 40);
        return inputDataBuilder;
    }

    @Test
    public void canCreateOutputConfig() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            final DBReader reader = createParametrizedReader(session);

            createDBTableAndData(session);

            // input data
            final DataTableBuilder inputDataBuilder = prepareInputDataBuilder();

            // input configuration
            final boolean appendInputColumns = false;
            final boolean includeEmptyResults = false;
            final boolean retainAllColumns = false;
            final boolean failIfException = true;
            final List<String> dataColumns = Collections.singletonList("input_name");
            final InputConfig inputConfig = new InputConfig(appendInputColumns, includeEmptyResults, retainAllColumns,
                failIfException, inputDataBuilder.getDataTableSpec(), dataColumns);

            final SQLQuery query = createQueryForTest(session);

            // when
            final OutputConfig outputConfig = reader.createOutputConfig(EXECUTION_MONITOR, FILE_STORE_FACTORY_CREATOR,
                    inputConfig, createKnimeToExternalMapping(), createExternalToKnimeMapping(), query);

            // then
            final DataTableSpec dataTableSpec = outputConfig.getOutputDataSpec();
            assertThat(dataTableSpec, notNullValue());
            assertThat(dataTableSpec.getNumColumns(), equalTo(2));
            assertThat(dataTableSpec.getColumnSpec(0).getName(), equalTo("name"));
            assertThat(dataTableSpec.getColumnSpec(1).getName(), equalTo("age"));
        }
    }

    @Test
    public void canCreateOutputConfig_withInputColumns() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            final DBReader reader = createParametrizedReader(session);

            createDBTableAndData(session);

            // input data
            final DataTableBuilder inputDataBuilder = prepareInputDataBuilder();

            // input configuration
            final boolean appendInputColumns = true;
            final boolean includeEmptyResults = false;
            final boolean retainAllColumns = false;
            final boolean failIfException = true;
            final List<String> dataColumns = Collections.singletonList("input_name");
            final InputConfig inputConfig = new InputConfig(appendInputColumns, includeEmptyResults, retainAllColumns,
                failIfException, inputDataBuilder.getDataTableSpec(), dataColumns);

            final SQLQuery query = createQueryForTest(session);

            // when
            final OutputConfig outputConfig = reader.createOutputConfig(EXECUTION_MONITOR, FILE_STORE_FACTORY_CREATOR,
                    inputConfig, createKnimeToExternalMapping(), createExternalToKnimeMapping(), query);

            // then
            final DataTableSpec dataTableSpec = outputConfig.getOutputDataSpec();
            assertThat(dataTableSpec, notNullValue());
            assertThat(dataTableSpec.getNumColumns(), equalTo(3));
            assertThat(dataTableSpec.getColumnSpec(0).getName(), equalTo("input_name"));
            assertThat(dataTableSpec.getColumnSpec(1).getName(), equalTo("name"));
            assertThat(dataTableSpec.getColumnSpec(2).getName(), equalTo("age"));
        }
    }

    @Test
    public void canCreateOutputConfig_withAllInputColumns() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            final DBReader reader = createParametrizedReader(session);

            createDBTableAndData(session);

            // input data
            final DataTableBuilder inputDataBuilder = prepareInputDataBuilder();

            // input configuration
            final boolean appendInputColumns = true;
            final boolean includeEmptyResults = false;
            final boolean retainAllColumns = true;
            final boolean failIfException = true;
            final List<String> dataColumns = Collections.singletonList("input_name");
            final InputConfig inputConfig = new InputConfig(appendInputColumns, includeEmptyResults, retainAllColumns,
                failIfException, inputDataBuilder.getDataTableSpec(), dataColumns);

            final SQLQuery query = createQueryForTest(session);

            // when
            final OutputConfig outputConfig = reader.createOutputConfig(EXECUTION_MONITOR, FILE_STORE_FACTORY_CREATOR,
                    inputConfig, createKnimeToExternalMapping(), createExternalToKnimeMapping(), query);

            // then
            final DataTableSpec dataTableSpec = outputConfig.getOutputDataSpec();
            assertThat(dataTableSpec, notNullValue());
            assertThat(dataTableSpec.getNumColumns(), equalTo(4));
            assertThat(dataTableSpec.getColumnSpec(0).getName(), equalTo("input_name"));
            assertThat(dataTableSpec.getColumnSpec(1).getName(), equalTo("input_age"));
            assertThat(dataTableSpec.getColumnSpec(2).getName(), equalTo("name"));
            assertThat(dataTableSpec.getColumnSpec(3).getName(), equalTo("age"));
        }
    }

    @Test
    public void canReadFromTable() throws Exception {

        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            final DBReader reader = createParametrizedReader(session);

            createDBTableAndData(session);

            // input data
            final DataTableBuilder inputDataBuilder = prepareInputDataBuilder();

            // input configuration
            final boolean appendInputColumns = false;
            final boolean includeEmptyResults = false;
            final boolean retainAllColumns = false;
            final boolean failIfException = true;
            final List<String> dataColumns = Collections.singletonList("input_name");
            final InputConfig inputConfig = new InputConfig(appendInputColumns, includeEmptyResults, retainAllColumns,
                failIfException, inputDataBuilder.getDataTableSpec(), dataColumns);

            final SQLQuery query = createQueryForTest(session);

            final RowInput dataInput =
                new DefaultRowInput(inputDataBuilder.getDataTableSpec(), inputDataBuilder.getDataRows());
            final OutputConfig outputConfig = reader.createOutputConfig(EXECUTION_MONITOR, FILE_STORE_FACTORY_CREATOR,
                    inputConfig, createKnimeToExternalMapping(), createExternalToKnimeMapping(), query);

            final RowOutput dataOutput = Mockito.mock(RowOutput.class);
            final RowOutput errorOutput = Mockito.mock(RowOutput.class);

            // when
            reader.read(EXECUTION_MONITOR, inputConfig, createKnimeToExternalMapping(), dataInput, outputConfig,
                    dataOutput, errorOutput);

            // then
            final ArgumentCaptor<DataRow> outputCapture = ArgumentCaptor.forClass(DataRow.class);
            verify(dataOutput).push(outputCapture.capture());

            assertThat(outputCapture.getAllValues(), hasSize(1));
            assertThat(outputCapture.getValue().getNumCells(), equalTo(2));
            assertThat(outputCapture.getValue().getCell(0).toString(), equalTo("John"));
            assertThat(outputCapture.getValue().getCell(1).toString(), startsWith("40"));

            verifyNoMoreInteractions(dataOutput, errorOutput);
        }
    }

    @Test
    public void canReadFromTable_withInputColumns() throws Exception {

        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            final DBReader reader = createParametrizedReader(session);

            createDBTableAndData(session);

            // input data
            final DataTableBuilder inputDataBuilder = prepareInputDataBuilder();

            // input configuration
            final boolean appendInputColumns = true;
            final boolean includeEmptyResults = false;
            final boolean retainAllColumns = false;
            final boolean failIfException = true;
            final List<String> dataColumns = Collections.singletonList("input_name");
            final InputConfig inputConfig = new InputConfig(appendInputColumns, includeEmptyResults, retainAllColumns,
                failIfException, inputDataBuilder.getDataTableSpec(), dataColumns);

            final SQLQuery query = createQueryForTest(session);

            final RowInput dataInput =
                new DefaultRowInput(inputDataBuilder.getDataTableSpec(), inputDataBuilder.getDataRows());
            final OutputConfig outputConfig = reader.createOutputConfig(EXECUTION_MONITOR, FILE_STORE_FACTORY_CREATOR,
                    inputConfig, createKnimeToExternalMapping(), createExternalToKnimeMapping(), query);

            final RowOutput dataOutput = Mockito.mock(RowOutput.class);
            final RowOutput errorOutput = Mockito.mock(RowOutput.class);

            // when
            reader.read(EXECUTION_MONITOR, inputConfig, createKnimeToExternalMapping(), dataInput, outputConfig,
                    dataOutput, errorOutput);

            // then
            final ArgumentCaptor<DataRow> outputCapture = ArgumentCaptor.forClass(DataRow.class);
            verify(dataOutput).push(outputCapture.capture());

            assertThat(outputCapture.getAllValues(), hasSize(1));
            assertThat(outputCapture.getValue().getNumCells(), equalTo(3));
            assertThat(outputCapture.getValue().getCell(0).toString(), equalTo("John"));
            assertThat(outputCapture.getValue().getCell(1).toString(), equalTo("John"));
            assertThat(outputCapture.getValue().getCell(2).toString(), startsWith("40"));

            verifyNoMoreInteractions(dataOutput, errorOutput);
        }
    }

    @Test
    public void canReadFromTable_withAllInputColumns() throws Exception {

        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            final DBReader reader = createParametrizedReader(session);

            createDBTableAndData(session);

            // input data
            final DataTableBuilder inputDataBuilder = prepareInputDataBuilder();

            // input configuration
            final boolean appendInputColumns = true;
            final boolean includeEmptyResults = false;
            final boolean retainAllColumns = true;
            final boolean failIfException = true;
            final List<String> dataColumns = Collections.singletonList("input_name");
            final InputConfig inputConfig = new InputConfig(appendInputColumns, includeEmptyResults, retainAllColumns,
                failIfException, inputDataBuilder.getDataTableSpec(), dataColumns);

            final SQLQuery query = createQueryForTest(session);

            final RowInput dataInput =
                new DefaultRowInput(inputDataBuilder.getDataTableSpec(), inputDataBuilder.getDataRows());
            final OutputConfig outputConfig = reader.createOutputConfig(EXECUTION_MONITOR, FILE_STORE_FACTORY_CREATOR,
                    inputConfig, createKnimeToExternalMapping(), createExternalToKnimeMapping(), query);

            final RowOutput dataOutput = Mockito.mock(RowOutput.class);
            final RowOutput errorOutput = Mockito.mock(RowOutput.class);

            // when
            reader.read(EXECUTION_MONITOR, inputConfig, createKnimeToExternalMapping(), dataInput, outputConfig,
                    dataOutput, errorOutput);

            // then
            final ArgumentCaptor<DataRow> outputCapture = ArgumentCaptor.forClass(DataRow.class);
            verify(dataOutput).push(outputCapture.capture());

            assertThat(outputCapture.getAllValues(), hasSize(1));
            assertThat(outputCapture.getValue().getNumCells(), equalTo(4));
            assertThat(outputCapture.getValue().getCell(0).toString(), equalTo("John"));
            assertThat(outputCapture.getValue().getCell(1).toString(), equalTo("40"));
            assertThat(outputCapture.getValue().getCell(2).toString(), equalTo("John"));
            assertThat(outputCapture.getValue().getCell(3).toString(), startsWith("40"));

            verifyNoMoreInteractions(dataOutput, errorOutput);
        }
    }

    @Test
    public void canReadFromTable_andIncludeEmptyResults() throws Exception {

        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            final DBReader reader = createParametrizedReader(session);

            createDBTableAndData(session);

            // input data
            final DataTableBuilder inputDataBuilder = prepareInputDataBuilder();
            inputDataBuilder.addRow("Viktor", 20);

            // input configuration
            final boolean appendInputColumns = true;
            final boolean includeEmptyResults = true;
            final boolean retainAllColumns = false;
            final boolean failIfException = true;
            final List<String> dataColumns = Collections.singletonList("input_name");
            final InputConfig inputConfig = new InputConfig(appendInputColumns, includeEmptyResults, retainAllColumns,
                failIfException, inputDataBuilder.getDataTableSpec(), dataColumns);

            final SQLQuery query = createQueryForTest(session);

            final RowInput dataInput =
                new DefaultRowInput(inputDataBuilder.getDataTableSpec(), inputDataBuilder.getDataRows());
            final OutputConfig outputConfig = reader.createOutputConfig(EXECUTION_MONITOR, FILE_STORE_FACTORY_CREATOR,
                    inputConfig, createKnimeToExternalMapping(), createExternalToKnimeMapping(), query);

            final RowOutput dataOutput = Mockito.mock(RowOutput.class);
            final RowOutput errorOutput = Mockito.mock(RowOutput.class);

            // when
            reader.read(EXECUTION_MONITOR, inputConfig, createKnimeToExternalMapping(), dataInput, outputConfig,
                    dataOutput, errorOutput);

            // then
            final ArgumentCaptor<DataRow> outputCapture = ArgumentCaptor.forClass(DataRow.class);
            verify(dataOutput, times(2)).push(outputCapture.capture());

            assertThat(outputCapture.getAllValues(), hasSize(2));
            assertThat(outputCapture.getValue().getNumCells(), equalTo(3));

            final DataRow firstRow = outputCapture.getAllValues().get(0);
            assertThat(firstRow.getCell(0).toString(), equalTo("John"));

            final DataRow secondRow = outputCapture.getAllValues().get(1);
            assertThat(secondRow.getCell(0).toString(), equalTo("Viktor"));
            assertThat(secondRow.getCell(1).isMissing(), equalTo(true));
            assertThat(secondRow.getCell(2).isMissing(), equalTo(true));

            verifyNoMoreInteractions(dataOutput, errorOutput);
        }
    }

    @Test
    public void canFailOnError_whenReadFromTable() throws Exception {

        // Skip current test for the SQLite & MySQL databases due to lack of proper test-case.
        assumeThat(getType(), not(equalTo(SQLite.DB_TYPE)));
        assumeThat(getType(), not(equalTo(MySQL.DB_TYPE)));
        assumeThat(getType(), not(equalTo(MSAccess.DB_TYPE)));

        // given
        m_expectedException.expect(new SQLRootExceptionMatcher());
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            final DBReader reader = createParametrizedReader(session);

            createDBTableAndData(session);

            // input data
            final DataTableBuilder inputDataBuilder = new DataTableBuilder();
            inputDataBuilder.withColumn("input_name", IntCell.TYPE);
            inputDataBuilder.addRow(40);

            // input configuration
            final boolean appendInputColumns = false;
            final boolean includeEmptyResults = false;
            final boolean retainAllColumns = false;
            final boolean failIfException = true;
            final List<String> dataColumns = Collections.singletonList("input_name");
            final InputConfig inputConfig = new InputConfig(appendInputColumns, includeEmptyResults, retainAllColumns,
                failIfException, inputDataBuilder.getDataTableSpec(), dataColumns);

            final SQLQuery query = createQueryForTest(session);

            final RowInput dataInput =
                new DefaultRowInput(inputDataBuilder.getDataTableSpec(), inputDataBuilder.getDataRows());
            final OutputConfig outputConfig = reader.createOutputConfig(EXECUTION_MONITOR, FILE_STORE_FACTORY_CREATOR,
                    inputConfig, createKnimeToExternalMapping(), createExternalToKnimeMapping(), query);

            final RowOutput dataOutput = Mockito.mock(RowOutput.class);
            final RowOutput errorOutput = Mockito.mock(RowOutput.class);

            // when
            reader.read(EXECUTION_MONITOR, inputConfig, createKnimeToExternalMapping(), dataInput, outputConfig,
                    dataOutput, errorOutput);
        }
    }

    @Test
    public void canContinueReading_whenNotFailOnError() throws Exception {

        // Skip current test for the SQLite, MySQL & PostgreSQL databases due to lack of proper test-case.
        assumeThat(getType(), not(equalTo(SQLite.DB_TYPE)));
        assumeThat(getType(), not(equalTo(MySQL.DB_TYPE)));
        assumeThat(getType(), not(equalTo(Postgres.DB_TYPE)));
        assumeThat(getType(), not(equalTo(MSAccess.DB_TYPE)));

        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            final DBReader reader = createParametrizedReader(session);

            createDBTableAndData(session);

            // input data
            final DataTableBuilder inputDataBuilder = new DataTableBuilder();
            inputDataBuilder.withColumn("input_name", IntCell.TYPE);
            inputDataBuilder.addRow(40);

            // input configuration
            final boolean appendInputColumns = false;
            final boolean includeEmptyResults = false;
            final boolean retainAllColumns = false;
            final boolean failIfException = false;
            final List<String> dataColumns = Collections.singletonList("input_name");
            final InputConfig inputConfig = new InputConfig(appendInputColumns, includeEmptyResults, retainAllColumns,
                failIfException, inputDataBuilder.getDataTableSpec(), dataColumns);

            final SQLQuery query = createQueryForTest(session);

            final RowInput dataInput =
                new DefaultRowInput(inputDataBuilder.getDataTableSpec(), inputDataBuilder.getDataRows());

            final OutputConfig outputConfig = reader.createOutputConfig(EXECUTION_MONITOR, FILE_STORE_FACTORY_CREATOR,
                    inputConfig, createKnimeToExternalMapping(), createExternalToKnimeMapping(), query);

            final RowOutput dataOutput = Mockito.mock(RowOutput.class);
            final RowOutput errorOutput = Mockito.mock(RowOutput.class);

            // when
            reader.read(EXECUTION_MONITOR, inputConfig, createKnimeToExternalMapping(), dataInput, outputConfig,
                    dataOutput, errorOutput);

            // then
            final ArgumentCaptor<DataRow> errorCapture = ArgumentCaptor.forClass(DataRow.class);
            verify(errorOutput).push(errorCapture.capture());

            assertThat(errorCapture.getAllValues(), hasSize(1));
            assertThat(errorCapture.getValue().getNumCells(), equalTo(2));
            assertThat(errorCapture.getValue().getCell(0).toString(), equalTo("40"));
            assertThat(errorCapture.getValue().getCell(1).toString(), any(String.class));

            verifyNoMoreInteractions(dataOutput, errorOutput);
        }
    }

    private static final class SQLRootExceptionMatcher extends TypeSafeMatcher<Exception> {

        @Override
        public void describeTo(final Description desc) {
            desc.appendText("Exception thrown is not SQLException nor SQLExcption is not the root of exception");
        }

        @Override
        protected boolean matchesSafely(final Exception exc) {
            if (exc instanceof SQLException) {
                return true;
            }
            return ExceptionUtils.getRootCause(exc) instanceof SQLException;
        }

    }

}
