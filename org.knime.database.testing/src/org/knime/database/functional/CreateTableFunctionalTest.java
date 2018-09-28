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

package org.knime.database.functional;

import static java.lang.Boolean.FALSE;
import static java.lang.Boolean.TRUE;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;
import static org.junit.Assert.assertThat;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeThat;

import java.sql.ResultSet;
import java.util.Collections;

import org.junit.Assert;
import org.junit.Test;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.SQLQuery;
import org.knime.database.agent.ddl.DBStructureManipulator;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBUniqueConstraint;
import org.knime.database.extension.h2.H2;
import org.knime.database.extension.msaccess.MSAccess;
import org.knime.database.extension.mysql.MySQL;
import org.knime.database.extension.oracle.Oracle;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.DBValidator;
import org.knime.database.testing.framework.Database;

@SuppressWarnings("javadoc")
public class CreateTableFunctionalTest extends AbstractParametrizedDBTest {

    public CreateTableFunctionalTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @Test
    public void canCreateTable() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final String userTable = "user_table";

            Assert.assertThat(getValidator().hasTable(userTable), is(FALSE));

            final DBStructureManipulator structureManipulator = session.getAgent(DBStructureManipulator.class);

            final DefaultDBTable table = new DefaultDBTable(userTable, "");
            final org.knime.database.dialect.DBColumn[] dbColumns = new DBColumn[]{
                new DBColumn("userid", "INTEGER", false), new DBColumn("username", "varchar(20)", false)};

            final CreateTableParameters tableParameters =
                CreateTableParameters.builder(table, dbColumns, new DBUniqueConstraint[0]).build();
            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            // when
            structureManipulator.createTable(executionMonitor, tableParameters);

            // then
            Assert.assertThat(getValidator().hasTable(userTable), is(TRUE));
        }
    }

    @Test
    public void canCreateTableWithPrimaryKey() throws Exception {
        // given
        final String tableWithPK = "table_with_pk";
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            Assert.assertThat(getValidator().hasTable(tableWithPK), is(FALSE));

            final DBStructureManipulator structureManipulator = session.getAgent(DBStructureManipulator.class);

            final DefaultDBTable table = new DefaultDBTable(tableWithPK, "");
            final org.knime.database.dialect.DBColumn[] dbColumns =
                new DBColumn[]{new DBColumn("userid", "INTEGER", false), new DBColumn("username", "varchar(20)", true)};

            final CreateTableParameters tableParameters = CreateTableParameters
                .builder(table, dbColumns,
                    new DBUniqueConstraint[]{new DBUniqueConstraint("pk01", Collections.singleton(dbColumns[0]), true)})
                .build();
            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            // when
            structureManipulator.createTable(executionMonitor, tableParameters);

            // then
            Assert.assertThat(getValidator().hasTable(tableWithPK), is(TRUE));

            getValidator().verifyMetadata(metadata -> {
                try (ResultSet rs = metadata.getPrimaryKeys(null, null, tableWithPK)) {
                    assertThat(rs.next(), is(TRUE));
                    final String pkey = rs.getString(DBValidator.PK_NAME).toLowerCase();
                    if (MSAccess.DB_TYPE.equals(getType())) {
                        assertTrue("PK_NAME " + pkey + " is invalid",
                            "pk01".equals(pkey) || pkey.startsWith("sys_pk_"));
                    } else {
                        assertThat(pkey, equalTo(MySQL.DB_TYPE.equals(getType()) ? "primary" : "pk01"));
                    }
                    assertThat(rs.getString(DBValidator.TABLE_NAME).toLowerCase(), is(tableWithPK));
                    assertThat(rs.getString(DBValidator.COLUMN_NAME).toLowerCase(), is("userid"));
                    assertThat(rs.next(), is(FALSE));
                }
            });

        }
    }

    @Test
    public void canCreateTemporaryTable() throws Exception {
        //As of version 4.0.4, UCanAccess does not support temporary table
        assumeThat(getType(), not(equalTo(MSAccess.DB_TYPE)));

        // given
        final String tempTable = "temp_table";
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            Assert.assertThat(getValidator().hasTable(tempTable), is(FALSE));

            final DBStructureManipulator structureManipulator = session.getAgent(DBStructureManipulator.class);

            final DefaultDBTable table = new DefaultDBTable(tempTable, "");
            final org.knime.database.dialect.DBColumn[] dbColumns =
                new DBColumn[]{new DBColumn("userid", "INTEGER", false), new DBColumn("username", "varchar(20)", true)};

            final CreateTableParameters tableParameters =
                CreateTableParameters.builder(table, dbColumns, new DBUniqueConstraint[0]).withTemporary(true).build();
            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            // when
            structureManipulator.createTable(executionMonitor, tableParameters);

            // then
            if (H2.DB_TYPE.equals(getType()) || Oracle.DB_TYPE.equals(getType())) {
                Assert.assertThat(getValidator().hasTable(tempTable), is(TRUE));
            } else {
                getLogger().warnWithFormat("Can't test a creation of Temporary Table for the %s", getType());
            }
        }
    }

    @Test
    public void canHandleIfNotExistsCase() throws Exception {
        // given
        final String userTable = "user_table";
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            Assert.assertThat(getValidator().hasTable(userTable), is(FALSE));

            final DBStructureManipulator structureManipulator = session.getAgent(DBStructureManipulator.class);

            final DefaultDBTable table = new DefaultDBTable(userTable, "");
            final org.knime.database.dialect.DBColumn[] dbColumns =
                new DBColumn[]{new DBColumn("userid", "INTEGER", false), new DBColumn("username", "varchar(20)", true)};

            final CreateTableParameters.Builder builder =
                CreateTableParameters.builder(table, dbColumns, new DBUniqueConstraint[0]);
            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            structureManipulator.createTable(executionMonitor, builder.build());

            Assert.assertThat(getValidator().hasTable(userTable), is(TRUE));

            // when
            structureManipulator.createTable(executionMonitor, builder.withIfNotExists(true).build());

            // then
            Assert.assertThat(getValidator().hasTable(userTable), is(TRUE));
        }
    }

    @Test
    public void canCreateTableAsSelect() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final DBSQLDialect dialect = session.getDialect();

            final String oldUserTable = "old_user_table";
            final String newUserTable = "new_user_table";

            final DBStructureManipulator structureManipulator = session.getAgent(DBStructureManipulator.class);

            final DefaultDBTable table = new DefaultDBTable(oldUserTable, "");
            final DBColumn[] dbColumns = new DBColumn[]{new DBColumn("userid", "INTEGER", false),
                new DBColumn("username", "varchar(20)", false)};

            final CreateTableParameters tableParameters =
                CreateTableParameters.builder(table, dbColumns, new DBUniqueConstraint[0]).build();
            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            structureManipulator.createTable(executionMonitor, tableParameters);

            Assert.assertThat(getValidator().hasTable(oldUserTable), is(TRUE));
            Assert.assertThat(getValidator().hasTable(newUserTable), is(FALSE));

            final DefaultDBTable newTable = new DefaultDBTable(newUserTable, "");

            final String queryString = "SELECT " + dialect.delimit("userid") + ", " + dialect.delimit("username")
                + " FROM " + dialect.delimit(oldUserTable);

            final SQLQuery query = new SQLQuery(queryString);

            // when
            structureManipulator.createTableAsSelect(executionMonitor, newTable, query);

            // then
            Assert.assertThat(getValidator().hasTable(newUserTable), is(TRUE));
        }
    }

}
