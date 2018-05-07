/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME AG, Zurich, Switzerland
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

package org.knime.database.function.aggregation.impl;

import static org.hamcrest.Matchers.notNullValue;
import static org.junit.Assert.assertThat;

import org.hamcrest.Matchers;
import org.junit.Test;
import org.knime.database.extension.h2.H2;
import org.knime.database.extension.mysql.MySQL;
import org.knime.database.extension.oracle.Oracle;
import org.knime.database.extension.oracle.functions.CorrSDBAggregationFunction;
import org.knime.database.extension.postgres.Postgres;
import org.knime.database.function.aggregation.DBAggregationFunction;
import org.knime.database.function.aggregation.DBAggregationFunctionRegistry;
import org.knime.database.function.aggregation.DBAggregationFunctionSet;
import org.knime.database.function.aggregation.impl.functions.MaxDBAggregationFunction;

@SuppressWarnings("javadoc")
public class DefaultDBAggregationFunctionRegistryTest {

    private final DBAggregationFunctionRegistry m_registry = DefaultDBAggregationFunctionRegistry.getInstance();

    @Test
    public void canRegisterNewFunction() {
        // given
        final DBAggregationFunctionSet functions = m_registry.getAggregationFunctions(Oracle.DB_TYPE);

        // when
        final DBAggregationFunction aggregationFunction = functions.getFunction("CORR_S");

        // then
        assertThat(aggregationFunction, notNullValue());
        assertThat(aggregationFunction, Matchers.instanceOf(CorrSDBAggregationFunction.class));
    }

    @Test
    public void shouldReturnInvalidFunction_whenNotExistingIdProvided() {
        // given
        final DBAggregationFunctionSet functions = m_registry.getAggregationFunctions(H2.DB_TYPE);

        // when
        final DBAggregationFunction aggregationFunction = functions.getFunction("unknown function");

        // then
        assertThat(aggregationFunction, notNullValue());
        assertThat(aggregationFunction, Matchers.instanceOf(InvalidDBAggregationFunction.class));
    }

    @Test
    public void canRegisterFunctionForSeveralDBTypes() {
        // given
        final DBAggregationFunctionSet h2Functions = m_registry.getAggregationFunctions(H2.DB_TYPE);
        final DBAggregationFunctionSet postgresFunctions = m_registry.getAggregationFunctions(Postgres.DB_TYPE);

        // when
        final DBAggregationFunction h2Function = h2Functions.getFunction("MAX");
        final DBAggregationFunction postgresFunction = postgresFunctions.getFunction("MAX");

        // then
        assertThat(h2Function, notNullValue());
        assertThat(h2Function, Matchers.instanceOf(MaxDBAggregationFunction.class));
        assertThat(postgresFunction, notNullValue());
        assertThat(postgresFunction, Matchers.instanceOf(MaxDBAggregationFunction.class));
    }

    @Test
    public void shouldReturnInvalidFunction_whenDBTypeNotSupportedByFunction() {
        // given
        final DBAggregationFunctionSet functions = m_registry.getAggregationFunctions(MySQL.DB_TYPE);

        // when
        final DBAggregationFunction aggregationFunction = functions.getFunction("SELECTIVITY");

        // then
        assertThat(aggregationFunction, notNullValue());
        assertThat(aggregationFunction, Matchers.instanceOf(InvalidDBAggregationFunction.class));
    }

}
