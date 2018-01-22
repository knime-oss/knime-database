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
import org.knime.database.DBType;
import org.knime.database.agent.DBAgentParameters;
import org.knime.database.agent.DBAgent;
import org.knime.database.agent.DBAgentFactory;
import org.knime.database.agent.impl.DefaultDBAgent;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.agent.writer.impl.DefaultDBWriter;
import org.knime.database.api.statement.DBStatementGenerator;
import org.knime.database.api.statement.DBStatementManipulator;
import org.knime.database.api.statement.pivot.PivotStatementGenerator;
import org.knime.database.datatype.converter.registry.DBTypeConverterRegistry;
import org.knime.database.datatype.converter.registry.impl.DefaultDBTypeConverterRegistry;
import org.knime.database.function.aggregation.DBAggregationFunctionRegistry;
import org.knime.database.function.aggregation.impl.DefaultDBAggregationFunctionRegistry;
import org.knime.database.function.aggregation.impl.functions.AvgDistinctDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.BitAndDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.BitOrDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.CorrDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.CountDistinctDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.CovarPopDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.CovarSampDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.GroupConcatDBAggregationFunction;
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
import org.knime.database.function.aggregation.impl.functions.postgresql.ArrayAggDBAggregationFunction;
import org.knime.database.statement.DefaultDBStatementGenerator;
import org.knime.database.statement.DefaultDBStatementManipulator;
import org.knime.database.statement.pivot.CasePivotStatementGenerator;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
public class PostgresSessionProviderFactory implements DBAgentFactory {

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
    public DBAgent createAgent(final DBAgentParameters sessionParameters) {
        final DefaultDBAgent.Builder builder =
            DefaultDBAgent.builder(getDBType(), getSupportedDBVersion(), sessionParameters);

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
