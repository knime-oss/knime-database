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

import java.sql.SQLException;

import org.junit.After;
import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeModel;
import org.knime.database.api.agent.session.DBSessionID;
import org.knime.database.node.testing.framework.helper.DBHelper;

/**
 * Base class to test a Node Dialog with a default Database
 *
 * @author Viktor Buria, KNIME
 */
public abstract class DBNodeDialogTest<D extends NodeDialogPane, M extends NodeModel> extends NodeDialogTest<D, M> {

    /**
     * Default Session ID for tests
     */
    protected static final DBSessionID SESSION_ID = DBHelper.SESSION_ID;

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
        DBHelper.registerDBSession();
    }
}
