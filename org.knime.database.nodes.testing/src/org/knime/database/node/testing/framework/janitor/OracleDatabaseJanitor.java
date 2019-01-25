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

import java.security.SecureRandom;
import java.sql.Connection;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Properties;

import org.knime.core.node.NodeLogger;
import org.knime.database.DBType;
import org.knime.database.extension.oracle.Oracle;

/**
 * Creates temporary users (!) (and thus schemas) for testing and sets workflow variables accordingly.
 *
 * @author Mor Kalla
 */
public class OracleDatabaseJanitor extends AbstractDatabaseJanitor {

    private static final SecureRandom RAND = new SecureRandom();

    private static final String INITIAL_DATABASE = "";

    private static final String DB_HOST = "oracle.testing.knime.org";

    private static final int DB_PORT = 1521;

    private static final String ADMIN_USER = "SYSTEM";

    private static final String ADMIN_PASSWORD = "Pw40racle";

    private static final String DATABASE_TYPE = Oracle.DB_TYPE.getId();

    private static final String DRIVER_ID = OracleTestJanitorDriverLocator.DRIVER_ID;

    private static String tempUserName =
        "test_" + new SimpleDateFormat("yyMMddHHmmss").format(new Date()) + "_" + Integer.toHexString(RAND.nextInt());

    private static String tempUserPassword = "p" + Integer.toHexString(RAND.nextInt());

    /**
     * Creates a new janitor for Oracle.
     */
    public OracleDatabaseJanitor() {
        super(INITIAL_DATABASE, DB_HOST, DB_PORT, tempUserName, tempUserPassword, DATABASE_TYPE, DATABASE_TYPE,
                DRIVER_ID, tempUserName.toUpperCase());
    }

    @Override
    protected void updateDatabaseInfo() {
        tempUserName = "test_" + new SimpleDateFormat("yyMMddHHmmss").format(new Date()) + "_"
            + Integer.toHexString(RAND.nextInt());
        tempUserPassword = "p" + Integer.toHexString(RAND.nextInt());
    }

    @Override
    protected void createDatabase(final String initialDatabase, final String username, final String password,
        final String dbName) throws Exception {
        try (Connection conn = getConnection(initialDatabase, ADMIN_USER, ADMIN_PASSWORD)) {
            executeStatements(conn, "CREATE USER " + tempUserName + " IDENTIFIED BY " + tempUserPassword
                + " DEFAULT TABLESPACE users QUOTA 1024M on USERS");
            NodeLogger.getLogger(getClass()).info("Created temporary testing database " + tempUserName);

            executeStatements(conn,
                "GRANT create session, create table, create any trigger, create any procedure, create sequence, "
                    + "create synonym TO " + tempUserName);
            NodeLogger.getLogger(getClass()).info("Granted permission to testing user " + tempUserName);
        }
    }

    @Override
    protected Properties getProperties(final String username, final String password) {
        return super.getProperties(ADMIN_USER, ADMIN_PASSWORD);
    }

    @Override
    protected void dropDatabase(final String initialDatabase, final String username, final String password,
        final String dbName) throws Exception {
        try (Connection conn = getConnection(initialDatabase, ADMIN_USER, ADMIN_PASSWORD)) {
            executeStatements(conn, "DROP USER " + tempUserName + " CASCADE");
            NodeLogger.getLogger(getClass()).info("Deleted temporary user/schema " + tempUserName);
        }
    }

    @Override
    protected String getJdbcUrl(final String dbName) {
        return "jdbc:oracle:thin:@" + DB_HOST + ":1521/xe";
    }

    @Override
    public String getName() {
        return "NEW Oracle test databases";
    }

    @Override
    public String getID() {
        return "org.knime.database.node.testing.framework.janitor.OracleDatabaseJanitor";
    }

    @Override
    public String getDescription() {
        return "Sets up a test database at " + DB_HOST + " and exports several flow variables prefixed with 'oracle'.";
    }

    @Override
    protected DBType getDBType() {
        return Oracle.DB_TYPE;
    }
}
