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
 *   Apr 5, 2018 (Mor Kalla): created
 */
package org.knime.database.dialect;

import org.knime.database.SQLQuery;
import org.knime.database.agent.joiner.JoinType;

/**
 * This class contains the parameters for {@code DBSQLDialect}'s from join function.
 *
 * @author Mor Kalla
 */
public class DBJoinFromClauseParameters {

    private final SQLQuery m_leftQuery;

    private final SQLQuery m_rightQuery;

    private final String m_leftTable;

    private final String m_rightTable;

    private final String[] m_leftJoinOnColumns;

    private final String[] m_rightJoinOnColumns;

    private final JoinType m_joinType;

    private final String m_joinOnColumnsConnection;

    /**
     * Constructor for DBJoinFromClauseParameters.
     *
     * @param leftQuery the query that represents the left table
     * @param rightQuery the query that represents the right table
     * @param leftTable the name of the left table
     * @param rightTable the name of the right table
     * @param leftJoinOnColumns the join on columns for the left table
     * @param rightJoinOnColumns the join on columns for the right table
     * @param joinType the join type for join statement generation
     * @param joinOnColumnsConnection the join on column connections
     */
    public DBJoinFromClauseParameters(final SQLQuery leftQuery, final SQLQuery rightQuery, final String leftTable,
        final String rightTable, final String[] leftJoinOnColumns, final String[] rightJoinOnColumns,
        final JoinType joinType, final String joinOnColumnsConnection) {
        super();
        m_leftQuery = leftQuery;
        m_rightQuery = rightQuery;
        m_leftTable = leftTable;
        m_rightTable = rightTable;
        m_leftJoinOnColumns = leftJoinOnColumns;
        m_rightJoinOnColumns = rightJoinOnColumns;
        m_joinType = joinType;
        m_joinOnColumnsConnection = joinOnColumnsConnection;
    }

    /**
     * Gets the left query.
     *
     * @return the left query
     */
    public SQLQuery getLeftQuery() {
        return m_leftQuery;
    }

    /**
     * Gets the right query.
     *
     * @return the right query
     */
    public SQLQuery getRightQuery() {
        return m_rightQuery;
    }

    /**
     * Gets the left table's name.
     *
     * @return the left table name
     */
    public String getLeftTable() {
        return m_leftTable;
    }

    /**
     * Gets the right table's name.
     *
     * @return the right table name
     */
    public String getRightTable() {
        return m_rightTable;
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
     * Gets the join type.
     *
     * @return the join type
     */
    public JoinType getJoinType() {
        return m_joinType;
    }

    /**
     * Gets the join on column connections.
     *
     * @return the join on columns connection
     */
    public String getJoinOnColumnsConnection() {
        return m_joinOnColumnsConnection;
    }

}
