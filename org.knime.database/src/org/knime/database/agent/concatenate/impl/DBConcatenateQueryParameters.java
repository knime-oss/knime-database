/*
 * ------------------------------------------------------------------------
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
 * ------------------------------------------------------------------------
 */

package org.knime.database.agent.concatenate.impl;

import java.util.List;
import java.util.Set;

import org.knime.database.SQLQuery;

/**
 * This class contains the parameters for creation of concatenate statement.
 *
 * @author Zkriya Rakhimberdiyev
 * @since 4.6
 */
public class DBConcatenateQueryParameters {

    private final boolean m_intersectOfColumns;

    private final boolean m_unionOfRows;

    private final List<Set<String>> m_columnsByTable;

    private final List<SQLQuery> m_queries;

    /**
     * Constructor for DBConcatenateQueryParameters.
     *
     * @param intersectOfColumns whether or not the intersection of columns should be used
     * @param unionOfRows whether or not the union of rows should be used
     * @param columnsByTable list of columns of each table in the concatenate statement
     * @param queries queries of each table in the concatenate statement
     */
    public DBConcatenateQueryParameters(final boolean intersectOfColumns, final boolean unionOfRows,
        final List<Set<String>> columnsByTable, final List<SQLQuery> queries) {
        m_intersectOfColumns = intersectOfColumns;
        m_unionOfRows = unionOfRows;
        m_columnsByTable = columnsByTable;
        m_queries = queries;
    }

    /**
     * Gets whether or not intersection of columns should be used.
     *
     * @return the intersect of columns
     */
    public boolean isIntersectOfColumns() {
        return m_intersectOfColumns;
    }

    /**
     * Gets whether or not SQL UNION operator should be used.
     *
     * @return the union of rows
     */
    public boolean isUnionOfRows() {
        return m_unionOfRows;
    }

    /**
     * Gets list of columns of each table in the concatenate statement.
     *
     * @return the columns by table
     */
    public List<Set<String>> getColumnsByTable() {
        return m_columnsByTable;
    }

    /**
     * Gets list of queries.
     *
     * @return the queries
     */
    public List<SQLQuery> getQueries() {
        return m_queries;
    }
}
