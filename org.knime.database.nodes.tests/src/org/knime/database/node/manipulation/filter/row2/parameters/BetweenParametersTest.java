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
package org.knime.database.node.manipulation.filter.row2.parameters;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.arrayContaining;
import static org.hamcrest.Matchers.instanceOf;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.knime.core.data.DataCell;
import org.knime.core.data.DataType;
import org.knime.core.data.DataValue;
import org.knime.core.data.StringValue;
import org.knime.core.data.def.DoubleCell;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.LongCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.InvalidSettingsException;

/**
 * Tests stash behavior of {@link BetweenParameters} implementations.
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 */
class BetweenParametersTest {

    static Stream<Arguments> roundTripParameters() {
        return Stream
            .of(Arguments.of(new BetweenParameters.IntParameters(), (Consumer<BetweenParameters.IntParameters>)p -> {
                p.m_lowerBound = 1;
                p.m_upperBound = 9;
            }, "1", "9"),
                Arguments.of(new BetweenParameters.LongParameters(), (Consumer<BetweenParameters.LongParameters>)p -> {
                    p.m_lowerBound = 12L;
                    p.m_upperBound = 34L;
                }, "12", "34"), Arguments.of(new BetweenParameters.DoubleParameters(),
                    (Consumer<BetweenParameters.DoubleParameters>)p -> {
                        p.m_lowerBound = 1.25;
                        p.m_upperBound = 9.75;
                    }, "1.25", "9.75"),
                Arguments.of(new BetweenParameters.StringParameters(),
                    (Consumer<BetweenParameters.StringParameters>)p -> {
                        p.m_lowerBound = "alpha";
                        p.m_upperBound = "omega";
                    }, "alpha", "omega"));
    }

    @ParameterizedTest
    @MethodSource("roundTripParameters")
    <T extends BetweenParameters> void testStashRoundTripViaStrings(final T parameters, final Consumer<T> initializer,
        final String expectedLower, final String expectedUpper) {
        initializer.accept(parameters);

        final var stashed = parameters.stash();

        assertThat("stash should contain two StringCells", stashed,
            arrayContaining(instanceOf(StringCell.class), instanceOf(StringCell.class)));
        assertThat("stash should preserve the lower bound", ((StringValue)stashed[0]).getStringValue(),
            is(expectedLower));
        assertThat("stash should preserve the upper bound", ((StringValue)stashed[1]).getStringValue(),
            is(expectedUpper));

        final var restored = newEmptyInstance(parameters);
        restored.applyStash(stashed);

        assertThat("applyStash should restore the lower bound", ((StringValue)restored.stash()[0]).getStringValue(),
            is(expectedLower));
        assertThat("applyStash should restore the upper bound", ((StringValue)restored.stash()[1]).getStringValue(),
            is(expectedUpper));
    }

    static Stream<Arguments> stringStashTargets() {
        return Stream.of(
            Arguments.of((Supplier<BetweenParameters.IntParameters>)BetweenParameters.IntParameters::new, "2", "7"),
            Arguments.of((Supplier<BetweenParameters.LongParameters>)BetweenParameters.LongParameters::new, "20", "70"),
            Arguments.of((Supplier<BetweenParameters.DoubleParameters>)BetweenParameters.DoubleParameters::new, "2.5",
                "7.5"),
            Arguments.of((Supplier<BetweenParameters.StringParameters>)BetweenParameters.StringParameters::new, "beta",
                "theta"));
    }

    @ParameterizedTest
    @MethodSource("stringStashTargets")
    <T extends BetweenParameters> void testApplyStashFromStringCells(final Supplier<T> supplier, final String lower,
        final String upper) {
        final var parameters = supplier.get();

        parameters.applyStash(new DataValue[]{new StringCell(lower), new StringCell(upper)});

        final var stashed = parameters.stash();
        assertThat("applyStash should read the lower bound from StringCells", ((StringValue)stashed[0]).getStringValue(),
            is(lower));
        assertThat("applyStash should read the upper bound from StringCells", ((StringValue)stashed[1]).getStringValue(),
            is(upper));
    }

