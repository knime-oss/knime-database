package org.knime.database.test.validator;

import java.sql.Connection;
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

}
