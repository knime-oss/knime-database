package org.knime.database.testing.framework.validator;

import java.sql.Connection;
import java.sql.SQLException;

import org.knime.database.testing.framework.db.OracleDatabase;

/**
 * Validator for the Oracle database under test.
 *
 * @author Viktor Buria, KNIME.com
 */
public class OracleDBValidator extends DefaultDBValidator {

    /**
     * Constructor for class OracleDBValidator.
     *
     * @param connection the {@link Connection} object
     * @throws SQLException if database is not available
     */
    public OracleDBValidator(final Connection connection) throws SQLException {
        super(connection);
    }

    @Override
    public String getValidationQuery() {
        return OracleDatabase.OracleDriverLocator.ATTRIBUTE_VALIDATION_QUERY.getDefaultValue();
    }

}
