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

package org.knime.database.node.connector.mysql;

import static org.hamcrest.Matchers.arrayWithSize;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.Assert.assertThat;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.extension.mysql.node.connector.MySQLConnectorNodeFactory;
import org.knime.database.extension.mysql.node.connector.MySQLConnectorNodeModel;
import org.knime.database.extension.mysql.node.connector.MySQLConnectorSettings;
import org.knime.database.node.testing.framework.NodeModelTest;

@SuppressWarnings("javadoc")
public class MySQLConnectorNodeModelTest extends NodeModelTest<MySQLConnectorNodeModel> {

    @Rule
    public ExpectedException m_thrown = ExpectedException.none();

    @Override
    protected NodeFactory<MySQLConnectorNodeModel> createNodeFactory() {
        return new MySQLConnectorNodeFactory();
    }

    @Test
    public void canCreateNode_andThrowException() throws Throwable {
        // expect
        m_thrown.expect(InvalidSettingsException.class);
        m_thrown.expectMessage("Database name is not defined.");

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
        final MySQLConnectorSettings connectorSettings = new MySQLConnectorSettings();

        connectorSettings.setDatabaseName("testdb");

        connectorSettings.saveSettingsTo(settings);
    }

}
