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

package org.knime.database.agent.rowfilter.function;

import static org.knime.database.testing.framework.util.DBTestHelper.EXECUTION_MONITOR;
import static org.knime.database.testing.framework.validator.DBValidator.column;

import java.sql.Date;
import java.sql.Time;
import java.sql.Timestamp;

import org.hamcrest.Matchers;
import org.junit.Assert;
import org.junit.Ignore;
import org.junit.Test;
import org.knime.database.SQLQuery;
import org.knime.database.agent.rowfilter.DBOperators;
import org.knime.database.agent.rowfilter.DBRowFilter;
import org.knime.database.agent.rowfilter.registry.DBOperatorRegistry;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;

@SuppressWarnings("javadoc")
@Ignore("TODO: AP-10402: Support \"IN\" operation in DB Row Filter node")
public class DBOperatorFunctionInTest extends AbstractDBOperatorFunctionTest {

    public DBOperatorFunctionInTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @Test
    public void canApplyInFunction() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            prepareData(session);

            final SQLQuery initQuery = getInitialQuery(session.getDialect());

            final DBOperatorRegistry registry = DBOperatorRegistry.getInstance(getType());

            final DBRowFilter rowFilter = session.getAgent(DBRowFilter.class);

            // when <string>
            SQLQuery query =
                rowFilter.createFilteredQuery(initQuery, newStringNode(DBOperators.IN, "Amber", "Steve"), registry);

            // then
            Object[][] result = getValidator().executeQuery(query.toString(), null, column("string", String.class));
            Assert.assertThat(result, Matchers.arrayWithSize(2));
            Assert.assertThat(result[0][0], Matchers.is("Amber"));
            Assert.assertThat(result[1][0], Matchers.is("Steve"));

            // when <integer>
            query = rowFilter.createFilteredQuery(initQuery, newIntegerNode(DBOperators.IN, "1", "3"), registry);

            // then
            result = getValidator().executeQuery(query.toString(), null, column("integer", Integer.class));
            Assert.assertThat(result, Matchers.arrayWithSize(2));
            Assert.assertThat(result[0][0], Matchers.is(1));
            Assert.assertThat(result[1][0], Matchers.is(3));

            // when <long>
            query = rowFilter.createFilteredQuery(initQuery, newLongNode(DBOperators.IN, "1", "3"), registry);

            // then
            result = getValidator().executeQuery(query.toString(), null, column("long", Long.class));
            Assert.assertThat(result, Matchers.arrayWithSize(2));
            Assert.assertThat(result[0][0], Matchers.is(1L));
            Assert.assertThat(result[1][0], Matchers.is(3L));

            // when <double>
            query = rowFilter.createFilteredQuery(initQuery, newDoubleNode(DBOperators.IN, "1.5", "3.5"), registry);

            // then
            result = getValidator().executeQuery(query.toString(), null, column("double", Double.class));
            Assert.assertThat(result, Matchers.arrayWithSize(2));
            Assert.assertThat(result[0][0], Matchers.is(1.5));
            Assert.assertThat(result[1][0], Matchers.is(3.5));

            // when <date>
            query = rowFilter.createFilteredQuery(initQuery, newDateNode(DBOperators.IN, "2016-01-01", "2018-03-03"),
                registry);

            // then
            result = getValidator().executeQuery(query.toString(), null, column("date", Date.class));
            Assert.assertThat(result, Matchers.arrayWithSize(2));
            Assert.assertThat(result[0][0], Matchers.is(Date.valueOf("2016-01-01")));
            Assert.assertThat(result[1][0], Matchers.is(Date.valueOf("2018-03-03")));

            // when <date_time>
            query = rowFilter.createFilteredQuery(initQuery,
                newDateTimeNode(DBOperators.IN, "2016-01-01T09:15:30", "2018-03-03T11:25:50"), registry);

            // then
            result = getValidator().executeQuery(query.toString(), null, column("date_time", Timestamp.class));
            Assert.assertThat(result, Matchers.arrayWithSize(2));
            Assert.assertThat(result[0][0], Matchers.is(Timestamp.valueOf("2016-01-01 09:15:30.0")));
            Assert.assertThat(result[1][0], Matchers.is(Timestamp.valueOf("2018-03-03 11:25:50.0")));

            // when <time>
            query =
                rowFilter.createFilteredQuery(initQuery, newTimeNode(DBOperators.IN, "05:15:30", "07:25:40"), registry);

            // then
            result = getValidator().executeQuery(query.toString(), null, column("time", Time.class));
            Assert.assertThat(result, Matchers.arrayWithSize(2));
            Assert.assertThat(result[0][0], Matchers.is(Time.valueOf("05:15:30")));
            Assert.assertThat(result[1][0], Matchers.is(Time.valueOf("07:25:40")));

        }
    }

}
