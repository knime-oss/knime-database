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

import org.knime.core.util.Version;
import org.knime.database.DBType;
import org.knime.database.agent.DBAgent;
import org.knime.database.agent.DBAgentFactory;
import org.knime.database.agent.DBAgentParameters;
import org.knime.database.agent.impl.DefaultDBAgent;
import org.knime.database.agent.metadata.DBMetaDataReader;
import org.knime.database.agent.metadata.DBMetadataProvider;
import org.knime.database.agent.metadata.impl.DefaultDBMetaDataReader;
import org.knime.database.agent.metadata.impl.DefaultDBMetadataProvider;
import org.knime.database.datatype.converter.registry.DBTypeConverterRegistry;
import org.knime.database.datatype.converter.registry.impl.DefaultDBTypeConverterRegistry;
import org.knime.database.dialect.DBStatementGenerator;
import org.knime.database.dialect.DBStatementManipulator;
import org.knime.database.dialect.impl.DefaultDBStatementGenerator;
import org.knime.database.dialect.impl.DefaultDBStatementManipulator;
import org.knime.database.dialect.impl.pivot.CasePivotStatementGenerator;
import org.knime.database.dialect.pivot.PivotStatementGenerator;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
public class MySQLAgentFactory implements DBAgentFactory {

    /**
     * {@inheritDoc}
     */
    @Override
    public DBType getDBType() {
        return DBType.MY_SQL;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Version getSupportedDBVersion() {
        return new Version(5, 1, 0);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBAgent createAgent(final DBAgentParameters agentParameters) {
        final DefaultDBAgent.Builder builder =
            DefaultDBAgent.builder(getDBType(), getSupportedDBVersion(), agentParameters);

        final DBStatementManipulator statementManipulator =
            new DefaultDBStatementManipulator(agentParameters.getKnimedbProperties());
        final DBTypeConverterRegistry typeConverterRegistry = DefaultDBTypeConverterRegistry.getInstance();
        final DBMetaDataReader dbMetaDataReader = new DefaultDBMetaDataReader(agentParameters.getConnectionProvider(),
            statementManipulator, typeConverterRegistry);
        final DBMetadataProvider dbMetadataProvider =
            new DefaultDBMetadataProvider(executionMonitor -> new MySQLDBMetadata(dbMetaDataReader, executionMonitor));

        final PivotStatementGenerator pivotStatementGenerator = new CasePivotStatementGenerator();
        final DBStatementGenerator statementGenerator =
            new DefaultDBStatementGenerator(statementManipulator, pivotStatementGenerator);

        return builder.withDbStatementManipulator(statementManipulator).withTypeConverterRegistry(typeConverterRegistry)
            .withDbMetadataProvider(dbMetadataProvider).withDbStatementGenerator(statementGenerator).build();
    }

}
