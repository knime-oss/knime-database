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

package org.knime.database.drivers;

import java.util.Properties;

import org.knime.database.api.KNIMEDBProperties;
import org.knime.database.api.SQLQuery;
import org.knime.database.connection.JdbcProperties;
import org.knime.database.driver.DBDriverLocator;

public abstract class AbstractDriverLocator implements DBDriverLocator {

	private final KNIMEDBProperties m_knimedbProperties;
	private final JdbcProperties m_jdbcProperties;

	public AbstractDriverLocator() {
		m_knimedbProperties = new KNIMEDBProperties(10, "\"", new SQLQuery("SELECT 1"));
		m_jdbcProperties = new JdbcProperties(new Properties());
	}

	@Override
	public KNIMEDBProperties getKNIMEDBProperties() {
		return m_knimedbProperties;
	}

	@Override
	public JdbcProperties getJdbcProperties() {
		return m_jdbcProperties;
	}


}
