/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME AG, Zurich, Switzerland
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

package org.knime.database.agent.reader;

import static org.hamcrest.Matchers.any;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.Assert.assertThat;
import static org.junit.Assume.assumeThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import java.sql.JDBCType;
import java.sql.SQLException;
import java.sql.SQLType;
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
import org.knime.core.data.def.LongCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.streamable.RowInput;
import org.knime.core.node.streamable.RowOutput;
import org.knime.core.util.Pair;
import org.knime.database.SQLQuery;
import org.knime.database.agent.reader.impl.DefaultDBReader;
import org.knime.database.agent.writer.impl.DefaultRowInput;
import org.knime.database.datatype.mapping.DBTypeMappingProvider;
import org.knime.database.datatype.mapping.DefaultDBTypeMappingProvider;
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
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;
import org.knime.database.testing.framework.util.DBTestHelper;
import org.knime.database.testing.framework.util.DataTableBuilder;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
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
        return new DefaultDBReader(session.getConnectionProvider(), session.getAttributeValues(), session.getDialect());
    }

    private static SQLQuery createQueryForTest(final DBSession session) {
        final DBSQLDialect dialect = session.getDialect();

        final String as = session.getAttributeValues().get(SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_TABLE_REFERENCE_KEYWORD);

        return new SQLQuery("SELECT * FROM (SELECT * FROM " + dialect.delimit("EMPLOYEE") + ") " + as
            + " tmp WHERE tmp." + dialect.delimit("name") + " = ?");
    }

    private static void createDBTableAndData(final DBSession session)
        throws CanceledExecutionException, InvalidSettingsException, SQLException, ExecutionException {
        // create table
        final DefaultDBTable table = new DefaultDBTable("EMPLOYEE");
        final DBColumn[] columns = {new DBColumn("name", "varchar(10)", true), new DBColumn("age", "INTEGER", true)};
        DBTestHelper.createTable(session, table, columns);

        // insert data
        final DataTableBuilder tableBuilder = new DataTableBuilder();
        tableBuilder.withColumn("name", StringCell.TYPE).withColumn("age", IntCell.TYPE);
        tableBuilder.addRow("Steve", 25);
        tableBuilder.addRow("John", 40);
        tableBuilder.addRow("Mark", 35);
        DBTestHelper.insertData(session, table, tableBuilder.getRowInput(), new String[]{"name", "age"});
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
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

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

            final DBTypeMappingProvider typeMappingRegistry = DefaultDBTypeMappingProvider.getInstance();

            final SQLQuery query = createQueryForTest(session);

            // when
            final OutputConfig outputConfig = reader.createOutputConfig(inputConfig,
                typeMappingRegistry.newDefaultKnimeToExternalMappingConfiguration(),
                createOutputDataTypeMappingConfiguration(typeMappingRegistry), query);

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
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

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

            final DBTypeMappingProvider typeMappingRegistry = DefaultDBTypeMappingProvider.getInstance();

            final SQLQuery query = createQueryForTest(session);

            // when
            final OutputConfig outputConfig = reader.createOutputConfig(inputConfig,
                typeMappingRegistry.newDefaultKnimeToExternalMappingConfiguration(),
                createOutputDataTypeMappingConfiguration(typeMappingRegistry), query);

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
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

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

            final DBTypeMappingProvider typeMappingRegistry = DefaultDBTypeMappingProvider.getInstance();

            final SQLQuery query = createQueryForTest(session);

            // when
            final OutputConfig outputConfig = reader.createOutputConfig(inputConfig,
                typeMappingRegistry.newDefaultKnimeToExternalMappingConfiguration(),
                createOutputDataTypeMappingConfiguration(typeMappingRegistry), query);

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
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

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

            final DBTypeMappingProvider typeMappingRegistry = DefaultDBTypeMappingProvider.getInstance();
            final DataTypeMappingConfiguration<SQLType> inputDataTypeMappingConfiguration =
                typeMappingRegistry.newDefaultKnimeToExternalMappingConfiguration();
            final DataTypeMappingConfiguration<SQLType> outputDataTypeMappingConfiguration =
                createOutputDataTypeMappingConfiguration(typeMappingRegistry);

            final SQLQuery query = createQueryForTest(session);

            final RowInput dataInput =
                new DefaultRowInput(inputDataBuilder.getDataTableSpec(), inputDataBuilder.getDataRows());
            final OutputConfig outputConfig = reader.createOutputConfig(inputConfig,
                inputDataTypeMappingConfiguration, outputDataTypeMappingConfiguration, query);

            final RowOutput dataOutput = Mockito.mock(RowOutput.class);
            final RowOutput errorOutput = Mockito.mock(RowOutput.class);

            // when
            reader.read(DBTestHelper.EXECUTION_MONITOR, inputConfig, inputDataTypeMappingConfiguration, dataInput,
                outputConfig, dataOutput, errorOutput);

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
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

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

            final DBTypeMappingProvider typeMappingRegistry = DefaultDBTypeMappingProvider.getInstance();
            final DataTypeMappingConfiguration<SQLType> inputDataTypeMappingConfiguration =
                typeMappingRegistry.newDefaultKnimeToExternalMappingConfiguration();
            final DataTypeMappingConfiguration<SQLType> outputDataTypeMappingConfiguration =
                createOutputDataTypeMappingConfiguration(typeMappingRegistry);

            final SQLQuery query = createQueryForTest(session);

            final RowInput dataInput =
                new DefaultRowInput(inputDataBuilder.getDataTableSpec(), inputDataBuilder.getDataRows());
            final OutputConfig outputConfig = reader.createOutputConfig(inputConfig,
                inputDataTypeMappingConfiguration, outputDataTypeMappingConfiguration, query);

            final RowOutput dataOutput = Mockito.mock(RowOutput.class);
            final RowOutput errorOutput = Mockito.mock(RowOutput.class);

            // when
            reader.read(DBTestHelper.EXECUTION_MONITOR, inputConfig, inputDataTypeMappingConfiguration, dataInput,
                outputConfig, dataOutput, errorOutput);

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
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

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

            final DBTypeMappingProvider typeMappingRegistry = DefaultDBTypeMappingProvider.getInstance();
            final DataTypeMappingConfiguration<SQLType> inputDataTypeMappingConfiguration =
                typeMappingRegistry.newDefaultKnimeToExternalMappingConfiguration();
            final DataTypeMappingConfiguration<SQLType> outputDataTypeMappingConfiguration =
                createOutputDataTypeMappingConfiguration(typeMappingRegistry);

            final SQLQuery query = createQueryForTest(session);

            final RowInput dataInput =
                new DefaultRowInput(inputDataBuilder.getDataTableSpec(), inputDataBuilder.getDataRows());
            final OutputConfig outputConfig = reader.createOutputConfig(inputConfig,
                inputDataTypeMappingConfiguration, outputDataTypeMappingConfiguration, query);

            final RowOutput dataOutput = Mockito.mock(RowOutput.class);
            final RowOutput errorOutput = Mockito.mock(RowOutput.class);

            // when
            reader.read(DBTestHelper.EXECUTION_MONITOR, inputConfig, inputDataTypeMappingConfiguration, dataInput,
                outputConfig, dataOutput, errorOutput);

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
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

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

            final DBTypeMappingProvider typeMappingRegistry = DefaultDBTypeMappingProvider.getInstance();
            final DataTypeMappingConfiguration<SQLType> inputDataTypeMappingConfiguration =
                typeMappingRegistry.newDefaultKnimeToExternalMappingConfiguration();
            final DataTypeMappingConfiguration<SQLType> outputDataTypeMappingConfiguration =
                createOutputDataTypeMappingConfiguration(typeMappingRegistry);

            final SQLQuery query = createQueryForTest(session);

            final RowInput dataInput =
                new DefaultRowInput(inputDataBuilder.getDataTableSpec(), inputDataBuilder.getDataRows());
            final OutputConfig outputConfig = reader.createOutputConfig(inputConfig,
                inputDataTypeMappingConfiguration, outputDataTypeMappingConfiguration, query);

            final RowOutput dataOutput = Mockito.mock(RowOutput.class);
            final RowOutput errorOutput = Mockito.mock(RowOutput.class);

            // when
            reader.read(DBTestHelper.EXECUTION_MONITOR, inputConfig, inputDataTypeMappingConfiguration, dataInput,
                outputConfig, dataOutput, errorOutput);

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
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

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

            final DBTypeMappingProvider typeMappingRegistry = DefaultDBTypeMappingProvider.getInstance();
            final DataTypeMappingConfiguration<SQLType> inputDataTypeMappingConfiguration =
                typeMappingRegistry.newDefaultKnimeToExternalMappingConfiguration();
            final DataTypeMappingConfiguration<SQLType> outputDataTypeMappingConfiguration =
                createOutputDataTypeMappingConfiguration(typeMappingRegistry);

            final SQLQuery query = createQueryForTest(session);

            final RowInput dataInput =
                new DefaultRowInput(inputDataBuilder.getDataTableSpec(), inputDataBuilder.getDataRows());
            final OutputConfig outputConfig = reader.createOutputConfig(inputConfig,
                inputDataTypeMappingConfiguration, outputDataTypeMappingConfiguration, query);

            final RowOutput dataOutput = Mockito.mock(RowOutput.class);
            final RowOutput errorOutput = Mockito.mock(RowOutput.class);

            // when
            reader.read(DBTestHelper.EXECUTION_MONITOR, inputConfig, inputDataTypeMappingConfiguration, dataInput,
                outputConfig, dataOutput, errorOutput);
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
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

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

            final DBTypeMappingProvider typeMappingRegistry = DefaultDBTypeMappingProvider.getInstance();
            final DataTypeMappingConfiguration<SQLType> inputDataTypeMappingConfiguration =
                typeMappingRegistry.newDefaultKnimeToExternalMappingConfiguration();
            final DataTypeMappingConfiguration<SQLType> outputDataTypeMappingConfiguration =
                createOutputDataTypeMappingConfiguration(typeMappingRegistry);

            final SQLQuery query = createQueryForTest(session);

            final RowInput dataInput =
                new DefaultRowInput(inputDataBuilder.getDataTableSpec(), inputDataBuilder.getDataRows());

            final OutputConfig outputConfig = reader.createOutputConfig(inputConfig,
                inputDataTypeMappingConfiguration, outputDataTypeMappingConfiguration, query);

            final RowOutput dataOutput = Mockito.mock(RowOutput.class);
            final RowOutput errorOutput = Mockito.mock(RowOutput.class);

            // when
            reader.read(DBTestHelper.EXECUTION_MONITOR, inputConfig, inputDataTypeMappingConfiguration, dataInput,
                outputConfig, dataOutput, errorOutput);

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

    private static class SQLRootExceptionMatcher extends TypeSafeMatcher<Exception> {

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

    private DataTypeMappingConfiguration<SQLType>
        createOutputDataTypeMappingConfiguration(final DBTypeMappingProvider typeMappingRegistry) {
        //AP-10372: it seams that UCanAccess crates a SMALLINT column instead of an INTEGER one
        return MSAccess.DB_TYPE.equals(getType())
            ? DefaultDBTypeMappingProvider.getInstance().newExternalToKnimeMappingConfiguration(
                new Pair<>(JDBCType.VARCHAR, StringCell.TYPE), new Pair<>(JDBCType.INTEGER, LongCell.TYPE),
                new Pair<>(JDBCType.SMALLINT, IntCell.TYPE))
            : typeMappingRegistry.newDefaultExternalToKnimeMappingConfiguration();
    }

}
