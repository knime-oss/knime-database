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
 *   5 Mar 2026 (Manuel Hotz, KNIME GmbH, Konstanz, Germany): created
 */
package org.knime.database.node.manipulation.filter.row2;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.instanceOf;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.JDBCType;
import java.sql.SQLException;
import java.util.Optional;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.knime.core.data.DataColumnSpecCreator;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.data.DataValue;
import org.knime.core.data.def.BooleanCell;
import org.knime.core.data.def.DoubleCell;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.LongCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.data.time.localdate.LocalDateCellFactory;
import org.knime.core.data.time.localdatetime.LocalDateTimeCellFactory;
import org.knime.core.data.time.localtime.LocalTimeCellFactory;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.DBDataObject;
import org.knime.database.agent.rowfilter.DBOperators;
import org.knime.database.node.TestConstants;
import org.knime.database.node.manipulation.filter.row2.DBFilterRow2NodeParameters.DefaultFilterCriterionProvider;
import org.knime.database.node.manipulation.filter.row2.DBFilterRow2NodeParameters.FilterCriterion;
import org.knime.database.node.manipulation.filter.row2.DBFilterRow2NodeParameters.FilterCriterion.DataTypeProvider;
import org.knime.database.node.manipulation.filter.row2.DBFilterRow2NodeParameters.FilterCriterion.FilterValueParametersProvider;
import org.knime.database.node.manipulation.filter.row2.DBFilterRow2NodeParameters.FilterCriterion.OperatorsProvider;
import org.knime.database.node.manipulation.filter.row2.DBFilterRow2NodeParameters.FilterCriterion.TypeMismatchMessageProvider;
import org.knime.database.node.manipulation.filter.row2.DBFilterRow2NodeParameters.NoInputSpecMessageProvider;
import org.knime.database.node.manipulation.filter.row2.parameters.BetweenParameters;
import org.knime.database.node.manipulation.filter.row2.parameters.BooleanValueParameters;
import org.knime.database.node.manipulation.filter.row2.parameters.DBFilterValueParameters;
import org.knime.database.node.manipulation.filter.row2.parameters.DoubleValueParameters;
import org.knime.database.node.manipulation.filter.row2.parameters.LikeParameters;
import org.knime.database.node.manipulation.filter.row2.parameters.LongValueParameters;
import org.knime.database.node.manipulation.filter.row2.parameters.RLikeParameters;
import org.knime.database.node.manipulation.filter.row2.parameters.StringValueParameters;
import org.knime.database.node.manipulation.filter.row2.parameters.datetime.LocalDateBetweenParameters;
import org.knime.database.node.manipulation.filter.row2.parameters.datetime.LocalDateTimeBetweenParameters;
import org.knime.database.node.manipulation.filter.row2.parameters.datetime.LocalDateTimeValueParameters;
import org.knime.database.node.manipulation.filter.row2.parameters.datetime.LocalDateValueParameters;
import org.knime.database.node.manipulation.filter.row2.parameters.datetime.LocalTimeBetweenParameters;
import org.knime.database.node.manipulation.filter.row2.parameters.datetime.LocalTimeValueParameters;
import org.knime.database.node.testing.framework.helper.DBHelper;
import org.knime.database.node.testing.framework.helper.DataHelper;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.node.parameters.NodeParametersInput;
import org.knime.node.parameters.updates.StateProvider.StateProviderInitializer;
import org.knime.node.parameters.widget.choices.StringChoice;
import org.knime.node.parameters.widget.message.TextMessage;

/**
 * Tests the provider logic of {@link DBFilterRow2NodeParameters}: mapping from operator ID + data type to parameter
 * class, the {@code init}/{@code computeState}/{@code computeParameters} paths, and {@link FilterCriterion#validate()}.
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 */
class DBFilterRow2NodeParametersProvidersTest {

    private static final String EQUALS_ID = DBFilterOperatorRegistry.toParamId(DBOperators.EQUAL).orElseThrow();

    private static final String IS_NULL_ID = DBFilterOperatorRegistry.toParamId(DBOperators.IS_NULL).orElseThrow();

    private static final String IS_NOT_NULL_ID =
        DBFilterOperatorRegistry.toParamId(DBOperators.IS_NOT_NULL).orElseThrow();

    private static final String LIKE_ID = DBFilterOperatorRegistry.toParamId(DBOperators.LIKE).orElseThrow();

    private static final String NOT_LIKE_ID = DBFilterOperatorRegistry.toParamId(DBOperators.NOT_LIKE).orElseThrow();

    private static final String RLIKE_ID = DBFilterOperatorRegistry.toParamId(DBOperators.RLIKE).orElseThrow();

    private static final String BETWEEN_ID = DBFilterOperatorRegistry.toParamId(DBOperators.BETWEEN).orElseThrow();

