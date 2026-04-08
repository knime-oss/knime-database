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
 */
package org.knime.database.node.manipulation.filter.parameters;

import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.data.DataType;
import org.knime.core.data.DataValue;
import org.knime.core.data.convert.java.DataCellToJavaConverterFactory;
import org.knime.core.data.convert.java.DataCellToJavaConverterRegistry;
import org.knime.core.node.InvalidSettingsException;

/**
 * Package-private cell conversion helpers for {@link DBFilterValueParameters}.
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 */
final class DBFilterCellConverter {

    private DBFilterCellConverter() {
    }

    /**
     * Looks up a converter from {@code srcType} to {@link String}.
     *
     * @param srcType source data type
     * @return converter factory, or empty if none found
     */
    static Optional<DataCellToJavaConverterFactory<? extends DataValue, String>>
        converterFromDataCell(final DataType srcType) {
        final var factories =
            DataCellToJavaConverterRegistry.getInstance().getConverterFactories(srcType, String.class);
        return factories.isEmpty() ? Optional.empty() : Optional.of(factories.iterator().next());
    }

    /**
     * Unwraps the cause chain of the given exception to find the first non-blank message. Falls back to wrapping the
     * original exception if no message is found anywhere in the chain.
     *
     * @param e exception to unpack
     * @return {@link InvalidSettingsException} with the first meaningful message, or wrapping {@code e}
     */
    static InvalidSettingsException toUnpacked(final Exception e) {
        Throwable cause = e;
        while (cause != null) {
            if (StringUtils.isNotBlank(cause.getMessage())) {
                return new InvalidSettingsException(cause.getMessage(), cause.getCause());
            }
            cause = cause.getCause();
        }
        return new InvalidSettingsException(e);
    }
}
