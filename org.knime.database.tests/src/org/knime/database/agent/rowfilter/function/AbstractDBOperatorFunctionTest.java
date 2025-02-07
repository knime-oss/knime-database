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

package org.knime.database.agent.rowfilter.function;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.knime.database.TestResources.DB_ROW_FILTER_CSV_PATH;
import static org.knime.database.testing.framework.util.DataTableFromCSV.createDataTableMockFromCSV;

import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicInteger;

import org.hamcrest.Matchers;
import org.junit.Assert;
import org.knime.base.data.filter.row.dialog.model.ColumnSpec;
import org.knime.base.data.filter.row.dialog.model.Condition;
import org.knime.base.data.filter.row.dialog.model.Node;
import org.knime.base.data.filter.row.dialog.model.Operation;
import org.knime.base.data.filter.row.dialog.model.Operator;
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

    protected static void compareValues(final Object[][] result, final Object... expectedValues) {
        final Collection<Object> dbValues = new ArrayList<>(expectedValues.length);
        for (int i = 0; i < expectedValues.length; i++) {
            dbValues.add(result[i][0]);
        }
        assertThat(dbValues, containsInAnyOrder(expectedValues));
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
                new DBColumn("time", MSAccess.DB_TYPE.equals(getType()) ? "DATETIME"
                    : Oracle.DB_TYPE.equals(getType()) ? "TIMESTAMP" : "TIME", false)};

        final CreateTableParameters tableParams =
            CreateTableParameters.builder(table, columns, new DBUniqueConstraint[0]).build();
        session.getAgent(DBStructureManipulator.class).createTable(executionMonitor, tableParams);

        final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV(DB_ROW_FILTER_CSV_PATH + "all_types.csv");

        final InputData data = dataTableFromCSV.getInputDataForWriter();

        final InsertParameters insertParameters = new InsertParameters(new UIParameters(10, true), data,
            new String[]{"string", "integer", "long", "double", "date", "date_time", "time"},
            createKnimeToExternalMapping());

        final DBWriter dbWriter = session.getAgent(DBWriter.class);
        dbWriter.insert(executionMonitor, table, insertParameters);

        // check
        final int actualRowNumbers = getValidator().queryRowNumbers(m_tableName, "");
        Assert.assertThat(actualRowNumbers, Matchers.is(4));
    }

}