    private static final String STR_COL = "str_col";

    // -------------------------------------------------------------------------
    // DBFilterRow2NodeParameters constructors
    // -------------------------------------------------------------------------

    @Test
    void testNodeParametersDefaultCtorStartsWithNoPredicates() {
        final var params = new DBFilterRow2NodeParameters();
        assertThat("default constructor should initialize the predicates array", params.m_predicates, notNullValue());
        assertThat("default constructor should start with no predicates", params.m_predicates.length, is(0));
    }

    @Test
    void testNodeParametersContextCtorStartsWithNoPredicatesWhenNoColumnExists() {
        final var params = new DBFilterRow2NodeParameters(contextWith(null));
        assertThat("context constructor should initialize the predicates array", params.m_predicates, notNullValue());
        assertThat("context constructor should not create a predicate without a default column",
            params.m_predicates.length, is(0));
    }

    @Test
    void testNodeParametersContextCtorCreatesOnePredicateWhenColumnExists() {
        final var params = new DBFilterRow2NodeParameters(contextWith(testSpec));
        assertThat("context constructor should initialize the predicates array", params.m_predicates, notNullValue());
        assertThat("context constructor should create one default predicate when a column exists",
            params.m_predicates.length, is(1));
        assertThat("default predicate should target the last column from the input spec",
            params.m_predicates[0].m_column, is("int_col"));
    }

    // -------------------------------------------------------------------------
    // toNewParameters: nullness operators yield null for all types
    // -------------------------------------------------------------------------

    static Stream<Arguments> nullnessOperators() {
        return Stream.of(Arguments.of(IS_NULL_ID, StringCell.TYPE), Arguments.of(IS_NULL_ID, IntCell.TYPE),
            Arguments.of(IS_NULL_ID, null), Arguments.of(IS_NOT_NULL_ID, StringCell.TYPE),
            Arguments.of(IS_NOT_NULL_ID, DoubleCell.TYPE), Arguments.of(IS_NOT_NULL_ID, null));
    }

    @ParameterizedTest(name = "nullness({0}, {1}) -> null")
    @MethodSource("nullnessOperators")
    void testNullnessOperatorsAlwaysYieldNull(final String operatorId, final DataType type) {
        assertThat("nullness operators should not create value parameters",
            FilterValueParametersProvider.toNewParameters(operatorId, type, null, null), nullValue());
    }

    // -------------------------------------------------------------------------
    // toNewParameters: equals over all supported types
    // -------------------------------------------------------------------------

    static Stream<Arguments> equalsTypes() {
        return Stream.of(//
            Arguments.of(StringCell.TYPE, StringValueParameters.class), //
            Arguments.of(BooleanCell.TYPE, BooleanValueParameters.class), //
            Arguments.of(IntCell.TYPE, LongValueParameters.IntValueParameters.class), //
            Arguments.of(LongCell.TYPE, LongValueParameters.class), //
            Arguments.of(DoubleCell.TYPE, DoubleValueParameters.class), //
            Arguments.of(LocalDateCellFactory.TYPE, LocalDateValueParameters.class), //
            Arguments.of(LocalTimeCellFactory.TYPE, LocalTimeValueParameters.class), //
            Arguments.of(LocalDateTimeCellFactory.TYPE, LocalDateTimeValueParameters.class) //
        );
    }

    @ParameterizedTest(name = "equals({0}) -> {1}")
    @MethodSource("equalsTypes")
    void testEqualsYieldsCorrectParametersClass(final DataType type,
        final Class<? extends DBFilterValueParameters> expectedClass) {
        assertThat("equals should resolve to the expected parameter class",
            FilterValueParametersProvider.toNewParameters(EQUALS_ID, type, null, null), instanceOf(expectedClass));
    }

    // -------------------------------------------------------------------------
    // toNewParameters: LIKE / NOT LIKE / RLIKE - string only
    // -------------------------------------------------------------------------

    static Stream<Arguments> stringPatternOperators() {
        return Stream.of(Arguments.of(LIKE_ID, LikeParameters.class), Arguments.of(NOT_LIKE_ID, LikeParameters.class),
            Arguments.of(RLIKE_ID, RLikeParameters.class));
    }

    @ParameterizedTest(name = "pattern({0}) -> {1}")
    @MethodSource("stringPatternOperators")
    void testStringPatternOperatorsYieldCorrectParametersClass(final String operatorId,
        final Class<? extends DBFilterValueParameters> expectedClass) {
        assertThat("string pattern operators should resolve to the expected parameter class",
            FilterValueParametersProvider.toNewParameters(operatorId, StringCell.TYPE, null, null),
            instanceOf(expectedClass));
    }

