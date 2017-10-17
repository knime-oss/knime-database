package org.knime.database.test.validator;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import org.knime.database.test.DBValidator;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
public class DefaultDBValidator implements DBValidator {

	final protected Connection m_connection;
	final protected DatabaseMetaData m_metaData;

	public DefaultDBValidator(final Connection connection) throws SQLException {
		m_connection = connection;
		m_metaData = m_connection.getMetaData();
	}

	@Override
	public void verifyMetadata(final MetadataConsumer consumer) throws SQLException {
		consumer.verify(m_metaData);
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public String getValidateConnectionQuery() {
		return "SELECT 1";
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public Boolean hasTable(final String tableNamePattern) throws SQLException {
		try (final ResultSet resultSet = m_metaData.getTables(null, null, tableNamePattern, null)) {
			return Boolean.valueOf(resultSet.next());
		}
	}

	/**
	 * {@inheritDoc}
	 */
	//@Override
	public Boolean checkTableMetadata(final String tableNamePattern) throws SQLException {
		try (final ResultSet resultSet = m_metaData.getTables(null, null, tableNamePattern, null)) {

			return Boolean.valueOf(resultSet.next());
		}
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public int queryRowNumbers(final String query) throws SQLException {
		try(Statement stmt = m_connection.createStatement();
			ResultSet rs = stmt.executeQuery(query) ){
			int count = 0;
			while (rs.next()) {
				count++;
			}
			return count;
		}
	}

	@Override
	public String getDatabaseProductName() throws SQLException {
		return m_metaData.getDatabaseProductName();
	}

}
