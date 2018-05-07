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
import org.knime.database.connection.DBConnectionParameters;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.driver.DBDriverDefinition;
import org.knime.database.driver.DBDriverDefinition.Origin;
import org.knime.database.extension.h2.H2;
import org.knime.database.session.DBSessionID;
import org.knime.database.session.DBSessionInformation;
import org.knime.database.session.impl.DefaultDBSessionInformation;

@SuppressWarnings("javadoc")
public class DBSessionInternalsSerializerTest {

    private static DBSessionInformation creatDBSessionInfo() {
        final DBDriverDefinition driverDefinition = new DBDriverDefinition("test driver", new Version(2, 0, 0),
            "driver.class", H2.DB_TYPE, "driver description", Origin.CONFIG);
        final DBConnectionParameters connectionParameters = new DBConnectionParameters("url", "user", "password");
        return new DefaultDBSessionInformation(H2.DB_TYPE, DBSQLDialect.NAME_DEFAULT, new DBSessionID("session_id"),
            driverDefinition, connectionParameters, Collections.emptyMap());
    }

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
    public void canSaveToInternals() throws IOException {
        // given
        final DBSessionInformation sessionInfo = creatDBSessionInfo();

        // when
        m_sessionSerializer.saveToInternals(sessionInfo, m_nodeInternDir);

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
        assertThat(sessionInfo.getDBType(), samePropertyValuesAs(expectedSession.getDBType()));
        assertThat(sessionInfo.getDialectName(), samePropertyValuesAs(expectedSession.getDialectName()));
        assertThat(sessionInfo.getConnectionParameters(),
            samePropertyValuesAs(expectedSession.getConnectionParameters()));
        assertThat(sessionInfo.getAttributeValues(), is(equalTo(expectedSession.getAttributeValues())));
    }

}
