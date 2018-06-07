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
 *   Mar 22, 2018 (Viktor_Buria): created
 */
package org.knime.database.agent.reader.parametrized;

import java.util.Collections;
import java.util.List;

import org.knime.core.data.DataTableSpec;

/**
 * An input data configuration for the {@code ParametrizedReader}.
 *
 * @author Viktor Buria
 */
public class InputConfig {

    private final boolean m_appendInputColumns;

    private final boolean m_includeEmptyResults;

    private final boolean m_retainAllColumns;

    private final boolean m_failIfException;

    private final DataTableSpec m_inputDataSpec;

    private final List<String> m_dataColumns;

    /**
     * Constructs an input data configuration object.
     *
     * @param appendInputColumns the <em>append input columns</em> flag
     * @param includeEmptyResults the <em>include empty results</em> flag
     * @param retainAllColumns the <em>retain all columns</em> flag
     * @param failIfException the <em>fail if exception</em> flag
     * @param inputDataSpec the {@link DataTableSpec} to define specification for input data
     * @param dataColumns the list of data column names for substitution
     */
    public InputConfig(final boolean appendInputColumns, final boolean includeEmptyResults,
        final boolean retainAllColumns, final boolean failIfException, final DataTableSpec inputDataSpec,
        final List<String> dataColumns) {
        m_appendInputColumns = appendInputColumns;
        m_includeEmptyResults = includeEmptyResults;
        m_retainAllColumns = retainAllColumns;
        m_failIfException = failIfException;
        m_inputDataSpec = inputDataSpec;
        m_dataColumns = Collections.unmodifiableList(dataColumns);
    }

    /**
     * Gets if append input columns.
     *
     * @return the <em>append input columns</em> flag
     */
    public boolean isAppendInputColumns() {
        return m_appendInputColumns;
    }

    /**
     * Gets if include empty results.
     *
     * @return the <em>include empty results</em> flag
     */
    public boolean isIncludeEmptyResults() {
        return m_includeEmptyResults;
    }

    /**
     * Gets if reation all columns.
     *
     * @return the <em>retain all columns</em> flag
     */
    public boolean isRetainAllColumns() {
        return m_retainAllColumns;
    }

    /**
     * Gets if fail on exception.
     *
     * @return the <em>fail if exception</em> flag
     */
    public boolean isFailIfException() {
        return m_failIfException;
    }

    /**
     * Gets the input data specification.
     *
     * @return the {@link DataTableSpec} to define specification for input data
     */
    public DataTableSpec getInputDataSpec() {
        return m_inputDataSpec;
    }

    /**
     * Gets the data columns.
     *
     * @return the list of data column names for substitution
     */
    public List<String> getDataColumns() {
        return m_dataColumns;
    }

}
