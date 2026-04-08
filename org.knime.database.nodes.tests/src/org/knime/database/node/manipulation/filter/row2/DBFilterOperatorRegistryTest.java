/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME AG, Zurich, Switzerland
 *  Website: http://www.knime.com; Email: contact@knime.com
 *
 *  This program is free software; you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License, Version 3, as
 *  published by the Free Software Foundation.
 *
 *  This program is distributed in the hope that it will be useful, but
 *  WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with this program; if not, see <http://www.gnu.org/licenses>.
 *
 *  Additional permission under GNU GPL version 3 section 7:
 *
 *  KNIME interoperates with ECLIPSE solely via ECLIPSE's plug-in APIs.
 *  Hence, KNIME and ECLIPSE are both independent programs and are not
 *  derived from each other. Should, however, the interpretation of the
 *  GNU GPL Version 3 ("License") under any applicable laws result in
 *  KNIME and ECLIPSE being a combined program, KNIME AG herewith grants
 *  you the additional permission to use and propagate KNIME together with
 *  ECLIPSE with only the license terms in place for ECLIPSE applying to
 *  ECLIPSE and the GNU GPL Version 3 applying for KNIME, provided the
 *  license terms of ECLIPSE themselves allow for the respective use and
 *  propagation of ECLIPSE together with KNIME.
 *
 *  Additional permission relating to nodes for KNIME that extend the Node
 *  Extension (and in particular that are based on subclasses of NodeModel,
 *  NodeDialog, and NodeView) and that only interoperate with KNIME through
 *  standard APIs ("Nodes"):
 *  Nodes are deemed to be separate and independent programs and to not be
 *  covered works.  Notwithstanding anything to the contrary in the
 *  License, the License does not apply to Nodes, you are not required to
 *  license Nodes under the License, and you are granted a license to
 *  prepare and propagate Nodes, in each case even if such Nodes are
 *  propagated with or for interoperation with KNIME.  The owner of a Node
 *  may freely choose the license terms applicable to such Node, including
 *  when such Node is propagated with or for interoperation with KNIME.
 * ---------------------------------------------------------------------
 *
 * History
 *   11 Mar 2026 (Manuel Hotz, KNIME GmbH, Konstanz, Germany): created
 */
package org.knime.database.node.manipulation.filter.row2;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.instanceOf;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.knime.core.data.DataType;
import org.knime.core.data.def.BooleanCell;
import org.knime.core.data.def.DoubleCell;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.LongCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.data.time.localdate.LocalDateCellFactory;
import org.knime.core.data.time.localdatetime.LocalDateTimeCellFactory;
import org.knime.core.data.time.localtime.LocalTimeCellFactory;
import org.knime.database.DBType;
import org.knime.database.agent.rowfilter.DBOperators;
import org.knime.database.agent.rowfilter.registry.DBOperatorRegistry;
import org.knime.database.node.manipulation.filter.DBFilterOperatorRegistry;
import org.knime.database.extension.h2.H2;
import org.knime.database.extension.msaccess.MSAccess;
import org.knime.database.extension.mssql.MSSQLServer;
import org.knime.database.extension.mysql.MySQL;
import org.knime.database.extension.oracle.Oracle;
import org.knime.database.extension.postgres.Postgres;
import org.knime.database.extension.sqlite.SQLite;

/**
 * Tests that each DB-type-specific {@code *RowFilterInitializer} registers the expected operators and that those
 * operators map to valid UI IDs via {@link DBFilterOperatorRegistry}.
 *
 * <p>
 * The {@code *RowFilterInitializer} classes are run automatically at bundle activation time via the
 * {@code org.knime.database.RowFilter} extension point - no manual setup is needed here.
 *
 * <p>
 * The DB types that register the same set of datetime operators share a single parameterized structure.
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 */
class DBFilterOperatorRegistryTest {

    /** Datetime operators that all initializers register. */
    private static final List<String> EXPECTED_DATETIME_OPERATOR_IDS =
        List.of(DBFilterOperatorRegistry.toParamId(DBOperators.EQUAL).orElseThrow(),
            DBFilterOperatorRegistry.toParamId(DBOperators.NOT_EQUAL).orElseThrow(),
            DBFilterOperatorRegistry.toParamId(DBOperators.GREATER).orElseThrow(),
            DBFilterOperatorRegistry.toParamId(DBOperators.GREATER_OR_EQUAL).orElseThrow(),
            DBFilterOperatorRegistry.toParamId(DBOperators.LESS).orElseThrow(),
            DBFilterOperatorRegistry.toParamId(DBOperators.LESS_OR_EQUAL).orElseThrow(),
            DBFilterOperatorRegistry.toParamId(DBOperators.BETWEEN).orElseThrow());

    // -------------------------------------------------------------------------
    // DB-type x datetime-type matrix: datetime operators must be present
    // -------------------------------------------------------------------------

    static Stream<Arguments> dbTypeAndDatetimeType() {
        return Stream
            .of(Oracle.DB_TYPE, MSAccess.DB_TYPE, SQLite.DB_TYPE, H2.DB_TYPE, MSSQLServer.DB_TYPE, MySQL.DB_TYPE,
                Postgres.DB_TYPE)
            .flatMap(
                dbType -> Stream.of(LocalDateCellFactory.TYPE, LocalTimeCellFactory.TYPE, LocalDateTimeCellFactory.TYPE)
                    .map(dt -> Arguments.of(dbType, dt)));
    }

