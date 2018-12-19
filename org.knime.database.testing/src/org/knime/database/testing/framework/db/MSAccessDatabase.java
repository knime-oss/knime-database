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

package org.knime.database.testing.framework.db;

import java.io.File;
import java.io.IOException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import org.knime.database.DBType;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.extension.msaccess.MSAccess;
import org.knime.database.extension.msaccess.dialect.MSAccessDBSQLDialect;
import org.knime.database.testing.framework.validator.DefaultDBValidator;
import org.knime.database.testing.framework.validator.MSAccessDBValidator;

/**
 * MS Access(UCanAccess) database wrapper class.
 * 
 * @author Gal Rubinstein
 *
 */
public final class MSAccessDatabase extends AbstractDatabase<DefaultDBValidator> {

    private static final String SELECT_ALL_TABLES =
        "SELECT TABLE_NAME FROM information_schema.tables WHERE TABLE_SCHEMA = 'PUBLIC'";

    private static final DBType DB_TYPE = MSAccess.DB_TYPE;

    private static final String DEFAULT_DRIVER =
        DBDriverRegistry.getInstance().getLatestDriver(DB_TYPE).getDriverDefinition().getId();

    private static final String JDBC_URL_PREFIX = "jdbc:ucanaccess://";

    /**
     * Creates a MS Access database builder object.
     * 
     * @return the {@link MSAccessBuilder} object
     */
    public static MSAccessBuilder builder() {
        return builder(MSAccessDBSQLDialect.ID, DEFAULT_DRIVER);
    }

    /**
     * Creates a MS Access database builder object with predefined dialect and driver.
     * 
     * @param dialect the database dialect
     * @param driver the database driver ID
     * @return the {@link MSAccessBuilder} object
     */
    public static MSAccessBuilder builder(final String dialect, final String driver) {
        return new MSAccessBuilder(dialect, driver);
    }

    private MSAccessDatabase(final DatabaseVO databaseVO) throws SQLException {
        super(databaseVO, MSAccessDBValidator::new);
    }

    /**
     * Builder for the MS Access database object.
     * 
     * @author Viktor Buria
     */
    public static final class MSAccessBuilder
        extends AbstractBuilder<MSAccessBuilder, MSAccessDatabase, DefaultDBValidator> {

        private MSAccessBuilder(final String dialect, final String driver) {
            super(DB_TYPE, dialect, driver);
        }

        @Override
        public MSAccessDatabase build() throws SQLException {
            withJdbcProperty("memory", "true").withJdbcProperty("newDatabaseVersion", "V2016")
                .withJdbcProperty("immediatelyReleaseResources", "true").withJdbcProperty("openExclusive", "true");

            final String pathToDatabase;
            try {
                final File tmpFile = File.createTempFile("msaccess-test-", ".mdb");
                // We need a path to the temporary filename only but not the file itself. 
                // The UCanAccess driver cann't create a new database when file already exists.
                tmpFile.deleteOnExit();

                final File dbFile = new File(tmpFile.getParent(), "msaccess-test.mdb");
                dbFile.deleteOnExit();

                pathToDatabase = dbFile.getAbsolutePath();
            } catch (IOException e) {
                throw new SQLException("Cannot create the temporary Microsoft Access database.");
            }

            final String url = JDBC_URL_PREFIX + pathToDatabase;
            final MSAccessDatabase sb =
                new MSAccessDatabase(new DatabaseVO(DB_TYPE, getDialect(), getDriver(), url, getJdbcProperties()));
            return sb;
        }

        @Override
        public MSAccessBuilder withUser(final String user) {
            return this;
        }

        @Override
        public MSAccessBuilder withPassword(final String password) {
            return this;
        }
    }

    @Override
    protected void cleanDatabase(final Connection connection) throws SQLException {
        List<String> tables = new ArrayList<>();
        try (Statement stmt = connection.createStatement(); ResultSet rs = stmt.executeQuery(SELECT_ALL_TABLES)) {
            while (rs.next()) {
                final String tableName = rs.getString(1);
                tables.add(tableName);
            }
        }
        if (tables.isEmpty()) {
            return;
        }

        try (Statement stmt = connection.createStatement()) {
            for (final String tableName : tables) {
                stmt.execute(String.format("DROP TABLE %s", tableName));
            }
        }

    }

}
