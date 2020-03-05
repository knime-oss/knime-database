/*
 * ------------------------------------------------------------------------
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
 * ------------------------------------------------------------------------
 */

package org.knime.database.testing.framework.db;

import static org.knime.database.testing.framework.DBProperties.DATABASE;
import static org.knime.database.testing.framework.DBProperties.SCRIPT_RESET_DB;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Collection;
import java.util.Objects;

import org.knime.database.DBType;
import org.knime.database.driver.DBDriverDefinition.Origin;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.extension.oracle.AbstractOracleDriverLocator;
import org.knime.database.extension.oracle.Oracle;
import org.knime.database.extension.oracle.dialect.OracleDBSQLDialect;
import org.knime.database.testing.framework.DBProperties;
import org.knime.database.testing.framework.validator.OracleDBValidator;

/**
 * Oracle database wrapper class.
 *
 * @author Viktor Buria
 */
public final class OracleDatabase extends AbstractDatabase<OracleDBValidator> {

    private static final DBType DB_TYPE = Oracle.DB_TYPE;

    private static final String DEFAULT_DRIVER =
        DBDriverRegistry.getInstance().getLatestDriver(Oracle.DB_TYPE).getDriverDefinition().getId();

    /**
     * Creates an Oracle database builder object.
     *
     * @return the {@link OracleBuilder} object
     */
    public static OracleBuilder builder() {
        return builder(OracleDBSQLDialect.ID, DEFAULT_DRIVER);
    }

    /**
     * Creates an Oracle database builder object with predefined dialect and driver.
     *
     * @param dialect the database dialect
     * @param driver the database driver ID
     * @return the {@link OracleBuilder} object
     */
    public static OracleBuilder builder(final String dialect, final String driver) {
        return new OracleBuilder(dialect, driver);
    }

    private OracleDatabase(final DatabaseVO databaseVO) throws SQLException {
        super(databaseVO, OracleDBValidator::new);
    }

    @Override
    protected void cleanDatabase(final Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(DBProperties.get(SCRIPT_RESET_DB, getId()));
        }
    }

    /**
     * Builder for the Oracle database object.
     *
     * @author Viktor Buria
     */
    public static final class OracleBuilder
        extends AbstractRemoteBuilder<OracleBuilder, OracleDatabase, OracleDBValidator> {

        private String m_sid;

        private OracleBuilder(final String dialect, final String driver) {
            super(DB_TYPE, dialect, driver);

            withSID(DBProperties.get(DATABASE, getId()));
        }

        /**
         * Sets an Oracle SID.
         *
         * @param sid the Oracle SID value
         * @return self
         */
        public OracleBuilder withSID(final String sid) {
            m_sid = Objects.requireNonNull(sid, "sid");
            return this;
        }

        @Override
        public OracleDatabase build() throws SQLException {
            final String url = "jdbc:oracle:thin:@" + getHost() + ":" + getPort() + "/" + m_sid;
            return new OracleDatabase(new DatabaseVO(getType(), getDialect(), getDriver(), url, getJdbcProperties()));
        }
    }

    /**
     * Driver locator for Oracle database.
     * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
     */
    public static class OracleTestDriverLocator extends AbstractOracleDriverLocator {

        /**
         * Unique driver id.
         */
        public static final String DRIVER_ID = "Oracle Test Driver";

        /**
         * Constructs an {@link OracleTestDriverLocator} object.
         *
         * @param driverPaths the the driver file and directory path strings.
         */
        public OracleTestDriverLocator(final Collection<String> driverPaths) {
            super(DRIVER_ID, driverPaths);
        }

        @Override
        public Origin getOrigin() {
            return Origin.CONFIG;
        }

    }
}
