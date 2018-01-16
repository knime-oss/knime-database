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
import org.knime.database.agent.session.DefaultDBSessionProvider;
import org.knime.database.aggregation.DefaultDBAggregationFunctionRegistry;
import org.knime.database.aggregation.function.AvgDistinctDBAggregationFunction;
import org.knime.database.aggregation.function.BitAndDBAggregationFunction;
import org.knime.database.aggregation.function.BitOrDBAggregationFunction;
import org.knime.database.aggregation.function.CountDistinctDBAggregationFunction;
import org.knime.database.aggregation.function.GroupConcatDBAggregationFunction;
import org.knime.database.aggregation.function.MaxDBAggregationFunction;
import org.knime.database.aggregation.function.MinDBAggregationFunction;
import org.knime.database.aggregation.function.StdDevPopDBAggregationFunction;
import org.knime.database.aggregation.function.StdDevSampDBAggregationFunction;
import org.knime.database.aggregation.function.SumDBAggregationFunction;
import org.knime.database.aggregation.function.VarPopDBAggregationFunction;
import org.knime.database.aggregation.function.VarSampDBAggregationFunction;
import org.knime.database.aggregation.function.h2.BoolOrDBAggregationFunction;
import org.knime.database.aggregation.function.h2.SelectivtyDBAggregationFunction;
import org.knime.database.api.DBType;
import org.knime.database.api.agent.session.DBSessionParameters;
import org.knime.database.api.agent.session.DBSessionProvider;
import org.knime.database.api.agent.session.DBSessionProviderFactory;
import org.knime.database.api.aggregation.DBAggregationFunctionRegistry;
import org.knime.database.api.statement.DBStatementGenerator;
import org.knime.database.api.statement.DBStatementManipulator;
import org.knime.database.api.statement.pivot.PivotStatementGenerator;
import org.knime.database.statement.DefaultDBStatementGenerator;
import org.knime.database.statement.DefaultDBStatementManipulator;
import org.knime.database.statement.pivot.CasePivotStatementGenerator;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
public class H2SessionProviderFactory implements DBSessionProviderFactory {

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
    public DBSessionProvider createSessionProvider(final DBSessionParameters sessionParameters) {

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

        return DefaultDBSessionProvider.builder(getDBType(), getSupportedDBVersion(), sessionParameters)
            .withDbStatementGenerator(statementGenerator).withDbAggregationFunctionRegistry(functionRegistry).build();
    }

}
