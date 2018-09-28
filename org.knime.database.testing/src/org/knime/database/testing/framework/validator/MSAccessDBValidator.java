/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME.com, Zurich, Switzerland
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
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import org.knime.database.extension.msaccess.MSAccessDriverLocator;

/**
 * Distinct validator for Microsoft Access database.
 * 
 * @author Gal Rubinstein
 *
 */
public class MSAccessDBValidator extends DefaultDBValidator {

    private static final String SELECT_TABLE_FROM_IS =
        "SELECT TABLE_NAME FROM UCA_METADATA.TABLES WHERE TABLE_NAME = ?";

    /**
     * Constructor {@link MSAccessDBValidator}.
     * 
     * @param connection connection to sue for validation.
     * @throws SQLException on failure to initiate
     */
    public MSAccessDBValidator(final Connection connection) throws SQLException {
        super(connection);
    }

    @Override
    protected String quoteIdentifier(final String identifier) {
        return String.format("`%s`", identifier);
    }

    @Override
    public Boolean hasTable(final String tableName) throws SQLException {
        try (PreparedStatement prst = getConnection().prepareStatement(SELECT_TABLE_FROM_IS)) {
            prst.setString(1, tableName);
            try (ResultSet rs = prst.executeQuery()) {
                final boolean res = rs.next();
                return res;
            }
        }
    }

    @Override
    public int queryRowNumbers(final String query) throws SQLException {
        final StringBuilder sb = new StringBuilder().append("WITH tmp123");
        sb.append(" AS (");
        sb.append(query).append(") SELECT COUNT(*) FROM tmp123");
        int res = 0;
        try (Statement stmt = getConnection().createStatement(); ResultSet rs = stmt.executeQuery(sb.toString())) {
            if (rs.next()) {
                res = rs.getInt(1);
            }
        }
        return res;
    }

    @Override
    public String getValidationQuery() {
        return MSAccessDriverLocator.ATTRIBUTE_VALIDATION_QUERY.getDefaultValue();
    }

}
