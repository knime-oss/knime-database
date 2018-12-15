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
 * History
 *   Jul 09, 2018 (Viktor Buria): created
 */
package org.knime.database.extension.mssql.node.connector;

import java.util.Optional;

import org.knime.database.DBType;
import org.knime.database.dialect.DBSQLDialectFactory;
import org.knime.database.dialect.DBSQLDialectRegistry;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.extension.mssql.MSSQLServer;
import org.knime.database.node.connector.server.ServerDBConnectorSettings;

/**
 * Settings model for the <em>Microsoft SQL Server connector node</em>.
 *
 * @author Viktor Buria
 */
public class MSSQLDBConnectorSettings extends ServerDBConnectorSettings {

    private static final DBType DB_TYPE = MSSQLServer.DB_TYPE;

    private static final int DEFAULT_PORT = 1433;

    private static final DBSQLDialectFactory DEFAULT_DIALECT_FACTORY =
        DBSQLDialectRegistry.getInstance().getDefaultFactoryFor(DB_TYPE);

    /**
     * Constructs a {@link MSSQLDBConnectorSettings} object.
     */
    public MSSQLDBConnectorSettings() {
        super("mssql-server-connection");

        setDBType(DB_TYPE.getId());

        setDialect(DEFAULT_DIALECT_FACTORY.getId());

        final DBDriverWrapper defaultDriver = DBDriverRegistry.getInstance().getLatestDriver(DB_TYPE);
        setDriver(defaultDriver == null ? null : defaultDriver.getDriverDefinition().getId());

        setPort(DEFAULT_PORT);
    }

    @Override
    protected String createJdbcUrl() {
        final Optional<DBDriverWrapper> driver = DBDriverRegistry.getInstance().getDriver(getDriver());

        final String url;
        if (isMicrosoftDriver(driver.get())) {
            // The "sendTimeAsDateTime=false" connection parameter is required to prevent an appearance the
            //      "The data types time and datetime are incompatible in the equal to operator" SQL error.
            //https://blogs.msdn.microsoft.com/jdbcteam/2010/04/08/using-time-and-date-data-types-part-1-its-about-time/
            url = "jdbc:sqlserver://" + getHost() + ":" + getPort() + ";databaseName=" + getDatabaseName()
                + ";sendTimeAsDateTime=false";
        } else {
            // Try to use the JTDS driver.
            url = "jdbc:jtds:sqlserver://" + getHost() + ":" + getPort() + "/" + getDatabaseName();
        }

        return url;
    }

    private static boolean isMicrosoftDriver(final DBDriverWrapper driver) {
        return driver != null && driver.getDriver().getClass().getName().startsWith("com.microsoft.sqlserver.");
    }

    @Override
    protected String getDatabaseTypeId() {
        return DB_TYPE.getId();
    }

    @Override
    public boolean isDatabaseNameMandatory() {
        return false;
    }

}
