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

@Deprecated
public class AbstractDBTest extends AbstractTest {

    private Database<?> m_database;

    @After
    public void disposeDatabase() throws SQLException {
        if (m_database != null) {
            m_database.dispose();
        }
    }

    /**
     * @return the database object
     */
    protected Database<?> getDatabase() {
        return m_database;
    }

    /**
     * @param database the databse object to be set
     */
    protected void setDatabase(final Database<?> database) {
        m_database = database;
    }

    /**
     *
     * @return
     */
    protected DBValidator getValidator() {
        return m_database.getValidator();
    }

}
