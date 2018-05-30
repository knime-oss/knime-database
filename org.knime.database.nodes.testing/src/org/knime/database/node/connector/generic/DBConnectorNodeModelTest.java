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

import static org.knime.database.node.TestConstants.TEST_DB_TYPE;
import static org.knime.database.node.TestConstants.TEST_DIALECT;
import static org.knime.database.node.TestConstants.TEST_DRIVER;
import static org.knime.database.node.TestConstants.TEST_JDBC_URL;

import org.junit.Test;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication;
import org.knime.core.node.port.PortObject;
import org.knime.database.node.connector.AbstractConnectorNodeModelTest;

@SuppressWarnings("javadoc")
public class DBConnectorNodeModelTest extends AbstractConnectorNodeModelTest<DBConnectorNodeModel> {

    @Override
    protected NodeFactory<DBConnectorNodeModel> createNodeFactory() {
        return new DBConnectorNodeFactory();
    }

    @Override
    protected void updateDialogSettings(final NodeSettingsWO settings) {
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

    @Test(expected = InvalidSettingsException.class)
    public void shouldThrowException_whenExecuteNodeBeforeConfig() throws Throwable {
        // given
        createNodeWithoutInputPorts();

        // when
        executeNode(new PortObject[0]);
    }

}
