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

package org.knime.database.agent.rowfilter;

import static org.knime.database.TestResources.DB_STATEMENT_GENERATION_CSV_PATH;
import static org.knime.database.testing.framework.util.DBTestHelper.EXECUTION_MONITOR;
import static org.knime.database.testing.framework.util.DataTableFromCSV.createDataTableMockFromCSV;

import java.io.IOException;
import java.sql.SQLException;
import java.util.concurrent.ExecutionException;

import org.hamcrest.Matchers;
import org.junit.Assert;
import org.junit.Test;
import org.knime.base.data.filter.row.dialog.component.DefaultGroupTypes;
import org.knime.base.data.filter.row.dialog.model.ColumnSpec;
import org.knime.base.data.filter.row.dialog.model.Condition;
import org.knime.base.data.filter.row.dialog.model.Group;
import org.knime.base.data.filter.row.dialog.model.Node;
import org.knime.base.data.filter.row.dialog.model.Operation;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.database.SQLQuery;
import org.knime.database.agent.ddl.DBStructureManipulator;
import org.knime.database.agent.rowfilter.registry.DBOperatorRegistry;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.agent.writer.InputData;
import org.knime.database.agent.writer.InsertParameters;
import org.knime.database.agent.writer.UIParameters;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBUniqueConstraint;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.session.DBSession;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;
import org.knime.database.testing.framework.util.DBTestHelper;
import org.knime.database.testing.framework.util.DataTableBuilder;
import org.knime.database.testing.framework.util.DataTableFromCSV;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
@SuppressWarnings("javadoc")
public class DBRowFilterAgentTest extends AbstractParametrizedDBTest {

    public DBRowFilterAgentTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @Test
    public void canCreatesFilteredStatement_withQuotedValue() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            // create table
            final DefaultDBTable table = new DefaultDBTable("dailyincome");
            final DBColumn[] columns = {new DBColumn("vendorid", "varchar(10)", true),
                new DBColumn("incomeday", "varchar(10)", false), new DBColumn("incomeamount", "INTEGER", true)};
            DBTestHelper.createTable(session, table, columns);

            // insert data
            final DataTableBuilder tableBuilder = new DataTableBuilder();
            tableBuilder.withColumn("vendorid", StringCell.TYPE).withColumn("incomeamount", IntCell.TYPE)
                .withColumn("incomeday", StringCell.TYPE);
            tableBuilder.addRow("Steve's", 1, "MON");
            tableBuilder.addRow("John's", 2, "TUE");
            tableBuilder.addRow("Mark", 3, "WED");
            DBTestHelper.insertData(session, createKnimeToExternalMapping(), table, tableBuilder.getRowInput(),
                new String[]{"vendorid", "incomeday", "incomeamount"});

            final DBSQLDialect dialect = session.getDialect();

            final SQLQuery query = new SQLQuery("SELECT * FROM " + dialect.delimit("dailyincome"));

            final Condition condition = new Condition(1);
            condition.setColumnSpec(new ColumnSpec("vendorid", StringCell.TYPE));
            condition.setOperation(new Operation(DBOperators.EQUAL, new String[]{"Steve's"}));

            final DBOperatorRegistry registry = DBOperatorRegistry.getInstance(getType());

            // when
            final SQLQuery filteredQuery =
                session.getAgent(DBRowFilter.class).createFilteredQuery(query, new Node(condition), registry);