    @ParameterizedTest(name = "{0} x {1}: datetime operators registered")
    @MethodSource("dbTypeAndDatetimeType")
    void testDatetimeOperatorsRegisteredForDbType(final DBType dbType, final DataType dateTimeType) {
        final var registeredIds = DBOperatorRegistry.getInstance(dbType).findRegisteredOperators(dateTimeType).stream()
            .map(DBFilterOperatorRegistry::toParamId).flatMap(Optional::stream).toList();

        assertThat(registeredIds, is(not(empty())));
        for (final var expectedId : EXPECTED_DATETIME_OPERATOR_IDS) {
            assertThat("Operator " + expectedId + " missing for " + dbType + " / " + dateTimeType, registeredIds,
                hasItem(expectedId));
        }
    }

    // -------------------------------------------------------------------------
    // Non-datetime types: datetime initializers must NOT add extra operators
    // -------------------------------------------------------------------------

    static Stream<Arguments> dbTypeAndNonDatetimeType() {
        return Stream.of(Oracle.DB_TYPE, MSAccess.DB_TYPE, SQLite.DB_TYPE, H2.DB_TYPE, MSSQLServer.DB_TYPE,
            MySQL.DB_TYPE, Postgres.DB_TYPE).flatMap(
                dbType -> Stream.of(StringCell.TYPE, BooleanCell.TYPE, IntCell.TYPE, LongCell.TYPE, DoubleCell.TYPE)
                    .map(dt -> Arguments.of(dbType, dt)));
    }

    @ParameterizedTest(name = "{0} x {1}: no extra operators for non-datetime type")
    @MethodSource("dbTypeAndNonDatetimeType")
    void testNoExtraOperatorsForNonDatetimeType(final DBType dbType, final DataType nonDatetimeType) {
        // The DB-type-specific registries only add datetime operators; for all other types the result
        // must be identical to what the default registry returns (which is merged in automatically).
        final var fromDefault = DBOperatorRegistry.getDefaultInstance().findRegisteredOperators(nonDatetimeType);
        final var fromDbType = DBOperatorRegistry.getInstance(dbType).findRegisteredOperators(nonDatetimeType);
        assertThat("DB-type registry must not add extra operators for " + nonDatetimeType + " on " + dbType,
            fromDbType.size(), is(fromDefault.size()));
    }

    // -------------------------------------------------------------------------
    // Default registry: operators for all supported types
    // -------------------------------------------------------------------------

    static Stream<Arguments> defaultRegistryTypeAndExpectedOperator() {
        final String eqId = DBFilterOperatorRegistry.toParamId(DBOperators.EQUAL).orElseThrow();
        final String likeId = DBFilterOperatorRegistry.toParamId(DBOperators.LIKE).orElseThrow();
        final String betweenId = DBFilterOperatorRegistry.toParamId(DBOperators.BETWEEN).orElseThrow();
        final String isNullId = DBFilterOperatorRegistry.toParamId(DBOperators.IS_NULL).orElseThrow();
        return Stream.of(Arguments.of(StringCell.TYPE, eqId), Arguments.of(StringCell.TYPE, likeId),
            Arguments.of(StringCell.TYPE, isNullId), Arguments.of(BooleanCell.TYPE, eqId),
            Arguments.of(IntCell.TYPE, eqId), Arguments.of(IntCell.TYPE, betweenId), Arguments.of(LongCell.TYPE, eqId),
            Arguments.of(LongCell.TYPE, betweenId), Arguments.of(DoubleCell.TYPE, eqId),
            Arguments.of(DoubleCell.TYPE, betweenId), Arguments.of(LocalDateCellFactory.TYPE, betweenId),
            Arguments.of(LocalTimeCellFactory.TYPE, betweenId), Arguments.of(LocalDateTimeCellFactory.TYPE, betweenId));
    }

    @ParameterizedTest(name = "default registry: {0} has operator {1}")
    @MethodSource("defaultRegistryTypeAndExpectedOperator")
    void testDefaultRegistryHasExpectedOperatorForType(final DataType type, final String expectedOperatorId) {
        final var registeredIds = DBOperatorRegistry.getDefaultInstance().findRegisteredOperators(type).stream()
            .map(DBFilterOperatorRegistry::toParamId).flatMap(Optional::stream).toList();
        assertThat("Default registry must have operator " + expectedOperatorId + " for " + type, registeredIds,
            hasItem(expectedOperatorId));
    }

    // -------------------------------------------------------------------------
    // Resolution model: supported with parameters / without parameters / unsupported
    // -------------------------------------------------------------------------

    static Stream<Arguments> operatorResolutionCases() {
        final String eqId = DBFilterOperatorRegistry.toParamId(DBOperators.EQUAL).orElseThrow();
        final String isNullId = DBFilterOperatorRegistry.toParamId(DBOperators.IS_NULL).orElseThrow();
        final String likeId = DBFilterOperatorRegistry.toParamId(DBOperators.LIKE).orElseThrow();
        return Stream.of(Arguments.of(eqId, StringCell.TYPE, DBFilterOperatorRegistry.Parameterized.class),
            Arguments.of(isNullId, StringCell.TYPE, DBFilterOperatorRegistry.Parameterless.class),
            Arguments.of(likeId, IntCell.TYPE, DBFilterOperatorRegistry.Unsupported.class));
    }

    @ParameterizedTest(name = "resolution({0}, {1}) -> {2}")
    @MethodSource("operatorResolutionCases")
    void testOperatorResolutionIsExplicit(final String operatorId, final DataType type,
        final Class<? extends DBFilterOperatorRegistry.ParameterResolution> expectedResolutionClass) {
        final var operator = DBFilterOperatorRegistry.getOperator(operatorId, type, null);
        assertThat(operator.get().parameterResolution(), instanceOf(expectedResolutionClass));
    }
}