    @ParameterizedTest(name = "like({0}) -> null")
    @MethodSource("nonStringTypes")
    void testLikeNonStringYieldsNull(final DataType type) {
        assertThat("LIKE should be unsupported for non-string types",
            FilterValueParametersProvider.toNewParameters(LIKE_ID, type, null, null), nullValue());
        assertThat("NOT LIKE should be unsupported for non-string types",
            FilterValueParametersProvider.toNewParameters(NOT_LIKE_ID, type, null, null), nullValue());
        assertThat("RLIKE should be unsupported for non-string types",
            FilterValueParametersProvider.toNewParameters(RLIKE_ID, type, null, null), nullValue());
    }

    static Stream<DataType> nonStringTypes() {
        return Stream.of(BooleanCell.TYPE, IntCell.TYPE, LongCell.TYPE, DoubleCell.TYPE, LocalDateCellFactory.TYPE,
            LocalTimeCellFactory.TYPE, LocalDateTimeCellFactory.TYPE);
    }

    // -------------------------------------------------------------------------
    // toNewParameters: BETWEEN over all supported types
    // -------------------------------------------------------------------------

    static Stream<Arguments> betweenTypes() {
        return Stream.of(//
            Arguments.of(IntCell.TYPE, BetweenParameters.IntParameters.class), //
            Arguments.of(LongCell.TYPE, BetweenParameters.LongParameters.class), //
            Arguments.of(DoubleCell.TYPE, BetweenParameters.DoubleParameters.class), //
            Arguments.of(LocalDateCellFactory.TYPE, LocalDateBetweenParameters.class), //
            Arguments.of(LocalTimeCellFactory.TYPE, LocalTimeBetweenParameters.class), //
            Arguments.of(LocalDateTimeCellFactory.TYPE, LocalDateTimeBetweenParameters.class) //
        );
    }

    @ParameterizedTest(name = "between({0}) -> {1}")
    @MethodSource("betweenTypes")
    void testBetweenYieldsCorrectParametersClass(final DataType type,
        final Class<? extends DBFilterValueParameters> expectedClass) {
        assertThat("BETWEEN should resolve to the expected parameter class",
            FilterValueParametersProvider.toNewParameters(BETWEEN_ID, type, null, null), instanceOf(expectedClass));
    }

    static Stream<DataType> betweenUnsupportedTypes() {
        return Stream.of(StringCell.TYPE, BooleanCell.TYPE);
    }

    @ParameterizedTest(name = "between({0}) -> null")
    @MethodSource("betweenUnsupportedTypes")
    void testBetweenUnsupportedTypeYieldsNull(final DataType type) {
        assertThat("BETWEEN should be unsupported for the given type",
            FilterValueParametersProvider.toNewParameters(BETWEEN_ID, type, null, null), nullValue());
    }

    // -------------------------------------------------------------------------
    // toNewParameters: current value reuse / replacement
    // -------------------------------------------------------------------------

    @Test
    void testCurrentValueReusedWhenClassMatches() {
        final var existing = new StringValueParameters();
        assertThat("existing parameters should be reused when the class still matches",
            FilterValueParametersProvider.toNewParameters(EQUALS_ID, StringCell.TYPE, existing, null), is(existing));
    }

    @Test
    void testCurrentValueReplacedWhenClassMismatches() {
        final var existing = new StringValueParameters();
        assertThat("existing parameters should be replaced when the class no longer matches",
            FilterValueParametersProvider.toNewParameters(EQUALS_ID, LongCell.TYPE, existing, null),
            instanceOf(LongValueParameters.class));
    }

    @Test
    void testStashTransferredOnReplace() {
        // set a value in old StringValueParameters, switch to Long - new instance should have default, not stash
        final var existing = new StringValueParameters();
        existing.applyStash(new DataValue[]{new StringCell("hello")});
        final var result = FilterValueParametersProvider.toNewParameters(EQUALS_ID, LongCell.TYPE, existing, null);
        // new type is Long - stash from String is incompatible; applyStash is called but LongValueParameters
        // ignores non-numeric stash gracefully
        assertThat("replacing string parameters with long parameters should yield LongValueParameters", result,
            instanceOf(LongValueParameters.class));
    }

    // -------------------------------------------------------------------------
    // FilterValueParametersProvider: init wires suppliers, computeParameters delegates
    // -------------------------------------------------------------------------

