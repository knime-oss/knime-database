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

import org.knime.database.agent.AbstractDBAgentFactory;
import org.knime.database.agent.DBAgentFactory;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.agent.metadata.DBMetadataProvider;
import org.knime.database.agent.metadata.impl.DefaultDBMetadataProvider;

/**
 * {@linkplain DBAgentFactory Agent factory} for the Oracle database.
 *
 * @author Noemi Balassa
 */
public class OracleAgentFactory extends AbstractDBAgentFactory {
    /**
     * Constructs a {@link OracleAgentFactory}.
     */
    public OracleAgentFactory() {
        putCreator(DBMetadataProvider.class, parameters -> {
            final DBMetadataReader reader = parameters.getSession().getAgent(DBMetadataReader.class);
            return new DefaultDBMetadataProvider(executionMonitor -> new OracleDBMetadata(reader, executionMonitor));
        });
    }
}
