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

package org.knime.database.agent.writer;

import static org.knime.database.testing.framework.util.DBTestHelper.EXECUTION_MONITOR;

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
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {
            createInsertAsSelectTables(session);
            final DefaultDBColumn[] cols =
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
            session.getAgent(DBWriter.class).insertAsSelect(EXECUTION_MONITOR, targetTable, sourceDBData);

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
