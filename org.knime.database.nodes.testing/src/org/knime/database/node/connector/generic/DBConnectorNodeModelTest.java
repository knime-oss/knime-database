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

package org.knime.database.node.connector.generic;

import static org.hamcrest.Matchers.arrayWithSize;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.Assert.assertThat;

import java.util.Optional;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication.AuthenticationType;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.agent.session.DBSessionCache;
import org.knime.database.api.DBDialect;
import org.knime.database.api.DBType;
import org.knime.database.api.agent.KNIMEDBProperties;
import org.knime.database.api.agent.session.DBSession;
import org.knime.database.api.agent.session.DBSessionID;
import org.knime.database.node.testing.framework.NodeModelTest;
import org.knime.database.port.DBSessionPortObject;

@SuppressWarnings({"javadoc"})
public class DBConnectorNodeModelTest extends NodeModelTest<DBConnectorNodeModel> {

    @Rule
    public TemporaryFolder m_nodeInternDir = new TemporaryFolder();

    @Override
    protected NodeFactory<DBConnectorNodeModel> createNodeFactory() {
        return new DBConnectorNodeFactory();
    }

    @Test
    public void canCreateNode() throws Throwable {
        // when
        final PortObjectSpec[] configuredPrtSpecs = createNodeNoInputPorts();

        // then
        assertThat(configuredPrtSpecs, arrayWithSize(1));
        assertThat(configuredPrtSpecs[0], nullValue());
    }

    @Test(expected = InvalidSettingsException.class)
    public void shouldThrowExeption_whenExecuteNodeBeforeConfig() throws Throwable {
        // given
        createNodeNoInputPorts();

        // when
        executeNode(new PortObject[0]);
    }

    @Test
    public void canConfigureNode() throws Throwable {
        // given
        createNodeNoInputPorts();
        final NodeSettings settings = new NodeSettings("node_settings");
        openConfigureDialog(settings);

        // when
        updateDialogSettings(settings);
        final PortObjectSpec[] actualPortSpec = closeConfiureDialog(settings, new PortObjectSpec[0]);

        // then
        assertThat(actualPortSpec, arrayWithSize(1));
        assertThat(actualPortSpec[0], nullValue());
    }

    private void updateDialogSettings(final NodeSettingsWO settings) {
        final DBSessionSettings sessionSettings = new DBSessionSettings();
        sessionSettings.setDBTypeName(DBType.H2.getName());
        sessionSettings.setDBDialectName(DBDialect.DEFAULT.getName());
        sessionSettings.setDriverName("H2 driver");
        sessionSettings.setDBUrl("jdbc:h2:mem:test");
        sessionSettings.setAdvancedProperties(KNIMEDBProperties.DEFAULT_PROPERTIES.asMap());
        sessionSettings.saveSettingsTo(settings);

        applyAuthentication(settings);
    }

    @Test
    public void canExecuteNode() throws Throwable {
        // given
        canConfigureNode();

        // when
        final PortObject[] actualPorts = executeNode(new PortObject[0]);

        // then
        assertThat(actualPorts, arrayWithSize(1));
        final DBSessionPortObject dbPortObject = (DBSessionPortObject)actualPorts[0];
        final DBSessionID sessionID = dbPortObject.getSessionID();
        assertDBSessionExists(sessionID);
    }

    @Test
    public void canRestoreNode() throws Throwable {
        // given
        canConfigureNode();
        final PortObject[] ports = executeNode(new PortObject[0]);
        final DBSessionID sessionID = ((DBSessionPortObject)ports[0]).getSessionID();
        assertDBSessionExists(sessionID);

        saveNodeInternals(m_nodeInternDir.getRoot());
        restartKNIME();
        assertDBSessionIsNotPresent(sessionID);

        // when
        loadNodeInternals(m_nodeInternDir.getRoot());

        // then
        assertDBSessionExists(sessionID);
    }

    @Test
    public void canResetNode() throws Throwable {
        // given
        canConfigureNode();
        final PortObject[] ports = executeNode(new PortObject[0]);
        final DBSessionID sessionID = ((DBSessionPortObject)ports[0]).getSessionID();
        assertDBSessionExists(sessionID);

        // when
        resetNode(new PortObjectSpec[0]);

        // then
        assertDBSessionIsNotPresent(sessionID);
    }

    @Test
    public void canDeleteNode() throws Throwable {
        // given
        canConfigureNode();
        final PortObject[] ports = executeNode(new PortObject[0]);
        final DBSessionID sessionID = ((DBSessionPortObject)ports[0]).getSessionID();
        assertDBSessionExists(sessionID);

        // when
        deleteNode();

        // then
        assertDBSessionIsNotPresent(sessionID);
    }

    private void assertDBSessionIsNotPresent(final DBSessionID sessionID) {
        final Optional<DBSession> session = DBSessionCache.getInstance().get(sessionID);
        assertThat(session, equalTo(Optional.empty()));
    }

    private void assertDBSessionExists(final DBSessionID sessionID) {
        final DBSession session = DBSessionCache.getInstance().get(sessionID).get();
        assertThat(session.getID(), equalTo(sessionID));
    }

    private void applyAuthentication(final NodeSettingsWO settings) {
        final SettingsModelAuthentication authentication =
            new SettingsModelAuthentication(DBConnectorNodeModel.CONFIG_AUTHENTICATION, AuthenticationType.USER_PWD);
        authentication.setValues(SettingsModelAuthentication.AuthenticationType.USER_PWD, null, "user", "password");
        authentication.saveSettingsTo(settings);
    }

}
