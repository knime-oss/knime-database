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

package org.knime.database.node.testing.framework.helper;

import static org.hamcrest.Matchers.equalTo;
import static org.junit.Assert.assertThat;

import java.util.Optional;

import org.knime.database.session.DBSession;
import org.knime.database.session.DBSessionID;
import org.knime.database.session.impl.DBSessionCache;

/**
 * Database session helper class.
 * 
 * @author Viktor Buria
 */
public final class SessionHelper {

    /**
     * Asserts if session exists by the given session ID.
     * 
     * @param sessionID the {@link DBSessionID} object
     */
    public static void assertSessionIsNotPresent(final DBSessionID sessionID) {
        final Optional<DBSession> session = DBSessionCache.getInstance().get(sessionID);
        assertThat(session, equalTo(Optional.empty()));
    }

    /**
     * Asserts if session does not exist by the given session ID.
     * 
     * @param sessionID the {@link DBSessionID} object
     */
    public static void assertSessionIsPresent(final DBSessionID sessionID) {
        final DBSession session = DBSessionCache.getInstance().get(sessionID).get();
        assertThat(session.getID(), equalTo(sessionID));
    }

    private SessionHelper() {
        throw new UnsupportedOperationException();
    }

}
