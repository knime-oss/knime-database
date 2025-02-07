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
import org.knime.database.testing.framework.Database;
import org.knime.database.testing.framework.validator.DBValidator;

@SuppressWarnings("javadoc")
public class CreateTableFunctionalTest extends AbstractParametrizedDBTest {

    public CreateTableFunctionalTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @Test
    public void canCreateTable() throws Exception {
        // given
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {

            final String userTable = "user_table";

            Assert.assertThat(getValidator().hasTable(userTable), is(FALSE));

            final DBStructureManipulator structureManipulator = session.getAgent(DBStructureManipulator.class);

            final DefaultDBTable table = new DefaultDBTable(userTable, "");
            final org.knime.database.dialect.DBColumn[] dbColumns = new DBColumn[]{
                new DBColumn("userid", "INTEGER", false), new DBColumn("username", "varchar(20)", false)};

            final CreateTableParameters tableParameters =
                CreateTableParameters.builder(table, dbColumns, new DBUniqueConstraint[0]).build();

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
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {

            Assert.assertThat(getValidator().hasTable(tableWithPK), is(FALSE));

            final DBStructureManipulator structureManipulator = session.getAgent(DBStructureManipulator.class);

            final DefaultDBTable table = new DefaultDBTable(tableWithPK, "");
            final org.knime.database.dialect.DBColumn[] dbColumns =
                new DBColumn[]{new DBColumn("userid", "INTEGER", false), new DBColumn("username", "varchar(20)", true)};

            final CreateTableParameters tableParameters = CreateTableParameters
                .builder(table, dbColumns,
                    new DBUniqueConstraint[]{new DBUniqueConstraint("pk01", Collections.singleton(dbColumns[0]), true)})
                .build();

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
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {

            Assert.assertThat(getValidator().hasTable(tempTable), is(FALSE));

            final DBStructureManipulator structureManipulator = session.getAgent(DBStructureManipulator.class);

            final DefaultDBTable table = new DefaultDBTable(tempTable, "");
            final org.knime.database.dialect.DBColumn[] dbColumns =
                new DBColumn[]{new DBColumn("userid", "INTEGER", false), new DBColumn("username", "varchar(20)", true)};

            final CreateTableParameters tableParameters =
                CreateTableParameters.builder(table, dbColumns, new DBUniqueConstraint[0]).withTemporary(true).build();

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
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {

            Assert.assertThat(getValidator().hasTable(userTable), is(FALSE));

            final DBStructureManipulator structureManipulator = session.getAgent(DBStructureManipulator.class);

            final DefaultDBTable table = new DefaultDBTable(userTable, "");
            final org.knime.database.dialect.DBColumn[] dbColumns =
                new DBColumn[]{new DBColumn("userid", "INTEGER", false), new DBColumn("username", "varchar(20)", true)};

            final CreateTableParameters.Builder builder =
                CreateTableParameters.builder(table, dbColumns, new DBUniqueConstraint[0]);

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
        //UCanAccess does not support create table as select with data
        assumeThat(getType(), not(equalTo(MSAccess.DB_TYPE)));
        // given
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), executionMonitor)) {

            final DBSQLDialect dialect = session.getDialect();

            final String oldUserTable = "old_user_table";
            final String newUserTable = "new_user_table";

            final DBStructureManipulator structureManipulator = session.getAgent(DBStructureManipulator.class);

            final DefaultDBTable table = new DefaultDBTable(oldUserTable, "");
            final DBColumn[] dbColumns = new DBColumn[]{new DBColumn("userid", "INTEGER", false),
                new DBColumn("username", "varchar(20)", false)};

            final CreateTableParameters tableParameters =
                CreateTableParameters.builder(table, dbColumns, new DBUniqueConstraint[0]).build();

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
