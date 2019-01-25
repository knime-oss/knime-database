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
 */
package org.knime.database.node.testing.framework.janitor;

import org.knime.database.DBType;
import org.knime.database.extension.mssql.MSSQLServer;
import org.knime.database.extension.mssql.MSSQLServerDriverLocator;

/**
 * Creates temporary databases for testing and sets workflow variables accordingly.
 *
 * @author Mor Kalla
 */
public class SQLServerDatabaseJanitor extends AbstractDatabaseJanitor {

    private static final String INITIAL_DATABASE = "knime_testing";

    private static final String DB_HOST = "sqlserver.testing.knime.org";

    private static final int DB_PORT = 1432;

    private static final String DB_USERNAME = "knime";

    private static final String DB_PASSWORD = "M$S0ft4KN1ME";

    private static final String DATABASE_TYPE = MSSQLServer.DB_TYPE.getId();

    private static final String DEFAULT_SCHEMA = "dbo";

    /**
     * Creates a new janitor for SQL Server.
     */
    public SQLServerDatabaseJanitor() {
        super(INITIAL_DATABASE, DB_HOST, DB_PORT, DB_USERNAME, DB_PASSWORD, DATABASE_TYPE, DATABASE_TYPE,
            MSSQLServerDriverLocator.DRIVER_ID, DEFAULT_SCHEMA);
    }

    @Override
    protected DBType getDBType() {
        return MSSQLServer.DB_TYPE;
    }

    @Override
    public String getName() {
        return "NEW SQL Server test databases";
    }

    @Override
    public String getID() {
        return "org.knime.database.node.testing.framework.janitor.SQLServerDatabaseJanitor";
    }

    @Override
    protected String getJdbcUrl(final String dbName) {
        return "jdbc:jtds:sqlserver://" + DB_HOST + ":" + DB_PORT + ";databasename=" + dbName;
    }

}
