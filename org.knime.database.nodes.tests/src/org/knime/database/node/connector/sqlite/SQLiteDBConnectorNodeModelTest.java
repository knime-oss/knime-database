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

package org.knime.database.node.connector.sqlite;

import static org.hamcrest.Matchers.arrayWithSize;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.Assert.assertThat;
import static org.knime.database.node.testing.framework.helper.SessionHelper.assertSessionIsNotPresent;
import static org.knime.database.node.testing.framework.helper.SessionHelper.assertSessionIsPresent;

import java.nio.file.Paths;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.extension.sqlite.node.connector.SQLiteDBConnectorNodeFactory;
import org.knime.database.extension.sqlite.node.connector.SQLiteDBConnectorNodeModel;
import org.knime.database.extension.sqlite.node.connector.SQLiteDBConnectorSettings;
import org.knime.database.node.connector.DBLocationType;
import org.knime.database.node.testing.framework.NodeModelTest;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.session.DBSessionID;

@SuppressWarnings("javadoc")
public class SQLiteDBConnectorNodeModelTest extends NodeModelTest<SQLiteDBConnectorNodeModel> {

    @Rule
    public TemporaryFolder m_nodeInternalsFolder = new TemporaryFolder();

    @Override
    protected NodeFactory<SQLiteDBConnectorNodeModel> createNodeFactory() {
        return new SQLiteDBConnectorNodeFactory();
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

        // By default the SQLite Connector must be in the in-memory mode and ready for execution.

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

        final SQLiteDBConnectorSettings connectorSettings = new SQLiteDBConnectorSettings(null);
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

        final SQLiteDBConnectorSettings connectorSettings = new SQLiteDBConnectorSettings(null);
        connectorSettings.setLocation(DBLocationType.FILE);
        final String path = Paths.get("target", "sqlite-database.sqlite").toAbsolutePath().toString();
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

        final String path = Paths.get("target", "sqlite-database.sqlite").toAbsolutePath().toString();
        final SQLiteDBConnectorSettings connectorSettings = new SQLiteDBConnectorSettings(path);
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
    public void sessionNotRestored() throws Throwable {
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
        assertSessionIsNotPresent(sessionID);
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
