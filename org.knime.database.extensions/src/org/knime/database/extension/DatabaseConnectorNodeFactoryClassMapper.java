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

package org.knime.database.extension;

import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeFactoryClassMapper;
import org.knime.core.node.NodeModel;
import org.knime.database.extension.h2.node.connector.H2DBConnectorNodeFactory;
import org.knime.database.extension.mssql.node.connector.MSSQLDBConnectorNodeFactory;
import org.knime.database.extension.mysql.node.connector.MySQLDBConnectorNodeFactory;
import org.knime.database.extension.postgres.node.connector.PostgreSQLDBConnectorNodeFactory;
import org.knime.database.extension.sqlite.node.connector.SQLiteDBConnectorNodeFactory;

/**
 * Implementation of {@link NodeFactoryClassMapper} for database connector nodes.
 *
 * @author Mor Kalla
 */
public class DatabaseConnectorNodeFactoryClassMapper extends NodeFactoryClassMapper {

    private static final String NODE_PACKAGE_CONNECTOR_BASE = "org.knime.database.extension.";

    @Override
    public NodeFactory<? extends NodeModel> mapFactoryClassName(final String factoryClassName) {

        NodeFactory<? extends NodeModel> factory = null;
        switch (factoryClassName) {
            case NODE_PACKAGE_CONNECTOR_BASE + "h2.node.connector.H2ConnectorNodeFactory":
                factory = new H2DBConnectorNodeFactory();
                break;
            case NODE_PACKAGE_CONNECTOR_BASE + "sqlite.node.connector.SQLiteConnectorNodeFactory":
                factory = new SQLiteDBConnectorNodeFactory();
                break;
            case NODE_PACKAGE_CONNECTOR_BASE + "mysql.node.connector.MySQLConnectorNodeFactory":
                factory = new MySQLDBConnectorNodeFactory();
                break;
            case NODE_PACKAGE_CONNECTOR_BASE + "mssql.node.connector.MSSQLServerConnectorNodeFactory":
                factory = new MSSQLDBConnectorNodeFactory();
                break;
            case NODE_PACKAGE_CONNECTOR_BASE + "postgres.node.connector.PostgreSQLConnectorNodeFactory":
                factory = new PostgreSQLDBConnectorNodeFactory();
                break;
        }
        return factory;
    }

}
