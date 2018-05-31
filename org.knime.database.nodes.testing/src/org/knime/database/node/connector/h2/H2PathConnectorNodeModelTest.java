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

import static org.knime.database.node.TestConstants.TEST_DIALECT;
import static org.knime.database.node.TestConstants.TEST_DRIVER;

import java.nio.file.Paths;

import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettingsWO;
import org.knime.database.extension.h2.node.connector.H2ConnectorNodeFactory;
import org.knime.database.extension.h2.node.connector.H2ConnectorNodeModel;
import org.knime.database.extension.h2.node.connector.H2ConnectorSettings;
import org.knime.database.node.connector.AbstractConnectorNodeModelTest;
import org.knime.database.node.connector.DBLocationType;

@SuppressWarnings("javadoc")
public class H2PathConnectorNodeModelTest extends AbstractConnectorNodeModelTest<H2ConnectorNodeModel> {

    @Override
    protected NodeFactory<H2ConnectorNodeModel> createNodeFactory() {
        return new H2ConnectorNodeFactory();
    }

    @Override
    protected void updateDialogSettings(final NodeSettingsWO settings) {
        final H2ConnectorSettings connectorSettings = new H2ConnectorSettings(null);
        connectorSettings.setDialect(TEST_DIALECT);
        connectorSettings.setDriver(TEST_DRIVER);

        connectorSettings.setLocation(DBLocationType.FILE);
        connectorSettings.setPath(Paths.get("target", "h2-database").toAbsolutePath().toString());

        connectorSettings.saveSettingsTo(settings);
    }

}
