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

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import org.knime.core.node.NodeLogger;
import org.knime.database.DBType;
import org.knime.database.extension.postgres.Postgres;
import org.knime.database.extension.postgres.PostgresDriverLocator;

/**
 * Creates temporary databases for testing and sets workflow variables accordingly.
 *
 * @author Mor Kalla
 */
public class PostgreSQLDatabaseJanitor extends AbstractDatabaseJanitor {

    private static final int DATABASE_CREATE_RETRIES = 3;

    private static final int DATABASE_CREATE_SLEEP = 500;

    private static final String INITIAL_DATABASE = "knime_testing";

    private static final String DB_HOST = "postgresql.testing.knime.org";

    private static final int DB_PORT = 5432;

    private static final String DB_USERNAME = "knime";

    private static final String DB_PASSWORD = "Pg4KN1ME";

    private static final String DATABASE_TYPE = Postgres.DB_TYPE.getId();

    private static final String DEFAULT_SCHEMA = "public";

    /**
     * Creates a new janitor for PostgreSQL.
     */
    public PostgreSQLDatabaseJanitor() {
        super(INITIAL_DATABASE, DB_HOST, DB_PORT, DB_USERNAME, DB_PASSWORD, DATABASE_TYPE, DATABASE_TYPE,
            PostgresDriverLocator.DRIVER_ID, DEFAULT_SCHEMA);
    }

    @Override
    protected void dropDatabase(final String initialDatabase, final String username, final String password,
        final String dbName) throws Exception {
        try {
            super.dropDatabase(initialDatabase, username, password, dbName);
        } catch (final SQLException ex) {
            if (ex.getMessage().contains("is being accessed by other users")) {
                final StringBuilder builder = new StringBuilder();
                final String sql = "SELECT * FROM pg_stat_activity WHERE datname = '" + getDatabaseName() + "'";
                try (Connection conn = getConnection(initialDatabase, username, password);
                        Statement stmt = conn.createStatement();
                        ResultSet rs = stmt.executeQuery(sql)) {
                    while (rs.next()) {
                        builder.append(rs.getString("usename")).append('@').append(rs.getString("client_addr"))
                            .append(" [").append(rs.getDate("backend_start")).append("], ");
                    }

                }

                if (builder.length() > 2) {
                    builder.delete(builder.length() - 2, builder.length());
                    NodeLogger.getLogger(getClass()).debug(
                        "Could not delete database " + dbName + " because of open sessions: " + builder.toString());
                }
            } else {
                throw ex;
            }
        }
    }

    @Override
    protected void createDatabase(final String initialDatabase, final String username, final String password,
        final String dbName) throws Exception {
        int retries = DATABASE_CREATE_RETRIES;
        while (retries-- > 0) {
            try {
                super.createDatabase(initialDatabase, username, password, dbName);
                break;
            } catch (final SQLException ex) {
                if (ex.getMessage().contains("\"template1\"") && retries > 0) {
                    // template1 is accessed by another user, very likely the backup
                    // we wait a bit and try again
                    try {
                        Thread.sleep(DATABASE_CREATE_SLEEP);
                    } catch (final InterruptedException ex1) {
                        break;
                    }
                } else {
                    throw ex;
                }
            }
        }
    }

    @Override
    protected DBType getDBType() {
        return Postgres.DB_TYPE;
    }

    @Override
    public String getName() {
        return "NEW PostgreSQL test databases";
    }

    @Override
    public String getID() {
        return "org.knime.database.node.testing.framework.janitor.PostgreSQLDatabaseJanitor";
    }

    @Override
    protected String getJdbcUrl(final String dbName) {
        return "jdbc:postgresql://" + DB_HOST + ":" + DB_PORT + "/" + dbName
            + "?ssl=true&sslfactory=org.postgresql.ssl.NonValidatingFactory";
    }

}
