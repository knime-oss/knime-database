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
 *   2018. márc. 29. (Mor Kalla): created
 */
package org.knime.database.agent.node.manipulation.joiner;

import java.util.List;

import org.knime.database.agent.node.manipulation.joiner.mode.DuplicateHandling;

/**
 * This class contains the parameters for {@code DBJoinerAgent}'s column mapping function.
 *
 * @author Mor Kalla
 */
public class DBJoinerColumnMappingParameters {

    private final String[] m_leftColumns;

    private final String[] m_rightColumns;

    private final List<String> m_leftFilterColumns;

    private final List<String> m_rightFilterColumns;

    private DuplicateHandling m_duplicateHandling;

    private final String m_customSuffix;

    /**
     * Constructor for DBJoinerColumnMappingParameters.
     *
     * @param leftColumns the left columns from UI
     * @param rightColumns the right columns from UI
     * @param leftFilterColumns the left columns to filter out
     * @param rightFilterColumns the right columns to filter out
     * @param duplicateHandling {@link DuplicateHandling} the way to handle duplicate columns
     * @param customSuffix custom suffix to use if the duplicate handling mode is
     *            {@link DuplicateHandling#APPEND_SUFFIX}
     */
    public DBJoinerColumnMappingParameters(final String[] leftColumns, final String[] rightColumns,
        final List<String> leftFilterColumns, final List<String> rightFilterColumns,
        final DuplicateHandling duplicateHandling, final String customSuffix) {
        m_leftColumns = leftColumns;
        m_rightColumns = rightColumns;
        m_leftFilterColumns = leftFilterColumns;
        m_rightFilterColumns = rightFilterColumns;
        m_duplicateHandling = duplicateHandling;
        m_customSuffix = customSuffix;
    }

    /**
     * Gets the left or right columns based on parameter for joiner query.
     *
     * @param tableIdentifier the {@link TableIdentifier} to identify if the left or right columns needed
     * @return columns the left or right columns
     */
    public String[] getColumns(final TableIdentifier tableIdentifier) {
        return isLeft(tableIdentifier) ? m_leftColumns : m_rightColumns;
    }

    /**
     * Gets the left or right filter columns based on parameter for joiner query.
     *
     * @param tableIdentifier the {@link TableIdentifier} to identify if the left or right columns needed
     * @return if all columns needed or not
     */
    public List<String> getFilterColumns(final TableIdentifier tableIdentifier) {
        return isLeft(tableIdentifier) ? m_leftFilterColumns : m_rightFilterColumns;
    }

    private boolean isLeft(final TableIdentifier tableIdentifier) {
        return tableIdentifier == TableIdentifier.TABLE_LEFT;
    }

    /**
     * Gets the duplicate handling mode.
     *
     * @return the {@link DuplicateHandling} object
     */
    public DuplicateHandling getDuplicateHandling() {
        return m_duplicateHandling;
    }

    /**
     *  Gets the custom suffix value. Used when the {@code DuplicateHandling#APPEND_SUFFIX} is selected.
     *
     * @return the custom suffix
     */
    public String getCustomSuffix() {
        return m_customSuffix;
    }

}
