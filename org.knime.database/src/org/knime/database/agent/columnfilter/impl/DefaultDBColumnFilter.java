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
 *   May 11, 2018 (Gal Rubinstein): created
 */
package org.knime.database.agent.columnfilter.impl;

import java.util.List;
import java.util.stream.Collectors;

import org.knime.core.node.InvalidSettingsException;
import org.knime.database.SQLQuery;
import org.knime.database.agent.columnfilter.DBColumnFilter;
import org.knime.database.agent.columnfilter.DBColumnFilterParameters;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.session.DBSession;

/**
 * Default DB column filter agent, creates a query based on original query, with a sub set of columns.
 *
 * @author Gal Rubinstein
 */
public class DefaultDBColumnFilter implements DBColumnFilter {

    private final DBSQLDialect m_dialect;

    /**
     * Constructs a {@link DefaultDBColumnFilter}.
     *
     * @param session the {@link DBSession} object.
     */
    public DefaultDBColumnFilter(final DBSession session) {
        m_dialect = session.getDialect();
    }

    @Override
    public SQLQuery createColumnFilteringQuery(final DBColumnFilterParameters columnFilterParameters)
        throws InvalidSettingsException {
        final DefaultDBTable dbTable = new DefaultDBTable(m_dialect.getTempTableName());
        final String table = m_dialect.delimitTable(dbTable);
        final String columns = getColumns(dbTable, columnFilterParameters.getFilteredColumn());
        final StringBuilder sb = new StringBuilder(m_dialect.dataManipulation().selectColumns(columns).getPart())
            .append("FROM (").append(columnFilterParameters.getSourceQuery()).append(") ").append(table);
        return new SQLQuery(sb.toString());
    }

    private String getColumns(final DefaultDBTable dbTable, final List<String> filteredColumnList)
        throws InvalidSettingsException {
        if (filteredColumnList.isEmpty()) {
            throw new InvalidSettingsException("Filtered column list cannot be empty");
        }
        final String table = m_dialect.delimitTable(dbTable);
        return filteredColumnList.stream().map(c -> String.format("%s.%s", table, m_dialect.delimit(c)))
            .collect(Collectors.joining(","));
    }

}
