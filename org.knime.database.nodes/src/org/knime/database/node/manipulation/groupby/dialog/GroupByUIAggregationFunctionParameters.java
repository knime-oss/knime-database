/*
 * ------------------------------------------------------------------------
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
 * ------------------------------------------------------------------------
 */

package org.knime.database.node.manipulation.groupby.dialog;

import java.util.List;

import org.knime.database.node.manipulation.groupby.dialog.column.DBColumnAggregationFunctionRow;
import org.knime.database.node.manipulation.groupby.dialog.pattern.DBPatternAggregationFunctionRow;
import org.knime.database.node.manipulation.groupby.dialog.type.DBDataTypeAggregationFunctionRow;

/**
 * Container class for group by UI parameters.
 *
 * @author Mor Kalla
 */
public class GroupByUIAggregationFunctionParameters {

    private final List<String> m_groupByCols;

    private final List<DBColumnAggregationFunctionRow> m_columnFunctions;

    private final List<DBPatternAggregationFunctionRow> m_patternFunctions;

    private final List<DBDataTypeAggregationFunctionRow> m_typeFunctions;

    private final boolean m_addCountStar;

    private final boolean m_strictTypeMatch;

    /**
     * Constructor for GroupByUIAggregationFunctionParameters.
     *
     * @param groupByCols columns to group by
     * @param columnFunctions list of aggregation to functions by column name
     * @param patternFunctions list of aggregation to functions by pattern
     * @param typeFunctions list of aggregation to functions by type
     * @param addCountStar if count(*) column is needed in statement
     * @param strictTypeMatch indicates whether strictly the same types are considered compatible, or also super types
     */
    public GroupByUIAggregationFunctionParameters(final List<String> groupByCols,
        final List<DBColumnAggregationFunctionRow> columnFunctions,
        final List<DBPatternAggregationFunctionRow> patternFunctions,
        final List<DBDataTypeAggregationFunctionRow> typeFunctions, final boolean addCountStar,
        final boolean strictTypeMatch) {
        m_groupByCols = groupByCols;
        m_columnFunctions = columnFunctions;
        m_patternFunctions = patternFunctions;
        m_typeFunctions = typeFunctions;
        m_addCountStar = addCountStar;
        m_strictTypeMatch = strictTypeMatch;
    }

    /**
     * @return the includedGroupByCols
     */
    public List<String> getGroupByCols() {
        return m_groupByCols;
    }

    /**
     * @return the columnFunctions
     */
    public List<DBColumnAggregationFunctionRow> getColumnFunctions() {
        return m_columnFunctions;
    }

    /**
     * @return the patternFunctions
     */
    public List<DBPatternAggregationFunctionRow> getPatternFunctions() {
        return m_patternFunctions;
    }

    /**
     * @return the typeFunctions
     */
    public List<DBDataTypeAggregationFunctionRow> getTypeFunctions() {
        return m_typeFunctions;
    }

    /**
     * @return the addCountStar
     */
    public boolean isAddCountStar() {
        return m_addCountStar;
    }

    /**
     * @return the strictTypeMatch
     */
    public boolean useStrictTypeMatch() {
        return m_strictTypeMatch;
    }

    @Override
    public String toString() {
        return "GroupByUISettings [m_groupByCols=" + m_groupByCols + ", m_columnFunctions="
            + m_columnFunctions + ", m_patternFunctions=" + m_patternFunctions + ", m_typeFunctions=" + m_typeFunctions
            + ", m_addCountStar=" + m_addCountStar + ", m_strictTypeMatch=" + m_strictTypeMatch + "]";
    }

}
