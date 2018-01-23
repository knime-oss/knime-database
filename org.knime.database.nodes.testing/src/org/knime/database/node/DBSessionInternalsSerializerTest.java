/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME AG, Zurich, Switzerland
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

package org.knime.database.node;

import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.samePropertyValuesAs;
import static org.junit.Assert.assertThat;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Collections;

import org.apache.commons.io.FileUtils;
import org.hamcrest.Matchers;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.knime.core.util.Version;
import org.knime.database.DBType;
import org.knime.database.KNIMEDBProperties;
import org.knime.database.connection.DBConnectionProperties;
import org.knime.database.connection.JdbcProperties;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.driver.DBDriverDefinition;
import org.knime.database.session.DBSessionID;
import org.knime.database.session.DBSessionInformation;
import org.knime.database.session.impl.DefaultDBSessionInformation;

@SuppressWarnings("javadoc")
public class DBSessionInternalsSerializerTest {

    private final DBSessionInternalsSerializer m_sessionSerializer = new DBSessionInternalsSerializer();

    private File m_nodeInternDir;

    @Before
    public void setUp() throws IOException {
        m_nodeInternDir = Files.createTempDirectory("db_session_serializer").toFile();
    }

    @After
    public void tearDown() throws IOException {
        FileUtils.deleteDirectory(m_nodeInternDir);
    }

    @Test
    @SuppressWarnings("boxing")
    public void canSaveToInternals() throws IOException {
        // given
        final DBSessionInformation dbSessionInfo = creatDBSessionInfo();

        // when
        m_sessionSerializer.saveToInternals(dbSessionInfo, m_nodeInternDir);

        // then
        final File file = new File(m_nodeInternDir, DBSessionInternalsSerializer.FILE_DB_SESSION);
        assertTrue(file.exists());
        Assert.assertThat((int)FileUtils.sizeOf(file), Matchers.greaterThan(0));
    }

    @Test
    public void canLoadFromInternals() throws IOException {
        // given
        canSaveToInternals();

        // when
        final DBSessionInformation sessionInfo = m_sessionSerializer.loadFromInternals(m_nodeInternDir);

        // then
        final DBSessionInformation expectedSession = creatDBSessionInfo();
        assertThat(sessionInfo.getID(), equalTo(expectedSession.getID()));
        assertThat(sessionInfo.getDBVersion(), equalTo(expectedSession.getDBVersion()));
        assertThat(sessionInfo.getDBType(), samePropertyValuesAs(expectedSession.getDBType()));
        assertThat(sessionInfo.getDialectName(), samePropertyValuesAs(expectedSession.getDialectName()));
        assertThat(sessionInfo.getConnectionParameter(), samePropertyValuesAs(expectedSession.getConnectionParameter()));
        assertThat(sessionInfo.getKNIMEDBProperties().asMap(), is(equalTo(expectedSession.getKNIMEDBProperties().asMap())));
        assertThat(sessionInfo.getJDBCProperties().getProperties(), is(equalTo(expectedSession.getJDBCProperties().getProperties())));
        assertThat(sessionInfo.getAttributeValues(), is(equalTo(expectedSession.getAttributeValues())));
    }

    private DBSessionInformation creatDBSessionInfo() {
        final DBDriverDefinition driverDefinition =
            new DBDriverDefinition("test driver", new Version(2, 0, 0), "driver.class", DBType.H2, "driver description");
        final DBConnectionProperties connProperties = new DBConnectionProperties("url", "user", "password");
        final KNIMEDBProperties knimeProperties = KNIMEDBProperties.DEFAULT_PROPERTIES;
        final JdbcProperties jdbcProperties = new JdbcProperties(Collections.singletonMap("key", "value"));
        return new DefaultDBSessionInformation(DBType.H2, DBSQLDialect.NAME_DEFAULT, new Version(1, 0, 0), new DBSessionID("session_id"), driverDefinition,
            connProperties, knimeProperties, jdbcProperties, Collections.emptyMap());
    }

}
