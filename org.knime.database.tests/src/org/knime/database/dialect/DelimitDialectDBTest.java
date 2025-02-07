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
import static org.knime.database.testing.framework.util.DBTestHelper.EXECUTION_MONITOR;

import java.util.Collections;

import org.hamcrest.CoreMatchers;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.database.dialect.impl.SQL92DBSQLDialect;
import org.knime.database.extension.msaccess.MSAccess;
import org.knime.database.extension.mysql.MySQL;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;

/**
 *
 * @author Mor Kalla
 */
@SuppressWarnings({"javadoc"})
public class DelimitDialectDBTest extends AbstractParametrizedDBTest {

    @Rule
    public final ExpectedException m_thrown = ExpectedException.none();

    public DelimitDialectDBTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @Test
    public void canDelimitIdentifier() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            final DBSQLDialect dialect = session.getDialect();

            //when
            final String delimitedColumn = dialect.delimit("coLumn");

            //then
            if (MySQL.DB_TYPE == session.getDBType() || MSAccess.DB_TYPE == session.getDBType()) {
                assertThat(delimitedColumn, CoreMatchers.is("`coLumn`"));
            } else {
                assertThat(delimitedColumn, CoreMatchers.is("\"coLumn\""));
            }
        }
    }

    @Test
    public void failDelimitIdentifier_withNullInput() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            final DBSQLDialect dialect = session.getDialect();

            m_thrown.expect(NullPointerException.class);
            m_thrown.expectMessage("identifier");

            //when
            dialect.delimit(null);
        }
    }

    @Test
    public void skipDelimitIdentifier_withDelimitDisabled() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(),
            Collections.singletonMap(SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_DELIMITER_IDENTIFIER_OPENING.getId(), ""), EXECUTION_MONITOR)) {

            final DBSQLDialect dialect = session.getDialect();

            //when
            final String delimitedColumn = dialect.delimit("coLumn");

            //then
            assertThat(delimitedColumn, CoreMatchers.is("coLumn"));
        }
    }

    @Test
    public void canDelimitTableName_withEmptySchema() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            final DBSQLDialect dialect = session.getDialect();

            //when
            final String delimitedTable = dialect.createFullName(new DefaultDBTable("tabLe", ""));

            //then
            if (MySQL.DB_TYPE == session.getDBType()  || MSAccess.DB_TYPE == session.getDBType()) {
                assertThat(delimitedTable, CoreMatchers.is("`tabLe`"));
            } else {
                assertThat(delimitedTable, CoreMatchers.is("\"tabLe\""));
            }
        }
    }

    @Test
    public void canDelimitTableName_withEmptySchemaAndCatalog() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            final DBSQLDialect dialect = session.getDialect();

            //when
            final String delimitedTable = dialect.createFullName(new DefaultDBTable("tabLe", "", ""));

            //then
            if (MySQL.DB_TYPE == session.getDBType()  || MSAccess.DB_TYPE == session.getDBType()) {
                assertThat(delimitedTable, CoreMatchers.is("`tabLe`"));
            } else {
                assertThat(delimitedTable, CoreMatchers.is("\"tabLe\""));
            }
        }
    }

    @Test
    public void canDelimitTableName_withSchema() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            final DBSQLDialect dialect = session.getDialect();

            //when
            final String delimitedTable = dialect.createFullName(new DefaultDBTable("tabLe", "puBlic"));

            //then
            if (MySQL.DB_TYPE == session.getDBType()) {
                assertThat(delimitedTable, CoreMatchers.is("`puBlic`.`tabLe`"));
            } else if (MSAccess.DB_TYPE == session.getDBType()) {
                assertThat(delimitedTable, CoreMatchers.is("`tabLe`"));
            } else {
                assertThat(delimitedTable, CoreMatchers.is("\"puBlic\".\"tabLe\""));
            }
        }
    }

    @Test
    public void canDelimitTableName_withSchemaAndCatalog() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            final DBSQLDialect dialect = session.getDialect();

            //when
            final String delimitedTable = dialect.createFullName(new DefaultDBTable("tabLe", "puBlic", "dataBase"));

            //then
            if (MySQL.DB_TYPE == session.getDBType()) {
                assertThat(delimitedTable, CoreMatchers.is("`dataBase`.`puBlic`.`tabLe`"));
            } else if (MSAccess.DB_TYPE == session.getDBType()) {
                assertThat(delimitedTable, CoreMatchers.is("`tabLe`"));
            } else {
                assertThat(delimitedTable, CoreMatchers.is("\"dataBase\".\"puBlic\".\"tabLe\""));
            }
        }
    }

    @Test
    public void canDelimitTableName_withoutSchema() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            final DBSQLDialect dialect = session.getDialect();

            //when
            final String delimitedTable = dialect.createFullName(new DefaultDBTable("tabLe"));

            //then
            if (MySQL.DB_TYPE == session.getDBType()  || MSAccess.DB_TYPE == session.getDBType()) {
                assertThat(delimitedTable, CoreMatchers.is("`tabLe`"));
            } else {
                assertThat(delimitedTable, CoreMatchers.is("\"tabLe\""));
            }
        }
    }

    @Test
    public void canDelimit_withExpression() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            final DBSQLDialect dialect = session.getDialect();

            //when
            final String columnWithExpression = dialect.columnAs(new DefaultDBTable("tabLe"), "colUmn1", "col(*)");

            //then
            if (MySQL.DB_TYPE == session.getDBType() || MSAccess.DB_TYPE == session.getDBType()) {
                assertThat(columnWithExpression, CoreMatchers.is("`tabLe`.`colUmn1` AS `col(*)`"));
            } else {
                assertThat(columnWithExpression, CoreMatchers.is("\"tabLe\".\"colUmn1\" AS \"col(*)\""));
            }
        }
    }

}
