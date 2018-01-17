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

package org.knime.database.agent.postgres;

import org.knime.core.data.StringValue;
import org.knime.core.util.Version;
import org.knime.database.agent.session.DefaultDBSessionProvider;
import org.knime.database.aggregation.DefaultDBAggregationFunctionRegistry;
import org.knime.database.aggregation.function.AvgDistinctDBAggregationFunction;
import org.knime.database.aggregation.function.BitAndDBAggregationFunction;
import org.knime.database.aggregation.function.BitOrDBAggregationFunction;
import org.knime.database.aggregation.function.CorrDBAggregationFunction;
import org.knime.database.aggregation.function.CountDistinctDBAggregationFunction;
import org.knime.database.aggregation.function.CovarPopDBAggregationFunction;
import org.knime.database.aggregation.function.CovarSampDBAggregationFunction;
import org.knime.database.aggregation.function.GroupConcatDBAggregationFunction;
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
import org.knime.database.aggregation.function.postgresql.ArrayAggDBAggregationFunction;
import org.knime.database.api.DBType;
import org.knime.database.api.agent.session.DBSessionParameters;
import org.knime.database.api.agent.session.DBSessionProvider;
import org.knime.database.api.agent.session.DBSessionProviderFactory;
import org.knime.database.api.aggregation.DBAggregationFunctionRegistry;
import org.knime.database.api.statement.DBStatementGenerator;
import org.knime.database.api.statement.DBStatementManipulator;
import org.knime.database.api.statement.pivot.PivotStatementGenerator;
import org.knime.database.api.writer.DBWriter;
import org.knime.database.statement.DefaultDBStatementGenerator;
import org.knime.database.statement.DefaultDBStatementManipulator;
import org.knime.database.statement.pivot.CasePivotStatementGenerator;
import org.knime.database.types.registry.DBTypeConverterRegistry;
import org.knime.database.types.registry.DefaultDBTypeConverterRegistry;
import org.knime.database.writer.DefaultDBWriter;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
public class PostgresSessionProviderFactory implements DBSessionProviderFactory {

    /**
     * {@inheritDoc}
     */
    @Override
    public DBType getDBType() {
        return DBType.POSTGRES;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Version getSupportedDBVersion() {
        return new Version(9, 4, 0);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBSessionProvider createSessionProvider(final DBSessionParameters sessionParameters) {
        final DefaultDBSessionProvider.Builder builder =
            DefaultDBSessionProvider.builder(getDBType(), getSupportedDBVersion(), sessionParameters);

        final DBTypeConverterRegistry typeConverterRegistry = new DefaultDBTypeConverterRegistry();
        final DBStatementManipulator statementManipulator =
            new DefaultDBStatementManipulator(sessionParameters.getKnimedbProperties());
        final PivotStatementGenerator pivotStatementGenerator = new CasePivotStatementGenerator();
        final DBStatementGenerator statementGenerator =
            new DefaultDBStatementGenerator(statementManipulator, pivotStatementGenerator);
        final PostgresDatabaseWriterExecutor postgresWriterExecutor = new PostgresDatabaseWriterExecutor();
        final DBWriter dbWriter =
            new DefaultDBWriter(sessionParameters.getConnectionProvider(), sessionParameters.getKnimedbProperties(),
                typeConverterRegistry, statementGenerator, postgresWriterExecutor);

        final DBAggregationFunctionRegistry functionRegistry =
            new DefaultDBAggregationFunctionRegistry(statementManipulator, new ArrayAggDBAggregationFunction.Factory(),
                new AvgDistinctDBAggregationFunction.Factory(), new BitAndDBAggregationFunction.Factory(),
                new BitOrDBAggregationFunction.Factory(), new CountDistinctDBAggregationFunction.Factory(),
                new MaxDBAggregationFunction.Factory(), new MinDBAggregationFunction.Factory(),
                new SumDistinctDBAggregationFunction.Factory(),
                new GroupConcatDBAggregationFunction.Factory("STRING_AGG", StringValue.class),
                new CorrDBAggregationFunction.Factory(), new CovarPopDBAggregationFunction.Factory(),
                new CovarSampDBAggregationFunction.Factory(), new RegrAvgXDBAggregationFunction.Factory(),
                new RegrAvgYDBAggregationFunction.Factory(), new RegrCountDBAggregationFunction.Factory(),
                new RegrInterceptDBAggregationFunction.Factory(), new RegrR2DBAggregationFunction.Factory(),
                new RegrSlopeDBAggregationFunction.Factory(), new RegrSXXDBAggregationFunction.Factory(),
                new RegrSXYDBAggregationFunction.Factory(), new RegrSYYDBAggregationFunction.Factory(),
                new StdDevPopDBAggregationFunction.Factory(), new StdDevSampDBAggregationFunction.Factory(),
                new VarPopDBAggregationFunction.Factory(), new VarSampDBAggregationFunction.Factory());

        return builder.withTypeConverterRegistry(typeConverterRegistry).withDbStatementManipulator(statementManipulator)
            .withDbStatementGenerator(statementGenerator).withDbWriter(dbWriter)
            .withDbAggregationFunctionRegistry(functionRegistry).build();
    }

}
