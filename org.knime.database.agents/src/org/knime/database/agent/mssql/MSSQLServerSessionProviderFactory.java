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

package org.knime.database.agent.mssql;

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
import org.knime.database.function.aggregation.impl.functions.AvgDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.AvgDistinctDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.CountDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.CountDistinctDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.MaxDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.MinDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.SumDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.SumDistinctDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.sqlserver.ChecksumDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.sqlserver.CountBigDistinctDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.sqlserver.StdDevDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.sqlserver.StdDevPDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.sqlserver.VarDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.sqlserver.VarPDBAggregationFunction;
import org.knime.database.statement.pivot.CasePivotStatementGenerator;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
public class MSSQLServerSessionProviderFactory implements DBAgentFactory {

    /**
     * {@inheritDoc}
     */
    @Override
    public DBType getDBType() {
        return DBType.MS_SQL_SERVER;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Version getSupportedDBVersion() {
        return new Version(1, 3, 0);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBAgent createAgent(final DBAgentParameters sessionParameters) {
        final DefaultDBAgent.Builder builder =
            DefaultDBAgent.builder(getDBType(), getSupportedDBVersion(), sessionParameters);

        final DBStatementManipulator statementManipulator =
            new MSSQLServerStatementManipulator(sessionParameters.getKnimedbProperties());
        final PivotStatementGenerator pivotStatementGenerator = new CasePivotStatementGenerator();
        final DBStatementGenerator statementGenerator =
            new MSSQLServerStatementGenerator(statementManipulator, pivotStatementGenerator);

        final DBAggregationFunctionRegistry functionRegistry =
            new DefaultDBAggregationFunctionRegistry(statementManipulator, new AvgDBAggregationFunction.Factory(),
                new AvgDistinctDBAggregationFunction.Factory(), new ChecksumDBAggregationFunction.Factory(),
                new CountDBAggregationFunction.Factory(), new CountBigDistinctDBAggregationFunction.Factory(),
                new CountDistinctDBAggregationFunction.Factory(), new MaxDBAggregationFunction.Factory(),
                new MinDBAggregationFunction.Factory(), new SumDBAggregationFunction.Factory(),
                new SumDistinctDBAggregationFunction.Factory(), new StdDevDBAggregationFunction.Factory(),
                new StdDevPDBAggregationFunction.Factory(), new VarDBAggregationFunction.Factory(),
                new VarPDBAggregationFunction.Factory());

        return builder.withDbStatementManipulator(statementManipulator).withDbStatementGenerator(statementGenerator)
            .withDbAggregationFunctionRegistry(functionRegistry).build();
    }

}
