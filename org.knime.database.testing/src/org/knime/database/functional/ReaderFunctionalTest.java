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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
@SuppressWarnings({"javadoc", "resource", "boxing"})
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
        try (final CloseableDBSession session = DBSessionTestHelper.createDBSession(m_database)) {

            try (Connection connection = session.getConnection(); Statement stmt = connection.createStatement()) {
                stmt.execute("CREATE TABLE users (userid INTEGER )");
                stmt.execute("INSERT INTO users VALUES(1)");
            }

            final BinaryObjectCellFactory blobFactory = new BinaryObjectCellFactory();
            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final int columnCount = 1;

            final DB2KNIMETypeConverterFactory[] converterFactories = new DB2KNIMETypeConverterFactory[columnCount];

            final Map<Integer, List<String>> readDataMap = new HashMap<>();

            final SQLQuery sqlQuery = new SQLQuery("SELECT * FROM users");

            converterFactories[0] = new DBTypeConverterInteger.Factory().getDB2KnimeFactory().get();
            readDataMap.put(0, new ArrayList<>());

            // when
            final DBRowOutput dbRowOutput = session.getDBReader().readTable(executionMonitor, sqlQuery, blobFactory, converterFactories);

            // then
            String value = null;
            while (dbRowOutput.hasNext()) {
                final DataRow dataRow = dbRowOutput.next();
                value = dataRow.getCell(0).toString();
            }
            Assert.assertThat(value, CoreMatchers.is("1"));
        }

    }

    @Test
    public void canReadFromManuallyInsertedTableWithSELECTFromAPI() throws Exception {

        // given
        try (final CloseableDBSession session = DBSessionTestHelper.createDBSession(m_database)) {

            try (Connection connection = session.getConnection(); Statement stmt = connection.createStatement()) {
                if (DBType.MY_SQL.equals(m_type)) {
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

            final Map<Integer, List<String>> readDataMap = new HashMap<>();

            final SQLQuery sqlQuery = session.getDialect().dataManipulation().createSelectStatement(null, "users", session.getDialectParameters());

            converterFactories[0] = new DBTypeConverterInteger.Factory().getDB2KnimeFactory().get();
            readDataMap.put(0, new ArrayList<>());

            // when
            final DBRowOutput dbRowOutput = session.getDBReader().readTable(executionMonitor, sqlQuery, blobFactory, converterFactories);

            // then
            String value = null;
            while (dbRowOutput.hasNext()) {
                final DataRow dataRow = dbRowOutput.next();
                value = dataRow.getCell(0).toString();
            }
            Assert.assertThat(value, CoreMatchers.is("1"));
        }
    }

    @Test
    public void canReadFromManuallyInsertedTableWithUpperAndLowerCase() throws Exception {

        // given
        try (final CloseableDBSession session = DBSessionTestHelper.createDBSession(m_database)) {

            try (Connection connection = session.getConnection(); Statement stmt = connection.createStatement()) {
                if (DBType.MY_SQL.equals(m_type)) {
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

            final Map<Integer, List<String>> readDataMap = new HashMap<>();

            final SQLQuery sqlQuery = session.getDialect().dataManipulation().createSelectStatement(null, "USers", session.getDialectParameters());

            converterFactories[0] = new DBTypeConverterInteger.Factory().getDB2KnimeFactory().get();
            readDataMap.put(0, new ArrayList<>());

            // when
            final DBRowOutput dbRowOutput = session.getDBReader().readTable(executionMonitor, sqlQuery, blobFactory, converterFactories);

            // then
            String value = null;
            while (dbRowOutput.hasNext()) {
                final DataRow dataRow = dbRowOutput.next();
                value = dataRow.getCell(0).toString();
            }
            Assert.assertThat(value, CoreMatchers.is("1"));
        }
    }

}
