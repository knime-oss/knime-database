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

package org.knime.database.agent.binning;

import static org.junit.Assert.assertThat;
import static org.junit.Assert.assertTrue;
import static org.knime.database.TestResources.GENERAL_PATH;
import static org.knime.database.testing.framework.util.DBTestHelper.getIntegerFor;
import static org.knime.database.testing.framework.util.DataTableFromCSV.createDataTableMockFromCSV;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ExecutionException;

import org.hamcrest.Matchers;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.base.node.preproc.pmml.binner.BinnerColumnFactory.Bin;
import org.knime.base.node.preproc.pmml.binner.NumericBin;
import org.knime.base.node.preproc.pmml.binner.PMMLBinningTranslator;
import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataColumnSpecCreator;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.port.pmml.PMMLPortObject;
import org.knime.core.node.port.pmml.PMMLPortObjectSpec;
import org.knime.core.node.port.pmml.PMMLPortObjectSpecCreator;
import org.knime.core.node.port.pmml.preproc.DerivedFieldMapper;
import org.knime.database.DBDataObject;
import org.knime.database.DBType;
import org.knime.database.SQLQuery;
import org.knime.database.agent.ddl.DBStructureManipulator;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.agent.writer.DBWriterTestHelper;
import org.knime.database.agent.writer.InputData;
import org.knime.database.agent.writer.InsertParameters;
import org.knime.database.agent.writer.UIParameters;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBUniqueConstraint;
import org.knime.database.extension.oracle.Oracle;
import org.knime.database.extension.sqlite.SQLite;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.session.DBSession;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;
import org.knime.database.testing.framework.util.DataTableFromCSV;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
@SuppressWarnings({"javadoc", "deprecation"})
public class DBBinnerAgentTest extends AbstractParametrizedDBTest {

    @Rule
    public ExpectedException m_thrown = ExpectedException.none();

    public DBBinnerAgentTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    private static PMMLPortObject createPMMLPortObject(final DataTableSpec inDataTableSpec,
        final DataTableSpec outDataTableSpec, final Map<String, String> appendColumns,
        final Map<String, Bin[]> columnsToBIn) {

        final PMMLPortObjectSpec initPMMLSpec = new PMMLPortObjectSpecCreator(outDataTableSpec).createSpec();
        final PMMLPortObject initPMMLPortObject = new PMMLPortObject(initPMMLSpec, null, outDataTableSpec);
        final PMMLBinningTranslator pmmlBinningTranslator =
            new PMMLBinningTranslator(columnsToBIn, appendColumns, new DerivedFieldMapper(initPMMLPortObject));
        final PMMLPortObject outPMMLPortObject = new PMMLPortObject(initPMMLSpec, initPMMLPortObject, inDataTableSpec);
        outPMMLPortObject.addGlobalTransformations(pmmlBinningTranslator.exportToTransDict());
        return outPMMLPortObject;
    }


    private static Map<String, Bin[]> getExtremeColumnToBins() {
        final Map<String, Bin[]> columns = new HashMap<>();

        final Bin[] bins = new Bin[]{new NumericBin("Bin1", false, Double.NEGATIVE_INFINITY, true, -0.000000001),
            new NumericBin("Bin2", false, -0.000000001, true, 0),
            new NumericBin("Bin3", false, 0, true, 100000000.0),
            new NumericBin("Bin4", false, 100000000.0, true, Double.POSITIVE_INFINITY)};

        columns.put("userid", bins);

        return columns;
    }

    private static Map<String, Bin[]> getColumnToBins() {
        final Map<String, Bin[]> columns = new HashMap<>();

        final Bin[] bins = new Bin[]{new NumericBin("Bin1", false, Double.NEGATIVE_INFINITY, true, 5),
            new NumericBin("Bin2", false, 5, true, 8),
            new NumericBin("Bin3", false, 8, true, Double.POSITIVE_INFINITY)};

        columns.put("userid", bins);

        return columns;
    }

