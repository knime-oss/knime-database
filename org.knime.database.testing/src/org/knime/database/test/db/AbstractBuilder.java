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

package org.knime.database.test.db;

import java.util.Objects;
import java.util.Properties;

import org.knime.database.api.DBType;
import org.knime.database.driver.DefaultDriverRegistry;
import org.knime.database.driver.DriverRegistry;
import org.knime.database.test.Database;
import org.knime.database.test.Database.DatabaseBuilder;

@SuppressWarnings({ "unchecked", "rawtypes" })
abstract class AbstractBuilder<B extends DatabaseBuilder, D extends Database>
		implements DatabaseBuilder<B, D> {

	protected static final DriverRegistry DRIVER_REGISTRY = DefaultDriverRegistry.getInstance();

	protected final DBType m_dbType;

	protected final Properties m_jdbcProperties = new Properties();

	protected boolean m_hasConnectionPool = false;

	protected int m_connectionPoolSize = 10; //Default value

	protected String m_initialScript;

	/**
	 * Constructor for the {@link AbstractBuilder} class.
	 *
	 * @param dbType
	 * @param user
	 * @param password
	 */
	public AbstractBuilder(final DBType dbType, final String user, final String password) {
		m_dbType = dbType;
		withJdbcProperty(AbstractDatabase.JDBC_PROPERTY_USER, user);
		withJdbcProperty(AbstractDatabase.JDBC_PROPERTY_PASSWORD, password);
	}

	@Override
	public B withUser(final String user) {
		Objects.requireNonNull(user);
		withJdbcProperty(AbstractDatabase.JDBC_PROPERTY_USER, user);
		return (B) this;
	}

	@Override
	public B withPassword(final String password) {
		Objects.requireNonNull(password);
		withJdbcProperty(AbstractDatabase.JDBC_PROPERTY_PASSWORD, password);
		return (B) this;
	}

	@Override
	public B withJdbcProperty(final String key, final String value) {
		Objects.requireNonNull(key);
		Objects.requireNonNull(value);
		m_jdbcProperties.put(key, value);
		return (B) this;
	}


	@Override
	public B withConnectionPool() {
		m_hasConnectionPool = true;
		return (B) this;
	}

	@Override
	public B withConnectionPool(final int size) {
		m_connectionPoolSize = size;
		withConnectionPool();
		return (B) this;
	}

	@Override
	public B withInitialScript(final String script) {
		Objects.requireNonNull(script);
		m_initialScript = script;
		return (B) this;
	}

}