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
 *   24 Mar 2026 (Manuel Hotz, KNIME GmbH, Konstanz, Germany): created
 */
package org.knime.database.node.util;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.knime.core.data.DataColumnSpecCreator;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.StringCell;
import org.knime.database.DBDataObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.node.parameters.NodeParametersInput;

/**
 * Tests for {@link AllDBColumnsProvider}.
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 */
class AllDBColumnsProviderTest {

    private static NodeParametersInput contextWith(final DataTableSpec tableSpec) {
        final var dbData = mock(DBDataObject.class);
        when(dbData.getKNIMETableSpec()).thenReturn(tableSpec);
        final var dbSpec = mock(DBDataPortObjectSpec.class);
        when(dbSpec.getData()).thenReturn(dbData);
        final var context = mock(NodeParametersInput.class);
        when(context.getInPortSpec(0)).thenReturn(Optional.of(dbSpec));
        return context;
    }

    @Test
    void testColumnChoicesReturnsAllColumns() {
        final var tableSpec = new DataTableSpec(new DataColumnSpecCreator("col_a", StringCell.TYPE).createSpec(),
            new DataColumnSpecCreator("col_b", IntCell.TYPE).createSpec());

        final var choices = new AllDBColumnsProvider().columnChoices(contextWith(tableSpec));

        assertThat(choices, contains(tableSpec.getColumnSpec("col_a"), tableSpec.getColumnSpec("col_b")));
    }

    @Test
    void testExceptFiltersMatchingColumns() {
        final var tableSpec = new DataTableSpec(new DataColumnSpecCreator("col_a", StringCell.TYPE).createSpec(),
            new DataColumnSpecCreator("col_b", IntCell.TYPE).createSpec());

        final var choices =
            AllDBColumnsProvider.except(col -> col.getName().equals("col_a")).columnChoices(contextWith(tableSpec));

        assertThat(choices, contains(tableSpec.getColumnSpec("col_b")));
    }

    @Test
    void testExceptWithAllColumnsExcludedReturnsEmpty() {
        final var tableSpec = new DataTableSpec(new DataColumnSpecCreator("col_a", StringCell.TYPE).createSpec());

        final var choices = AllDBColumnsProvider.except(col -> true).columnChoices(contextWith(tableSpec));

        assertThat(choices, empty());
    }
}
