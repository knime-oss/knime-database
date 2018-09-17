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

package org.knime.database.agent.rowfilter;

import static org.knime.database.TestResources.DB_STATEMENT_GENERATION_CSV_PATH;
import static org.knime.database.testing.framework.util.DataTableFromCSV.createDataTableMockFromCSV;

import java.io.IOException;
import java.sql.SQLException;
import java.util.concurrent.ExecutionException;

import org.hamcrest.Matchers;
import org.junit.Assert;
import org.junit.Test;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.rowfilter.model.ColumnSpec;
import org.knime.core.node.rowfilter.model.Condition;
import org.knime.core.node.rowfilter.model.Group;
import org.knime.core.node.rowfilter.model.Node;
import org.knime.core.node.rowfilter.model.Operation;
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
import org.knime.database.testing.framework.util.DataTableFromCSV;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
@SuppressWarnings("javadoc")
public class DBRowFilterAgentTest extends AbstractParametrizedDBTest {

    /**
     * Constructor for class DBRowFilterAgentTest.
     *
     * @param testsetName
     * @param database
     */
    public DBRowFilterAgentTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @Test
    public void canCreatesFilteredStatement_withOneFilter() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            prepareData(session);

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
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            prepareData(session);

            final DBSQLDialect dialect = session.getDialect();

            final SQLQuery query = new SQLQuery("SELECT * FROM " + dialect.delimit("dailyincome"));

            final Condition condition1 = new Condition(1);
            condition1.setColumnSpec(new ColumnSpec("vendorid", StringCell.TYPE));
            condition1.setOperation(new Operation(DBOperators.EQUAL, new String[]{"FREDS"}));

            final Condition condition2 = new Condition(2);
            condition2.setColumnSpec(new ColumnSpec("vendorid", StringCell.TYPE));
            condition2.setOperation(new Operation(DBOperators.EQUAL, new String[]{"SPIKE"}));

            final Group group = new Group(1, DBGroupTypes.OR);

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
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            prepareData(session);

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

    private void prepareData(final DBSession session)
        throws InvalidSettingsException, IOException, SQLException, CanceledExecutionException, ExecutionException {

        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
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

        final InsertParameters insertParameters =
            new InsertParameters(uiParameters, inputData, new String[]{"vendorid", "incomeday", "incomeamount"});

        final DBWriter dbWriter = session.getAgent(DBWriter.class);
        dbWriter.insert(executionMonitor, table, insertParameters);
        final int actualRowNumbers = getValidator().queryRowNumbers("dailyincome", "");
        Assert.assertThat(actualRowNumbers, Matchers.is(28));
    }

}
