package org.knime.database.testing.framework.validator;

import java.sql.Connection;
import java.sql.SQLException;

import org.knime.database.extension.oracle.driver.AbstractOracleDriverLocator;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
public class OracleDBValidator extends DefaultDBValidator {

    /**
     * Constructor for class OracleDBValidator.
     *
     * @param connection
     * @throws SQLException
     */
    public OracleDBValidator(final Connection connection) throws SQLException {
        super(connection);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getValidationQuery() {
        return AbstractOracleDriverLocator.ATTRIBUTE_VALIDATION_QUERY.getDefaultValue();
    }

}
