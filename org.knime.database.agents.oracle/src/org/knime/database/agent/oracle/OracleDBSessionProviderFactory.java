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
import org.knime.database.DBType;
import org.knime.database.agent.DBAgentParameters;
import org.knime.database.agent.DBAgent;
import org.knime.database.agent.DBAgentFactory;
import org.knime.database.agent.impl.DefaultDBAgent;
import org.knime.database.agent.metadata.DBMetaDataReader;
import org.knime.database.agent.metadata.DBMetadataProvider;
import org.knime.database.agent.metadata.impl.DefaultDBMetaDataReader;
import org.knime.database.agent.metadata.impl.DefaultDBMetadataProvider;
import org.knime.database.api.statement.DBStatementGenerator;
import org.knime.database.api.statement.DBStatementManipulator;
import org.knime.database.api.statement.pivot.PivotStatementGenerator;
import org.knime.database.datatype.converter.registry.DBTypeConverterRegistry;
import org.knime.database.datatype.converter.registry.impl.DefaultDBTypeConverterRegistry;
import org.knime.database.function.aggregation.DBAggregationFunctionRegistry;
import org.knime.database.function.aggregation.impl.DefaultDBAggregationFunctionRegistry;
import org.knime.database.function.aggregation.impl.functions.AvgDistinctDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.CorrDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.CountDistinctDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.CovarPopDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.CovarSampDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.MaxDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.MinDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.RegrAvgXDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.RegrAvgYDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.RegrCountDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.RegrInterceptDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.RegrR2DBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.RegrSXXDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.RegrSXYDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.RegrSYYDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.RegrSlopeDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.StdDevPopDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.StdDevSampDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.SumDistinctDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.VarPopDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.VarSampDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.oracle.ApproxCountDistinctDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.oracle.CorrKDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.oracle.CorrSDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.oracle.MedianDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.oracle.StatsBinomialTestDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.oracle.StatsCrosstabDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.oracle.StatsFTestDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.oracle.StatsKsTestDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.oracle.StatsModeDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.oracle.StatsMwTestDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.oracle.StatsOneWayAnovaDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.oracle.StatsTTestIndepDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.oracle.StatsTTestIndepUDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.oracle.StatsTTestOneDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.oracle.StatsTTestPairedDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.oracle.StatsWsrTestDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.oracle.VarianceDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.sqlserver.StdDevDBAggregationFunction;
import org.knime.database.statement.pivot.CasePivotStatementGenerator;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
public class OracleDBSessionProviderFactory implements DBAgentFactory {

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
    public DBAgent createAgent(final DBAgentParameters sessionParameters) {
        final DefaultDBAgent.Builder builder =
            DefaultDBAgent.builder(getDBType(), getSupportedDBVersion(), sessionParameters);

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
