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

import java.util.Collections;

import org.knime.core.util.Version;
import org.knime.database.DBType;
import org.knime.database.KNIMEDBProperties;
import org.knime.database.connection.DBConnectionProperties;
import org.knime.database.connection.JdbcProperties;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.driver.DBDriverDefinition;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.session.DBSessionID;
import org.knime.database.session.DBSessionInformation;
import org.knime.database.session.impl.DBSessionCache;
import org.knime.database.session.impl.DefaultDBSessionInformation;
import org.mockito.Mockito;

/**
 *
 *
 * @author Viktor Buria, KNIME.com
 */
public final class DBSessionTestHelper {

    private static final DBSessionCache SESSION_CACHE = DBSessionCache.getInstance();

    private DBSessionTestHelper() {
        throw new UnsupportedOperationException();
    }

    public static CloseableDBSession createDBSession(final Database<?> database) throws Exception {

        final DBType dbType = database.getDbType();

        final DBDriverWrapper driver = database.getDriver();

        final Version dbVersion = driver.getDriverDefinition().getVersion();

        final DBDriverDefinition driverDefinition = driver.getDriverDefinition();

        final DBConnectionProperties connProperties = new DBConnectionProperties(database.getUrl(), database.getUser(), database.getPassword());

        final KNIMEDBProperties knimedbProperties = driver.getKNIMEDBProperties();

        final JdbcProperties jdbcProperties = driver.getJdbcProperties();

        final DBSessionInformation sessionInfo = new DefaultDBSessionInformation(dbType, DBSQLDialect.NAME_DEFAULT, dbVersion,
            new DBSessionID(createSessionID(database)), driverDefinition, connProperties, knimedbProperties, jdbcProperties, Collections.emptyMap());

        final CloseableDBSession dbSession = (CloseableDBSession)Mockito.spy(SESSION_CACHE.getOrCreate(sessionInfo));
        Mockito.doNothing().when(dbSession).close();

        return dbSession;
    }

    private static String createSessionID(final Database<?> database) {
        return database.getUrl() + database.getUser();
    }

}
