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

package org.knime.database.node.connector.domain;

import static org.hamcrest.Matchers.equalTo;
import static org.junit.Assert.assertThat;
import static org.knime.database.node.connector.DBConnectorUIHelper.DB_TYPE_DEFAULT;

import org.junit.Test;

@SuppressWarnings("javadoc")
public class DBTypeUITest {

    @Test
    public void returnsName_whenTurnedIntoString() {
        // when
        final DBTypeUI typeUI = DB_TYPE_DEFAULT;

        // then
        assertThat(typeUI.toString(), equalTo("Default"));
    }

}
