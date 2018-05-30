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

package org.knime.database.node.testing.framework;

import static org.knime.database.node.TestConstants.TEST_SESSION_ID;

import java.sql.SQLException;

import org.junit.After;
import org.knime.core.node.NodeModel;
import org.knime.database.node.testing.framework.helper.DBHelper;
import org.knime.database.session.DBSessionID;

/**
 * Base class to test a <em>node model</em> with a default Database
 *
 * @author Viktor Buria
 */
public abstract class DBNodeModelTest<M extends NodeModel> extends NodeModelTest<M> {

    /**
     * Remove session from the Session Cache and drop all tables in Database
     *
     * @throws SQLException
     */
    @After
    public void tearDownDatabase() throws SQLException {
        DBHelper.disposeDatabase();
    }

    /**
     * Register default DB Session for testing purpose
     */
    protected void registerDBSession() {
        DBHelper.registerDefaultDBSession();
    }

    /**
     * Gets the default database session ID for the node model tests.
     * 
     * @return an instance of {@link DBSessionID}
     */
    protected static DBSessionID getSessionID() {
        return TEST_SESSION_ID;
    }

}
