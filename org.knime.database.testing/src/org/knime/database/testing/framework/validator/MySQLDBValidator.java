/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME AG, Zurich, Switzerland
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

package org.knime.database.testing.framework.validator;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Validator for the MySQL database under test.
 *
 * @author Mor Kalla, KNIME AG, Zurich, Switzerland
 */
public class MySQLDBValidator extends DefaultDBValidator {

    /**
     * Constructor for class MySQLDBValidator.
     *
     * @param connection the {@link Connection} object
     * @throws SQLException if database is not available
     */
    public MySQLDBValidator(final Connection connection) throws SQLException {
        super(connection);
    }

    @Override
    public int queryRowNumbers(final String tableName, final String whereClause) throws SQLException {

        final String query = String.format("SELECT * FROM %s %s", delimit(tableName), whereClause);

        try (Statement stmt = getConnection().createStatement(); ResultSet rs = stmt.executeQuery(query)) {
            int count = 0;
            while (rs.next()) {
                count++;
            }
            return count;
        }
    }

    @Override
    protected String delimit(final String identifier) {
        return "`" + identifier + "`";
    }

}
