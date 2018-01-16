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

package org.knime.database.agent.mysql;

import org.knime.core.util.Version;
import org.knime.database.agent.session.DefaultDBSessionProvider;
import org.knime.database.aggregation.DefaultDBAggregationFunctionRegistry;
import org.knime.database.aggregation.function.AvgDistinctDBAggregationFunction;
import org.knime.database.aggregation.function.BitAndDBAggregationFunction;
import org.knime.database.aggregation.function.BitOrDBAggregationFunction;
import org.knime.database.aggregation.function.BitXOrDBAggregationFunction;
import org.knime.database.aggregation.function.CountDistinctDBAggregationFunction;
import org.knime.database.aggregation.function.GroupConcatDBAggregationFunction;
import org.knime.database.aggregation.function.MaxDBAggregationFunction;
import org.knime.database.aggregation.function.MinDBAggregationFunction;
import org.knime.database.aggregation.function.StdDevPopDBAggregationFunction;
import org.knime.database.aggregation.function.StdDevSampDBAggregationFunction;
import org.knime.database.aggregation.function.SumDistinctDBAggregationFunction;
import org.knime.database.aggregation.function.VarPopDBAggregationFunction;
import org.knime.database.aggregation.function.VarSampDBAggregationFunction;
import org.knime.database.api.DBType;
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
import org.knime.database.statement.DefaultDBStatementGenerator;
import org.knime.database.statement.DefaultDBStatementManipulator;
import org.knime.database.statement.pivot.CasePivotStatementGenerator;
import org.knime.database.types.registry.DBTypeConverterRegistry;
import org.knime.database.types.registry.DefaultDBTypeConverterRegistry;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
public class MySQLSessionProviderFactory implements DBSessionProviderFactory {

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
    public DBSessionProvider createSessionProvider(final DBSessionParameters sessionParameters) {
        final DefaultDBSessionProvider.Builder builder =
            DefaultDBSessionProvider.builder(getDBType(), getSupportedDBVersion(), sessionParameters);

        final DBStatementManipulator statementManipulator =
            new DefaultDBStatementManipulator(sessionParameters.getKnimedbProperties());
        final DBTypeConverterRegistry typeConverterRegistry = new DefaultDBTypeConverterRegistry();
        final DBMetaDataReader dbMetaDataReader = new DefaultDBMetaDataReader(sessionParameters.getConnectionProvider(),
            statementManipulator, typeConverterRegistry);
        final DBMetadataProvider dbMetadataProvider =
            new DefaultDBMetadataProvider(executionMonitor -> new MySQLDBMetadata(dbMetaDataReader, executionMonitor));

        final PivotStatementGenerator pivotStatementGenerator = new CasePivotStatementGenerator();
        final DBStatementGenerator statementGenerator =
            new DefaultDBStatementGenerator(statementManipulator, pivotStatementGenerator);

        final DBAggregationFunctionRegistry functionRegistry = new DefaultDBAggregationFunctionRegistry(
            statementManipulator, new AvgDistinctDBAggregationFunction.Factory(),
            new BitAndDBAggregationFunction.Factory(), new BitOrDBAggregationFunction.Factory(),
            new BitXOrDBAggregationFunction.Factory(), new CountDistinctDBAggregationFunction.Factory(),
            new GroupConcatDBAggregationFunction.Factory(), new MaxDBAggregationFunction.Factory(),
            new MinDBAggregationFunction.Factory(), new StdDevPopDBAggregationFunction.Factory(),
            new StdDevSampDBAggregationFunction.Factory(), new SumDistinctDBAggregationFunction.Factory(),
            new VarPopDBAggregationFunction.Factory(), new VarSampDBAggregationFunction.Factory());

        return builder.withDbStatementManipulator(statementManipulator).withTypeConverterRegistry(typeConverterRegistry)
            .withDbAggregationFunctionRegistry(functionRegistry).withDbMetadataProvider(dbMetadataProvider)
            .withDbStatementGenerator(statementGenerator).build();
    }

}
