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

import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettingsWO;
import org.knime.database.extension.h2.node.connector.H2ConnectorNodeFactory;
import org.knime.database.extension.h2.node.connector.H2ConnectorNodeModel;

@SuppressWarnings("javadoc")
public class H2DefaultConnectorNodeModelTest extends H2ConnectorNodeModelTest {

    @Override
    protected NodeFactory<H2ConnectorNodeModel> createNodeFactory() {
        return new H2ConnectorNodeFactory();
    }

    @Override
    protected void updateDialogSettings(final NodeSettingsWO settings) {
        // H2 Connector node should be in the in-memory mode and ready for execution by default. 
    }

}
