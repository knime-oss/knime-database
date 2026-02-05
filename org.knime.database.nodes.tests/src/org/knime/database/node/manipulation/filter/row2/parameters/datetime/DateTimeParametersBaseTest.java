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
 */
package org.knime.database.node.manipulation.filter.row2.parameters.datetime;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.arrayContaining;
import static org.hamcrest.Matchers.instanceOf;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.knime.core.data.DataCell;
import org.knime.core.data.DataType;
import org.knime.core.data.DataValue;
import org.knime.core.data.StringValue;
import org.knime.core.data.def.StringCell;
import org.knime.core.data.time.localdate.LocalDateCellFactory;
import org.knime.core.data.time.localdate.LocalDateValue;
import org.knime.core.data.time.localdatetime.LocalDateTimeCellFactory;
import org.knime.core.data.time.localdatetime.LocalDateTimeValue;
import org.knime.core.data.time.localtime.LocalTimeCellFactory;
import org.knime.core.data.time.localtime.LocalTimeValue;

/**
 * Tests stash behavior of date/time filter value parameters.
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 */
class DateTimeParametersBaseTest {

    static Stream<Arguments> dateTimeCells() {
        return Stream.of(
            Arguments.of(LocalDateCellFactory.create(LocalDate.of(2026, 3, 24)), LocalDateCellFactory.TYPE,
                "2026-03-24"),
            Arguments.of(LocalDateTimeCellFactory.create(LocalDateTime.of(2026, 3, 24, 12, 34, 56)),
                LocalDateTimeCellFactory.TYPE, "2026-03-24 12:34:56"),
            Arguments.of(LocalTimeCellFactory.create(LocalTime.of(12, 34, 56)), LocalTimeCellFactory.TYPE, "12:34:56"));
    }

    @ParameterizedTest
    @MethodSource("dateTimeCells")
    void testCellStashStringRoundTrip(final DataCell cell, final DataType type, final String expectedString) {
        final var stashString = DateTimeParametersBase.cellToStashString(cell);

        assertThat(stashString, is(expectedString));

        final var restored = DateTimeParametersBase.cellFromStashString(stashString, type);
        assertThat(restored, notNullValue());
        assertThat(DateTimeParametersBase.cellToStashString(restored), is(expectedString));
    }

    static Stream<Arguments> invalidCellStrings() {
        return Stream.of(Arguments.of("not-a-date", LocalDateCellFactory.TYPE),
            Arguments.of("not-a-datetime", LocalDateTimeCellFactory.TYPE),
            Arguments.of("not-a-time", LocalTimeCellFactory.TYPE), Arguments.of("2026-03-24", StringCell.TYPE));
    }

    @ParameterizedTest
    @MethodSource("invalidCellStrings")
    void testCellFromStashStringReturnsNullOnInvalidInput(final String value, final DataType type) {
        assertThat(DateTimeParametersBase.cellFromStashString(value, type), nullValue());
    }

    static Stream<Arguments> valueParameters() {
        return Stream.of(Arguments.of(new LocalDateValueParameters(), (Consumer<LocalDateValueParameters>)p -> {
            p.m_value = LocalDate.of(2026, 3, 24);
        }, "2026-03-24"),
            Arguments.of(new LocalDateTimeValueParameters(), (Consumer<LocalDateTimeValueParameters>)p -> {
                p.m_value = LocalDateTime.of(2026, 3, 24, 12, 34, 56);
            }, "2026-03-24 12:34:56"),
            Arguments.of(new LocalTimeValueParameters(), (Consumer<LocalTimeValueParameters>)p -> {
                p.m_value = LocalTime.of(12, 34, 56);
            }, "12:34:56"));
    }

    @ParameterizedTest
    @MethodSource("valueParameters")
    <T extends DateTimeValueParametersBase> void testValueParametersStashRoundTrip(final T parameters,
        final Consumer<T> initializer, final String expectedString) {
        initializer.accept(parameters);

        final var stashed = assertSingleStringStash(parameters.stash(), expectedString);

        final var restored = newEmptyValueInstance(parameters);
        restored.applyStash(stashed);

        assertSingleStringStash(restored.stash(), expectedString);
    }

    static Stream<Arguments> valueParameterStrings() {
        return Stream.of(Arguments.of((Supplier<LocalDateValueParameters>)LocalDateValueParameters::new, "2026-03-24"),
            Arguments.of((Supplier<LocalDateTimeValueParameters>)LocalDateTimeValueParameters::new,
                "2026-03-24 12:34:56"),
            Arguments.of((Supplier<LocalTimeValueParameters>)LocalTimeValueParameters::new, "12:34:56"));
    }

    @ParameterizedTest
    @MethodSource("valueParameterStrings")
    <T extends DateTimeValueParametersBase> void testValueParametersApplyStashFromString(final Supplier<T> supplier,
        final String stashedValue) {
        final var parameters = supplier.get();

        parameters.applyStash(new DataValue[]{new StringCell(stashedValue)});

        assertSingleStringStash(parameters.stash(), stashedValue);
    }

