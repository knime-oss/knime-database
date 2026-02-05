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

import java.util.function.Supplier;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.knime.core.data.DataValue;
import org.knime.core.data.def.BooleanCell;
import org.knime.core.data.def.DoubleCell;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.LongCell;
import org.knime.core.data.def.StringCell;

/**
 * Tests stash and SQL rendering behavior of single-value filter parameters.
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 */
class SingleValueParametersTest {

    static Stream<Arguments> stringBackedParameters() {
        return Stream.of(
            Arguments.of((Supplier<DoubleValueParameters>)DoubleValueParameters::new, new StringCell("2.5"), "2.5"),
            Arguments.of((Supplier<RLikeParameters>)RLikeParameters::new, new StringCell("a.*b"), "a.*b"));
    }

    @ParameterizedTest
    @MethodSource("stringBackedParameters")
    <T extends DBFilterValueParameters> void testStringBackedParametersRoundTrip(final Supplier<T> supplier,
        final DataValue stashedValue, final String expectedValue) throws Exception {
        final var parameters = supplier.get();

        parameters.applyStash(new DataValue[]{stashedValue});

        assertThat(parameters.toStringValues(), arrayContaining(expectedValue));
        assertThat(parameters.stash(), arrayContaining(new StringCell(expectedValue)));
    }

    @Test
    void testRLikeApplyStashIgnoresNonString() throws Exception {
        final var parameters = new RLikeParameters();
        parameters.m_pattern = "initial";

        parameters.applyStash(new DataValue[]{BooleanCell.TRUE});

        assertThat(parameters.toStringValues(), arrayContaining("initial"));
    }

    static Stream<Arguments> stringValueInputs() {
        return Stream.of(Arguments.of(new IntCell(5), "5"), Arguments.of(new LongCell(6L), "6"),
            Arguments.of(BooleanCell.FALSE, "false"));
    }

    @ParameterizedTest
    @MethodSource("stringValueInputs")
    void testStringApplyStashFromSupportedTypes(final DataValue value, final String expectedString) throws Exception {
        final var parameters = new StringValueParameters();

        parameters.applyStash(new DataValue[]{value});

        assertThat(parameters.toStringValues(), arrayContaining(expectedString));
    }

    @Test
    void testStringApplyStashIgnoresUnsupportedType() throws Exception {
        final var parameters = new StringValueParameters();
        parameters.m_value = "keep";

        parameters.applyStash(new DataValue[]{new DoubleCell(4.2)});

        assertThat(parameters.toStringValues(), arrayContaining("keep"));
    }

    @Test
    void testBooleanToStringValuesAndStash() throws Exception {
        final var parameters = new BooleanValueParameters();
        parameters.m_value = BooleanValueParameters.BooleanChoice.FALSE;

        assertThat(parameters.toStringValues(), arrayContaining("false"));
        assertThat(parameters.stash(), arrayContaining(BooleanCell.FALSE));
    }

    @Test
    void testBooleanApplyStashFromBooleanCell() throws Exception {
        final var parameters = new BooleanValueParameters();
        parameters.applyStash(new DataValue[]{BooleanCell.FALSE});

        assertThat(parameters.toStringValues(), arrayContaining("false"));
    }

    @Test
    void testBooleanApplyStashIgnoresNonBooleanValue() throws Exception {
        final var parameters = new BooleanValueParameters();
        parameters.m_value = BooleanValueParameters.BooleanChoice.TRUE;

        parameters.applyStash(new DataValue[]{new StringCell("false")});

        assertThat(parameters.toStringValues(), arrayContaining("true"));
    }

}
