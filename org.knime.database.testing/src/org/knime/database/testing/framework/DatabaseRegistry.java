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

package org.knime.database.testing.framework;

import static org.knime.database.testing.framework.DBProperties.IN_MEMORY_ONLY;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import org.knime.database.DBType;
import org.knime.database.testing.framework.db.DB2Database;
import org.knime.database.testing.framework.db.H2Database;
import org.knime.database.testing.framework.db.MSSQLServerDatabase;
import org.knime.database.testing.framework.db.MySQLDatabase;
import org.knime.database.testing.framework.db.OracleDatabase;
import org.knime.database.testing.framework.db.PostgresDatabase;
import org.knime.database.testing.framework.db.SQLiteDatabase;

public final class DatabaseRegistry {

    private static Database<?>[] supportedDatabases;

    private DatabaseRegistry() {
        throw new UnsupportedOperationException();
    }

    @SuppressWarnings("boxing")
    public static synchronized Database<?>[] getSupportedDatabases() throws SQLException {
        if (supportedDatabases != null) {
            return supportedDatabases;
        }

        final List<Database<?>> databases = new ArrayList<>();
        if (isEnabled(DBType.H2)) {
            databases.add(H2Database.builder().build());
        }
        if (isEnabled(DBType.SQL_LITE)) {
            databases.add(SQLiteDatabase.builder().build());
        }
        if (!isInMemoryOnly()) {
            if (isEnabled(DBType.MY_SQL)) {
                databases.add(MySQLDatabase.builder().build());
            }
            if (isEnabled(DBType.POSTGRES)) {
                databases.add(PostgresDatabase.builder().build());
            }
            if (isEnabled(DBType.ORACLE)) {
                databases.add(OracleDatabase.builder().build());
            }
            if (isEnabled(DBType.MS_SQL_SERVER)) {
                databases.add(MSSQLServerDatabase.builder().build());
            }
            if (isEnabled(DBType.IBM_DB2)) {
                databases.add(DB2Database.builder().build());
            }
        }
        supportedDatabases = databases.toArray(new Database<?>[databases.size()]);

        return supportedDatabases;
    }

    private static Boolean isEnabled(final DBType dbType) {
        return Boolean.valueOf(DBProperties.get(DBProperties.ENABLE, dbType));
    }

    private static Boolean isInMemoryOnly() {
        return Boolean.valueOf(DBProperties.get(IN_MEMORY_ONLY, null));
    }

}