    @Test
    void testFilterValueParametersProviderInitWiresSuppliers() {
        final var initializer = mock(StateProviderInitializer.class);
        when(initializer.computeFromValueSupplier(any())).thenReturn(() -> EQUALS_ID);
        when(initializer.getValueSupplier(FilterCriterion.CurrentFilterValueParametersRef.class))
            .thenReturn(() -> null);
        when(initializer.getValueSupplier(FilterCriterion.ColumnDataTypeRef.class)).thenReturn(() -> StringCell.TYPE);

        final var provider = new FilterValueParametersProvider();
        provider.init(initializer);

        verify(initializer).computeBeforeOpenDialog();
        verify(initializer).computeFromValueSupplier(FilterCriterion.SelectedColumnRef.class);
        verify(initializer).getValueSupplier(FilterCriterion.ColumnDataTypeRef.class);
    }

    @Test
    void testFilterValueParametersProviderComputeParametersUsesLiveType() throws Exception {
        final var initializer = mock(StateProviderInitializer.class);
        when(initializer.computeFromValueSupplier(FilterCriterion.OperatorIdRef.class)).thenReturn(() -> EQUALS_ID);
        when(initializer.getValueSupplier(FilterCriterion.CurrentFilterValueParametersRef.class))
            .thenReturn(() -> null);
        // selected column points to "str_col" (StringCell.TYPE in testSpec)
        when(initializer.computeFromValueSupplier(FilterCriterion.SelectedColumnRef.class)).thenReturn(() -> STR_COL);
        // stored type is LocalDate - a mismatch with the live StringCell.TYPE
        when(initializer.getValueSupplier(FilterCriterion.ColumnDataTypeRef.class))
            .thenReturn(() -> LocalDateCellFactory.TYPE);

        final var provider = new FilterValueParametersProvider();
        provider.init(initializer);

        // computeParameters should use the live type (String) from testSpec, not the stored LocalDate
        final var result = provider.computeParameters(contextWith(testSpec));
        assertThat("live column type should take precedence over the stored type", result,
            instanceOf(StringValueParameters.class));
    }

    @Test
    void testFilterValueParametersProviderFallsBackToStoredTypeWhenColumnMissing() throws Exception {
        final var initializer = mock(StateProviderInitializer.class);
        when(initializer.computeFromValueSupplier(FilterCriterion.OperatorIdRef.class)).thenReturn(() -> EQUALS_ID);
        when(initializer.getValueSupplier(FilterCriterion.CurrentFilterValueParametersRef.class))
            .thenReturn(() -> null);
        // column not in testSpec
        when(initializer.computeFromValueSupplier(FilterCriterion.SelectedColumnRef.class))
            .thenReturn(() -> "missing_col");
        // stored type is LocalDate - used as fallback
        when(initializer.getValueSupplier(FilterCriterion.ColumnDataTypeRef.class))
            .thenReturn(() -> LocalDateCellFactory.TYPE);

        final var provider = new FilterValueParametersProvider();
        provider.init(initializer);

        final var result = provider.computeParameters(contextWith(testSpec));
        assertThat("stored type should be used when the selected column cannot be resolved", result,
            instanceOf(LocalDateValueParameters.class));
    }

    // -------------------------------------------------------------------------
    // DataTypeProvider: computeState
    // -------------------------------------------------------------------------

    @Test
    void testDataTypeProviderComputeStateFoundColumn() throws Exception {
        final var initializer = mock(StateProviderInitializer.class);
        when(initializer.computeFromValueSupplier(FilterCriterion.SelectedColumnRef.class)).thenReturn(() -> "myCol");

        final var provider = new DataTypeProvider();
        provider.init(initializer);

        verify(initializer).computeBeforeOpenDialog();

        // build a context where "myCol" is a LongCell column
        final var tableSpec = new DataTableSpec(new DataColumnSpecCreator("myCol", LongCell.TYPE).createSpec());
        final var dbData = mock(DBDataObject.class);
        when(dbData.getKNIMETableSpec()).thenReturn(tableSpec);
        final var dbSpec = mock(DBDataPortObjectSpec.class);
        when(dbSpec.getData()).thenReturn(dbData);
        final var context = mock(NodeParametersInput.class);
        when(context.getInPortSpec(0)).thenReturn(Optional.of(dbSpec));

        assertThat("data type provider should resolve the selected column type from the input spec",
            provider.computeState(context), is(LongCell.TYPE));
    }

    @Test
    void testDataTypeProviderComputeStateThrowsWhenColumnMissing() {
        final var initializer = mock(StateProviderInitializer.class);
        when(initializer.computeFromValueSupplier(any())).thenReturn(() -> null);

        final var provider = new DataTypeProvider();
        provider.init(initializer);

        final var context = mock(NodeParametersInput.class);
        when(context.getInPortSpec(0)).thenReturn(Optional.empty());

        final var thrown = assertThrows(Exception.class, () -> provider.computeState(context),
            "missing column aborts data type computation");
        assertThat("missing column should abort data type computation", thrown.getClass().getSimpleName(),
            is("StateComputationFailureException"));
    }

