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
package org.knime.database.node.manipulation.filter.parameters;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.arrayContaining;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.knime.core.data.def.DoubleCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.InvalidSettingsException;

/**
 * Tests converter-based string rendering for {@link DBFilterValueParameters} and its package-private helpers in
 * {@link DBFilterCellConverter}.
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 */
class DBFilterValueParametersTest {

    @Test
    void testCellsToStringsConvertsHomogeneousCells() throws Exception {
        assertThat(DBFilterValueParameters.cellsToStrings(StringCell.TYPE, new StringCell("a"), new StringCell("b")),
            arrayContaining("a", "b"));
    }

    // -- DBFilterCellConverter.converterFromDataCell --

    @Nested
    class ConverterFromDataCellTest {

        @Test
        void testKnownTypeReturnsConverter() {
            assertTrue(DBFilterCellConverter.converterFromDataCell(StringCell.TYPE).isPresent(),
                "Converter for String type should be present");
        }

        @Test
        void testKnownNumericTypeReturnsConverter() {
            assertTrue(DBFilterCellConverter.converterFromDataCell(DoubleCell.TYPE).isPresent(),
                "Converter for numeric type should be present");
        }
    }

    // -- DBFilterCellConverter.toUnpacked --

    @Nested
    class ToUnpackedTest {

        @Test
        void testTopLevelMessageIsUsed() {
            final var result = DBFilterCellConverter.toUnpacked(new RuntimeException("top-level message"));
            assertThat(result.getMessage(), is("top-level message"));
        }

        @Test
        void testFirstNonBlankMessageInCauseChainIsUsed() {
            final var cause = new RuntimeException("root cause message");
            final var wrapper = new RuntimeException((String)null, cause); // explicit null message
            final var result = DBFilterCellConverter.toUnpacked(wrapper);
            assertThat(result.getMessage(), is("root cause message"));
        }

        @Test
        void testNoMessageAnywhereWrapsOriginalException() {
            final var original = new RuntimeException((String)null);
            assertSame(original, DBFilterCellConverter.toUnpacked(original).getCause(),
                "Original exception should be wrapped as cause when no message exists anywhere");
        }

        @Test
        void testBlankMessageIsSkipped() {
            final var cause = new RuntimeException("meaningful");
            final var wrapper = new RuntimeException("   ", cause); // blank, not null
            assertThat(DBFilterCellConverter.toUnpacked(wrapper).getMessage(), is("meaningful"));
        }

        @Test
        void testReturnsInvalidSettingsException() {
            final var result = DBFilterCellConverter.toUnpacked(new RuntimeException("oops"));
            assertThat(result, is(notNullValue(InvalidSettingsException.class)));
            assertThrows(InvalidSettingsException.class, () -> {
                throw result;
            }, "Result should be throwable as InvalidSettingsException");
        }
    }
}
