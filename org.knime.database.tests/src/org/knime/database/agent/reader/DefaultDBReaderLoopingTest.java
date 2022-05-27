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

package org.knime.database.agent.reader;

import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.Assert.assertThat;
import static org.knime.database.testing.framework.util.DBTestHelper.EXECUTION_MONITOR;
import static org.knime.database.testing.framework.util.DBTestHelper.FILE_STORE_FACTORY_CREATOR;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import java.sql.SQLException;
import java.sql.SQLType;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.stream.Collectors;

import org.hamcrest.CoreMatchers;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DoubleValue;
import org.knime.core.data.StringValue;
import org.knime.core.data.collection.CollectionDataValue;
import org.knime.core.data.collection.ListCell;
import org.knime.core.data.collection.ListDataValue;
import org.knime.core.data.def.DoubleCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.streamable.RowInput;
import org.knime.core.node.streamable.RowOutput;
import org.knime.database.SQLQuery;
import org.knime.database.agent.reader.impl.DefaultDBReader;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.impl.SQL92DBSQLDialect;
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
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

@SuppressWarnings({"javadoc"})
public class DefaultDBReaderLoopingTest extends AbstractParametrizedDBTest {

    public DefaultDBReaderLoopingTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @Rule
    public MockitoRule m_mockitoRule = MockitoJUnit.rule();

    @Rule
    public ExpectedException m_expectedException = ExpectedException.none();

    private static DBReader createReader(final DBSession session) {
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

        return new SQLQuery(
            "SELECT * FROM (SELECT * FROM " + dialect.delimit("EMPLOYEE") + ") " + as + " tmp WHERE tmp."
                + dialect.delimit("firstname") + " IN (?) OR" + " tmp." + dialect.delimit("lastname") + " IN (?) ");
    }

    private void createDBTableAndData(final DBSession session)
        throws CanceledExecutionException, InvalidSettingsException, SQLException, ExecutionException {
        final DBTypeMappingService<?, ?> mappingService =
                DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());
        final SQLType doubleDBType = mappingService.getDefaultSQLTypeFor(DoubleCell.TYPE);
        final String doubleDBTypeName = mappingService.getColumnType(doubleDBType);
        final SQLType stringDBType = mappingService.getDefaultSQLTypeFor(StringCell.TYPE);
        final String stringDBTypeName = mappingService.getColumnType(stringDBType);

        // create table
        final DefaultDBTable table = new DefaultDBTable("EMPLOYEE");
        final DBColumn[] columns = {new DBColumn("firstname", stringDBTypeName, true),
            new DBColumn("lastname", stringDBTypeName, true), new DBColumn("age", doubleDBTypeName, true)};
        DBTestHelper.createTable(session, table, columns);

