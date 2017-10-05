/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME GmbH, Konstanz, Germany
 *  Website: http://www.knime.org; Email: contact@knime.org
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
 *  KNIME and ECLIPSE being a combined program, KNIME GMBH herewith grants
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
 *   2017. okt. 5. (Mor_Kalla): created
 */
package org.knime.database.api.impl;

import org.knime.database.api.DBStatementManipulator;
import org.knime.database.api.impl.DefaultDBWriter.DMLMethodCreator;
import org.knime.database.metadata.model.DBSchemaObject;

/**
 *
 * @author Mor_Kalla
 */
public class DefaultDMLMethodCreator implements DMLMethodCreator {

    final DBStatementManipulator m_dbStatementManipulator;

    /**
     * @param dbStatementManipulator
     */
    public DefaultDMLMethodCreator(final DBStatementManipulator dbStatementManipulator) {
        super();
        m_dbStatementManipulator = dbStatementManipulator;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String createInsertStatement(final String table, final String[] columnNames) {

        final StringBuilder wildcard = new StringBuilder("(");
        boolean first = true;
        for (int i = 0; i < columnNames.length; i++) {
            if (first) {
                first = false;
            } else {
                wildcard.append(", ");
            }
            wildcard.append("?");
        }
        wildcard.append(")");

        String columnNameString = "(" + String.join(",", columnNames) + ")";
        final String query = "INSERT INTO " + table + " " + columnNameString + " VALUES " + wildcard;

        return query;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String createUpdateStatement(final String table, final String[] setColumns, final String[] whereColumns) {
        final StringBuilder query = new StringBuilder("UPDATE " + table + " SET");
        for (int i = 0; i < setColumns.length; i++) {
            if (i > 0) {
                query.append(",");
            }
            final String newColumnName = m_dbStatementManipulator.quoteIdentifier(setColumns[i]);
            query.append(" " + newColumnName + " = ?");
        }
        query.append(" WHERE");
        for (int i = 0; i < whereColumns.length; i++) {
            if (i > 0) {
                query.append(" AND");
            }
            final String newColumnName = m_dbStatementManipulator.quoteIdentifier(whereColumns[i]);
            query.append(" " + newColumnName + " = ?");
        }
        return query.toString();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String createDeleteStatement(final DBSchemaObject table, final String[] whereColumns) {
        final StringBuilder deleteQuery = new StringBuilder("DELETE FROM " + table.getName() + " WHERE");
        for (int i = 0; i < whereColumns.length; i++) {
            if (i > 0) {
                deleteQuery.append(" AND");
            }
            final String newColumnName = m_dbStatementManipulator.quoteIdentifier(whereColumns[i]);
            deleteQuery.append(" " + newColumnName + " = ?");
        }
        return deleteQuery.toString();
    }

}