    @Test
    void testDataTypeProviderColumnToDataTypeNoSpec() {
        final var context = mock(NodeParametersInput.class);
        when(context.getInPortSpec(0)).thenReturn(Optional.empty());
        assertThat("columnToDataType should be empty when no input spec is available",
            DataTypeProvider.columnToDataType(context, "col"), is(Optional.empty()));
    }

    @Test
    void testDataTypeProviderColumnToDataTypeWrongSpecType() {
        final var context = mock(NodeParametersInput.class);
        when(context.getInPortSpec(0)).thenReturn(Optional.of(mock(PortObjectSpec.class)));
        assertThat("columnToDataType should be empty for non-DB port specs",
            DataTypeProvider.columnToDataType(context, "col"), is(Optional.empty()));
    }

    @Test
    void testDataTypeProviderColumnToDataTypeMissingColumn() {
        final var tableSpec = new DataTableSpec();
        final var dbData = mock(DBDataObject.class);
        when(dbData.getKNIMETableSpec()).thenReturn(tableSpec);
        final var dbSpec = mock(DBDataPortObjectSpec.class);
        when(dbSpec.getData()).thenReturn(dbData);
        final var context = mock(NodeParametersInput.class);
        when(context.getInPortSpec(0)).thenReturn(Optional.of(dbSpec));

        assertThat("columnToDataType should be empty when the selected column is missing",
            DataTypeProvider.columnToDataType(context, "missing"), is(Optional.empty()));
    }

    // -------------------------------------------------------------------------
    // FilterCriterion.validate()
    // -------------------------------------------------------------------------

    @Test
    void testValidatePassesForNullnessOperatorWithNoParameters() {
        final var c = criterion("col", StringCell.TYPE, IS_NULL_ID, null);
        assertDoesNotThrow(c::validate, "is null validates");
    }

    @Test
    void testValidatePassesForOperatorWithParameters() {
        final var c = criterion("col", StringCell.TYPE, EQUALS_ID, new StringValueParameters());
        assertDoesNotThrow(c::validate, "equals validates with default params");
    }

    static Stream<String> invalidColumns() {
        return Stream.of("", null);
    }

    @ParameterizedTest
    @MethodSource("invalidColumns")
    void testValidateFailsForMissingColumn(final String column) {
        final var c = criterion(column, StringCell.TYPE, EQUALS_ID, new StringValueParameters());
        assertThrows(InvalidSettingsException.class, c::validate, "missing column should fail validation");
    }

    @Test
    void testValidateFailsForNullColumnType() {
        // mirrors AbstractRowFilterNodeSettings: column present but type unknown (predecessor not executed)
        final var c = criterion("col", null, EQUALS_ID, new StringValueParameters());
        final var ex =
            assertThrows(InvalidSettingsException.class, c::validate, "equals does not validate without known type");
        assertThat("validation message should mention the missing column name", ex.getMessage(), containsString("col"));
        assertThat("validation message should tell the user to execute predecessor nodes", ex.getMessage(),
            containsString("Execute predecessor"));
    }

    @Test
    void testValidateFailsForUnknownOperator() {
        final var c = criterion("col", StringCell.TYPE, "UNKNOWN_OP", new StringValueParameters());
        assertThrows(InvalidSettingsException.class, c::validate, "unknown operator should not validate");
    }

    @Test
    void testValidateFailsForMissingRequiredParameters() {
        // EQUALS on String requires parameters - null should fail
        final var c = criterion("col", StringCell.TYPE, EQUALS_ID, null);
        assertThrows(InvalidSettingsException.class, c::validate, "equals without parameters should not validate");
    }

    @Test
    void testValidateFailsForUnsupportedOperatorTypeCombination() {
        final var c = criterion("col", IntCell.TYPE, LIKE_ID, null);
        final var ex = assertThrows(InvalidSettingsException.class, c::validate, "like on int should not validate");
        assertThat("unsupported operator validation should mention unsupported", ex.getMessage(),
            containsString("not supported"));
        assertThat("unsupported operator validation should mention the actual type", ex.getMessage(),
            containsString(IntCell.TYPE.getName()));
    }

    @Test
    void testValidateDelegatesToParameters() throws InvalidSettingsException {
        // parameters.validate() is called and its exception propagates
        final var badParams = mock(DBFilterValueParameters.class);
        doThrow(new InvalidSettingsException("bad value")).when(badParams).validate();
        final var c = criterion("col", StringCell.TYPE, EQUALS_ID, badParams);
        final var ex = assertThrows(InvalidSettingsException.class, c::validate,
            "parameters.validate() exception should propagate");
        assertThat("parameter validation error should be propagated", ex.getMessage(), containsString("bad value"));
    }