            // then
            final int actualRowNumbers = getValidator().queryRowNumbers(filteredQuery.toString());
            Assert.assertThat(actualRowNumbers, Matchers.is(1));
        }
    }

    @Test
    public void canCreatesFilteredStatement_withOneFilter() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            prepareData(session, EXECUTION_MONITOR);

            final DBSQLDialect dialect = session.getDialect();

            final SQLQuery query = new SQLQuery("SELECT * FROM " + dialect.delimit("dailyincome"));

            final Condition condition = new Condition(1);
            condition.setColumnSpec(new ColumnSpec("vendorid", StringCell.TYPE));
            condition.setOperation(new Operation(DBOperators.EQUAL, new String[]{"FREDS"}));

            final DBOperatorRegistry registry = DBOperatorRegistry.getInstance(getType());

            // when
            final SQLQuery filteredQuery =
                session.getAgent(DBRowFilter.class).createFilteredQuery(query, new Node(condition), registry);

            // then
            final int actualRowNumbers = getValidator().queryRowNumbers(filteredQuery.toString());
            Assert.assertThat(actualRowNumbers, Matchers.is(8));
        }
    }

    @Test
    public void canCreatesFilteredStatement_withTwoFilters() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            prepareData(session, EXECUTION_MONITOR);

            final DBSQLDialect dialect = session.getDialect();

            final SQLQuery query = new SQLQuery("SELECT * FROM " + dialect.delimit("dailyincome"));

            final Condition condition1 = new Condition(1);
            condition1.setColumnSpec(new ColumnSpec("vendorid", StringCell.TYPE));
            condition1.setOperation(new Operation(DBOperators.EQUAL, new String[]{"FREDS"}));

            final Condition condition2 = new Condition(2);
            condition2.setColumnSpec(new ColumnSpec("vendorid", StringCell.TYPE));
            condition2.setOperation(new Operation(DBOperators.EQUAL, new String[]{"SPIKE"}));

            final Group group = new Group(1, DefaultGroupTypes.OR);

            final Node root = new Node(group);
            root.addChild(new Node(condition1));
            root.addChild(new Node(condition2));

            final DBOperatorRegistry registry = DBOperatorRegistry.getInstance(getType());

            // when
            final SQLQuery filteredQuery =
                session.getAgent(DBRowFilter.class).createFilteredQuery(query, root, registry);

            // then
            final int actualRowNumbers = getValidator().queryRowNumbers(filteredQuery.toString());
            Assert.assertThat(actualRowNumbers, Matchers.is(21));
        }
    }

    @Test
    public void canCreatesPossibleValuesStatement() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            prepareData(session, EXECUTION_MONITOR);

            final DBSQLDialect dialect = session.getDialect();

            final SQLQuery query = new SQLQuery("SELECT * FROM " + dialect.delimit("dailyincome"));

            // when
            final SQLQuery filteredQuery = session.getAgent(DBRowFilter.class).createPossibleValuesQuery(query,
                new ColumnSpec("vendorid", StringCell.TYPE));

            // then
            final int actualRowNumbers = getValidator().queryRowNumbers(filteredQuery.toString());
            Assert.assertThat(actualRowNumbers, Matchers.is(3));
        }
    }

    private void prepareData(final DBSession session, final ExecutionMonitor executionMonitor)
        throws InvalidSettingsException, IOException, SQLException, CanceledExecutionException, ExecutionException {

        final DefaultDBTable table = new DefaultDBTable("dailyincome");

        final DBColumn[] columns = {new DBColumn("vendorid", "varchar(10)", true),
            new DBColumn("incomeday", "varchar(10)", true), new DBColumn("incomeamount", "INTEGER", true)};
        final CreateTableParameters tableParams =
            CreateTableParameters.builder(table, columns, new DBUniqueConstraint[0]).build();
        session.getAgent(DBStructureManipulator.class).createTable(executionMonitor, tableParams);
        final DataTableFromCSV dataTableFromCSV =
            createDataTableMockFromCSV(DB_STATEMENT_GENERATION_CSV_PATH + "daily_income.csv");
        final UIParameters uiParameters = new UIParameters(3, false);
        final InputData inputData = dataTableFromCSV.getInputDataForWriter();

        final InsertParameters insertParameters = new InsertParameters(uiParameters, inputData,
            new String[]{"vendorid", "incomeday", "incomeamount"}, createKnimeToExternalMapping());

        final DBWriter dbWriter = session.getAgent(DBWriter.class);
        dbWriter.insert(executionMonitor, table, insertParameters);
        final int actualRowNumbers = getValidator().queryRowNumbers("dailyincome", "");
        Assert.assertThat(actualRowNumbers, Matchers.is(28));
    }

}
