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

package org.knime.database.agent.columnrename.impl;

import static java.util.Objects.requireNonNull;

import java.util.Map;

import org.knime.database.SQLQuery;
import org.knime.database.agent.columnrename.DBColumnRename;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.session.DBSessionReference;

/**
 * Default implementation of {@link DBColumnRename}.
 *
 * @author Mor Kalla
 */
public class DefaultDBColumnRename implements DBColumnRename {

    private final DBSessionReference m_sessionReference;

    /**
     * Constructs a {@link DefaultDBColumnRename}.
     *
     * @param sessionReference the reference to the agent's session.
     */
    public DefaultDBColumnRename(final DBSessionReference sessionReference) {
        m_sessionReference = requireNonNull(sessionReference, "sessionReference");
    }

    @Override
    public SQLQuery createRenamedQuery(final SQLQuery query, final String[] originalColumnNames,
        final Map<String, String> columnRenames) {
        if (columnRenames == null || columnRenames.isEmpty()) {
            return query;
        }
        final DBSQLDialect dialect = m_sessionReference.get().getDialect();
        final String columns = getColumns(originalColumnNames, columnRenames);
        return new SQLQuery(dialect.asTable(
            dialect.dataManipulation().selectColumns(columns).getPart() + " FROM (" + query.getQuery() + ")",
            dialect.getTempTableName()));
    }

    private String getColumns(final String[] originalColumnNames, final Map<String, String> columnRenames) {
        final DBSQLDialect dialect = m_sessionReference.get().getDialect();
        boolean first = true;
        final StringBuilder columns = new StringBuilder();
        for (String originalColumnName : originalColumnNames) {
            if (!first) {
                columns.append(", ");
            } else {
                first = false;
            }
            columns.append(dialect.delimit(originalColumnName));
            if (columnRenames.containsKey(originalColumnName)) {
                final String renamedColumn = columnRenames.get(originalColumnName);
                columns.append(" AS " + dialect.delimit(renamedColumn));
            }
        }
        return columns.toString();
    }

}
