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
package org.knime.database.api.impl;

import org.knime.database.api.DBStatementManipulator;
import org.knime.database.api.impl.DefaultDBWriter.DMLMethodCreator;
import org.knime.database.metadata.model.DBSchemaObject;

/**
 *
 * @author Mor Kalla, KNIME.com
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
