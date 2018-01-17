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

package org.knime.database.agent.sqlite;

import org.knime.core.util.Version;
import org.knime.database.agent.session.DefaultDBSessionProvider;
import org.knime.database.aggregation.DefaultDBAggregationFunctionRegistry;
import org.knime.database.aggregation.function.AvgDistinctDBAggregationFunction;
import org.knime.database.aggregation.function.CountDistinctDBAggregationFunction;
import org.knime.database.aggregation.function.GroupConcatDBAggregationFunction;
import org.knime.database.aggregation.function.MaxDBAggregationFunction;
import org.knime.database.aggregation.function.MinDBAggregationFunction;
import org.knime.database.aggregation.function.SumDistinctDBAggregationFunction;
import org.knime.database.aggregation.function.sqlite.TotalDBAggregationFunction;
import org.knime.database.api.DBType;
import org.knime.database.api.agent.connection.ConnectionProvider;
import org.knime.database.api.agent.session.DBSessionParameters;
import org.knime.database.api.agent.session.DBSessionProvider;
import org.knime.database.api.agent.session.DBSessionProviderFactory;
import org.knime.database.api.aggregation.DBAggregationFunctionRegistry;
import org.knime.database.api.metadata.DBMetaDataReader;
import org.knime.database.api.metadata.DBMetadataProvider;
import org.knime.database.api.statement.DBStatementGenerator;
import org.knime.database.api.statement.DBStatementManipulator;
import org.knime.database.api.statement.pivot.PivotStatementGenerator;
import org.knime.database.metadata.DefaultDBMetaDataReader;
import org.knime.database.metadata.DefaultDBMetadataProvider;
import org.knime.database.statement.DefaultDBStatementManipulator;
import org.knime.database.statement.pivot.DefaultPivotStatementGenerator;
import org.knime.database.types.registry.DBTypeConverterRegistry;
import org.knime.database.types.registry.DefaultDBTypeConverterRegistry;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
public class SQLiteSessionProviderFactory implements DBSessionProviderFactory {

    /**
     * {@inheritDoc}
     */
    @Override
    public DBType getDBType() {
        return DBType.SQL_LITE;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Version getSupportedDBVersion() {
        return new Version(3, 8, 0);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBSessionProvider createSessionProvider(final DBSessionParameters sessionParameters) {
        final DefaultDBSessionProvider.Builder builder =
            DefaultDBSessionProvider.builder(getDBType(), getSupportedDBVersion(), sessionParameters);

        final DBStatementManipulator statementManipulator =
            new DefaultDBStatementManipulator(sessionParameters.getKnimedbProperties());
        final PivotStatementGenerator pivotStatementGenerator = new DefaultPivotStatementGenerator();
        final DBStatementGenerator statementGenerator =
            new SQLiteStatementGenerator(statementManipulator, pivotStatementGenerator);
        final DBTypeConverterRegistry typeConverterRegistry = new DefaultDBTypeConverterRegistry();
        final ConnectionProvider connectionProvider = sessionParameters.getConnectionProvider();
        final DBMetaDataReader dbMetaDataReader =
            new DefaultDBMetaDataReader(connectionProvider, statementManipulator, typeConverterRegistry);
        final DBMetadataProvider dbMetadataProvider =
            new DefaultDBMetadataProvider(executionMonitor -> new SQLiteDBMetadata(dbMetaDataReader, executionMonitor));

        final DBAggregationFunctionRegistry functionRegistry = new DefaultDBAggregationFunctionRegistry(
            statementManipulator, new AvgDistinctDBAggregationFunction.Factory(),
            new CountDistinctDBAggregationFunction.Factory(), new GroupConcatDBAggregationFunction.Factory(),
            new MaxDBAggregationFunction.Factory(), new MinDBAggregationFunction.Factory(),
            new SumDistinctDBAggregationFunction.Factory(), new TotalDBAggregationFunction.Factory());

        return builder.withDbStatementManipulator(statementManipulator).withDbStatementGenerator(statementGenerator)
            .withTypeConverterRegistry(typeConverterRegistry).withDbMetaDataReader(dbMetaDataReader)
            .withDbMetadataProvider(dbMetadataProvider).withDbAggregationFunctionRegistry(functionRegistry).build();
    }

}
