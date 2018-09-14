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
public class DBOperatorFunctionNotEqualTest extends AbstractDBOperatorFunctionTest {

    public DBOperatorFunctionNotEqualTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @Test
    public void canApplyNotEqualFunction() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            prepareData(session);

            final SQLQuery initQuery = getInitialQuery(session.getDialect());

            final DBOperatorRegistry registry = DBOperatorRegistry.getInstance(getType());

            final DBRowFilter rowFilter = session.getAgent(DBRowFilter.class);

            // when <string>
            SQLQuery query =
                rowFilter.createFilteredQuery(initQuery, newStringNode(DBOperators.NOT_EQUAL, "Amber"), registry);

            // then
            Object[][] result = getValidator().executeQuery(query.toString(), null, column("string", String.class));
            Assert.assertThat(result, Matchers.arrayWithSize(2));
            Assert.assertThat(result[0][0], Matchers.is("John"));
            Assert.assertThat(result[1][0], Matchers.is("Steve"));

            // when <integer>
            query = rowFilter.createFilteredQuery(initQuery, newIntegerNode(DBOperators.NOT_EQUAL, "2"), registry);

            // then
            result = getValidator().executeQuery(query.toString(), null, column("integer", Integer.class));
            Assert.assertThat(result, Matchers.arrayWithSize(2));
            Assert.assertThat(result[0][0], Matchers.is(1));
            Assert.assertThat(result[1][0], Matchers.is(3));

            // when <long>
            query = rowFilter.createFilteredQuery(initQuery, newLongNode(DBOperators.NOT_EQUAL, "2"), registry);

            // then
            result = getValidator().executeQuery(query.toString(), null, column("long", Long.class));
            Assert.assertThat(result, Matchers.arrayWithSize(2));
            Assert.assertThat(result[0][0], Matchers.is(1L));
            Assert.assertThat(result[1][0], Matchers.is(3L));

            // when <double>
            query = rowFilter.createFilteredQuery(initQuery, newDoubleNode(DBOperators.NOT_EQUAL, "2.5"), registry);

            // then
            result = getValidator().executeQuery(query.toString(), null, column("double", Double.class));
            Assert.assertThat(result, Matchers.arrayWithSize(2));
            Assert.assertThat(result[0][0], Matchers.is(1.5));
            Assert.assertThat(result[1][0], Matchers.is(3.5));

            // when <date>
            query =
                rowFilter.createFilteredQuery(initQuery, newDateNode(DBOperators.NOT_EQUAL, "2017-02-02"), registry);

            // then
            result = getValidator().executeQuery(query.toString(), null, column("date", Date.class));
            Assert.assertThat(result, Matchers.arrayWithSize(2));
            Assert.assertThat(result[0][0], Matchers.is(Date.valueOf("2016-01-01")));
            Assert.assertThat(result[1][0], Matchers.is(Date.valueOf("2018-03-03")));

            // when <date_time>
            query = rowFilter.createFilteredQuery(initQuery,
                newDateTimeNode(DBOperators.NOT_EQUAL, "2017-02-02T10:20:40"), registry);

            // then
            result = getValidator().executeQuery(query.toString(), null, column("date_time", Timestamp.class));
            Assert.assertThat(result, Matchers.arrayWithSize(2));
            Assert.assertThat(result[0][0], Matchers.is(Timestamp.valueOf("2016-01-01 09:15:30.0")));
            Assert.assertThat(result[1][0], Matchers.is(Timestamp.valueOf("2018-03-03 11:25:50.0")));

            // when <time>
            query = rowFilter.createFilteredQuery(initQuery, newTimeNode(DBOperators.NOT_EQUAL, "06:20:35"), registry);

            // then
            result = getValidator().executeQuery(query.toString(), null, column("time", Time.class));
            Assert.assertThat(result, Matchers.arrayWithSize(2));
            Assert.assertThat(result[0][0], Matchers.is(Time.valueOf("05:15:30")));
            Assert.assertThat(result[1][0], Matchers.is(Time.valueOf("07:25:40")));

        }
    }

}
