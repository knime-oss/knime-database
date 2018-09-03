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

package org.knime.database.session;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.junit.Assert.assertThat;

import org.junit.Test;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;

@SuppressWarnings("javadoc")
public class DBSessionInformationTest extends AbstractParametrizedDBTest {

    public DBSessionInformationTest(final String testName, final Database<?> database) {
        super(testName, database);
    }

    @Test
    public void canReturnHtmlString_whenNotNull() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {
            final DBSessionInformation sessionInformation = session.getSessionInformation();
            assert sessionInformation != null;
            // when
            final String html = DBSessionInformation.toHtmlString(session.getSessionInformation());
            final String instanceHtml = sessionInformation.toHtmlString();
            // then
            assertThat(html, is(not(DBSessionInformation.HTML_NO_DATA)));
            assertThat(html, containsString(session.getDBType().getName()));
            assertThat(html, is(instanceHtml));
        }
    }

    @Test
    public void canReturnNoDataAvailableHtmlString_whenNull() {
        // when
        final String html = DBSessionInformation.toHtmlString(null);
        // then
        assertThat(html, is(DBSessionInformation.HTML_NO_DATA));
    }

}
