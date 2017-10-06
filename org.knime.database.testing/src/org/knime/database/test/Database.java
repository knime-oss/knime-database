package org.knime.database.test;

import java.sql.Connection;
import java.sql.SQLException;

import org.knime.database.api.DBType;
import org.knime.database.drivers.DBDriverWrapper;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
public interface Database<V extends DBValidator> {

	String getUrl();

	String getUser();

	String getPassword();

	DBType getDbType();

	DBDriverWrapper getDriver();

	V getValidator();

	/**
	 * Create connection to database
	 *
	 * @return
	 * @throws SQLException
	 */
	Connection connect() throws SQLException;

	default String getValidateConnectionQuery() {
		return "SELECT 1";
	}

	/**
	 * Dispose database
	 *
	 * @throws SQLException
	 */
	void dispose() throws SQLException;

	@SuppressWarnings("rawtypes")
	interface Builder<B extends Builder, D extends Database> {
		B withUser(String user);

		B withPassword(String password);

		B withProperty(String key, String value);

		B withJdbcProperty(String key, String value);

		B withInitialScript(String sql);

		D build() throws ClassNotFoundException, SQLException;
	}

	@SuppressWarnings("rawtypes")
	interface RemoteBuilder<B extends RemoteBuilder, D extends Database> extends Builder<B, D> {

		B withHost(String host);

		B withPort(int port);
	}
}
