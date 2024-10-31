/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME AG, Zurich, Switzerland
 *  Website: http://www.knime.com; Email: contact@knime.com
 *
 *  This program is free software; you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License, Version 3, as
 *  published by the Free Software Foundation.
 *
 *  This program is distributed in the hope that it will be useful, but
 *  WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with this program; if not, see <http://www.gnu.org/licenses>.
 *
 *  Additional permission under GNU GPL version 3 section 7:
 *
 *  KNIME interoperates with ECLIPSE solely via ECLIPSE's plug-in APIs.
 *  Hence, KNIME and ECLIPSE are both independent programs and are not
 *  derived from each other. Should, however, the interpretation of the
 *  GNU GPL Version 3 ("License") under any applicable laws result in
 *  KNIME and ECLIPSE being a combined program, KNIME AG herewith grants
 *  you the additional permission to use and propagate KNIME together with
 *  ECLIPSE with only the license terms in place for ECLIPSE applying to
 *  ECLIPSE and the GNU GPL Version 3 applying for KNIME, provided the
 *  license terms of ECLIPSE themselves allow for the respective use and
 *  propagation of ECLIPSE together with KNIME.
 *
 *  Additional permission relating to nodes for KNIME that extend the Node
 *  Extension (and in particular that are based on subclasses of NodeModel,
 *  NodeDialog, and NodeView) and that only interoperate with KNIME through
 *  standard APIs ("Nodes"):
 *  Nodes are deemed to be separate and independent programs and to not be
 *  covered works.  Notwithstanding anything to the contrary in the
 *  License, the License does not apply to Nodes, you are not required to
 *  license Nodes under the License, and you are granted a license to
 *  prepare and propagate Nodes, in each case even if such Nodes are
 *  propagated with or for interoperation with KNIME.  The owner of a Node
 *  may freely choose the license terms applicable to such Node, including
 *  when such Node is propagated with or for interoperation with KNIME.
 * ---------------------------------------------------------------------
 */

package org.knime.database.testing.framework.validator;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import org.knime.database.extension.msaccess.MSAccessAbstractDriverLocator;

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
    protected String delimit(final String identifier) {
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
        try (@SuppressWarnings("resource")
        Statement stmt = getConnection().createStatement(); ResultSet rs = stmt.executeQuery(sb.toString())) {
            if (rs.next()) {
                res = rs.getInt(1);
            }
        }
        return res;
    }

    @Override
    public String getValidationQuery() {
        return MSAccessAbstractDriverLocator.ATTRIBUTE_VALIDATION_QUERY.getDefaultValue();
    }

}