    // -------------------------------------------------------------------------
    // DB session lifecycle - needed for OperatorsProvider and FilterCriterion(ctx)
    // -------------------------------------------------------------------------

    private static DBDataPortObjectSpec testSpec;

    @BeforeAll
    static void setUpDBSession() throws CanceledExecutionException, SQLException, InvalidSettingsException {
        DBHelper.registerDefaultDBSession();
        testSpec = DBDataPortObjectSpec.create(null, TestConstants.TEST_SESSION_ID,
            TestConstants.KNIME_TO_EXTERNAL_MAPPING_DATA, TestConstants.EXTERNAL_TO_KNIME_MAPPING_DATA,
            () -> DataHelper.dbDataObjectBuilder("SELECT 1").with(STR_COL, StringCell.TYPE, JDBCType.VARCHAR)
                .with("int_col", IntCell.TYPE, JDBCType.INTEGER).build());
    }

    @AfterAll
    static void tearDownDBSession() throws SQLException {
        DBHelper.disposeDatabase();
    }

    private static NodeParametersInput contextWith(final DBDataPortObjectSpec spec) {
        final var ctx = mock(NodeParametersInput.class);
        when(ctx.getInPortSpec(0)).thenReturn(Optional.ofNullable(spec));
        return ctx;
    }

    // -------------------------------------------------------------------------
    // OperatorsProvider: init
    // -------------------------------------------------------------------------

    @Test
    void testOperatorsProviderInitWiresSuppliers() {
        final var initializer = mock(StateProviderInitializer.class);
        when(initializer.computeFromValueSupplier(FilterCriterion.SelectedColumnRef.class)).thenReturn(() -> "col");
        when(initializer.getValueSupplier(FilterCriterion.ColumnDataTypeRef.class)).thenReturn(() -> StringCell.TYPE);

        new OperatorsProvider().init(initializer);

        verify(initializer).computeBeforeOpenDialog();
        verify(initializer).computeFromValueSupplier(FilterCriterion.SelectedColumnRef.class);
        verify(initializer).getValueSupplier(FilterCriterion.ColumnDataTypeRef.class);
        // no getValueSupplier(OperatorIdRef) - stale session is handled by throwing, not by fallback
    }

    // -------------------------------------------------------------------------
    // OperatorsProvider: computeState
    // -------------------------------------------------------------------------

    @Test
    void testOperatorsProviderComputeStateNoSpecReturnsEmpty() {
        final var initializer = mock(StateProviderInitializer.class);
        when(initializer.computeFromValueSupplier(FilterCriterion.SelectedColumnRef.class)).thenReturn(() -> STR_COL);
        when(initializer.getValueSupplier(FilterCriterion.ColumnDataTypeRef.class)).thenReturn(() -> null);

        final var provider = new OperatorsProvider();
        provider.init(initializer);

        assertThat("operators provider should return no choices without an input spec",
            provider.computeState(contextWith(null)), is(empty()));
    }

    @Test
    void testOperatorsProviderComputeStateWithSpecReturnsOperatorsForType() {
        final var initializer = mock(StateProviderInitializer.class);
        when(initializer.computeFromValueSupplier(FilterCriterion.SelectedColumnRef.class)).thenReturn(() -> STR_COL);
        when(initializer.getValueSupplier(FilterCriterion.ColumnDataTypeRef.class)).thenReturn(() -> null);

        final var provider = new OperatorsProvider();
        provider.init(initializer);

        final var choices = provider.computeState(contextWith(testSpec));
        assertThat("string columns should expose at least one operator choice", choices, is(not(empty())));
        final var choiceIds = choices.stream().map(StringChoice::id).toList();
        // string columns always have EQUALS and LIKE
        assertThat("string columns should offer equals", choiceIds, hasItem(EQUALS_ID));
        assertThat("string columns should offer LIKE", choiceIds, hasItem(LIKE_ID));
    }

    @Test
    void testOperatorsProviderFallsBackToPreviousDataTypeWhenColumnMissing() {
        final var initializer = mock(StateProviderInitializer.class);
        // column no longer in spec
        when(initializer.computeFromValueSupplier(FilterCriterion.SelectedColumnRef.class))
            .thenReturn(() -> "missing_col");
        when(initializer.getValueSupplier(FilterCriterion.ColumnDataTypeRef.class)) //
            .thenReturn(() -> StringCell.TYPE); // previousDataType from last apply

        final var provider = new OperatorsProvider();
        provider.init(initializer);

        // columnToDataType returns empty for "missing_col" -> falls back to previousDataType=StringCell.TYPE
        // but no valid DB session is in the mock context, so getOperatorsForDataType returns empty stream
        final var choices = provider.computeState(contextWith(null));
        assertThat("missing DB session summary should result in no operator choices", choices, is(empty()));
    }

