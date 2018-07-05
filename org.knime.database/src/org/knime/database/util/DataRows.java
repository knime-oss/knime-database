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
 *   Jun 15, 2018 (Noemi_Balassa): created
 */
package org.knime.database.util;

import org.knime.core.data.DataCell;
import org.knime.core.data.DataRow;
import org.knime.core.data.def.DefaultRow;

/**
 * Utility methods for working with data rows.
 *
 * @author Noemi Balassa
 */
public final class DataRows {
    /**
     * Transforms a data row into another by permuting, removing, and multiplying its cell according to the specified
     * index array.
     *
     * @param original the data row to create a transformed version of.
     * @param cellIndices the indices of the original cells in their exact order after the transformation.
     * @return the transformed data row instance with the same key as the original.
     */
    public static DataRow transform(final DataRow original, final int[] cellIndices) {
        if (isIdentityMapping(original, cellIndices)) {
            return original;
        }
        // There is something to change.
        final int rowLength = cellIndices.length;
        final DataCell[] cells = new DataCell[cellIndices.length];
        for (int i = 0; i < rowLength; i++) {
            final int cellIndex = cellIndices[i];
            cells[i] = original.getCell(cellIndex);
        }
        return new DefaultRow(original.getKey(), cells);
    }

    private static boolean isIdentityMapping(final DataRow original, final int[] cellIndices) {
        final int rowLength = cellIndices.length;
        if (rowLength != original.getNumCells()) {
            return false;
        }
        for (int i = 0; i < rowLength; i++) {
            if (cellIndices[i] != i) {
                return false;
            }
        }
        return true;
    }

    private DataRows() {
        throw new UnsupportedOperationException();
    }
}
