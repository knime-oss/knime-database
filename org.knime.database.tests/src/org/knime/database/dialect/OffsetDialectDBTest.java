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
package org.knime.database.dialect;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.core.Is.is;
import static org.junit.Assert.fail;
import static org.knime.database.testing.framework.util.DBTestHelper.EXECUTION_MONITOR;
import static org.knime.database.testing.framework.util.DBTestHelper.getIntegerFor;
import static org.knime.database.testing.framework.validator.DBValidator.column;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

import org.junit.Test;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.StringCell;
import org.knime.database.SQLQuery;
import org.knime.database.TestResources;
import org.knime.database.extension.oracle.dialect.OracleDBSQLDialect;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;
import org.knime.database.testing.framework.util.DBTestHelper;
import org.knime.database.testing.framework.util.DataTableBuilder;

/**
 * Tests the
 * {@link DBSQLDialect.DataManipulationLanguage#createLimitQueryWithOffset(org.knime.database.SQLQuery, long, long)}-method.
 *
 * @author Martin Horn, KNIME GmbH, Konstanz, Germany
 */
public class OffsetDialectDBTest extends AbstractParametrizedDBTest {

    /**
     * DBs that don't support 'offset'-query, i.e. don't implement
     * {@link DBSQLDialect.DataManipulationLanguage#createLimitQueryWithOffset(SQLQuery, long, long)}.
     */
    private static final List<Class<?>> DB_NO_OFFSET_SUPPORT = Arrays.asList(OracleDBSQLDialect.class);

    @SuppressWarnings("javadoc")
    public OffsetDialectDBTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    /**
     * Tests the correct functioning of a limited query with an offset.
     *
     * @throws Exception
     */
    @Test
    public void testLimitOffsetQuery() throws Exception {
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {
            final DBSQLDialect dialect = session.getDialect();
            if (DB_NO_OFFSET_SUPPORT.contains(dialect.getClass())) {
                try {
                    dialect.dataManipulation().createLimitQueryWithOffset(null, 10, 0);
                } catch (UnsupportedOperationException e) {
                    return;
                }
                fail("DB " + dialect.getClass().getSimpleName()
                    + " doesn't support 'offset'-queries but neither throws the expected exception");
            }

            // create table
            final DefaultDBTable table = new DefaultDBTable("EMPLOYEE");
            final DBColumn[] columns =
                {new DBColumn("name", "varchar(10)", true), new DBColumn("age", getIntegerFor(session), true)};
            DBTestHelper.createTable(session, table, columns);

            // insert data
            final DataTableBuilder tableBuilder = new DataTableBuilder();
            tableBuilder.withColumn("name", StringCell.TYPE).withColumn("age", IntCell.TYPE);
            tableBuilder.addRow("Steve", 25);
            tableBuilder.addRow("John", 40);
            tableBuilder.addRow("Mark", 35);
            DBTestHelper.insertData(session, createKnimeToExternalMapping(), table, tableBuilder.getRowInput(),
                new String[]{"name", "age"});

            // actual test
            final SQLQuery selectQuery = dialect.dataManipulation().createSelectStatement(table);

            final SQLQuery limitWithOffsetQuery =
                dialect.dataManipulation().createLimitQueryWithOffset(selectQuery, 1, 1);
            final Object[][] result = getValidator().executeQuery(limitWithOffsetQuery.getQuery(), null,
                column("name", String.class), column("age", Integer.class));
            assertThat("Unexpected number of row", 1, is(result.length));
            if (TestResources.SNOWFLAKE_DB_TYPE.equals(getType().getId())) {
                //SNowflake does not maintain the insert order
                final Set<String> values = Set.of("Steve", "John", "Mark");
                assertThat("Unexpected row", values.contains(result[0][0]));
            } else {
                assertThat("Unexpected row", "John", is(result[0][0]));
            }
        }

    }

}
