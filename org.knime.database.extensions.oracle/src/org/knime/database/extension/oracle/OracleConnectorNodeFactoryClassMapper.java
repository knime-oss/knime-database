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

package org.knime.database.extension.oracle;

import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeFactoryClassMapper;
import org.knime.core.node.NodeModel;
import org.knime.database.extension.oracle.node.connector.OracleDBConnectorNodeFactory;

/**
 * Implementation of {@link NodeFactoryClassMapper} for oracle connector node.
 *
 * @author Mor Kalla
 */
public class OracleConnectorNodeFactoryClassMapper extends NodeFactoryClassMapper {

    @Override
    public NodeFactory<? extends NodeModel> mapFactoryClassName(final String factoryClassName) {

        return "org.knime.database.extension.oracle.node.connector.OracleConnectorNodeFactory".equals(factoryClassName)
            ? new OracleDBConnectorNodeFactory() : null;
    }

}
