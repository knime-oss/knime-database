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

package org.knime.database.extension.mysql;

import org.knime.database.agent.AbstractDBAgentFactory;
import org.knime.database.agent.DBAgentFactory;
import org.knime.database.agent.joiner.DBJoiner;
import org.knime.database.agent.joiner.impl.DBUnionFullJoiner;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.agent.metadata.DBMetadataProvider;
import org.knime.database.agent.metadata.impl.DefaultDBMetadataProvider;

/**
 * {@linkplain DBAgentFactory Agent factory} for the MySQL database.
 *
 * @author Noemi Balassa
 */
public class MySQLAgentFactory extends AbstractDBAgentFactory {

    /**
     * Constructs a {@link MySQLAgentFactory}.
     */
    public MySQLAgentFactory() {
        putCreator(DBMetadataProvider.class, parameters -> {
            final DBMetadataReader reader = parameters.getSession().getAgent(DBMetadataReader.class);
            return new DefaultDBMetadataProvider(executionMonitor -> new MySQLDBMetadata(reader, executionMonitor));
        });
        putCreator(DBJoiner.class, parameters -> new DBUnionFullJoiner(parameters.getSession()));
    }

}
