package org.knime.database.test.validator;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
public class OracleDBValidator extends DefaultDBValidator {

	public OracleDBValidator(final Connection connection) throws SQLException {
		super(connection);
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public String getValidateConnectionQuery() {
		return "SELECT 1 FROM dual";
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public Boolean hasTable(final String tableNamePattern) throws SQLException {
		try (final ResultSet resultSet = m_metaData.getTables(null, m_connection.getSchema(), tableNamePattern, null)) {
			return Boolean.valueOf(resultSet.next());
		}
	}

}
