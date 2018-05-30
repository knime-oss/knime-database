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

package org.knime.database.node.connector;

import static org.hamcrest.Matchers.arrayWithSize;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.Assert.assertThat;

import java.util.Optional;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.node.testing.framework.NodeModelTest;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.session.DBSession;
import org.knime.database.session.DBSessionID;
import org.knime.database.session.impl.DBSessionCache;

@SuppressWarnings("javadoc")
public abstract class AbstractConnectorNodeModelTest<M extends AbstractDBConnectorNodeModel<?>>
    extends NodeModelTest<M> {

    @Rule
    public TemporaryFolder m_nodeInternalsFolder = new TemporaryFolder();

    @Test
    public void canCreateNode() throws Throwable {
        // when
        final PortObjectSpec[] configuredPortObjectsSpec = createNodeWithoutInputPorts();

        // then
        assertThat(configuredPortObjectsSpec, arrayWithSize(1));
        assertThat(configuredPortObjectsSpec[0], notNullValue());
    }

    @Test
    public void canConfigureNode() throws Throwable {
        // given
        createNodeWithoutInputPorts();
        final NodeSettings settings = new NodeSettings("node_settings");
        openConfigureDialog(settings);

        // when
        updateDialogSettings(settings);
        final PortObjectSpec[] actualPortSpec = closeConfiureDialog(settings, new PortObjectSpec[0]);

        // then
        assertThat(actualPortSpec, arrayWithSize(1));
        assertThat(actualPortSpec[0], notNullValue());
    }

    protected abstract void updateDialogSettings(NodeSettingsWO settings);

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

    private void assertSessionIsNotPresent(final DBSessionID sessionID) {
        final Optional<DBSession> session = DBSessionCache.getInstance().get(sessionID);
        assertThat(session, equalTo(Optional.empty()));
    }

    private void assertSessionIsPresent(final DBSessionID sessionID) {
        final DBSession session = DBSessionCache.getInstance().get(sessionID).get();
        assertThat(session.getID(), equalTo(sessionID));
    }

}
