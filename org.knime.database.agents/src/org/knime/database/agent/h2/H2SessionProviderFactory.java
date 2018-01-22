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

package org.knime.database.agent.h2;

import org.knime.core.util.Version;
import org.knime.database.DBType;
import org.knime.database.agent.DBAgentParameters;
import org.knime.database.agent.DBAgent;
import org.knime.database.agent.DBAgentFactory;
import org.knime.database.agent.impl.DefaultDBAgent;
import org.knime.database.api.statement.DBStatementGenerator;
import org.knime.database.api.statement.DBStatementManipulator;
import org.knime.database.api.statement.pivot.PivotStatementGenerator;
import org.knime.database.function.aggregation.DBAggregationFunctionRegistry;
import org.knime.database.function.aggregation.impl.DefaultDBAggregationFunctionRegistry;
import org.knime.database.function.aggregation.impl.functions.AvgDistinctDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.BitAndDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.BitOrDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.CountDistinctDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.GroupConcatDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.MaxDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.MinDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.StdDevPopDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.StdDevSampDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.SumDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.VarPopDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.VarSampDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.h2.BoolOrDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.h2.SelectivtyDBAggregationFunction;
import org.knime.database.statement.DefaultDBStatementGenerator;
import org.knime.database.statement.DefaultDBStatementManipulator;
import org.knime.database.statement.pivot.CasePivotStatementGenerator;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
public class H2SessionProviderFactory implements DBAgentFactory {

    /**
     * {@inheritDoc}
     */
    @Override
    public DBType getDBType() {
        return DBType.H2;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Version getSupportedDBVersion() {
        return new Version(1, 4, 0);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBAgent createAgent(final DBAgentParameters sessionParameters) {

        final DBStatementManipulator statementManipulator =
            new DefaultDBStatementManipulator(sessionParameters.getKnimedbProperties());
        final PivotStatementGenerator pivotStatementGenerator = new CasePivotStatementGenerator();
        final DBStatementGenerator statementGenerator =
            new DefaultDBStatementGenerator(statementManipulator, pivotStatementGenerator);

        final DBAggregationFunctionRegistry functionRegistry = new DefaultDBAggregationFunctionRegistry(
            statementManipulator, new AvgDistinctDBAggregationFunction.Factory(),
            new BitAndDBAggregationFunction.Factory(), new BitOrDBAggregationFunction.Factory(),
            new BitAndDBAggregationFunction.Factory(), new BoolOrDBAggregationFunction.Factory(),
            new CountDistinctDBAggregationFunction.Factory(), new GroupConcatDBAggregationFunction.Factory(),
            new MaxDBAggregationFunction.Factory(), new MinDBAggregationFunction.Factory(),
            new SumDBAggregationFunction.Factory(), new SelectivtyDBAggregationFunction.Factory(),
            new StdDevPopDBAggregationFunction.Factory(), new StdDevSampDBAggregationFunction.Factory(),
            new VarPopDBAggregationFunction.Factory(), new VarSampDBAggregationFunction.Factory());

        return DefaultDBAgent.builder(getDBType(), getSupportedDBVersion(), sessionParameters)
            .withDbStatementGenerator(statementGenerator).withDbAggregationFunctionRegistry(functionRegistry).build();
    }

}
