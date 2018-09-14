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
public class DBOperatorFunctionIsNotNullTest extends AbstractDBOperatorFunctionTest {

    public DBOperatorFunctionIsNotNullTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @Test
    public void canApplyIsNotNullFunction() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {

            prepareData(session);

            final SQLQuery initQuery = getInitialQuery(session.getDialect());

            final DBOperatorRegistry registry = DBOperatorRegistry.getInstance(getType());

            final DBRowFilter rowFilter = session.getAgent(DBRowFilter.class);

            // when
            SQLQuery query = rowFilter.createFilteredQuery(initQuery, newStringNode(DBOperators.IS_NOT_NULL), registry);

            // then
            int result = getValidator().queryRowNumbers(query.toString());
            Assert.assertThat(result, Matchers.is(3));
        }
    }

}
