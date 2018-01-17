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

package org.knime.database.node.connector.generic.domain;

import static org.hamcrest.Matchers.equalTo;
import static org.junit.Assert.assertThat;

import org.junit.Test;
import org.knime.database.api.DBType;

@SuppressWarnings("javadoc")
public class DBTypeUITest {

    @Test
    public void showDescription_whenAvailable() {
        // given
        final DBType type = new DBType("name", "description");

        // when
        final DBTypeUI typeUI = new DBTypeUI(type);

        // then
        assertThat(typeUI.toString(), equalTo("description"));
    }

    @Test
    public void showName_whenDescriptionIsNotPresent() {
        // given
        final DBType type = new DBType("name", "");

        // when
        final DBTypeUI typeUI = new DBTypeUI(type);

        // then
        assertThat(typeUI.toString(), equalTo("name"));
    }

}
