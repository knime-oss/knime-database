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

package org.knime.database.functional;

import java.sql.Connection;
import java.sql.Statement;

import org.hamcrest.CoreMatchers;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.knime.core.data.DataRow;
import org.knime.core.data.blob.BinaryObjectCellFactory;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.DBRowOutput;
import org.knime.database.DBType;
import org.knime.database.SQLQuery;
import org.knime.database.agent.DBAgent;
import org.knime.database.datatype.converter.DB2KNIMETypeConverterFactory;
import org.knime.database.datatype.converter.impl.numeric.DBTypeConverterInteger;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

/**
 *
 * @author Mor Kalla, KNIME AG, Zurich, Switzerland
 */
@SuppressWarnings({"javadoc", "boxing"})
public class ReaderFunctionalTest extends AbstractParametrizedDBTest {

    /**
     * Constructor for class DefaultQuatingTest.
     *
     * @param testsetName
     * @param database
     */
    public ReaderFunctionalTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @Rule
    public MockitoRule m_mockitoRule = MockitoJUnit.rule();

    @Test
    public void canReadFromManuallyInsertedTableWithManuallyGivenSelect() throws Exception {

        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            try (Connection connection = session.getConnection(); Statement stmt = connection.createStatement()) {
                stmt.execute("CREATE TABLE users (userid INTEGER )");
                stmt.execute("INSERT INTO users VALUES(1)");
            }

            final BinaryObjectCellFactory blobFactory = new BinaryObjectCellFactory();
            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final int columnCount = 1;

            final DB2KNIMETypeConverterFactory[] converterFactories = new DB2KNIMETypeConverterFactory[columnCount];

            final SQLQuery sqlQuery = new SQLQuery("SELECT * FROM users");

            converterFactories[0] = new DBTypeConverterInteger.Factory().getDB2KnimeFactory().get();

            // when
            final String result =
                session.getAgent().getDBReader().readTable(this::readTheFirstValue, executionMonitor, sqlQuery, blobFactory, converterFactories);

            // then
            Assert.assertThat(result, CoreMatchers.is("1"));
        }

    }

    @Test
    public void canReadFromManuallyInsertedTableWithSELECTFromAPI() throws Exception {

        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            try (Connection connection = session.getConnection(); Statement stmt = connection.createStatement()) {
                if (DBType.MY_SQL.equals(getType())) {
                    stmt.execute("CREATE TABLE `users` (userid INTEGER )");
                    stmt.execute("INSERT INTO `users` VALUES(1)");
                } else {
                    stmt.execute("CREATE TABLE \"users\" (userid INTEGER )");
                    stmt.execute("INSERT INTO \"users\" VALUES(1)");
                }
            }

            final BinaryObjectCellFactory blobFactory = new BinaryObjectCellFactory();
            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final int columnCount = 1;

            final DB2KNIMETypeConverterFactory[] converterFactories = new DB2KNIMETypeConverterFactory[columnCount];

            final DBAgent agent = session.getAgent();

            final SQLQuery sqlQuery = agent.getDialect().dataManipulation().createSelectStatement(null, "users", agent.getDialectParameters());

            converterFactories[0] = new DBTypeConverterInteger.Factory().getDB2KnimeFactory().get();

            // when
            final String result = agent.getDBReader().readTable(this::readTheFirstValue, executionMonitor, sqlQuery, blobFactory, converterFactories);

            // then
            Assert.assertThat(result, CoreMatchers.is("1"));
        }
    }

    @Test
    public void canReadFromManuallyInsertedTableWithUpperAndLowerCase() throws Exception {

        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            try (Connection connection = session.getConnection(); Statement stmt = connection.createStatement()) {
                if (DBType.MY_SQL.equals(getType())) {
                    stmt.execute("CREATE TABLE `USers` (userid INTEGER )");
                    stmt.execute("INSERT INTO `USers` VALUES(1)");
                } else {
                    stmt.execute("CREATE TABLE \"USers\" (userid INTEGER )");
                    stmt.execute("INSERT INTO \"USers\" VALUES(1)");
                }
            }

            final BinaryObjectCellFactory blobFactory = new BinaryObjectCellFactory();
            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final int columnCount = 1;

            final DB2KNIMETypeConverterFactory[] converterFactories = new DB2KNIMETypeConverterFactory[columnCount];

            final DBAgent agent = session.getAgent();

            final SQLQuery sqlQuery = agent.getDialect().dataManipulation().createSelectStatement(null, "USers", agent.getDialectParameters());

            converterFactories[0] = new DBTypeConverterInteger.Factory().getDB2KnimeFactory().get();

            // when
            final String result = agent.getDBReader().readTable(this::readTheFirstValue, executionMonitor, sqlQuery, blobFactory, converterFactories);

            // then
            Assert.assertThat(result, CoreMatchers.is("1"));
        }
    }

    private String readTheFirstValue(final DBRowOutput rowOutput) {
        String value = null;
        while (rowOutput.hasNext()) {
            final DataRow dataRow = rowOutput.next();
            value = dataRow.getCell(0).toString();
        }

        return value;
    }

}
