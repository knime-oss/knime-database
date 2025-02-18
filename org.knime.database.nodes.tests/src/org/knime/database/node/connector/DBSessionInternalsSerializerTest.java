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

package org.knime.database.node.connector;

import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.samePropertyValuesAs;
import static org.junit.Assert.assertThat;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Collections;

import org.apache.commons.io.FileUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.Assert;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication.AuthenticationType;
import org.knime.core.util.Version;
import org.knime.database.connection.DBConnectionController;
import org.knime.database.connection.UrlDBConnectionController;
import org.knime.database.connection.UserDBConnectionController;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.driver.DBDriverDefinition;
import org.knime.database.driver.DBDriverDefinition.Origin;
import org.knime.database.extension.h2.H2;
import org.knime.database.session.DBSessionID;
import org.knime.database.session.DBSessionInformation;
import org.knime.database.session.impl.DefaultDBSessionInformation;

@SuppressWarnings("javadoc")
public class DBSessionInternalsSerializerTest {

    private static DBSessionInformation creatDBSessionInfo(final DBConnectionController connectionController,
        final boolean deprecated) {
        final DBDriverDefinition driverDefinition = new DBDriverDefinition("test driver", "test driver",
            new Version(2, 0, 0), "driver.class", H2.DB_TYPE, "driver description", Origin.CONFIG, deprecated);
        return new DefaultDBSessionInformation(H2.DB_TYPE, DBSQLDialect.ID_DEFAULT, new DBSessionID("session_id"),
            driverDefinition, connectionController, Collections.emptyMap());
    }

    private static DBSessionInformation creatDBSessionInfoWithBasicConnectionController() {
        return creatDBSessionInfo(new UrlDBConnectionController("url"), false);
    }

    private static DBSessionInformation creatDBSessionInfoWithVariablyAuthenticatedConnectionController() {
        return creatDBSessionInfo(new UserDBConnectionController("url", AuthenticationType.USER_PWD, "user", "password", null, null), false);
    }

    private static DBSessionInformation creatDBSessionInfoWithDeprecatedDriver() {
        return creatDBSessionInfo(new UrlDBConnectionController("url"), true);
    }

    private File m_nodeInternDir;

    @BeforeEach
    public void setUp() throws IOException {
        m_nodeInternDir = Files.createTempDirectory("db_session_serializer").toFile();
    }

    @AfterEach
    public void tearDown() throws IOException {
        FileUtils.deleteDirectory(m_nodeInternDir);
    }

    @Test
    public void canSaveToInternalsWithBasicConnectionController() throws IOException {
        // given
        final DBSessionInformation sessionInfo = creatDBSessionInfoWithBasicConnectionController();

        // when
        DBSessionInternalsSerializer.saveToInternals(sessionInfo, m_nodeInternDir);

        // then
        final File file = new File(m_nodeInternDir, DBSessionInternalsSerializer.FILE_DB_SESSION);
        assertTrue(file.exists());
        Assert.assertThat((int)FileUtils.sizeOf(file), greaterThan(0));
    }

    @Test
    public void canSaveToInternalsWithVariablyAuthenticatedConnectionController() throws IOException {
        // given
        final DBSessionInformation sessionInfo = creatDBSessionInfoWithVariablyAuthenticatedConnectionController();

        // when
        DBSessionInternalsSerializer.saveToInternals(sessionInfo, m_nodeInternDir);

        // then
        final File file = new File(m_nodeInternDir, DBSessionInternalsSerializer.FILE_DB_SESSION);
        assertTrue(file.exists());
        Assert.assertThat((int)FileUtils.sizeOf(file), greaterThan(0));
    }


    @Test
    public void canSaveToInternalsWithDeprecatedDriver() throws IOException {
     // given
        final DBSessionInformation sessionInfo = creatDBSessionInfoWithDeprecatedDriver();

        // when
        DBSessionInternalsSerializer.saveToInternals(sessionInfo, m_nodeInternDir);

        // then
        final File file = new File(m_nodeInternDir, DBSessionInternalsSerializer.FILE_DB_SESSION);
        assertTrue(file.exists());
        Assert.assertThat((int)FileUtils.sizeOf(file), greaterThan(0));
    }

    @Test
    public void canLoadFromInternalsWithBasicConnectionController() throws IOException {
        // given
        canSaveToInternalsWithBasicConnectionController();

        // when
        final DBSessionInformation sessionInfo = DBSessionInternalsSerializer.loadFromInternals(m_nodeInternDir, UrlDBConnectionController::new);

        // then
        final DBSessionInformation expectedSession = creatDBSessionInfoWithBasicConnectionController();
        assertThat(sessionInfo.getID(), equalTo(expectedSession.getID()));
        assertThat(sessionInfo.getDBType(), samePropertyValuesAs(expectedSession.getDBType()));
        assertThat(sessionInfo.getDialectId(), samePropertyValuesAs(expectedSession.getDialectId()));
        assertThat(sessionInfo.getConnectionController(), samePropertyValuesAs(expectedSession.getConnectionController()));
        assertThat(sessionInfo.getAttributeValues(), is(equalTo(expectedSession.getAttributeValues())));
        assertThat(sessionInfo.getDriverDefinition(), is(equalTo(expectedSession.getDriverDefinition())));
    }

    @Test
    public void canLoadFromInternalsWithVariablyAuthenticatedConnectionController() throws IOException {
        // given
        canSaveToInternalsWithVariablyAuthenticatedConnectionController();

        // when
        final DBSessionInformation sessionInfo = DBSessionInternalsSerializer.loadFromInternals(m_nodeInternDir,
            internalSettings -> new UserDBConnectionController(internalSettings, null));

        // then
        final DBSessionInformation expectedSession = creatDBSessionInfoWithVariablyAuthenticatedConnectionController();
        assertThat(sessionInfo.getID(), equalTo(expectedSession.getID()));
        assertThat(sessionInfo.getDBType(), samePropertyValuesAs(expectedSession.getDBType()));
        assertThat(sessionInfo.getDialectId(), samePropertyValuesAs(expectedSession.getDialectId()));
        assertThat(sessionInfo.getConnectionController(), samePropertyValuesAs(expectedSession.getConnectionController()));
        assertThat(sessionInfo.getAttributeValues(), is(equalTo(expectedSession.getAttributeValues())));
        assertThat(sessionInfo.getDriverDefinition(), is(equalTo(expectedSession.getDriverDefinition())));
    }

    @Test
    public void canLoadFromInternalsWithDeprecatedDriver() throws IOException {
     // given
        canSaveToInternalsWithDeprecatedDriver();

        // when
        final DBSessionInformation sessionInfo = DBSessionInternalsSerializer.loadFromInternals(m_nodeInternDir, UrlDBConnectionController::new);

        // then
        final DBSessionInformation expectedSession = creatDBSessionInfoWithDeprecatedDriver();
        assertThat(sessionInfo.getID(), equalTo(expectedSession.getID()));
        assertThat(sessionInfo.getDBType(), samePropertyValuesAs(expectedSession.getDBType()));
        assertThat(sessionInfo.getDialectId(), samePropertyValuesAs(expectedSession.getDialectId()));
        assertThat(sessionInfo.getConnectionController(), samePropertyValuesAs(expectedSession.getConnectionController()));
        assertThat(sessionInfo.getAttributeValues(), is(equalTo(expectedSession.getAttributeValues())));
        assertThat(sessionInfo.getDriverDefinition(), is(equalTo(expectedSession.getDriverDefinition())));
        assertTrue(sessionInfo.getDriverDefinition().isDeprecated());
    }

}
