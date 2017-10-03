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
 *   2017. okt. 3. (Mor_Kalla): created
 */
package org.knime.database.api.impl;

import java.sql.Connection;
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

public class DefaultDBMetaDataReader implements DBMetaDataReader {

    private final Connection m_connection;
    private final KNIMEDBProperties m_knimeprops;
    private final Random m_rand = new Random();

    /**
     * @param connection
     * @param knimeprops
     */
    public DefaultDBMetaDataReader(final Connection connection, final KNIMEDBProperties knimeprops) {
        super();
        m_connection = connection;
        m_knimeprops = knimeprops;
    }

    @Override
    public DatabaseMetaData readDatabaseMetaData(final ExecutionMonitor exec) throws CanceledExecutionException {
        // TODO Auto-generated method stub
        return null;
    }

    @Override
    public ResultSetMetaData readQueryMetaData(final ExecutionMonitor exec, final SQLQuery query)
        throws CanceledExecutionException, SQLException {
        final Statement stmt = m_connection.createStatement();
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
        return "tempTable_" + Math.abs(m_rand.nextLong());
    }

}
