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

package org.knime.database.node.connector.h2;

import static org.hamcrest.Matchers.arrayWithSize;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.Assert.assertThat;
import static org.knime.database.node.testing.framework.helper.SessionHelper.assertSessionIsNotPresent;
import static org.knime.database.node.testing.framework.helper.SessionHelper.assertSessionIsPresent;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.extension.h2.node.connector.H2DBConnectorNodeFactory;
import org.knime.database.extension.h2.node.connector.H2DBConnectorNodeModel;
import org.knime.database.extension.h2.node.connector.H2DBConnectorSettings;
import org.knime.database.node.connector.DBLocationType;
import org.knime.database.node.testing.framework.NodeModelTest;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.session.DBSessionID;

import java.nio.file.Paths;

@SuppressWarnings("javadoc")
public class H2DBConnectorNodeModelTest extends NodeModelTest<H2DBConnectorNodeModel> {

    @Rule
    public TemporaryFolder m_nodeInternalsFolder = new TemporaryFolder();

    @Override
    protected NodeFactory<H2DBConnectorNodeModel> createNodeFactory() {
        return new H2DBConnectorNodeFactory();
    }

    @Test
    public void canCreateNode() throws Throwable {
        // when
        final PortObjectSpec[] configuredPortObjectsSpec = createNodeWithoutInputPorts();

        // then
        assertThat(configuredPortObjectsSpec, arrayWithSize(1));
        assertThat(configuredPortObjectsSpec[0], nullValue());
    }

    @Test
    public void canConfigureNode_withoutDialogSettings() throws Throwable {
        // given
        createNodeWithoutInputPorts();
        final NodeSettings settings = new NodeSettings("node_settings");
        openConfigureDialog(settings);

        // By default the H2 Connector must be in the in-memory mode and ready for execution.

        // when & then
        canConfigureNode(settings);
    }

    @Test
    public void canExecuteNode_withoutDialogSettings() throws Throwable {
        // given
        canConfigureNode_withoutDialogSettings();

        // when & then
        canExecuteNode();
    }

    @Test
    public void canConfigureNode_withInMemoryMode() throws Throwable {
        // given
        createNodeWithoutInputPorts();
        final NodeSettings settings = new NodeSettings("node_settings");
        openConfigureDialog(settings);

        final H2DBConnectorSettings connectorSettings = new H2DBConnectorSettings(null);
        connectorSettings.setLocation(DBLocationType.IN_MEMORY);
        connectorSettings.setInMemoryDatabase("my_test");
        connectorSettings.saveSettingsTo(settings);

        // when & then
        canConfigureNode(settings);
    }

    @Test
    public void canExecuteNode_withInMemoryMode() throws Throwable {
        // given
        canConfigureNode_withInMemoryMode();

        // when & then
        canExecuteNode();
    }

    @Test
    public void canConfigureNode_withPathMode() throws Throwable {
        // given
        createNodeWithoutInputPorts();
        final NodeSettings settings = new NodeSettings("node_settings");
        openConfigureDialog(settings);

        final H2DBConnectorSettings connectorSettings = new H2DBConnectorSettings(null);
        connectorSettings.setLocation(DBLocationType.FILE);
        final String path = Paths.get("target", "h2-database").toAbsolutePath().toString();
        connectorSettings.setPath(path);
        connectorSettings.saveSettingsTo(settings);

        // when & then
        canConfigureNode(settings);
    }

    @Test
    public void canExecuteNode_withPathMode() throws Throwable {
        // given
        canConfigureNode_withPathMode();

        // when & then
        canExecuteNode();
    }

    @Test
    public void canConfigureNode_withExternalFilePath() throws Throwable {
        // given
        createNodeWithoutInputPorts();
        final NodeSettings settings = new NodeSettings("node_settings");
        openConfigureDialog(settings);

        final String path = Paths.get("target", "h2-database").toAbsolutePath().toString();
        final H2DBConnectorSettings connectorSettings = new H2DBConnectorSettings(path);
        connectorSettings.saveSettingsTo(settings);

        // when & then
        canConfigureNode(settings);
    }

    @Test
    public void canExecuteNode_withExternalFilePath() throws Throwable {
        // given
        canConfigureNode_withExternalFilePath();

        // when & then
        canExecuteNode();
    }

    @Test
    public void canRestoreNode() throws Throwable {
        // given
        canConfigureNode_withoutDialogSettings();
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
        canConfigureNode_withoutDialogSettings();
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
        canConfigureNode_withoutDialogSettings();
        final PortObject[] ports = executeNode(new PortObject[0]);
        final DBSessionID sessionID = ((DBSessionPortObject)ports[0]).getSessionID();
        assertSessionIsPresent(sessionID);

        // when
        deleteNode();

        // then
        assertSessionIsNotPresent(sessionID);
    }

    private void canConfigureNode(final NodeSettings settings) throws Throwable {
        // when
        final PortObjectSpec[] actualPortSpec = closeConfigureDialog(settings, new PortObjectSpec[0]);

        // then
        assertThat(actualPortSpec, arrayWithSize(1));
        assertThat(actualPortSpec[0], nullValue());
    }

    private void canExecuteNode() throws Throwable {
        // when
        final PortObject[] actualPorts = executeNode(new PortObject[0]);

        // then
        assertThat(actualPorts, arrayWithSize(1));
        final DBSessionPortObject dbPortObject = (DBSessionPortObject)actualPorts[0];
        final DBSessionID sessionID = dbPortObject.getSessionID();
        assertSessionIsPresent(sessionID);
    }

}
