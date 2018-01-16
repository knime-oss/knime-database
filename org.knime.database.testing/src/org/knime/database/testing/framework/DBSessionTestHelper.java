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

import static org.knime.database.api.agent.KNIMEDBProperties.DEFAULT_PROPERTIES;
import static org.knime.database.api.agent.KNIMEDBProperties.IBM_DB2_DEFAULT_PROPERTIES;
import static org.knime.database.api.agent.KNIMEDBProperties.MYSQL_DEFAULT_PROPERTIES;
import static org.knime.database.api.agent.KNIMEDBProperties.ORACLE_DEFAULT_PROPERTIES;

import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

import org.knime.core.util.Version;
import org.knime.database.agent.session.DBSessionCache;
import org.knime.database.agent.session.DefaultDBSessionInformation;
import org.knime.database.api.DBDialect;
import org.knime.database.api.DBType;
import org.knime.database.api.agent.KNIMEDBProperties;
import org.knime.database.api.agent.connection.DBConnectionProperties;
import org.knime.database.api.agent.connection.JdbcProperties;
import org.knime.database.api.agent.driver.DBDriverWrapper;
import org.knime.database.api.agent.driver.DriverDefinition;
import org.knime.database.api.agent.session.CloseableDBSession;
import org.knime.database.api.agent.session.DBSessionID;
import org.knime.database.api.agent.session.DBSessionInformation;
import org.mockito.Mockito;

/**
 *
 *
 * @author Viktor Buria, KNIME.com
 */
public class DBSessionTestHelper {

    private static final DBSessionCache SESSION_CACHE = DBSessionCache.getInstance();

    private static final Map<DBType, KNIMEDBProperties> DB_TYPE_TO_PROPERTIES_MAP = new HashMap<>();
    static {
        DB_TYPE_TO_PROPERTIES_MAP.put(DBType.DEFAULT, DEFAULT_PROPERTIES);
        DB_TYPE_TO_PROPERTIES_MAP.put(DBType.MY_SQL, MYSQL_DEFAULT_PROPERTIES);
        DB_TYPE_TO_PROPERTIES_MAP.put(DBType.ORACLE, ORACLE_DEFAULT_PROPERTIES);
        DB_TYPE_TO_PROPERTIES_MAP.put(DBType.IBM_DB2, IBM_DB2_DEFAULT_PROPERTIES);
    }

    public static KNIMEDBProperties getKNIMEPropertiesBy(final DBType dbType) {
        return DB_TYPE_TO_PROPERTIES_MAP.getOrDefault(dbType, DEFAULT_PROPERTIES);
    }

    public static CloseableDBSession createDBSession(final Database<?> database) throws Exception {

        final DBType dbType = database.getDbType();

        final DBDialect dbDialect = DBDialect.DEFAULT;

        final KNIMEDBProperties knimedbProperties = getKNIMEPropertiesBy(dbType);

        final DBDriverWrapper driver = database.getDriver();

        final Version dbVersion = driver.getDriverDefinition().getVersion();

        final DriverDefinition driverDefinition = driver.getDriverDefinition();

        final DBConnectionProperties connProperties = new DBConnectionProperties(database.getUrl(), database.getUser(), database.getPassword());

        final JdbcProperties jdbcProperties = new JdbcProperties(new Properties());

        final DBSessionInformation sessionInfo = new DefaultDBSessionInformation(dbType, dbDialect, dbVersion, new DBSessionID(createSessionID(database)),
            driverDefinition, connProperties, knimedbProperties, jdbcProperties);

        final CloseableDBSession dbSession = (CloseableDBSession)Mockito.spy(SESSION_CACHE.getOrCreate(sessionInfo));
        Mockito.doNothing().when(dbSession).close();

        return dbSession;
    }

    private static String createSessionID(final Database<?> database) {
        return database.getUrl() + database.getUser();
    }

}
