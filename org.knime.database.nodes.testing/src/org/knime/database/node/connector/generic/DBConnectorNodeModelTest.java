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
import static org.hamcrest.Matchers.nullValue;
import static org.junit.Assert.assertThat;
import static org.knime.database.node.TestConstants.TEST_DB_TYPE;
import static org.knime.database.node.TestConstants.TEST_DIALECT;
import static org.knime.database.node.TestConstants.TEST_DRIVER;
import static org.knime.database.node.TestConstants.TEST_JDBC_URL;
import static org.knime.database.node.testing.framework.helper.SessionHelper.assertSessionIsNotPresent;
import static org.knime.database.node.testing.framework.helper.SessionHelper.assertSessionIsPresent;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.junit.rules.TemporaryFolder;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.node.testing.framework.NodeModelTest;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.session.DBSessionID;

@SuppressWarnings("javadoc")
public class DBConnectorNodeModelTest extends NodeModelTest<DBConnectorNodeModel> {

    @Rule
    public TemporaryFolder m_nodeInternalsFolder = new TemporaryFolder();

    @Rule
    public ExpectedException m_thrown = ExpectedException.none();

    @Override
    protected NodeFactory<DBConnectorNodeModel> createNodeFactory() {
        return new DBConnectorNodeFactory();
    }

    @Test
    public void canCreateNode_andThrowException() throws Throwable {
        // expect
        m_thrown.expect(InvalidSettingsException.class);
        m_thrown.expectMessage("Please select a database type.");

        // when
        final PortObjectSpec[] configuredPortObjectsSpec = createNodeWithoutInputPorts();

        // then
        assertThat(configuredPortObjectsSpec, arrayWithSize(1));
        assertThat(configuredPortObjectsSpec[0], nullValue());
    }

    @Test
    public void canConfigureNode() throws Throwable {
        // given
        try {
            createNodeWithoutInputPorts();
        } catch (InvalidSettingsException e) {
            // ignore: handle exception
        }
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
        final DBConnectorSettings connectorSettings = new DBConnectorSettings();
        connectorSettings.setDBType(TEST_DB_TYPE);
        connectorSettings.setDialect(TEST_DIALECT);
        connectorSettings.setDriver(TEST_DRIVER);
        connectorSettings.setDBUrl(TEST_JDBC_URL);
        connectorSettings.saveSettingsTo(settings);

        final SettingsModelAuthentication authentication = connectorSettings.getAuthenticationModel();
        authentication.setValues(SettingsModelAuthentication.AuthenticationType.USER_PWD, null, "user", "password");
        authentication.saveSettingsTo(settings);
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
        assertSessionIsPresent(sessionID);
    }

    @Test
    public void canRestoreNode() throws Throwable {
        // given
        canConfigureNode();
        final PortObject[] ports = executeNode(new PortObject[0]);
        final DBSessionID sessionID = ((DBSessionPortObject)ports[0]).getSessionID();
        assertSessionIsPresent(sessionID);

        saveNodeInternals(m_nodeInternalsFolder.getRoot());
        restartKNIME();
        assertSessionIsNotPresent(sessionID);

        // when
        loadNodeInternals(m_nodeInternalsFolder.getRoot());

        // then
        assertSessionIsPresent(sessionID);
    }

    @Test
    public void canResetNode() throws Throwable {
        // given
        canConfigureNode();
        final PortObject[] ports = executeNode(new PortObject[0]);
        final DBSessionID sessionID = ((DBSessionPortObject)ports[0]).getSessionID();
        assertSessionIsPresent(sessionID);

        // when
        resetNode(new PortObjectSpec[0]);

        // then
        assertSessionIsNotPresent(sessionID);
    }

    @Test
    public void canDeleteNode() throws Throwable {
        // given
        canConfigureNode();
        final PortObject[] ports = executeNode(new PortObject[0]);
        final DBSessionID sessionID = ((DBSessionPortObject)ports[0]).getSessionID();
        assertSessionIsPresent(sessionID);

        // when
        deleteNode();

        // then
        assertSessionIsNotPresent(sessionID);
    }
    
}
