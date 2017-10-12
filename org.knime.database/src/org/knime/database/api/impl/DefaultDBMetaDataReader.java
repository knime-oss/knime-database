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

import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Random;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.api.DBMetaDataReader;
import org.knime.database.api.KNIMEDBProperties;
import org.knime.database.api.SQLQuery;
import org.knime.database.connection.ConnectionProvider;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
public class DefaultDBMetaDataReader implements DBMetaDataReader {

    private ConnectionProvider m_connectionProvider;

    private KNIMEDBProperties m_knimedbProperties;

    private final Random m_random = new Random();

    /**
     * @param connectionProvider
     * @param knimedbProperties
     */
    public DefaultDBMetaDataReader(final ConnectionProvider connectionProvider,
        final KNIMEDBProperties knimedbProperties) {
        m_connectionProvider = connectionProvider;
        m_knimedbProperties = knimedbProperties;
    }

    @Override
    public DatabaseMetaData readDatabaseMetaData(final ExecutionMonitor exec) throws CanceledExecutionException, SQLException {
        return m_connectionProvider.getConnection().getMetaData();
    }

    @Override
    public ResultSetMetaData readQueryMetaData(final ExecutionMonitor exec, final SQLQuery query)
        throws CanceledExecutionException, SQLException {
        final Statement stmt = m_connectionProvider.getConnection().createStatement();
        final ResultSet rs = stmt.executeQuery(forMetadataOnly(query.getQuery()));
        return rs.getMetaData();
    }

    /**
     * Modifies the query so that it does not return any rows. This is usually used for just getting the result's
     * metadata from the database.
     *
     * @param sql any valid SQL query
     * @return an SQL query
     */
    public String forMetadataOnly(final String sql) {
        return "SELECT * FROM (" + sql + ") " + getTempTableName() + " WHERE (1 = 0)";
    }

    /**
     * Returns a random name for a temporary table.
     *
     * @return a random table name
     */
    protected final String getTempTableName() {
        return "tempTable_" + Math.abs(m_random.nextLong());
    }

}
