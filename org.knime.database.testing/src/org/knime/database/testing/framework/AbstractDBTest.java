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

package org.knime.database.testing.framework;

import java.sql.SQLException;

import org.junit.After;

/**
 * An abstract test class for any database oriented integration test.
 * 
 * @author Viktor Buria
 */
@Deprecated
public class AbstractDBTest extends AbstractTest {

    private Database<?> m_database;

    /**
     * Close open connections and dispose a database.
     * 
     * @throws SQLException if database throws an exception
     */
    @After
    public void disposeDatabase() throws SQLException {
        if (m_database != null) {
            m_database.dispose();
        }
    }

    /**
     * Gets database object.
     * 
     * @return the {@link Database} object
     */
    protected Database<?> getDatabase() {
        return m_database;
    }

    /**
     * Sets a database object.
     * 
     * @param database the {@link Database} object
     */
    protected void setDatabase(final Database<?> database) {
        m_database = database;
    }

    /**
     * Gets a database validation helper object.
     *
     * @return the {@link DBValidator} object
     */
    protected DBValidator getValidator() {
        return m_database.getValidator();
    }

}
