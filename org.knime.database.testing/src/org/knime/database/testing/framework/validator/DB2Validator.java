package org.knime.database.testing.framework.validator;

import java.sql.Connection;
import java.sql.SQLException;

import org.knime.database.testing.framework.db.DB2Database;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
public class DB2Validator extends DefaultDBValidator {

    /**
     * Constructor for class OracleDBValidator.
     *
     * @param connection
     * @throws SQLException
     */
    public DB2Validator(final Connection connection) throws SQLException {
        super(connection);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getValidationQuery() {
        return DB2Database.DB2DriverLocator.ATTRIBUTE_VALIDATION_QUERY.getDefaultValue();
    }

}
