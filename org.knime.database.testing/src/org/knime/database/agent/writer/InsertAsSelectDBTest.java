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
package org.knime.database.agent.writer;

import java.sql.JDBCType;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.concurrent.ExecutionException;
import java.util.stream.Collectors;

import org.hamcrest.core.IsEqual;
import org.junit.Assert;
import org.junit.Test;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.database.DBDataObject;
import org.knime.database.DBTableSpec;
import org.knime.database.SQLQuery;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.model.impl.DefaultDBColumn;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.session.DBSession;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;
import org.knime.database.testing.framework.util.DBTestHelper;
import org.knime.database.testing.framework.util.DataTableBuilder;
import org.mockito.Mockito;

/**
 * 
 * Test for insert as select functionality.
 * 
 * @author Gal Rubinstein
 *
 */
public class InsertAsSelectDBTest extends AbstractParametrizedDBTest {

    @SuppressWarnings("javadoc")
    public InsertAsSelectDBTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @SuppressWarnings("javadoc")
    @Test
    public void canInsertAsSelect() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {
            createInsertAsSelectTables(session);
            DefaultDBColumn[] cols =
                new DefaultDBColumn[]{new DefaultDBColumn("vendorid", JDBCType.VARCHAR, "VARCHAR(10)"),
                    new DefaultDBColumn("incomeamount", JDBCType.INTEGER, "INTEGER")};
            final DBSQLDialect dialect = session.getDialect();
            final String selectFrom = String.format("SELECT %s FROM %s",
                Arrays.stream(cols).map(col -> dialect.delimit(col.getName())).collect(Collectors.joining(", ")),
                dialect.createFullName(new DefaultDBTable("users", "")));

            final SQLQuery query = new SQLQuery(selectFrom);
            final DefaultDBTable targetTable = new DefaultDBTable("users_cp", "");

            final DBDataObject sourceDBData = Mockito.mock(DBDataObject.class);
            Mockito.when(sourceDBData.getQuery()).thenReturn(query);
            final DBTableSpec spec = Mockito.mock(DBTableSpec.class);

            Mockito.when(spec.getColumns()).thenReturn(cols);
            Mockito.when(sourceDBData.getDBTableSpec()).thenReturn(spec);

            //when
            session.getAgent(DBWriter.class).insertAsSelect(new ExecutionMonitor(), targetTable, sourceDBData);

            //then
            final int rowCount = getValidator().queryRowNumbers(targetTable.getName(), "");

            Assert.assertThat(rowCount, IsEqual.equalTo(2));
        }
    }

    private void createInsertAsSelectTables(final DBSession session)
        throws CanceledExecutionException, SQLException, InvalidSettingsException, ExecutionException {
        final DBColumn[] mainTableColumns = {new DBColumn("vendorid", "varchar(10)", true),
            new DBColumn("incomeday", "varchar(10)", true), new DBColumn("incomeamount", "INTEGER", true)};
        final DefaultDBTable mainTable = new DefaultDBTable("users", "");

        DBTestHelper.createTable(session, mainTable, mainTableColumns);
        // insert data
        final DataTableBuilder tableBuilder = new DataTableBuilder();
        tableBuilder.withColumn("vendorid", StringCell.TYPE).withColumn("incomeday", StringCell.TYPE)
            .withColumn("incomeamount", IntCell.TYPE);
        tableBuilder.addRow("vend1", "monday", 25);
        tableBuilder.addRow("vend2", "tursday", 40);
        DBTestHelper.insertData(session, createKnimeToExternalMapping(), mainTable,
            tableBuilder.getRowInput(), new String[]{"vendorid", "incomeday", "incomeamount"});

        final DefaultDBTable targetTable = new DefaultDBTable("users_cp", "");
        final DBColumn[] targetTableColumns =
            {new DBColumn("vendorid", "varchar(10)", true), new DBColumn("incomeamount", "INTEGER", true)};
        DBTestHelper.createTable(session, targetTable, targetTableColumns);
    }
}
