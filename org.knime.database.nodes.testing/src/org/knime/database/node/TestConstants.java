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

package org.knime.database.node;

import org.knime.database.session.DBSessionID;

@SuppressWarnings("javadoc")
public final class TestConstants {

    /**
     * A database type for the <em>node model</em> tests.
     */
    //TODO AP-9393: Replace the value of this constant by the database type's static ID constant.
    public static final String TEST_DB_TYPE = "h2";

    /**
     * A database dialect for the <em>node model</em> tests.
     */
    //TODO AP-9393: Replace the value of this constant by the dialect's static ID constant.
    public static final String TEST_DIALECT = "h2";

    /**
     * A database driver for the <em>node model</em> tests.
     */
    //TODO AP-9393: Replace the value of this constant by the driver's static ID constant.
    public static final String TEST_DRIVER = "H2 driver";

    /**
     * A JDBC URL for the <em>node model</em> tests.
     */
    public static final String TEST_JDBC_URL = "jdbc:h2:mem:test";

    /**
     * The default session ID for tests.
     */
    public static final DBSessionID TEST_SESSION_ID = new DBSessionID("test_session");

    /**
     * The other session ID for tests.
     */
    public static final DBSessionID TEST_SESSION_ID_OTHER = new DBSessionID("test_other_session");

    private TestConstants() {
        throw new UnsupportedOperationException();
    }

}
