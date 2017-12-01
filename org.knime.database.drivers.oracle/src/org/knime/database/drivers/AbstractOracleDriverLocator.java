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

import static org.knime.database.api.URLTemplate.NAME_SERVICE;
import static org.knime.database.api.URLTemplate.NAME_SID;

import java.util.Properties;

import org.knime.database.api.DBType;
import org.knime.database.api.KNIMEDBProperties;
import org.knime.database.api.URLTemplate;
import org.knime.database.api.URLTemplates;
import org.knime.database.connection.JdbcProperties;
import org.knime.database.driver.DBDriverLocator;

/**
 * Base class for Oracle Driver Locators
 *
 * @author Viktor Buria, KNIME
 */
public abstract class AbstractOracleDriverLocator implements DBDriverLocator {

	private final KNIMEDBProperties m_knimedbProperties;
	private final JdbcProperties m_jdbcProperties;

	/**
	 * Default Constructor
	 */
	public AbstractOracleDriverLocator() {
		m_knimedbProperties = KNIMEDBProperties.ORACLE_DEFAULT_PROPERTIES;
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

	@Override
	public String getDriverClassName() {
		return "oracle.jdbc.driver.OracleDriver";
	}

	@Override
	public DBType getDBType() {
		return DBType.ORACLE;
	}

	@Override
	public URLTemplates getURLTemplates() {
		return new URLTemplates(new URLTemplate(NAME_SID, "jdbc:oracle:thin:@<host>:1521:<SID>"),
				new URLTemplate(NAME_SERVICE, "jdbc:oracle:thin:@//<host>:1521/<service_name>"));
	}
}