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

package org.knime.database.agent.rowfilter.function;

import java.sql.Date;
import java.sql.Time;
import java.sql.Timestamp;

import org.hamcrest.Matchers;
import org.junit.Assert;
import org.junit.Test;
import org.knime.database.SQLQuery;
import org.knime.database.agent.rowfilter.DBOperators;
import org.knime.database.agent.rowfilter.DBRowFilter;
import org.knime.database.agent.rowfilter.registry.DBOperatorRegistry;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;

@SuppressWarnings("javadoc")
public class DBOperatorFunctionEqualTest extends AbstractDBOperatorFunctionTest {

    public DBOperatorFunctionEqualTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @Test
    public void canApplyEqualFunction() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            prepareData(session);

            final SQLQuery initQuery = getInitialQuery(session.getDialect());

            final DBOperatorRegistry registry = DBOperatorRegistry.getInstance(getType());

            final DBRowFilter rowFilter = session.getAgent(DBRowFilter.class);

            // when <string>
            SQLQuery query =
                rowFilter.createFilteredQuery(initQuery, newStringNode(DBOperators.EQUAL, "Amber"), registry);

            // then
            Object[][] result = getValidator().executeQuery(query.toString(), null, column("string", String.class));
            Assert.assertThat(result, Matchers.arrayWithSize(1));
            Assert.assertThat(result[0][0], Matchers.is("Amber"));

            // when <integer>
            query = rowFilter.createFilteredQuery(initQuery, newIntegerNode(DBOperators.EQUAL, "2"), registry);

            // then
            result = getValidator().executeQuery(query.toString(), null, column("integer", Integer.class));
            Assert.assertThat(result, Matchers.arrayWithSize(1));
            Assert.assertThat(result[0][0], Matchers.is(2));

            // when <long>
            query = rowFilter.createFilteredQuery(initQuery, newLongNode(DBOperators.EQUAL, "2"), registry);

            // then
            result = getValidator().executeQuery(query.toString(), null, column("long", Long.class));
            Assert.assertThat(result, Matchers.arrayWithSize(1));
            Assert.assertThat(result[0][0], Matchers.is(2L));

            // when <double>
            query = rowFilter.createFilteredQuery(initQuery, newDoubleNode(DBOperators.EQUAL, "2.5"), registry);

            // then
            result = getValidator().executeQuery(query.toString(), null, column("double", Double.class));
            Assert.assertThat(result, Matchers.arrayWithSize(1));
            Assert.assertThat(result[0][0], Matchers.is(2.5));

            // when <date>
            query = rowFilter.createFilteredQuery(initQuery, newDateNode(DBOperators.EQUAL, "2017-02-02"), registry);

            // then
            result = getValidator().executeQuery(query.toString(), null, column("date", Date.class));
            Assert.assertThat(result, Matchers.arrayWithSize(1));
            Assert.assertThat(result[0][0], Matchers.is(Date.valueOf("2017-02-02")));

            // when <date_time>
            query = rowFilter.createFilteredQuery(initQuery, newDateTimeNode(DBOperators.EQUAL, "2017-02-02T10:20:40"),
                registry);

            // then
            result = getValidator().executeQuery(query.toString(), null, column("date_time", Timestamp.class));
            Assert.assertThat(result, Matchers.arrayWithSize(1));
            Assert.assertThat(result[0][0], Matchers.is(Timestamp.valueOf("2017-02-02 10:20:40")));

            // when <time>
            query = rowFilter.createFilteredQuery(initQuery, newTimeNode(DBOperators.EQUAL, "06:20:35"), registry);

            // then
            result = getValidator().executeQuery(query.toString(), null, column("time", Time.class));
            Assert.assertThat(result, Matchers.arrayWithSize(1));
            Assert.assertThat(result[0][0], Matchers.is(Time.valueOf("06:20:35")));

        }
    }

}
