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
import org.knime.database.agent.session.DefaultDBSessionProvider;
import org.knime.database.aggregation.DefaultDBAggregationFunctionRegistry;
import org.knime.database.aggregation.function.AvgDBAggregationFunction;
import org.knime.database.aggregation.function.AvgDistinctDBAggregationFunction;
import org.knime.database.aggregation.function.CountDBAggregationFunction;
import org.knime.database.aggregation.function.CountDistinctDBAggregationFunction;
import org.knime.database.aggregation.function.MaxDBAggregationFunction;
import org.knime.database.aggregation.function.MinDBAggregationFunction;
import org.knime.database.aggregation.function.SumDBAggregationFunction;
import org.knime.database.aggregation.function.SumDistinctDBAggregationFunction;
import org.knime.database.aggregation.function.sqlserver.ChecksumDBAggregationFunction;
import org.knime.database.aggregation.function.sqlserver.CountBigDistinctDBAggregationFunction;
import org.knime.database.aggregation.function.sqlserver.StdDevDBAggregationFunction;
import org.knime.database.aggregation.function.sqlserver.StdDevPDBAggregationFunction;
import org.knime.database.aggregation.function.sqlserver.VarDBAggregationFunction;
import org.knime.database.aggregation.function.sqlserver.VarPDBAggregationFunction;
import org.knime.database.api.DBType;
import org.knime.database.api.agent.session.DBSessionParameters;
import org.knime.database.api.agent.session.DBSessionProvider;
import org.knime.database.api.agent.session.DBSessionProviderFactory;
import org.knime.database.api.aggregation.DBAggregationFunctionRegistry;
import org.knime.database.api.statement.DBStatementGenerator;
import org.knime.database.api.statement.DBStatementManipulator;
import org.knime.database.api.statement.pivot.PivotStatementGenerator;
import org.knime.database.statement.pivot.CasePivotStatementGenerator;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
public class MSSQLServerSessionProviderFactory implements DBSessionProviderFactory {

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
    public DBSessionProvider createSessionProvider(final DBSessionParameters sessionParameters) {
        final DefaultDBSessionProvider.Builder builder =
            DefaultDBSessionProvider.builder(getDBType(), getSupportedDBVersion(), sessionParameters);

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
