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

import org.knime.database.extension.h2.H2;
import org.knime.database.extension.h2.dialect.H2DBSQLDialect;
import org.knime.database.session.DBSessionID;

@SuppressWarnings("javadoc")
public final class TestConstants {

    /**
     * A database type for the <em>node model</em> tests.
     */
    public static final String TEST_DB_TYPE = H2.DB_TYPE.getId();

    /**
     * A database dialect for the <em>node model</em> tests.
     */
    public static final String TEST_DIALECT = H2DBSQLDialect.ID;

    /**
     * A database driver for the <em>node model</em> tests.
     */
    public static final String TEST_DRIVER = "H2";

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