    static Stream<Arguments> betweenParameters() {
        return Stream.of(Arguments.of(new LocalDateBetweenParameters(), (Consumer<LocalDateBetweenParameters>)p -> {
            p.m_lowerBound = LocalDate.of(2026, 3, 24);
            p.m_upperBound = LocalDate.of(2026, 3, 25);
        }, "2026-03-24", "2026-03-25"),
            Arguments.of(new LocalDateTimeBetweenParameters(), (Consumer<LocalDateTimeBetweenParameters>)p -> {
                p.m_lowerBound = LocalDateTime.of(2026, 3, 24, 12, 34, 56);
                p.m_upperBound = LocalDateTime.of(2026, 3, 24, 13, 0, 0);
            }, "2026-03-24 12:34:56", "2026-03-24 13:00:00"),
            Arguments.of(new LocalTimeBetweenParameters(), (Consumer<LocalTimeBetweenParameters>)p -> {
                p.m_lowerBound = LocalTime.of(12, 34, 56);
                p.m_upperBound = LocalTime.of(13, 0, 0);
            }, "12:34:56", "13:00:00"));
    }

    @ParameterizedTest
    @MethodSource("betweenParameters")
    <T extends DateTimeBetweenParametersBase> void testBetweenParametersStashRoundTrip(final T parameters,
        final Consumer<T> initializer, final String expectedLower, final String expectedUpper) {
        initializer.accept(parameters);

        final var stashed = assertTwoStringStash(parameters.stash(), expectedLower, expectedUpper);

        final var restored = newEmptyBetweenInstance(parameters);
        restored.applyStash(stashed);

        assertTwoStringStash(restored.stash(), expectedLower, expectedUpper);
    }

    static Stream<Arguments> betweenParameterStrings() {
        return Stream.of(
            Arguments.of((Supplier<LocalDateBetweenParameters>)LocalDateBetweenParameters::new, "2026-03-24",
                "2026-03-25"),
            Arguments.of((Supplier<LocalDateTimeBetweenParameters>)LocalDateTimeBetweenParameters::new,
                "2026-03-24 12:34:56", "2026-03-24 13:00:00"),
            Arguments.of((Supplier<LocalTimeBetweenParameters>)LocalTimeBetweenParameters::new, "12:34:56",
                "13:00:00"));
    }

    @ParameterizedTest
    @MethodSource("betweenParameterStrings")
    <T extends DateTimeBetweenParametersBase> void
        testBetweenParametersApplyStashFromStrings(final Supplier<T> supplier, final String lower, final String upper) {
        final var parameters = supplier.get();

        parameters.applyStash(new DataValue[]{new StringCell(lower), new StringCell(upper)});

        assertTwoStringStash(parameters.stash(), lower, upper);
    }

    @ParameterizedTest
    @MethodSource("valueParameterStrings")
    <T extends DateTimeValueParametersBase> void
        testValueParametersExposeTypedCellAfterApplyStash(final Supplier<T> supplier, final String stashedValue) {
        final var parameters = supplier.get();
        parameters.applyStash(new DataValue[]{new StringCell(stashedValue)});

        if (parameters instanceof LocalDateValueParameters) {
            assertThat(((LocalDateValue)parameters.toCell()).getLocalDate(), is(LocalDate.parse(stashedValue)));
        } else if (parameters instanceof LocalDateTimeValueParameters) {
            assertThat(((LocalDateTimeValue)parameters.toCell()).getLocalDateTime(),
                is(LocalDateTime.parse(stashedValue.replace(' ', 'T'))));
        } else if (parameters instanceof LocalTimeValueParameters) {
            assertThat(((LocalTimeValue)parameters.toCell()).getLocalTime(), is(LocalTime.parse(stashedValue)));
        }
    }

    private static DataValue[] assertSingleStringStash(final DataValue[] stashed, final String expectedString) {
        assertThat(stashed, arrayContaining(instanceOf(StringCell.class)));
        assertThat(((StringValue)stashed[0]).getStringValue(), is(expectedString));
        return stashed;
    }

    private static DataValue[] assertTwoStringStash(final DataValue[] stashed, final String expectedLower,
        final String expectedUpper) {
        assertThat(stashed, arrayContaining(instanceOf(StringCell.class), instanceOf(StringCell.class)));
        assertThat(((StringValue)stashed[0]).getStringValue(), is(expectedLower));
        assertThat(((StringValue)stashed[1]).getStringValue(), is(expectedUpper));
        return stashed;
    }

    @SuppressWarnings("unchecked")
    private static <T extends DateTimeValueParametersBase> T newEmptyValueInstance(final T parameters) {
        if (parameters instanceof LocalDateValueParameters) {
            return (T)new LocalDateValueParameters();
        } else if (parameters instanceof LocalDateTimeValueParameters) {
            return (T)new LocalDateTimeValueParameters();
        } else if (parameters instanceof LocalTimeValueParameters) {
            return (T)new LocalTimeValueParameters();
        }
        throw new IllegalArgumentException("Unsupported parameters class: " + parameters.getClass());
    }

    @SuppressWarnings("unchecked")
    private static <T extends DateTimeBetweenParametersBase> T newEmptyBetweenInstance(final T parameters) {
        if (parameters instanceof LocalDateBetweenParameters) {
            return (T)new LocalDateBetweenParameters();
        } else if (parameters instanceof LocalDateTimeBetweenParameters) {
            return (T)new LocalDateTimeBetweenParameters();
        } else if (parameters instanceof LocalTimeBetweenParameters) {
            return (T)new LocalTimeBetweenParameters();
        }
        throw new IllegalArgumentException("Unsupported parameters class: " + parameters.getClass());
    }
}
