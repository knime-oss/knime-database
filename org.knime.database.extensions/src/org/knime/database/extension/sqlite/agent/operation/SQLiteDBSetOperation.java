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

package org.knime.database.extension.sqlite.agent.operation;

import org.knime.database.SQLQuery;
import org.knime.database.agent.operation.DBSetOperation;
import org.knime.database.agent.operation.impl.DefaultDBSetOperation;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.session.DBSession;

/**
 * Implementation of {@link DBSetOperation} for SQLite database.
 *
 * @author Mor Kalla, KNIME.com
 */
public class SQLiteDBSetOperation extends DefaultDBSetOperation {

    /**
     * Constructs a {@link SQLiteDBSetOperation} object.
     *
     * @param session the {@link DBSession} object
     */
    public SQLiteDBSetOperation(final DBSession session) {
        super(session);
    }

    @Override
    public SQLQuery createMinusQuery(final SQLQuery baseQuery, final SQLQuery minusQuery) {
        final String minusOperator = getMinusKeyword();
        final DBSQLDialect dialect = getSession().getDialect();

        return new SQLQuery(dialect.dataManipulation().selectAll() + " FROM (" + baseQuery.getQuery() + ") "
            + minusOperator + " " + dialect.dataManipulation().selectAll() + " FROM (" + minusQuery.getQuery() + ")");
    }

}
