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

package org.knime.database.agent.rowfilter.function;

import static org.knime.database.TestResources.DB_ROW_FILTER_CSV_PATH;
import static org.knime.database.testing.framework.util.DataTableFromCSV.createDataTableMockFromCSV;

import java.io.IOException;
import java.sql.SQLException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicInteger;

import org.hamcrest.Matchers;
import org.junit.Assert;
import org.knime.core.data.DataType;
import org.knime.core.data.def.DoubleCell;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.LongCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.data.time.localdate.LocalDateCellFactory;
import org.knime.core.data.time.localdatetime.LocalDateTimeCellFactory;
import org.knime.core.data.time.localtime.LocalTimeCellFactory;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.rowfilter.model.ColumnSpec;
import org.knime.core.node.rowfilter.model.Condition;
import org.knime.core.node.rowfilter.model.Node;
import org.knime.core.node.rowfilter.model.Operation;
import org.knime.core.node.rowfilter.model.Operator;
import org.knime.database.SQLQuery;
import org.knime.database.agent.ddl.DBStructureManipulator;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.agent.writer.InputData;
import org.knime.database.agent.writer.InsertParameters;
import org.knime.database.agent.writer.UIParameters;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBUniqueConstraint;
import org.knime.database.extension.msaccess.MSAccess;
import org.knime.database.extension.mssql.MSSQLServer;
import org.knime.database.extension.mysql.MySQL;
import org.knime.database.extension.oracle.Oracle;
import org.knime.database.extension.postgres.Postgres;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.session.DBSession;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.Database;
import org.knime.database.testing.framework.util.DataTableFromCSV;

@SuppressWarnings("javadoc")
public abstract class AbstractDBOperatorFunctionTest extends AbstractParametrizedDBTest {

    private static final AtomicInteger TABLE_COUNTER = new AtomicInteger();

    protected static Node newStringNode(final Operator operator, final String... values) {
        return newNode("string", StringCell.TYPE, operator, values);
    }

    protected static Node newIntegerNode(final Operator operator, final String... values) {
        return newNode("integer", IntCell.TYPE, operator, values);
    }

    protected static Node newLongNode(final Operator operator, final String... values) {
        return newNode("long", LongCell.TYPE, operator, values);
    }

    protected static Node newDoubleNode(final Operator operator, final String... values) {
        return newNode("double", DoubleCell.TYPE, operator, values);
    }

    protected static Node newDateNode(final Operator operator, final String... values) {
        return newNode("date", LocalDateCellFactory.TYPE, operator, values);
    }

    protected static Node newDateTimeNode(final Operator operator, final String... values) {
        return newNode("date_time", LocalDateTimeCellFactory.TYPE, operator, values);
    }

    protected static Node newTimeNode(final Operator operator, final String... values) {
        return newNode("time", LocalTimeCellFactory.TYPE, operator, values);
    }

    private static Node newNode(final String name, final DataType type, final Operator operator,
        final String... values) {
        final Condition condition = new Condition(1);
        condition.setColumnSpec(new ColumnSpec(name, type));
        condition.setOperation(new Operation(operator, values));
        return new Node(condition);
    }

    private final String m_tableName;

    public AbstractDBOperatorFunctionTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);

        //to avoid the SQLite's table already exists exception
        m_tableName = "row_filter_" + TABLE_COUNTER.incrementAndGet();
    }

    protected SQLQuery getInitialQuery(final DBSQLDialect dialect) {
        return new SQLQuery("SELECT * FROM " + dialect.delimit(m_tableName));
    }

    protected void prepareData(final DBSession session)
        throws InvalidSettingsException, IOException, SQLException, CanceledExecutionException, ExecutionException {

        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        final DefaultDBTable table = new DefaultDBTable(m_tableName);

        final DBColumn[] columns =
            {new DBColumn("string", "VARCHAR(255)", false), new DBColumn("integer", "INTEGER", false),
                new DBColumn("long", Oracle.DB_TYPE.equals(getType()) ? "NUMBER(18)" : "NUMERIC", false),
                new DBColumn("double",
                    Postgres.DB_TYPE.equals(getType()) || MSSQLServer.DB_TYPE.equals(getType())
                        || Oracle.DB_TYPE.equals(getType()) ? "DOUBLE PRECISION" : "DOUBLE",
                    false),
                new DBColumn("date", MSAccess.DB_TYPE.equals(getType()) ? "DATETIME" : "DATE", false),
                new DBColumn("date_time",
                    MSAccess.DB_TYPE.equals(getType()) || MSSQLServer.DB_TYPE.equals(getType())
                        || MySQL.DB_TYPE.equals(getType()) ? "DATETIME" : "TIMESTAMP",
                    false),
                new DBColumn("time",
                    MSAccess.DB_TYPE.equals(getType()) ? "DATETIME"
                        : MSAccess.DB_TYPE.equals(getType()) || Oracle.DB_TYPE.equals(getType()) ? "TIMESTAMP" : "TIME",
                    false)};

        final CreateTableParameters tableParams =
            CreateTableParameters.builder(table, columns, new DBUniqueConstraint[0]).build();
        session.getAgent(DBStructureManipulator.class).createTable(executionMonitor, tableParams);

        final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV(DB_ROW_FILTER_CSV_PATH + "all_types.csv");

        final InputData data = dataTableFromCSV.getInputDataForWriter();

        final InsertParameters insertParameters = new InsertParameters(new UIParameters(10, true), data,
            new String[]{"string", "integer", "long", "double", "date", "date_time", "time"},
            getKnimeToExternalMapping());

        final DBWriter dbWriter = session.getAgent(DBWriter.class);
        dbWriter.insert(executionMonitor, table, insertParameters);

        // check
        final int actualRowNumbers = getValidator().queryRowNumbers(m_tableName, "");
        Assert.assertThat(actualRowNumbers, Matchers.is(4));
    }

}
