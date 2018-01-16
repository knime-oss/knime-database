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

package org.knime.database.agent.oracle;

import org.knime.core.util.Version;
import org.knime.database.agent.session.DefaultDBSessionProvider;
import org.knime.database.aggregation.DefaultDBAggregationFunctionRegistry;
import org.knime.database.aggregation.function.AvgDistinctDBAggregationFunction;
import org.knime.database.aggregation.function.CorrDBAggregationFunction;
import org.knime.database.aggregation.function.CountDistinctDBAggregationFunction;
import org.knime.database.aggregation.function.CovarPopDBAggregationFunction;
import org.knime.database.aggregation.function.CovarSampDBAggregationFunction;
import org.knime.database.aggregation.function.MaxDBAggregationFunction;
import org.knime.database.aggregation.function.MinDBAggregationFunction;
import org.knime.database.aggregation.function.RegrAvgXDBAggregationFunction;
import org.knime.database.aggregation.function.RegrAvgYDBAggregationFunction;
import org.knime.database.aggregation.function.RegrCountDBAggregationFunction;
import org.knime.database.aggregation.function.RegrInterceptDBAggregationFunction;
import org.knime.database.aggregation.function.RegrR2DBAggregationFunction;
import org.knime.database.aggregation.function.RegrSXXDBAggregationFunction;
import org.knime.database.aggregation.function.RegrSXYDBAggregationFunction;
import org.knime.database.aggregation.function.RegrSYYDBAggregationFunction;
import org.knime.database.aggregation.function.RegrSlopeDBAggregationFunction;
import org.knime.database.aggregation.function.StdDevPopDBAggregationFunction;
import org.knime.database.aggregation.function.StdDevSampDBAggregationFunction;
import org.knime.database.aggregation.function.SumDistinctDBAggregationFunction;
import org.knime.database.aggregation.function.VarPopDBAggregationFunction;
import org.knime.database.aggregation.function.VarSampDBAggregationFunction;
import org.knime.database.aggregation.function.oracle.ApproxCountDistinctDBAggregationFunction;
import org.knime.database.aggregation.function.oracle.CorrKDBAggregationFunction;
import org.knime.database.aggregation.function.oracle.CorrSDBAggregationFunction;
import org.knime.database.aggregation.function.oracle.MedianDBAggregationFunction;
import org.knime.database.aggregation.function.oracle.StatsBinomialTestDBAggregationFunction;
import org.knime.database.aggregation.function.oracle.StatsCrosstabDBAggregationFunction;
import org.knime.database.aggregation.function.oracle.StatsFTestDBAggregationFunction;
import org.knime.database.aggregation.function.oracle.StatsKsTestDBAggregationFunction;
import org.knime.database.aggregation.function.oracle.StatsModeDBAggregationFunction;
import org.knime.database.aggregation.function.oracle.StatsMwTestDBAggregationFunction;
import org.knime.database.aggregation.function.oracle.StatsOneWayAnovaDBAggregationFunction;
import org.knime.database.aggregation.function.oracle.StatsTTestIndepDBAggregationFunction;
import org.knime.database.aggregation.function.oracle.StatsTTestIndepUDBAggregationFunction;
import org.knime.database.aggregation.function.oracle.StatsTTestOneDBAggregationFunction;
import org.knime.database.aggregation.function.oracle.StatsTTestPairedDBAggregationFunction;
import org.knime.database.aggregation.function.oracle.StatsWsrTestDBAggregationFunction;
import org.knime.database.aggregation.function.oracle.VarianceDBAggregationFunction;
import org.knime.database.aggregation.function.sqlserver.StdDevDBAggregationFunction;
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
import org.knime.database.statement.pivot.CasePivotStatementGenerator;
import org.knime.database.types.registry.DBTypeConverterRegistry;
import org.knime.database.types.registry.DefaultDBTypeConverterRegistry;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
public class OracleDBSessionProviderFactory implements DBSessionProviderFactory {

