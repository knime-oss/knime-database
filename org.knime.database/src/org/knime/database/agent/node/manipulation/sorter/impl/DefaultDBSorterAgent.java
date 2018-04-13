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
 *    Apr 16, 2018 (Mor Kalla): created
 */
package org.knime.database.agent.node.manipulation.sorter.impl;

import java.util.stream.IntStream;

import org.knime.database.SQLQuery;
import org.knime.database.agent.node.manipulation.sorter.DBSorterAgent;
import org.knime.database.agent.node.manipulation.sorter.SortOrder;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBSQLDialectParameters;
import org.knime.database.dialect.DBSortItem;

/**
 * Implementation of {@code DBSorterAgent}.
 *
 * @author Mor Kalla
 */
public class DefaultDBSorterAgent implements DBSorterAgent {
    private final DBSQLDialect m_dialect;

    private final DBSQLDialectParameters m_dialectParameters;

    /**
     * Constructor for DefaultDBSorterAgent.
     *
     * @param dialect the {@link DBSQLDialect} object from the session
     * @param dialectParameters the {@link DBSQLDialectParameters} object from the session
     */
    public DefaultDBSorterAgent(final DBSQLDialect dialect, final DBSQLDialectParameters dialectParameters) {
        m_dialect = dialect;
        m_dialectParameters = dialectParameters;
    }

    @Override
    public SQLQuery createSorterQuery(final SQLQuery query, final String[] columns, final SortOrder[] sortOrders) {
        if (columns.length < 1) {
            return query;
        }

        final StringBuilder queryBuilder =
            new StringBuilder(m_dialect.dataManipulation().selectAll().getPart() + " FROM ");
        queryBuilder.append("(" + query.getQuery() + ")");
        queryBuilder.append(" " + m_dialect.getTempTableName(m_dialectParameters) + " ");

        final DBSortItem[] sortItems = IntStream.range(0, columns.length)
            .mapToObj(i -> new DBSortItem(columns[i], sortOrders[i])).toArray(DBSortItem[]::new);

        queryBuilder.append(m_dialect.dataManipulation().orderBy(sortItems, m_dialectParameters));

        return new SQLQuery(queryBuilder.toString());
    }
}
