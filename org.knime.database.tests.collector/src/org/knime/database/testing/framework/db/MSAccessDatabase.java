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
import org.knime.database.extension.msaccess.MSAccessAbstractDriverLocator;
import org.knime.database.extension.msaccess.dialect.MSAccessDBSQLDialect;
import org.knime.database.testing.framework.DBProperties;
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

    private static final String DEFAULT_DIALECT = MSAccessDBSQLDialect.ID;

    private static final String DEFAULT_DRIVER =
        DBDriverRegistry.getInstance().getLatestDriver(DB_TYPE).getDriverDefinition().getId();

    private static final String JDBC_URL_PREFIX = "jdbc:ucanaccess://";

    /**
     * Creates a MS Access database builder object.
     * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
     */
    public static final class MSAccessBuilderFactory extends AbstractDatabaseBuilderFactory {

        /**
         * Constructor used in extension point registry.
         */
        public MSAccessBuilderFactory() {
            super(DB_TYPE, DEFAULT_DIALECT, DEFAULT_DRIVER);
        }

        @Override
        public MSAccessBuilder get() {
            return new MSAccessBuilder(getDialect(), getDriverID());
        }
    }

    private MSAccessDatabase(final DatabaseVO databaseVO, final DBProperties properties) throws SQLException {
        super(databaseVO, MSAccessDBValidator::new, properties);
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
            withJdbcProperties(MSAccessAbstractDriverLocator.ATTRIBUTE_JDBC_PROPERTIES);
            final String pathToDatabase;
            try {
                final File tmpFile = File.createTempFile("msaccess-test-", ".mdb");
                // We need a path to the temporary filename only but not the file itself.
                // The UCanAccess driver cann't create a new database when file already exists.
                tmpFile.deleteOnExit();

                final File dbFile = new File(tmpFile.getParent(), "msaccess-test.mdb");
                dbFile.deleteOnExit();

                pathToDatabase = dbFile.getAbsolutePath();
            } catch (final IOException e) {
                throw new SQLException("Cannot create the temporary Microsoft Access database.");
            }

            final String url = JDBC_URL_PREFIX + pathToDatabase;
            return new MSAccessDatabase(
                new DatabaseVO(DB_TYPE, getDialect(), getDriver(), url, getJdbcProperties()), getDBProperties());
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
        final List<String> tables = new ArrayList<>();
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