    private static Map<String, String> getColumnToAppend(final String... columns) {
        final Map<String, String> appendColumns = new HashMap<>();
        for (final String column : columns) {
            appendColumns.put(column, column + "_binned");
        }
        return appendColumns;
    }

    private static DataTableSpec createNewDataTableSpec(final DataTableSpec dataTableSpec,
        final Map<String, String> columnToAppend) {
        final List<DataColumnSpec> origDataColumnSpecs = new LinkedList<>();
        for (int i = 0; i < dataTableSpec.getNumColumns(); i++) {
            origDataColumnSpecs.add(dataTableSpec.getColumnSpec(i));
        }
        final List<DataColumnSpec> addDataColumnSpecs = new LinkedList<>();
        for (final Entry<String, String> entry : columnToAppend.entrySet()) {
            final String replacedColumnName = entry.getValue();
            if (replacedColumnName != null) {
                addDataColumnSpecs.add(new DataColumnSpecCreator(replacedColumnName, StringCell.TYPE).createSpec());
            }
        }
        origDataColumnSpecs.addAll(addDataColumnSpecs);
        return new DataTableSpec(origDataColumnSpecs.toArray(new DataColumnSpec[0]));
    }

    @Test
    public void canCreateBinnerQuery_withOneColumn_andAppendColumn() throws Exception {
        // given
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {
            final DefaultDBTable table = new DefaultDBTable("users1", "");
            DBWriterTestHelper.createExtremeTable(session, executionMonitor, table);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);
            DBWriterTestHelper.insertData(executionMonitor, dbWriter, createKnimeToExternalMapping(), table,
                GENERAL_PATH + "insertExtreme.csv", 1, true);

            final String delimitedTable = session.getDialect().delimit("users1");

            final SQLQuery query = new SQLQuery("SELECT * FROM " + delimitedTable);
            final DBDataObject data = session.getAgent(DBMetadataReader.class).getDBDataObject(executionMonitor,
                new SQLQuery("SELECT * FROM " + delimitedTable), createExternalToKnimeMapping());

            final DataTableSpec inSpec = data.getKNIMETableSpec();

            final Map<String, String> appendMap = getColumnToAppend("userid");
            final DataTableSpec outSpec = createNewDataTableSpec(data.getKNIMETableSpec(), appendMap);

            final PMMLPortObject pmmlPortObject =
                    createPMMLPortObject(inSpec, outSpec, appendMap, getExtremeColumnToBins());

            final DBBinner binnerAgent = session.getAgent(DBBinner.class);

            final DBBinnerParameters params =
                new DBBinnerParameters(query, new String[]{"userid"}, new String[]{"username"}, inSpec, pmmlPortObject);

            //when
            final SQLQuery binnerQuery = binnerAgent.createBinnerQuery(params);

            //then
            final Object[][] results =
                getValidator().executeQuery(binnerQuery.toString(), null, "username", "userid", "userid_binned");

            Assert.assertThat(results[0][0], Matchers.is("Sarah"));
            Assert.assertThat(results[0][2], Matchers.is("Bin1"));
            Assert.assertThat(results[9][0], Matchers.is("Wendy"));
            Assert.assertThat(results[9][2], Matchers.is("Bin4"));
        }
    }

    @Test
    public void canCreateBinnerQuery_withOneColumn_andWithoutAnAppendColumn() throws Exception {
        // given
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {
            final DefaultDBTable table = new DefaultDBTable("users2", "");
            DBWriterTestHelper.createTable(session, executionMonitor, table);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);
            DBWriterTestHelper.insertData(executionMonitor, dbWriter, createKnimeToExternalMapping(), table,
                GENERAL_PATH + "insert.csv", 1, true);

            final String delimitedTable = session.getDialect().delimit("users2");

            final SQLQuery query = new SQLQuery("SELECT * FROM " + delimitedTable);
            final DBDataObject data = session.getAgent(DBMetadataReader.class).getDBDataObject(executionMonitor,
                new SQLQuery("SELECT * FROM " + delimitedTable), createExternalToKnimeMapping());

            final DataTableSpec inSpec = data.getKNIMETableSpec();

            final Map<String, String> appendMap = new HashMap<>();
            appendMap.put("userid", null);

            final DataTableSpec outSpec = createNewDataTableSpec(data.getKNIMETableSpec(), appendMap);

            final PMMLPortObject pmmlPortObject = createPMMLPortObject(inSpec, outSpec, appendMap, getColumnToBins());

            final DBBinner binnerAgent = session.getAgent(DBBinner.class);

            final DBBinnerParameters params =
                new DBBinnerParameters(query, new String[]{"userid"}, new String[]{"username"}, inSpec, pmmlPortObject);

            //when
            final SQLQuery binnerQuery = binnerAgent.createBinnerQuery(params);

            //then

            assertTrue(getValidator().hasOnlyGivenColumns(binnerQuery.getQuery(), "username", "userid"));

            final Object[][] results = getValidator().executeQuery(binnerQuery.toString(), null, "username", "userid");

            Assert.assertThat(results[0][0], Matchers.is("Sarah"));
            Assert.assertThat(results[7][1], Matchers.is("Bin3"));
        }
    }

    @Test
    public void canCreateBinnerQuery_withTwoColumns_andAppendColumns() throws Exception {
        // given
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {
            final DefaultDBTable table = new DefaultDBTable("users3", "");
            createTable(session, executionMonitor, table);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);
            insertData(executionMonitor, table, dbWriter, GENERAL_PATH + "insert_three_columns.csv", 1, true);

            final String delimitedTable = session.getDialect().delimit("users3");

            final SQLQuery query = new SQLQuery("SELECT * FROM " + delimitedTable);
            final DBDataObject data = session.getAgent(DBMetadataReader.class).getDBDataObject(executionMonitor,
                new SQLQuery("SELECT * FROM " + delimitedTable), createExternalToKnimeMapping());

            final DataTableSpec inSpec = data.getKNIMETableSpec();

            final Map<String, String> appendMap = getColumnToAppend("userid", "age");
            final DataTableSpec outSpec = createNewDataTableSpec(data.getKNIMETableSpec(), appendMap);

            final Map<String, Bin[]> columnsToBin = new HashMap<>();

            Bin[] bins = new Bin[]{new NumericBin("Bin1", false, Double.NEGATIVE_INFINITY, true, 5),
                new NumericBin("Bin2", false, 5, true, 8),
                new NumericBin("Bin3", false, 8, true, Double.POSITIVE_INFINITY)};

            columnsToBin.put("userid", bins);

            bins = new Bin[]{new NumericBin("Bin1", false, Double.NEGATIVE_INFINITY, true, 15),
                new NumericBin("Bin2", false, 15, true, 20), new NumericBin("Bin3", false, 20, true, 23),
                new NumericBin("Bin4", false, 23, true, 30),
                new NumericBin("Bin5", false, 30, true, Double.POSITIVE_INFINITY)};

            columnsToBin.put("age", bins);

            final PMMLPortObject pmmlPortObject = createPMMLPortObject(inSpec, outSpec, appendMap, columnsToBin);

            final DBBinner binnerAgent = session.getAgent(DBBinner.class);

            final DBBinnerParameters params = new DBBinnerParameters(query, new String[]{"userid", "age"},
                new String[]{"username"}, inSpec, pmmlPortObject);

            if (SQLite.DB_TYPE == session.getDBType()) {
                m_thrown.expect(InvalidSettingsException.class);
                m_thrown.expectMessage("Database does not support \"CASE\". Please choose only one column.");
            }

            //when
            final SQLQuery binnerQuery = binnerAgent.createBinnerQuery(params);

            //then

            final Object[][] results = getValidator().executeQuery(binnerQuery.toString(), null, "username", "userid",
                "userid_binned", "age", "age_binned");

            Assert.assertThat(results[0][0], Matchers.is("Sarah"));
            Assert.assertThat(results[7][2], Matchers.is("Bin3"));
            Assert.assertThat(results[2][4], Matchers.is("Bin4"));

        }
    }

    @Test
    public void canCreateBinnerQuery_withTwoColumns_andAppendOnlyOneColumn() throws Exception {
        // given
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {
            final DefaultDBTable table = new DefaultDBTable("users4", "");
            createTable(session, executionMonitor, table);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);
            insertData(executionMonitor, table, dbWriter, GENERAL_PATH + "insert_three_columns.csv", 1, true);

            final String delimitedTable = session.getDialect().delimit("users4");

            final SQLQuery query = new SQLQuery("SELECT * FROM " + delimitedTable);
            final DBDataObject data = session.getAgent(DBMetadataReader.class).getDBDataObject(executionMonitor,
                new SQLQuery("SELECT * FROM " + delimitedTable), createExternalToKnimeMapping());

            final DataTableSpec inSpec = data.getKNIMETableSpec();

            final Map<String, String> appendMap = getColumnToAppend("userid", "age");
            appendMap.put("age", null);
            final DataTableSpec outSpec = createNewDataTableSpec(data.getKNIMETableSpec(), appendMap);

            final Map<String, Bin[]> columnsToBin = new HashMap<>();

            Bin[] bins = new Bin[]{new NumericBin("Bin1", false, Double.NEGATIVE_INFINITY, true, 5),
                new NumericBin("Bin2", false, 5, true, 8),
                new NumericBin("Bin3", false, 8, true, Double.POSITIVE_INFINITY)};

            columnsToBin.put("userid", bins);

            bins = new Bin[]{new NumericBin("Bin1", false, Double.NEGATIVE_INFINITY, true, 15),
                new NumericBin("Bin2", false, 15, true, 20), new NumericBin("Bin3", false, 20, true, 23),
                new NumericBin("Bin4", false, 23, true, 30),
                new NumericBin("Bin5", false, 30, true, Double.POSITIVE_INFINITY)};

            columnsToBin.put("age", bins);

            final PMMLPortObject pmmlPortObject = createPMMLPortObject(inSpec, outSpec, appendMap, columnsToBin);

            final DBBinner binnerAgent = session.getAgent(DBBinner.class);

            final DBBinnerParameters params = new DBBinnerParameters(query, new String[]{"userid", "age"},
                new String[]{"username"}, inSpec, pmmlPortObject);

            if (SQLite.DB_TYPE == session.getDBType()) {
                m_thrown.expect(InvalidSettingsException.class);
                m_thrown.expectMessage("Database does not support \"CASE\". Please choose only one column.");
            }

            //when
            final SQLQuery binnerQuery = binnerAgent.createBinnerQuery(params);

            //then

            assertTrue(getValidator().hasOnlyGivenColumns(binnerQuery.getQuery(), "username", "userid", "userid_binned",
                "age"));

            final Object[][] results =
                getValidator().executeQuery(binnerQuery.toString(), null, "username", "userid", "userid_binned", "age");

            Assert.assertThat(results[0][0], Matchers.is("Sarah"));
            Assert.assertThat(results[7][2], Matchers.is("Bin3"));
            Assert.assertThat(results[2][3], Matchers.is("Bin4"));

        }
    }

    /**
     * Testing fix for: AP-9579: DB Binner fails if a binned column contains a * in the name
     *
     * @throws Exception
     */
    @Test
    public void canCreateBinnerQuery_withCountColumn_andAppendColumns() throws Exception {
        // given
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {
            final DefaultDBTable table = new DefaultDBTable("users1", "");
            DBWriterTestHelper.createTable(session, executionMonitor, table);
            final DBWriter dbWriter = session.getAgent(DBWriter.class);
            DBWriterTestHelper.insertData(executionMonitor, dbWriter, createKnimeToExternalMapping(), table,
                GENERAL_PATH + "insert.csv", 1, true);

            final String delimitedTable = session.getDialect().delimit("users1");
            final String delimitedGroupBy =
                session.getDialect().delimit("username") + ", " + session.getDialect().delimit("userid");

            final SQLQuery query = new SQLQuery(createCountQuery(delimitedTable, delimitedGroupBy, session));
            final DBDataObject data = session.getAgent(DBMetadataReader.class).getDBDataObject(executionMonitor, query,
                createExternalToKnimeMapping());

            final DataTableSpec inSpec = data.getKNIMETableSpec();

            final Map<String, String> appendMap = getColumnToAppend("userid");
            final DataTableSpec outSpec = createNewDataTableSpec(data.getKNIMETableSpec(), appendMap);

            final PMMLPortObject pmmlPortObject = createPMMLPortObject(inSpec, outSpec, appendMap, getColumnToBins());

            final DBBinner binnerAgent = session.getAgent(DBBinner.class);

            final DBBinnerParameters params =
                new DBBinnerParameters(query, new String[]{"userid"}, new String[]{"username"}, inSpec, pmmlPortObject);

            //when
            final SQLQuery binnerQuery = binnerAgent.createBinnerQuery(params);
            final Object[][] queryResults =
                getValidator().executeQuery(binnerQuery.toString(), null, "username", "userid", "userid_binned");

            //then
            assertThat(queryResults.length, Matchers.equalTo(10));
        }
    }

    private static String createCountQuery(final String delimitedTable, final String delimitedGroupBy,
        final DBSession session) {
        final DBType dbType = session.getDBType();
        if (!dbType.equals(Oracle.DB_TYPE)) {
            return String.format("SELECT %s, COUNT(*) AS %s FROM %s GROUP BY %s", delimitedGroupBy,
                session.getDialect().delimit("CNT"), delimitedTable, delimitedGroupBy);
        }
        return "SELECT " + delimitedGroupBy + ", COUNT(*) FROM " + delimitedTable + "  GROUP BY " + delimitedGroupBy;
    }

    private static void createTable(final DBSession session, final ExecutionMonitor executionMonitor,
        final DefaultDBTable table) throws CanceledExecutionException, SQLException {

        final DBColumn userIdColumn = new DBColumn("userid", getIntegerFor(session), false);
        final DBColumn userNameColumn = new DBColumn("username", "varchar(20)", false);
        final DBColumn ageColumn = new DBColumn("age", getIntegerFor(session), false);
        final DBColumn[] dbColumns = new DBColumn[]{userIdColumn, userNameColumn, ageColumn};

        final CreateTableParameters tableParameters =
            CreateTableParameters
                .builder(table, dbColumns,
                    new DBUniqueConstraint[]{
                        new DBUniqueConstraint("primarykey", new HashSet<>(Arrays.asList(userIdColumn)), true)})
                .build();

        final DBStructureManipulator structureManipulator = session.getAgent(DBStructureManipulator.class);
        structureManipulator.createTable(executionMonitor, tableParameters);
    }

    private void insertData(final ExecutionMonitor executionMonitor, final DefaultDBTable table,
        final DBWriter dbWriter, final String path, final int batchSize, final boolean failOnError)
        throws InvalidSettingsException, SQLException, CanceledExecutionException, ExecutionException, IOException {
        final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV(path);
        final UIParameters uiParameters = new UIParameters(batchSize, failOnError);
        final InputData inputData = dataTableFromCSV.getInputDataForWriter();
        final InsertParameters insertParameters = new InsertParameters(uiParameters, inputData,
            new String[]{"userid", "username", "age"}, createKnimeToExternalMapping());

        dbWriter.insert(executionMonitor, table, insertParameters);
    }

}
