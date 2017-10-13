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

package org.knime.database.test;

import java.sql.SQLException;

import org.junit.After;

@SuppressWarnings("javadoc")
public abstract class AbstractDBTest {

	protected final Database<?> m_database;

	protected final DBValidator m_validator;

	@After
	public void resetDatabse() throws SQLException {
		if (m_database != null) {
			m_database.reset();
		}
	}

	/**
	 *
	 * @param database
	 */
	public AbstractDBTest(final Database<?> database) {
		m_database = database;
		m_validator = m_database.getValidator();
	}

}