        // insert data
        final DataTableBuilder tableBuilder = new DataTableBuilder();
        tableBuilder.withColumn("firstname", StringCell.TYPE).withColumn("lastname", StringCell.TYPE).withColumn("age",
            DoubleCell.TYPE);
        tableBuilder.addRow("Steve", "John", 25.0);
        tableBuilder.addRow("John", "Doe", 40.0);
        tableBuilder.addRow("Mark", "Flow", 35.0);
        DBTestHelper.insertData(session, createKnimeToExternalMapping(), table, tableBuilder.getRowInput(),
            new String[]{"firstname", "lastname", "age"});
    }

    private static DataTableBuilder prepareInputDataBuilder() {
        final DataTableBuilder inputDataBuilder = new DataTableBuilder();
        inputDataBuilder.withColumn("username", StringCell.TYPE);
        inputDataBuilder.withColumn("age", DoubleCell.TYPE);
        inputDataBuilder.addRow("John", 40.0);
        return inputDataBuilder;
    }

    @Test
    public void canCreateOutputConfig() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            final DBReader reader = createReader(session);

            createDBTableAndData(session);

            // input data
            final DataTableBuilder inputDataBuilder = prepareInputDataBuilder();

            // input configuration
            final boolean appendInputColumns = false;
            final boolean includeEmptyResults = false;
            final boolean retainAllColumns = false;
            final boolean failIfException = true;
            final boolean aggregateByRow = false;
            final boolean readByGroup = true;
            final int numberOfValuesPerQuery = 1;

            final List<String> dataColumns = List.of("username", "username");
            final InputConfig inputConfig = new InputConfig(appendInputColumns, includeEmptyResults, retainAllColumns,
                failIfException, inputDataBuilder.getDataTableSpec(), dataColumns, aggregateByRow, readByGroup,
                numberOfValuesPerQuery);

            final SQLQuery query = createQueryForTest(session);

            // when
            final OutputConfig outputConfig = reader.createOutputConfig(EXECUTION_MONITOR, FILE_STORE_FACTORY_CREATOR,
                inputConfig, createKnimeToExternalMapping(), createExternalToKnimeMapping(), query);

            // then
            final DataTableSpec dataTableSpec = outputConfig.getOutputDataSpec();
            assertThat(dataTableSpec, notNullValue());
            assertThat(dataTableSpec.getNumColumns(), equalTo(3));
            assertThat(dataTableSpec.getColumnSpec(0).getName(), equalTo("firstname"));
            assertThat(dataTableSpec.getColumnSpec(0).getType(), equalTo(StringCell.TYPE));

            assertThat(dataTableSpec.getColumnSpec(1).getName(), equalTo("lastname"));
            assertThat(dataTableSpec.getColumnSpec(1).getType(), equalTo(StringCell.TYPE));

            assertThat(dataTableSpec.getColumnSpec(2).getName(), equalTo("age"));
            assertThat(dataTableSpec.getColumnSpec(2).getType(), equalTo(DoubleCell.TYPE));
        }
    }

    @Test
    public void canCreateOutputConfig_withInputColumns() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            final DBReader reader = createReader(session);
            createDBTableAndData(session);

            // input data
            final DataTableBuilder inputDataBuilder = prepareInputDataBuilder();

            // input configuration
            final boolean appendInputColumns = true;
            final boolean includeEmptyResults = false;
            final boolean retainAllColumns = false;
            final boolean failIfException = true;
            final boolean aggregateByRow = false;
            final boolean readByGroup = true;
            final int numberOfValuesPerQuery = 1;

            final List<String> dataColumns = List.of("username", "username");
            final InputConfig inputConfig = new InputConfig(appendInputColumns, includeEmptyResults, retainAllColumns,
                failIfException, inputDataBuilder.getDataTableSpec(), dataColumns, aggregateByRow, readByGroup,
                numberOfValuesPerQuery);

            final SQLQuery query = createQueryForTest(session);

            // when
            final OutputConfig outputConfig = reader.createOutputConfig(EXECUTION_MONITOR, FILE_STORE_FACTORY_CREATOR,
                inputConfig, createKnimeToExternalMapping(), createExternalToKnimeMapping(), query);

            // then
            final DataTableSpec dataTableSpec = outputConfig.getOutputDataSpec();
            assertThat(dataTableSpec, notNullValue());
            assertThat(dataTableSpec.getNumColumns(), equalTo(4));
            assertThat(dataTableSpec.getColumnSpec(0).getName(), equalTo("username"));
            assertThat(dataTableSpec.getColumnSpec(0).getType(), equalTo(ListCell.getCollectionType(StringCell.TYPE)));

            assertThat(dataTableSpec.getColumnSpec(1).getName(), equalTo("firstname"));
            assertThat(dataTableSpec.getColumnSpec(1).getType(), equalTo(StringCell.TYPE));

            assertThat(dataTableSpec.getColumnSpec(2).getName(), equalTo("lastname"));
            assertThat(dataTableSpec.getColumnSpec(2).getType(), equalTo(StringCell.TYPE));

            assertThat(dataTableSpec.getColumnSpec(3).getName(), equalTo("age"));
            assertThat(dataTableSpec.getColumnSpec(3).getType(), equalTo(DoubleCell.TYPE));
        }
    }

    @Test
    public void canCreateOutputConfig_withAllInputColumns() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            final DBReader reader = createReader(session);
            createDBTableAndData(session);

            // input data
            final DataTableBuilder inputDataBuilder = prepareInputDataBuilder();

            // input configuration
            final boolean appendInputColumns = true;
            final boolean includeEmptyResults = false;
            final boolean retainAllColumns = true;
            final boolean failIfException = true;
            final boolean aggregateByRow = false;
            final boolean readByGroup = true;
            final int numberOfValuesPerQuery = 1;

            final List<String> dataColumns = List.of("username", "username");
            final InputConfig inputConfig = new InputConfig(appendInputColumns, includeEmptyResults, retainAllColumns,
                failIfException, inputDataBuilder.getDataTableSpec(), dataColumns, aggregateByRow, readByGroup,
                numberOfValuesPerQuery);

            final SQLQuery query = createQueryForTest(session);

            // when
            final OutputConfig outputConfig = reader.createOutputConfig(EXECUTION_MONITOR, FILE_STORE_FACTORY_CREATOR,
                inputConfig, createKnimeToExternalMapping(), createExternalToKnimeMapping(), query);

            // then
            final DataTableSpec dataTableSpec = outputConfig.getOutputDataSpec();
            assertThat(dataTableSpec, notNullValue());
            assertThat(dataTableSpec.getNumColumns(), equalTo(5));
            assertThat(dataTableSpec.getColumnSpec(0).getName(), equalTo("username"));
            assertThat(dataTableSpec.getColumnSpec(0).getType(), equalTo(ListCell.getCollectionType(StringCell.TYPE)));

            assertThat(dataTableSpec.getColumnSpec(1).getName(), equalTo("age"));
            assertThat(dataTableSpec.getColumnSpec(1).getType(), equalTo(ListCell.getCollectionType(DoubleCell.TYPE)));

            assertThat(dataTableSpec.getColumnSpec(2).getName(), equalTo("firstname"));
            assertThat(dataTableSpec.getColumnSpec(2).getType(), equalTo(StringCell.TYPE));

            assertThat(dataTableSpec.getColumnSpec(3).getName(), equalTo("lastname"));
            assertThat(dataTableSpec.getColumnSpec(3).getType(), equalTo(StringCell.TYPE));

            assertThat(dataTableSpec.getColumnSpec(4).getName(), equalTo("age (#1)"));
            assertThat(dataTableSpec.getColumnSpec(4).getType(), equalTo(DoubleCell.TYPE));
        }
    }

    @Test
    public void canCreateOutputConfig_withAggregateByRow() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            final DBReader reader = createReader(session);
            createDBTableAndData(session);

            // input data
            final DataTableBuilder inputDataBuilder = prepareInputDataBuilder();

            // input configuration
            final boolean appendInputColumns = true;
            final boolean includeEmptyResults = false;
            final boolean retainAllColumns = true;
            final boolean failIfException = true;
            final boolean aggregateByRow = true;
            final boolean readByGroup = true;
            final int numberOfValuesPerQuery = 1;

            final List<String> dataColumns = List.of("username", "username");
            final InputConfig inputConfig = new InputConfig(appendInputColumns, includeEmptyResults, retainAllColumns,
                failIfException, inputDataBuilder.getDataTableSpec(), dataColumns, aggregateByRow, readByGroup,
                numberOfValuesPerQuery);

            final SQLQuery query = createQueryForTest(session);

            // when
            final OutputConfig outputConfig = reader.createOutputConfig(EXECUTION_MONITOR, FILE_STORE_FACTORY_CREATOR,
                inputConfig, createKnimeToExternalMapping(), createExternalToKnimeMapping(), query);

            // then
            final DataTableSpec dataTableSpec = outputConfig.getOutputDataSpec();
            assertThat(dataTableSpec, notNullValue());
            assertThat(dataTableSpec.getNumColumns(), equalTo(5));
            assertThat(dataTableSpec.getColumnSpec(0).getName(), equalTo("username"));
            assertThat(dataTableSpec.getColumnSpec(0).getType(), equalTo(ListCell.getCollectionType(StringCell.TYPE)));

            assertThat(dataTableSpec.getColumnSpec(1).getName(), equalTo("age"));
            assertThat(dataTableSpec.getColumnSpec(1).getType(), equalTo(ListCell.getCollectionType(DoubleCell.TYPE)));

            assertThat(dataTableSpec.getColumnSpec(2).getName(), equalTo("firstname"));
            assertThat(dataTableSpec.getColumnSpec(2).getType(), equalTo(ListCell.getCollectionType(StringCell.TYPE)));

            assertThat(dataTableSpec.getColumnSpec(3).getName(), equalTo("lastname"));
            assertThat(dataTableSpec.getColumnSpec(3).getType(), equalTo(ListCell.getCollectionType(StringCell.TYPE)));

            assertThat(dataTableSpec.getColumnSpec(4).getName(), equalTo("age (#1)"));
            assertThat(dataTableSpec.getColumnSpec(4).getType(), equalTo(ListCell.getCollectionType(DoubleCell.TYPE)));
        }
    }

    @Test
    public void canReadFromTable() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            final DBReader reader = createReader(session);
            createDBTableAndData(session);

            // input data
            final DataTableBuilder inputDataBuilder = prepareInputDataBuilder();

            // input configuration
            final boolean appendInputColumns = false;
            final boolean includeEmptyResults = false;
            final boolean retainAllColumns = false;
            final boolean failIfException = true;
            final boolean aggregateByRow = false;
            final boolean readByGroup = true;
            final int numberOfValuesPerQuery = 1;

            final List<String> dataColumns = List.of("username", "username");
            final InputConfig inputConfig = new InputConfig(appendInputColumns, includeEmptyResults, retainAllColumns,
                failIfException, inputDataBuilder.getDataTableSpec(), dataColumns, aggregateByRow, readByGroup,
                numberOfValuesPerQuery);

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

            final DataRow firstRow = outputCapture.getAllValues().get(0);
            assertThat(firstRow.getNumCells(), equalTo(3));
            assertThat(firstRow.getCell(0).toString(), equalTo("Steve"));
            assertThat(firstRow.getCell(1).toString(), equalTo("John"));
            assertThat(firstRow.getCell(2).toString(), startsWith("25"));

            final DataRow secondRow = outputCapture.getAllValues().get(1);
            assertThat(secondRow.getNumCells(), equalTo(3));
            assertThat(secondRow.getCell(0).toString(), equalTo("John"));
            assertThat(secondRow.getCell(1).toString(), equalTo("Doe"));
            assertThat(secondRow.getCell(2).toString(), startsWith("40"));

            verifyNoMoreInteractions(dataOutput, errorOutput);
        }
    }

    @Test
    public void canReadFromTable_withInputColumns() throws Exception {

        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            final DBReader reader = createReader(session);
            createDBTableAndData(session);

            // input data
            final DataTableBuilder inputDataBuilder = prepareInputDataBuilder();

            // input configuration
            final boolean appendInputColumns = true;
            final boolean includeEmptyResults = false;
            final boolean retainAllColumns = false;
            final boolean failIfException = true;
            final boolean aggregateByRow = false;
            final boolean readByGroup = true;
            final int numberOfValuesPerQuery = 1;

            final List<String> dataColumns = List.of("username", "username");
            final InputConfig inputConfig = new InputConfig(appendInputColumns, includeEmptyResults, retainAllColumns,
                failIfException, inputDataBuilder.getDataTableSpec(), dataColumns, aggregateByRow, readByGroup,
                numberOfValuesPerQuery);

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

            final DataRow firstRow = outputCapture.getAllValues().get(0);
            assertThat(firstRow.getNumCells(), equalTo(4));
            assertThat(((StringValue)((ListDataValue)firstRow.getCell(0)).get(0)).getStringValue(), equalTo("John"));
            assertThat(firstRow.getCell(1).toString(), equalTo("Steve"));
            assertThat(firstRow.getCell(2).toString(), equalTo("John"));
            assertThat(firstRow.getCell(3).toString(), startsWith("25"));

            final DataRow secondRow = outputCapture.getAllValues().get(1);
            assertThat(secondRow.getNumCells(), equalTo(4));
            assertThat(((StringValue)((ListDataValue)secondRow.getCell(0)).get(0)).getStringValue(), equalTo("John"));
            assertThat(secondRow.getCell(1).toString(), equalTo("John"));
            assertThat(secondRow.getCell(2).toString(), equalTo("Doe"));
            assertThat(secondRow.getCell(3).toString(), startsWith("40"));

            verifyNoMoreInteractions(dataOutput, errorOutput);
        }
    }

    @Test
    public void canReadFromTable_withAllInputColumns() throws Exception {

        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            final DBReader reader = createReader(session);
            createDBTableAndData(session);

            // input data
            final DataTableBuilder inputDataBuilder = prepareInputDataBuilder();

            // input configuration
            final boolean appendInputColumns = true;
            final boolean includeEmptyResults = false;
            final boolean retainAllColumns = true;
            final boolean failIfException = true;
            final boolean aggregateByRow = false;
            final boolean readByGroup = true;
            final int numberOfValuesPerQuery = 1;

            final List<String> dataColumns = List.of("username", "username");
            final InputConfig inputConfig = new InputConfig(appendInputColumns, includeEmptyResults, retainAllColumns,
                failIfException, inputDataBuilder.getDataTableSpec(), dataColumns, aggregateByRow, readByGroup,
                numberOfValuesPerQuery);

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

            final DataRow firstRow = outputCapture.getAllValues().get(0);
            assertThat(firstRow.getNumCells(), equalTo(5));
            assertThat(((StringValue)((ListDataValue)firstRow.getCell(0)).get(0)).getStringValue(), equalTo("John"));
            assertThat(((DoubleValue)((ListDataValue)firstRow.getCell(1)).get(0)).getDoubleValue(), equalTo(40.0));
            assertThat(firstRow.getCell(2).toString(), equalTo("Steve"));
            assertThat(firstRow.getCell(3).toString(), equalTo("John"));
            assertThat(firstRow.getCell(4).toString(), startsWith("25"));

            final DataRow secondRow = outputCapture.getAllValues().get(1);
            assertThat(secondRow.getNumCells(), equalTo(5));
            assertThat(((StringValue)((ListDataValue)secondRow.getCell(0)).get(0)).getStringValue(), equalTo("John"));
            assertThat(((DoubleValue)((ListDataValue)secondRow.getCell(1)).get(0)).getDoubleValue(), equalTo(40.0));
            assertThat(secondRow.getCell(2).toString(), equalTo("John"));
            assertThat(secondRow.getCell(3).toString(), equalTo("Doe"));
            assertThat(secondRow.getCell(4).toString(), startsWith("40"));

            verifyNoMoreInteractions(dataOutput, errorOutput);
        }
    }

    @Test
    public void canReadFromTable_andIncludeEmptyResults() throws Exception {

        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            final DBReader reader = createReader(session);
            createDBTableAndData(session);

            // input data
            final DataTableBuilder inputDataBuilder = prepareInputDataBuilder();
            inputDataBuilder.addRow("David", 20);

            // input configuration
            final boolean appendInputColumns = true;
            final boolean includeEmptyResults = true;
            final boolean retainAllColumns = false;
            final boolean failIfException = true;
            final boolean aggregateByRow = false;
            final boolean readByGroup = true;
            final int numberOfValuesPerQuery = 1;

            final List<String> dataColumns = List.of("username", "username");
            final InputConfig inputConfig = new InputConfig(appendInputColumns, includeEmptyResults, retainAllColumns,
                failIfException, inputDataBuilder.getDataTableSpec(), dataColumns, aggregateByRow, readByGroup,
                numberOfValuesPerQuery);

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
            verify(dataOutput, times(3)).push(outputCapture.capture());

            assertThat(outputCapture.getAllValues(), hasSize(3));

            final DataRow firstRow = outputCapture.getAllValues().get(0);
            assertThat(firstRow.getNumCells(), equalTo(4));
            assertThat(((StringValue)((ListDataValue)firstRow.getCell(0)).get(0)).getStringValue(), equalTo("John"));
            assertThat(firstRow.getCell(1).toString(), equalTo("Steve"));
            assertThat(firstRow.getCell(2).toString(), equalTo("John"));
            assertThat(firstRow.getCell(3).toString(), startsWith("25"));

            final DataRow secondRow = outputCapture.getAllValues().get(1);
            assertThat(secondRow.getNumCells(), equalTo(4));
            assertThat(((StringValue)((ListDataValue)secondRow.getCell(0)).get(0)).getStringValue(), equalTo("John"));
            assertThat(secondRow.getCell(1).toString(), equalTo("John"));
            assertThat(secondRow.getCell(2).toString(), equalTo("Doe"));
            assertThat(secondRow.getCell(3).toString(), startsWith("40"));

            final DataRow thirdRow = outputCapture.getAllValues().get(2);
            assertThat(thirdRow.getNumCells(), equalTo(4));
            assertThat(((StringValue)((ListDataValue)thirdRow.getCell(0)).get(0)).getStringValue(), equalTo("David"));
            assertThat(thirdRow.getCell(1).isMissing(), equalTo(true));
            assertThat(thirdRow.getCell(2).isMissing(), equalTo(true));
            assertThat(thirdRow.getCell(3).isMissing(), equalTo(true));

            verifyNoMoreInteractions(dataOutput, errorOutput);
        }
    }

    @Test
    public void canReadFromTable_andAggregateByRows() throws Exception {

        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            final DBReader reader = createReader(session);
            createDBTableAndData(session);

            // input data
            final DataTableBuilder inputDataBuilder = prepareInputDataBuilder();

            // input configuration
            final boolean appendInputColumns = true;
            final boolean includeEmptyResults = false;
            final boolean retainAllColumns = false;
            final boolean failIfException = true;
            final boolean aggregateByRow = true;
            final boolean readByGroup = true;
            final int numberOfValuesPerQuery = 1;

            final List<String> dataColumns = List.of("username", "username");
            final InputConfig inputConfig = new InputConfig(appendInputColumns, includeEmptyResults, retainAllColumns,
                failIfException, inputDataBuilder.getDataTableSpec(), dataColumns, aggregateByRow, readByGroup,
                numberOfValuesPerQuery);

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
            verify(dataOutput, times(1)).push(outputCapture.capture());

            assertThat(outputCapture.getAllValues(), hasSize(1));


            final DataRow firstRow = outputCapture.getAllValues().get(0);
            assertThat(firstRow.getNumCells(), equalTo(4));
            assertThat(((StringValue)((ListDataValue)firstRow.getCell(0)).get(0)).getStringValue(), equalTo("John"));
            assertThat(((CollectionDataValue)firstRow.getCell(1)).stream().collect(Collectors.toList()),
                CoreMatchers.hasItems(new StringCell("Steve"), new StringCell("John")));
            assertThat(((CollectionDataValue)firstRow.getCell(2)).stream().collect(Collectors.toList()),
                CoreMatchers.hasItems(new StringCell("John"), new StringCell("Doe")));
            assertThat(((CollectionDataValue)firstRow.getCell(3)).stream().collect(Collectors.toList()),
                CoreMatchers.hasItems(new DoubleCell(25), new DoubleCell(40)));
        }
    }

    @Test
    public void canFailOnError_whenReadFromTable() throws Exception {
        // given
        m_expectedException.expect(RuntimeException.class);
        m_expectedException.expectMessage("Some Internal Error");
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            final DBReader reader = createReader(session);
            createDBTableAndData(session);

            // input data
            final DataTableBuilder inputDataBuilder = prepareInputDataBuilder();

            // input configuration
            final boolean appendInputColumns = false;
            final boolean includeEmptyResults = false;
            final boolean retainAllColumns = false;
            final boolean failIfException = true;
            final boolean aggregateByRow = false;
            final boolean readByGroup = true;
            final int numberOfValuesPerQuery = 1;

            final List<String> dataColumns = List.of("username", "username");
            final InputConfig inputConfig = new InputConfig(appendInputColumns, includeEmptyResults, retainAllColumns,
                failIfException, inputDataBuilder.getDataTableSpec(), dataColumns, aggregateByRow, readByGroup,
                numberOfValuesPerQuery);

            final SQLQuery query = createQueryForTest(session);

            final RowInput dataInput =
                new DefaultRowInput(inputDataBuilder.getDataTableSpec(), inputDataBuilder.getDataRows());
            final OutputConfig outputConfig = reader.createOutputConfig(EXECUTION_MONITOR, FILE_STORE_FACTORY_CREATOR,
                inputConfig, createKnimeToExternalMapping(), createExternalToKnimeMapping(), query);

            final RowOutput dataOutput = Mockito.mock(RowOutput.class);
            final RowOutput errorOutput = Mockito.mock(RowOutput.class);

            Mockito.doThrow(new RuntimeException("Some Internal Error")).when(dataOutput).push(ArgumentMatchers.any());

            // when
            reader.read(EXECUTION_MONITOR, inputConfig, createKnimeToExternalMapping(), dataInput, outputConfig,
                dataOutput, errorOutput);
        }
    }

    @Test
    public void canContinueReading_whenNotFailOnError() throws Exception {

        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            final DBReader reader = createReader(session);
            createDBTableAndData(session);

            // input data
            final DataTableBuilder inputDataBuilder = prepareInputDataBuilder();
            inputDataBuilder.addRow("David", 20);

            // input configuration
            final boolean appendInputColumns = true;
            final boolean includeEmptyResults = true;
            final boolean retainAllColumns = false;
            final boolean failIfException = false;
            final boolean aggregateByRow = false;
            final boolean readByGroup = true;
            final int numberOfValuesPerQuery = 1;

            final List<String> dataColumns = List.of("username", "username");
            final InputConfig inputConfig = new InputConfig(appendInputColumns, includeEmptyResults, retainAllColumns,
                failIfException, inputDataBuilder.getDataTableSpec(), dataColumns, aggregateByRow, readByGroup,
                numberOfValuesPerQuery);

            final SQLQuery query = createQueryForTest(session);

            final RowInput dataInput =
                new DefaultRowInput(inputDataBuilder.getDataTableSpec(), inputDataBuilder.getDataRows());
            final OutputConfig outputConfig = reader.createOutputConfig(EXECUTION_MONITOR, FILE_STORE_FACTORY_CREATOR,
                inputConfig, createKnimeToExternalMapping(), createExternalToKnimeMapping(), query);

            final RowOutput dataOutput = Mockito.mock(RowOutput.class);
            final RowOutput errorOutput = Mockito.mock(RowOutput.class);

            final ArgumentCaptor<DataRow> outputCapture = ArgumentCaptor.forClass(DataRow.class);
            final ArgumentCaptor<DataRow> errorCapture = ArgumentCaptor.forClass(DataRow.class);

            Mockito.doNothing().doNothing().doThrow(new RuntimeException("Some Internal Error")).when(dataOutput)
                .push(outputCapture.capture());

            // when
            reader.read(EXECUTION_MONITOR, inputConfig, createKnimeToExternalMapping(), dataInput, outputConfig,
                dataOutput, errorOutput);

            // then
            verify(dataOutput, times(3)).push(ArgumentMatchers.any());
            verify(errorOutput, times(1)).push(errorCapture.capture());

            assertThat(outputCapture.getAllValues(), hasSize(3));
            assertThat(errorCapture.getAllValues(), hasSize(1));

            final DataRow firstRow = outputCapture.getAllValues().get(0);
            assertThat(firstRow.getNumCells(), equalTo(4));
            assertThat(((StringValue)((ListDataValue)firstRow.getCell(0)).get(0)).getStringValue(), equalTo("John"));
            assertThat(firstRow.getCell(1).toString(), equalTo("Steve"));
            assertThat(firstRow.getCell(2).toString(), equalTo("John"));
            assertThat(firstRow.getCell(3).toString(), startsWith("25"));

            final DataRow secondRow = outputCapture.getAllValues().get(1);
            assertThat(secondRow.getNumCells(), equalTo(4));
            assertThat(((StringValue)((ListDataValue)secondRow.getCell(0)).get(0)).getStringValue(), equalTo("John"));
            assertThat(secondRow.getCell(1).toString(), equalTo("John"));
            assertThat(secondRow.getCell(2).toString(), equalTo("Doe"));
            assertThat(secondRow.getCell(3).toString(), startsWith("40"));

            final DataRow thirdRow = outputCapture.getAllValues().get(2);
            assertThat(thirdRow.getNumCells(), equalTo(4));
            assertThat(((StringValue)((ListDataValue)thirdRow.getCell(0)).get(0)).getStringValue(), equalTo("David"));
            assertThat(thirdRow.getCell(1).isMissing(), equalTo(true));
            assertThat(thirdRow.getCell(2).isMissing(), equalTo(true));
            assertThat(thirdRow.getCell(3).isMissing(), equalTo(true));

            final DataRow errorRow = errorCapture.getAllValues().get(0);
            assertThat(errorRow.getNumCells(), equalTo(3));
            assertThat(((StringValue)((ListDataValue)errorRow.getCell(0)).get(0)).getStringValue(), equalTo("David"));
            assertThat(((DoubleValue)((ListDataValue)errorRow.getCell(1)).get(0)).getDoubleValue(), equalTo(20.0));
            assertThat(errorRow.getCell(2).toString(), equalTo("Some Internal Error"));
        }
    }
}
