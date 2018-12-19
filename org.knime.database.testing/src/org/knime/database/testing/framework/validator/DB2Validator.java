package org.knime.database.testing.framework.validator;

import java.sql.Connection;
import java.sql.SQLException;

import org.knime.database.testing.framework.db.DB2Database;

/**
 * Validator for the IBM Db2 database under test.
 *
 * @author Viktor Buria, KNIME.com
 */
public class DB2Validator extends DefaultDBValidator {

    /**
     * Constructor for class OracleDBValidator.
     *
     * @param connection the {@link Connection} object
     * @throws SQLException if database is not available
     */
    public DB2Validator(final Connection connection) throws SQLException {
        super(connection);
    }

    @Override
    public String getValidationQuery() {
        return DB2Database.DB2DriverLocator.ATTRIBUTE_VALIDATION_QUERY.getDefaultValue();
    }

}
