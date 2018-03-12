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
 *
 * History
 *   2017. dec. 12. (Mor_Kalla): created
 */
package org.knime.database.dialect.impl.pivot;

import java.util.List;
import java.util.Objects;

import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DoubleValue;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBSQLDialectParameters;

/**
 * This class holds pivot columns and corresponding values
 *
 * @author Mor_Kalla
 */
public class PivotColumnData {

    private final DBSQLDialect m_dialect;

    private final DBSQLDialectParameters m_dialectParameters;

    private final List<DataColumnSpec> m_myCols;

    private final List<Object> m_myVals;

    /**
     * Constructor of class {@link PivotColumnData}
     *
     * @param dialect the {@link DBSQLDialect} to use for delimiting column names.
     * @param dialectParameters the dialect-specific parameters controlling statement creation.
     * @param myCols List of {@link DataColumnSpec} holding pivot values
     * @param myVals List of pivot values
     */
    public PivotColumnData(final DBSQLDialect dialect, final DBSQLDialectParameters dialectParameters,
        final List<DataColumnSpec> myCols, final List<Object> myVals) {
        m_dialect = Objects.requireNonNull(dialect, "dialect");
        m_dialectParameters = Objects.requireNonNull(dialectParameters, "dialectParameters");
        m_myCols = myCols;
        m_myVals = myVals;
    }

    /**
     * @return String for pivot statement
     */
    public String getWhereClauseCondition() {
        final StringBuilder condition = new StringBuilder();
        for (int i = 0; i < m_myCols.size(); i++) {
            if (i != 0) {
                condition.append(" AND ");
            }
            final DataColumnSpec column = m_myCols.get(i);
            final Object value = m_myVals.get(i);
            final boolean nonNullValue = value != null;
            condition.append(m_dialect.delimitIdentifier(column.getName(), m_dialectParameters))
                .append(nonNullValue ? " = " : " IS ");
            final boolean delimitValue = nonNullValue && !column.getType().isCompatible(DoubleValue.class);
            if (delimitValue) {
                condition.append('\'');
            }
            condition.append(value);
            if (delimitValue) {
                condition.append('\'');
            }
        }
        return condition.toString();
    }

    /**
     * @return List of values in pivot column
     */
    public List<Object> getValues() {
        return m_myVals;
    }

}