    /**
     * {@inheritDoc}
     */
    @Override
    public DBType getDBType() {
        return DBType.ORACLE;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Version getSupportedDBVersion() {
        return new Version(12, 1, 0);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBSessionProvider createSessionProvider(final DBSessionParameters sessionParameters) {
        final DefaultDBSessionProvider.Builder builder =
            DefaultDBSessionProvider.builder(getDBType(), getSupportedDBVersion(), sessionParameters);

        final DBStatementManipulator statementManipulator =
            new OracleStatementManipulator(sessionParameters.getKnimedbProperties());
        final PivotStatementGenerator pivotStatementGenerator = new CasePivotStatementGenerator();
        final DBStatementGenerator statementGenerator =
            new OracleStatementGenerator(statementManipulator, pivotStatementGenerator);
        final DBTypeConverterRegistry typeConverterRegistry = new DefaultDBTypeConverterRegistry();
        final DBMetaDataReader dbMetaDataReader = new DefaultDBMetaDataReader(sessionParameters.getConnectionProvider(),
            statementManipulator, typeConverterRegistry);
        final DBMetadataProvider dbMetadataProvider =
            new DefaultDBMetadataProvider(executionMonitor -> new OracleDBMetadata(dbMetaDataReader, executionMonitor));

        final DBAggregationFunctionRegistry functionRegistry = new DefaultDBAggregationFunctionRegistry(
            statementManipulator, new AvgDistinctDBAggregationFunction.Factory(),
            new CorrDBAggregationFunction.Factory(), new CorrSDBAggregationFunction.Factory(),
            new CorrKDBAggregationFunction.Factory(), new CountDistinctDBAggregationFunction.Factory(),
            new CovarPopDBAggregationFunction.Factory(), new CovarSampDBAggregationFunction.Factory(),
            new MinDBAggregationFunction.Factory(), new MaxDBAggregationFunction.Factory(),
            new MedianDBAggregationFunction.Factory(), new RegrSlopeDBAggregationFunction.Factory(),
            new RegrInterceptDBAggregationFunction.Factory(), new RegrCountDBAggregationFunction.Factory(),
            new RegrR2DBAggregationFunction.Factory(), new RegrAvgXDBAggregationFunction.Factory(),
            new RegrAvgYDBAggregationFunction.Factory(), new RegrSXXDBAggregationFunction.Factory(),
            new RegrSYYDBAggregationFunction.Factory(), new RegrSXYDBAggregationFunction.Factory(),
            new StdDevDBAggregationFunction.Factory(), new StdDevPopDBAggregationFunction.Factory(),
            new StdDevSampDBAggregationFunction.Factory(), new SumDistinctDBAggregationFunction.Factory(),
            new VarPopDBAggregationFunction.Factory(), new VarSampDBAggregationFunction.Factory(),
            new StatsModeDBAggregationFunction.Factory(), new StatsCrosstabDBAggregationFunction.Factory(),
            new StatsKsTestDBAggregationFunction.Factory(), new StatsWsrTestDBAggregationFunction.Factory(),
            new StatsOneWayAnovaDBAggregationFunction.Factory(), new StatsBinomialTestDBAggregationFunction.Factory(),
            new StatsFTestDBAggregationFunction.Factory(), new StatsMwTestDBAggregationFunction.Factory(),
            new StatsTTestPairedDBAggregationFunction.Factory(), new StatsTTestIndepDBAggregationFunction.Factory(),
            new StatsTTestIndepUDBAggregationFunction.Factory(), new StatsTTestOneDBAggregationFunction.Factory(),
            new ApproxCountDistinctDBAggregationFunction.Factory(), new VarianceDBAggregationFunction.Factory());

        return builder.withDbStatementManipulator(statementManipulator).withDbStatementGenerator(statementGenerator)
            .withTypeConverterRegistry(typeConverterRegistry).withDbMetaDataReader(dbMetaDataReader)
            .withDbMetadataProvider(dbMetadataProvider).withDbAggregationFunctionRegistry(functionRegistry).build();
    }

}
