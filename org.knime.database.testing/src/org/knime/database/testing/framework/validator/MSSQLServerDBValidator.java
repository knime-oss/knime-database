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
 * Validator for the MS SQL Server database under test.
 *
 * @author Viktor Buria
 */
public class MSSQLServerDBValidator extends DefaultDBValidator {

    /**
     * Constructs a {@link MSSQLServerDBValidator}.
     *
     * @param connection the {@link Connection} object
     * @throws SQLException if database is not available
     */
    public MSSQLServerDBValidator(final Connection connection) throws SQLException {
        super(connection);
    }

    @Override
    public int queryRowNumbers(final String query) throws SQLException {
        try (Statement stmt = getConnection().createStatement(); ResultSet rs = stmt.executeQuery(query)) {
            int counter = 0;
            while (rs.next()) {
                counter++;
            }
            return counter;
        }
    }
}