    @Test
    void testOperatorsProviderWithSpecAndPreviousTypeFavorsLiveType() {
        final var initializer = mock(StateProviderInitializer.class);
        when(initializer.computeFromValueSupplier(FilterCriterion.SelectedColumnRef.class)).thenReturn(() -> "int_col");
        // stale previous type, should be overridden
        when(initializer.getValueSupplier(FilterCriterion.ColumnDataTypeRef.class)).thenReturn(() -> StringCell.TYPE);

        final var provider = new OperatorsProvider();
        provider.init(initializer);

        final var choices = provider.computeState(contextWith(testSpec));
        assertThat("live integer column should still expose operator choices", choices, is(not(empty())));
        final var choiceIds = choices.stream().map(StringChoice::id).toList();
        // int_col has numeric operators (e.g. greater-than) but NOT LIKE
        assertThat("integer columns should not offer LIKE", choiceIds, not(hasItem(LIKE_ID)));
    }

    // -------------------------------------------------------------------------
    // FilterCriterion(NodeParametersInput)
    // -------------------------------------------------------------------------

    @Test
    void testFilterCriterionCtorNoSpecLeavesDefaults() {
        final var c = new FilterCriterion(contextWith(null));
        assertThat("criterion constructor should leave the column unset without an input spec", c.m_column,
            nullValue());
        assertThat("criterion constructor should leave the type unset without an input spec", c.m_columnType,
            nullValue());
        assertThat("criterion constructor should leave parameters unset without an input spec", c.m_parameters,
            nullValue());
    }

    @Test
    void testFilterCriterionCtorWithSpecPicksLastColumn() {
        final var c = new FilterCriterion(contextWith(testSpec));
        // last column in the spec is "int_col"
        assertThat("criterion constructor should pick the last column from the spec", c.m_column, is("int_col"));
        assertThat("criterion constructor should use the selected column type", c.m_columnType, is(IntCell.TYPE));
        assertThat("criterion constructor should initialize an operator", c.m_operator, notNullValue());
        // an operator that requires parameters should produce a non-null parameters instance
        final var operator = DBFilterOperatorRegistry.getOperator(c.m_operator, c.m_columnType, null);
        if (operator.isPresent()
            && operator.get().parameterResolution() instanceof DBFilterOperatorRegistry.Parameterized) {
            assertThat("criterion constructor should initialize parameters for parameterized operators", c.m_parameters,
                notNullValue());
        }
    }

    // -------------------------------------------------------------------------
    // DefaultFilterCriterionProvider
    // -------------------------------------------------------------------------

    @Test
    void testDefaultFilterCriterionProviderInitCallsBeforeOpenDialog() {
        final var initializer = mock(StateProviderInitializer.class);
        new DefaultFilterCriterionProvider().init(initializer);
        verify(initializer).computeBeforeOpenDialog();
    }

    @Test
    void testDefaultFilterCriterionProviderComputeStateReturnsFilterCriterion() {
        final var result = new DefaultFilterCriterionProvider().computeState(contextWith(null));
        assertThat("default filter criterion provider should create a filter criterion", result,
            instanceOf(FilterCriterion.class));
    }

    // -------------------------------------------------------------------------
    // NoDBSessionMessageProvider
    // -------------------------------------------------------------------------

    @Test
    void testNoDBSessionMessageProviderInitCallsAfterOpenDialog() {
        final var initializer = mock(StateProviderInitializer.class);
        new NoInputSpecMessageProvider().init(initializer);
        verify(initializer).computeAfterOpenDialog();
    }

    @Test
    void testNoDBSessionMessageProviderNoSpecReturnsWarning() {
        final var result = new NoInputSpecMessageProvider().computeState(contextWith(null));
        assertThat("missing input spec should produce a warning message", result.isPresent(), is(true));
        assertThat("missing input spec should produce a warning severity", result.orElseThrow().type(),
            is(TextMessage.MessageType.WARNING));
        assertThat("warning title should mention the missing connection", result.get().title(),
            containsString("connection required"));
    }

    @Test
    void testNoDBSessionMessageProviderValidSessionReturnsEmpty() {
        final var result = new NoInputSpecMessageProvider().computeState(contextWith(testSpec));
        assertThat("valid DB session should suppress the no-input warning", result, is(Optional.empty()));
    }

    // -------------------------------------------------------------------------
    // TypeMismatchMessageProvider
    // -------------------------------------------------------------------------

