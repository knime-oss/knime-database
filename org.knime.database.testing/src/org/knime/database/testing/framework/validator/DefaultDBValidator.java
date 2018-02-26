package org.knime.database.testing.framework.validator;

import static java.lang.Boolean.FALSE;
import static java.lang.Boolean.TRUE;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.concurrent.ThreadLocalRandom;

import org.knime.database.KNIMEDBProperties;
import org.knime.database.testing.framework.DBValidator;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
public class DefaultDBValidator implements DBValidator {

    private final Connection m_connection;

    private final DatabaseMetaData m_metaData;

    /**
     * Constructor for class DefaultDBValidator.
     *
     * @param connection
     * @throws SQLException
     */
    public DefaultDBValidator(final Connection connection) throws SQLException {
        m_connection = connection;
        m_metaData = m_connection.getMetaData();
    }

    /**
     * @return the validator's database connection.
     */
    protected Connection getConnection() {
        return m_connection;
    }

    @Override
    public void verifyMetadata(final MetadataConsumer consumer) throws SQLException {
        consumer.verify(m_metaData);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getValidationQuery() {
        return KNIMEDBProperties.DEFAULT_PROPERTIES.getValidateConnectionQuery().getQuery();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Boolean hasTable(final String tableName) throws SQLException {
        final String sql = forMetadataOnly("SELECT 1 as tmpcol FROM " + quoteIdentifier(tableName));
        try (Statement statement = m_connection.createStatement(); ResultSet rs = statement.executeQuery(sql)) {
            return TRUE;
        } catch (final Exception e) {
            return FALSE;
        }

    }

    protected String quoteIdentifier(final String identifier) {
        return "\"" + identifier + "\"";
    }

    protected String forMetadataOnly(final String sql) {
        return "SELECT * FROM (" + sql + ") " + getTempTableName() + " WHERE (1 = 0)";
    }

    protected final String getTempTableName() {
        return "tempTable_" + ThreadLocalRandom.current().nextLong(Long.MAX_VALUE);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int queryRowNumbers(final String tableName, final String whereClause) throws SQLException {

        final String query = String.format("SELECT * FROM %s %s", quoteIdentifier(tableName), whereClause);

        try (Statement stmt = m_connection.createStatement(); ResultSet rs = stmt.executeQuery(query)) {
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
