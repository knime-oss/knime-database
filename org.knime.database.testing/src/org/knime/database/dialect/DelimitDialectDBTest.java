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

package org.knime.database.dialect;

import static org.junit.Assert.assertThat;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;

import org.hamcrest.CoreMatchers;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.database.DBType;
import org.knime.database.agent.DBAgent;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;
import org.mockito.Mockito;

/**
 *
 * @author Mor Kalla
 */
@SuppressWarnings({"javadoc", "boxing"})
public class DelimitDialectDBTest extends AbstractParametrizedDBTest {

    @Rule
    public final ExpectedException m_thrown = ExpectedException.none();

    public DelimitDialectDBTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @Test
    public void canDelimitIdentifier() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final DBAgent agent = session.getAgent();
            final DBSQLDialect dialect = agent.getDialect();
            final DBSQLDialectParameters dialectParameters = agent.getDialectParameters();

            //when
            final String delimitedColumn = dialect.delimit("coLumn", dialectParameters);

            //then
            if (DBType.MY_SQL == session.getDBType()) {
                assertThat(delimitedColumn, CoreMatchers.is("`coLumn`"));
            } else {
                assertThat(delimitedColumn, CoreMatchers.is("\"coLumn\""));
            }
        }
    }

    @Test
    public void failDelimitIdentifier_withNullInput() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final DBAgent agent = session.getAgent();
            final DBSQLDialect dialect = agent.getDialect();
            final DBSQLDialectParameters dialectParameters = agent.getDialectParameters();

            m_thrown.expect(NullPointerException.class);
            m_thrown.expectMessage("identifier");

            //when
            dialect.delimit(null, dialectParameters);
        }
    }

    @Test
    public void skipDelimitIdentifier_withDelimitDisabled() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final DBAgent agent = session.getAgent();
            final DBSQLDialect dialect = agent.getDialect();

            final DBSQLDialectParameters dialectParametersMock = Mockito.mock(DBSQLDialectParameters.class);
            Mockito.when(dialectParametersMock.isIdentifierDelimitingEnabled()).thenReturn(false);

            //when
            final String delimitedColumn = dialect.delimit("coLumn", dialectParametersMock);

            //then
            assertThat(delimitedColumn, CoreMatchers.is("coLumn"));
        }
    }

    @Test
    public void canDelimitArray() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final DBAgent agent = session.getAgent();
            final DBSQLDialect dialect = agent.getDialect();
            final DBSQLDialectParameters dialectParameters = agent.getDialectParameters();

            //when
            final String[] delimitedColumns = dialect.delimitArray(new String[]{"column1", "coLumn2"}, dialectParameters);

            //then
            if (DBType.MY_SQL == session.getDBType()) {
                assertTrue(Arrays.equals(delimitedColumns, new String[]{"`column1`", "`coLumn2`"}));
            } else {
                assertTrue(Arrays.equals(delimitedColumns, new String[]{"\"column1\"", "\"coLumn2\""}));
            }
        }
    }

    @Test
    public void canDelimitTableName_withSchema() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final DBAgent agent = session.getAgent();
            final DBSQLDialect dialect = agent.getDialect();
            final DBSQLDialectParameters dialectParameters = agent.getDialectParameters();

            //when
            final String delimitedTable = dialect.delimitTable(new DefaultDBTable("tabLe", "puBlic"), dialectParameters);

            //then
            if (DBType.MY_SQL == session.getDBType()) {
                assertThat(delimitedTable, CoreMatchers.is("`puBlic`.`tabLe`"));
            } else {
                assertThat(delimitedTable, CoreMatchers.is("\"puBlic\".\"tabLe\""));
            }
        }
    }

    @Test
    public void canDelimitTableName_withoutSchema() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final DBAgent agent = session.getAgent();
            final DBSQLDialect dialect = agent.getDialect();
            final DBSQLDialectParameters dialectParameters = agent.getDialectParameters();

            //when
            final String delimitedTable = dialect.delimitTable(new DefaultDBTable("tabLe"), dialectParameters);

            //then
            if (DBType.MY_SQL == session.getDBType()) {
                assertThat(delimitedTable, CoreMatchers.is("`tabLe`"));
            } else {
                assertThat(delimitedTable, CoreMatchers.is("\"tabLe\""));
            }
        }
    }

    @Test
    public void canDelimit_withExpression() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            final DBAgent agent = session.getAgent();
            final DBSQLDialect dialect = agent.getDialect();
            final DBSQLDialectParameters dialectParameters = agent.getDialectParameters();

            //when
            final String columnWithExpression = dialect.columnAs(new DefaultDBTable("tabLe"), "colUmn1", "col(*)", dialectParameters);

            //then
            if (DBType.MY_SQL == session.getDBType()) {
                assertThat(columnWithExpression, CoreMatchers.is("`tabLe`.`colUmn1` AS `col(*)`"));
            } else {
                assertThat(columnWithExpression, CoreMatchers.is("\"tabLe\".\"colUmn1\" AS \"col(*)\""));
            }
        }
    }

}