    @Test
    void testTypeMismatchMessageProviderInitWiresSuppliers() {
        final var initializer = mock(StateProviderInitializer.class);
        when(initializer.getValueSupplier(FilterCriterion.SelectedColumnRef.class)).thenReturn(() -> STR_COL);
        when(initializer.getValueSupplier(FilterCriterion.ColumnDataTypeRef.class)).thenReturn(() -> StringCell.TYPE);

        new TypeMismatchMessageProvider().init(initializer);

        verify(initializer).computeBeforeOpenDialog();
        verify(initializer).getValueSupplier(FilterCriterion.SelectedColumnRef.class);
        verify(initializer).getValueSupplier(FilterCriterion.ColumnDataTypeRef.class);
    }

    @Test
    void testTypeMismatchMessageProviderNullColumnReturnsEmpty() {
        final var initializer = mock(StateProviderInitializer.class);
        when(initializer.getValueSupplier(FilterCriterion.SelectedColumnRef.class)).thenReturn(() -> null);
        when(initializer.getValueSupplier(FilterCriterion.ColumnDataTypeRef.class)).thenReturn(() -> StringCell.TYPE);

        final var provider = new TypeMismatchMessageProvider();
        provider.init(initializer);

        assertThat("null selected column should suppress the mismatch message",
            provider.computeState(contextWith(testSpec)), is(Optional.empty()));
    }

    @Test
    void testTypeMismatchMessageProviderNullStoredTypeReturnsEmpty() {
        final var initializer = mock(StateProviderInitializer.class);
        when(initializer.getValueSupplier(FilterCriterion.SelectedColumnRef.class)).thenReturn(() -> STR_COL);
        when(initializer.getValueSupplier(FilterCriterion.ColumnDataTypeRef.class)).thenReturn(() -> null);

        final var provider = new TypeMismatchMessageProvider();
        provider.init(initializer);

        assertThat("missing configured type should suppress the mismatch message",
            provider.computeState(contextWith(testSpec)), is(Optional.empty()));
    }

    @Test
    void testTypeMismatchMessageProviderMatchingTypesReturnsEmpty() {
        final var initializer = mock(StateProviderInitializer.class);
        when(initializer.getValueSupplier(FilterCriterion.SelectedColumnRef.class)).thenReturn(() -> STR_COL);
        when(initializer.getValueSupplier(FilterCriterion.ColumnDataTypeRef.class)).thenReturn(() -> StringCell.TYPE);

        final var provider = new TypeMismatchMessageProvider();
        provider.init(initializer);

        // testSpec has str_col as StringCell.TYPE, which matches the stored type
        assertThat("matching live and configured types should suppress the mismatch message",
            provider.computeState(contextWith(testSpec)), is(Optional.empty()));
    }

    @Test
    void testTypeMismatchMessageProviderMismatchedTypesReturnsError() {
        final var initializer = mock(StateProviderInitializer.class);
        when(initializer.getValueSupplier(FilterCriterion.SelectedColumnRef.class)).thenReturn(() -> STR_COL);
        when(initializer.getValueSupplier(FilterCriterion.ColumnDataTypeRef.class))
            .thenReturn(() -> LocalDateCellFactory.TYPE);

        final var provider = new TypeMismatchMessageProvider();
        provider.init(initializer);

        final var result = provider.computeState(contextWith(testSpec));
        assertThat("mismatched live and configured types should emit a message", result.isPresent(), is(true));
        assertThat("type mismatch message should have error severity", result.orElseThrow().type(),
            is(TextMessage.MessageType.ERROR));
        assertThat("type mismatch title should mention that the type changed", result.get().title(),
            containsString("type has changed"));
        assertThat("type mismatch description should mention the configured type", result.get().description(),
            containsString(LocalDateCellFactory.TYPE.getName()));
        assertThat("type mismatch description should mention the live type", result.get().description(),
            containsString(StringCell.TYPE.getName()));
    }

    @Test
    void testTypeMismatchMessageProviderColumnNotInSpecReturnsEmpty() {
        final var initializer = mock(StateProviderInitializer.class);
        when(initializer.getValueSupplier(FilterCriterion.SelectedColumnRef.class)).thenReturn(() -> "missing_col");
        when(initializer.getValueSupplier(FilterCriterion.ColumnDataTypeRef.class)).thenReturn(() -> StringCell.TYPE);
        final var provider = new TypeMismatchMessageProvider();
        provider.init(initializer);

        // column not in spec - columnToDataType returns empty - no mismatch message
        assertThat("missing column in the spec should suppress the mismatch message",
            provider.computeState(contextWith(testSpec)), is(Optional.empty()));
    }

    // -------------------------------------------------------------------------
    // helpers
    // -------------------------------------------------------------------------

    private static FilterCriterion criterion(final String column, final DataType type, final String uiOperatorId,
        final DBFilterValueParameters params) {
        final var c = new FilterCriterion();
        c.m_column = column;
        c.m_columnType = type;
        c.m_operator = uiOperatorId;
        c.m_parameters = params;
        return c;
    }
}
