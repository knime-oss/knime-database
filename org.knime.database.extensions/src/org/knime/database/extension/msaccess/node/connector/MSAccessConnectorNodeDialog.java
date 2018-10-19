/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME.com, Zurich, Switzerland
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
package org.knime.database.extension.msaccess.node.connector;

import org.knime.database.extension.msaccess.MSAccess;
import org.knime.database.node.connector.ConfigurationPanel;
import org.knime.database.node.connector.DBConnectorUIHelper;
import org.knime.database.node.connector.domain.DBTypeUI;
import org.knime.database.node.connector.file.DatabaseFileLocationPanel;
import org.knime.database.node.connector.file.FileDBConnectorNodeDialog;

/**
 * A node dialog for the <em>MS Access connector node</em>.
 *
 * @author Gal Rubinstein
 */
public class MSAccessConnectorNodeDialog extends FileDBConnectorNodeDialog<MSAccessConnectorSettings> {

    private static final DBTypeUI DB_TYPE = new DBTypeUI(MSAccess.DB_TYPE);

    private static final String HISTORY_PREFIX = "msaccess_connector_node_";

    /**
     * Constructs a {@link MSAccessConnectorNodeDialog}.
     */
    public MSAccessConnectorNodeDialog() {
        super(new MSAccessConnectorSettings(null),
            new ConfigurationPanel<>(" Configuration ", () -> new DBTypeUI[]{DB_TYPE},
                DBConnectorUIHelper::getNonDefaultDBDialects, DBConnectorUIHelper::getDBDrivers),
            new DatabaseFileLocationPanel<>(HISTORY_PREFIX, false, ".accdb", ".mdb"));
    }
}
