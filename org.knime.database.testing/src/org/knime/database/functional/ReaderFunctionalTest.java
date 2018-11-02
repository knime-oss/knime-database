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
import java.sql.JDBCType;
import java.sql.SQLType;
import java.sql.Statement;

import org.hamcrest.CoreMatchers;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.knime.core.data.DataRow;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.LongCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.util.Pair;
import org.knime.database.DBRowOutput;
import org.knime.database.SQLQuery;
import org.knime.database.agent.reader.DBReader;
import org.knime.database.datatype.mapping.DBTypeMappingProvider;
import org.knime.database.datatype.mapping.DefaultDBTypeMappingProvider;
import org.knime.database.extension.msaccess.MSAccess;
import org.knime.database.extension.mysql.MySQL;
import org.knime.database.extension.oracle.Oracle;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

/**
 *
 * @author Mor Kalla
 */
@SuppressWarnings("javadoc")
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

            try (Connection connection = session.getConnectionProvider().getConnection(null);
                    Statement stmt = connection.createStatement()) {
                stmt.execute("CREATE TABLE users (userid INTEGER )");
                stmt.execute("INSERT INTO users VALUES(1)");
            }

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final SQLQuery sqlQuery = new SQLQuery("SELECT * FROM users");

            // when
            final String result = session.getAgent(DBReader.class).read(this::readTheFirstValue, executionMonitor,
                sqlQuery, createOutputDataTypeMappingConfiguration());

            // then
            // FIXME (AP-10101): The result is 1.0 only with the new mapping framework.
            Assert.assertThat(result, CoreMatchers.is(getType() == Oracle.DB_TYPE ? "1.0" : "1"));
        }

    }

    @Test
    public void canReadFromManuallyInsertedTableWithSELECTFromAPI() throws Exception {
        // given
        final Database<?> database = getDatabase();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(database)) {

            try (Connection connection = session.getConnectionProvider().getConnection(null);
                    Statement stmt = connection.createStatement()) {
                if (MySQL.DB_TYPE.equals(getType()) || MSAccess.DB_TYPE.equals(getType())) {
                    stmt.execute("CREATE TABLE `users` (userid INTEGER )");
                    stmt.execute("INSERT INTO `users` VALUES(1)");
                } else {
                    stmt.execute("CREATE TABLE \"users\" (userid INTEGER )");
                    stmt.execute("INSERT INTO \"users\" VALUES(1)");
                }
            }

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final SQLQuery sqlQuery = session.getDialect().dataManipulation().createSelectStatement(null, "users");

            // when
            final String result = session.getAgent(DBReader.class).read(this::readTheFirstValue, executionMonitor,
                sqlQuery, createOutputDataTypeMappingConfiguration());

            // then
            // FIXME (AP-10101): The result is 1.0 only with the new mapping framework.
            Assert.assertThat(result, CoreMatchers.is(database.getType() == Oracle.DB_TYPE ? "1.0" : "1"));
        }
    }

    @Test
    public void canReadFromManuallyInsertedTableWithUpperAndLowerCase() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            try (Connection connection = session.getConnectionProvider().getConnection(null);
                    Statement stmt = connection.createStatement()) {
                if (MySQL.DB_TYPE.equals(getType()) || MSAccess.DB_TYPE.equals(getType())) {
                    stmt.execute("CREATE TABLE `USers` (userid INTEGER )");
                    stmt.execute("INSERT INTO `USers` VALUES(1)");
                } else {
                    stmt.execute("CREATE TABLE \"USers\" (userid INTEGER )");
                    stmt.execute("INSERT INTO \"USers\" VALUES(1)");
                }
            }

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final SQLQuery sqlQuery = session.getDialect().dataManipulation().createSelectStatement(null, "USers");

            // when
            final String result = session.getAgent(DBReader.class).read(this::readTheFirstValue, executionMonitor,
                sqlQuery, createOutputDataTypeMappingConfiguration());

            // then
            // FIXME (AP-10101): The result is 1.0 only with the new mapping framework.
            Assert.assertThat(result, CoreMatchers.is(getType() == Oracle.DB_TYPE ? "1.0" : "1"));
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

    private DataTypeMappingConfiguration<SQLType> createOutputDataTypeMappingConfiguration() {
        final DBTypeMappingProvider typeMappingRegistry = DefaultDBTypeMappingProvider.getInstance();
        //AP-10372: it seams that UCanAccess crates a SMALLINT column instead of an INTEGER one
        return MSAccess.DB_TYPE.equals(getType())
            ? DefaultDBTypeMappingProvider.getInstance().newExternalToKnimeMappingConfiguration(
                new Pair<>(JDBCType.VARCHAR, StringCell.TYPE), new Pair<>(JDBCType.INTEGER, LongCell.TYPE),
                new Pair<>(JDBCType.SMALLINT, IntCell.TYPE))
            : typeMappingRegistry.newDefaultExternalToKnimeMappingConfiguration();
    }

}
