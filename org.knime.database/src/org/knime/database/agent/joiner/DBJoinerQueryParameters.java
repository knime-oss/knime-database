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
 *   Mar 29, 2018 (Mor Kalla): created
 */
package org.knime.database.agent.joiner;

import java.util.Map;
import java.util.Objects;

import org.knime.database.SQLQuery;

/**
 * This class contains the parameters for creation of join statement.
 *
 * @author Mor Kalla
 */
public class DBJoinerQueryParameters {

    private final SQLQuery m_leftQuery;

    private final SQLQuery m_rightQuery;

    private final boolean m_matchAllJoinOnColumns;

    private final JoinType m_joinType;

    private final Map<String, String> m_leftColumnMapping;

    private final Map<String, String> m_rightColumnMapping;

    private final String[] m_leftJoinOnColumns;

    private final String[] m_rightJoinOnColumns;

    /**
     * Constructor for DBJoinerQueryParameters.
     *
     * @param leftQuery the query that represent the left table in the join statement
     * @param rightQuery the query that represent the right table in the join statement
     * @param matchAllJoinOnColumns {@code true} if all join on columns should match
     * @param joinType the join type for the join statement generation
     * @param leftColumnMapping the column mapping for left columns. The keys represent the original column names. The
     *            values represents the expressions for the column names.
     * @param rightColumnMapping the column mapping for right columns. The keys represent the original column names.
     *            The values represents the expressions for the column names.
     * @param leftJoinOnColumns the join on columns for the left table
     * @param rightJoinOnColumns the join on columns for the right table
     */
    public DBJoinerQueryParameters(final SQLQuery leftQuery, final SQLQuery rightQuery,
        final boolean matchAllJoinOnColumns, final JoinType joinType, final Map<String, String> leftColumnMapping,
        final Map<String, String> rightColumnMapping, final String[] leftJoinOnColumns,
        final String[] rightJoinOnColumns) {
        m_leftQuery = leftQuery;
        m_rightQuery = rightQuery;
        m_matchAllJoinOnColumns = matchAllJoinOnColumns;
        m_joinType = Objects.requireNonNull(joinType, "joinType");
        m_leftColumnMapping = leftColumnMapping;
        m_rightColumnMapping = rightColumnMapping;
        m_leftJoinOnColumns = leftJoinOnColumns;
        m_rightJoinOnColumns = rightJoinOnColumns;
    }

    /**
     * Gets whether join statement creation should use match all or match any logic on join on columns.
     *
     * @return the {@code true} match all logic should be used
     */
    public boolean isMatchAllJoinOnColumns() {
        return m_matchAllJoinOnColumns;
    }

    /**
     * Gets the join type.
     *
     * @return the join type
     */
    public JoinType getJoinType() {
        return m_joinType;
    }

    /**
     * Gets the left join on columns.
     *
     * @return the left join on columns
     */
    public String[] getLeftJoinOnColumns() {
        return m_leftJoinOnColumns;
    }

    /**
     * Gets the right join on columns.
     *
     * @return the right join on columns
     */
    public String[] getRightJoinOnColumns() {
        return m_rightJoinOnColumns;
    }

    /**
     * Gets the left column mapping.
     * <p>
     * The key represents the original column names, the values are the expressions for sql statement.
     *
     * @return the left column mappings
     */
    public Map<String, String> getLeftColumnMapping() {
        return m_leftColumnMapping;
    }

    /**
     * Gets the right column mapping.
     * <p>
     * The key represents the original column names, the values are the expressions for sql statement.
     *
     * @return the right column mappings
     */
    public Map<String, String> getRightColumnMapping() {
        return m_rightColumnMapping;
    }

    /**
     * Gets the left query, which represents the left table in the join statement.
     *
     * @return the left query
     */
    public SQLQuery getLeftQuery() {
        return m_leftQuery;
    }

    /**
     * Gets the right query, which represents the right table in the join statement.
     *
     * @return the right query
     */
    public SQLQuery getRightQuery() {
        return m_rightQuery;
    }
}