    @Test
    void testCheckBoundsAllowsEqualBounds() {
        assertDoesNotThrow(() -> BetweenParameters.checkBounds(4, 4),
            "equal bounds should be accepted by BetweenParameters.checkBounds");
    }

    @Test
    void testCheckBoundsRejectsInvalidBounds() {
        assertThrows(InvalidSettingsException.class, () -> BetweenParameters.checkBounds(5, 4),
            "lower bound greater than upper bound should throw");
    }

    @Test
    void testNumericApplyStashIgnoresInvalidStrings() {
        final var parameters = new BetweenParameters.IntParameters();
        parameters.m_lowerBound = 2;
        parameters.m_upperBound = 7;

        parameters.applyStash(new DataValue[]{new StringCell("nope"), new StringCell("9")});

        assertThat("invalid lower-bound input should leave the previous lower bound unchanged",
            parameters.getLowerBound(), is((DataCell)new IntCell(2)));
        assertThat("invalid stash input should leave the previous upper bound unchanged", parameters.getUpperBound(),
            is((DataCell)new IntCell(7)));
    }

    @Test
    void testStringApplyStashIgnoresNonStringValues() {
        final var parameters = new BetweenParameters.StringParameters();
        parameters.m_lowerBound = "alpha";
        parameters.m_upperBound = "omega";

        parameters.applyStash(new DataValue[]{new IntCell(1), new StringCell("beta")});

        assertThat("non-string stash input should leave the previous lower bound unchanged",
            ((StringValue)parameters.stash()[0]).getStringValue(), is("alpha"));
        assertThat("non-string stash input should leave the previous upper bound unchanged",
            ((StringValue)parameters.stash()[1]).getStringValue(), is("omega"));
    }

    static Stream<Arguments> typedParameters() {
        return Stream.of(
            Arguments.of(new BetweenParameters.IntParameters(), "2", "7", IntCell.TYPE, new IntCell(2), new IntCell(7)),
            Arguments.of(new BetweenParameters.LongParameters(), "20", "70", LongCell.TYPE, new LongCell(20L),
                new LongCell(70L)),
            Arguments.of(new BetweenParameters.DoubleParameters(), "2.5", "7.5", DoubleCell.TYPE, new DoubleCell(2.5),
                new DoubleCell(7.5)),
            Arguments.of(new BetweenParameters.StringParameters(), "alpha", "omega", StringCell.TYPE,
                new StringCell("alpha"), new StringCell("omega")));
    }

    @ParameterizedTest
    @MethodSource("typedParameters")
    void testTypedParametersExposeTypeBoundsAndStash(final BetweenParameters parameters, final String lower,
        final String upper, final DataType expectedType, final DataCell expectedLower, final DataCell expectedUpper)
        throws Exception {
        parameters.applyStash(new DataValue[]{new StringCell(lower), new StringCell(upper)});

        assertThat("typed parameters should expose the expected specific type", parameters.getSpecificType(),
            is(expectedType));
        assertThat("typed parameters should expose the expected lower bound", parameters.getLowerBound(),
            is(expectedLower));
        assertThat("typed parameters should expose the expected upper bound", parameters.getUpperBound(),
            is(expectedUpper));
        assertThat("typed parameters should serialize to the expected string values", parameters.toStringValues(),
            arrayContaining(lower, upper));
        assertThat("typed parameters should stash the expected string cells", parameters.stash(),
            arrayContaining(new StringCell(lower), new StringCell(upper)));
        assertDoesNotThrow(parameters::validate,
            "validated BETWEEN parameters should accept the applied lower/upper bounds");
    }

    @SuppressWarnings("unchecked")
    private static <T extends BetweenParameters> T newEmptyInstance(final T parameters) {
        if (parameters instanceof BetweenParameters.IntParameters) {
            return (T)new BetweenParameters.IntParameters();
        } else if (parameters instanceof BetweenParameters.LongParameters) {
            return (T)new BetweenParameters.LongParameters();
        } else if (parameters instanceof BetweenParameters.DoubleParameters) {
            return (T)new BetweenParameters.DoubleParameters();
        } else if (parameters instanceof BetweenParameters.StringParameters) {
            return (T)new BetweenParameters.StringParameters();
        }
        throw new IllegalArgumentException("Unsupported parameters class: " + parameters.getClass());
    }
}
