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
 *   23 Feb 2026 (Manuel Hotz, KNIME GmbH, Konstanz, Germany): created
 */
package org.knime.database.node.manipulation.filter.row2.parameters;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.data.DataCell;
import org.knime.core.data.DataType;
import org.knime.core.data.convert.java.DataCellToJavaConverterRegistry;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.webui.node.dialog.defaultdialog.internal.dynamic.extensions.filtervalue.FilterValueParameters;

/**
 * DB Row Filter parameters that can provide filter values as string(s) for SQL code generation.
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 * @since 5.12
 */
public interface DBFilterValueParameters extends FilterValueParameters {

    /**
     * Provides undelimited string representations of the filter values for SQL code generation. The number and order of
     * the returned strings correspond to the number and order of the filter values.
     *
     * @return filter values as strings, never {@code null}
     * @throws InvalidSettingsException if values cannot be converted
     */
    String[] toStringValues() throws InvalidSettingsException;

    /**
     * Uses type-mapping to convert homogeneous filter values to strings.
     *
     * @param sourceType type of the data cells to convert
     * @param cells data cells to convert
     * @return non-{@code null} string representations of the given cells
     * @throws InvalidSettingsException if there is a converter exception or no converter is found for the source type
     */
    static String[] cellsToStrings(final DataType sourceType, final DataCell... cells) throws InvalidSettingsException {
        final var converter =
            DataCellToJavaConverterRegistry.getInstance().getConverterFactories(sourceType, String.class).stream()
                .findFirst().orElseThrow(() -> new InvalidSettingsException(
                    "No converter found for type \"%s\" to string for SQL.".formatted(sourceType)))
                .create();
        try {
            final var result = new String[cells.length];
            for (var i = 0; i < cells.length; i++) {
                result[i] = converter.convertUnsafe(cells[i]);
            }
            return result;
        } catch (final Exception e) { // NOSONAR catching convertUnsafe exception
            Throwable cause = e;
            while (cause != null) {
                if (StringUtils.isNotBlank(cause.getMessage())) {
                    throw new InvalidSettingsException(cause.getMessage(), cause.getCause());
                }
                cause = cause.getCause();
            }
            throw new InvalidSettingsException(e);
        }
    }
}
