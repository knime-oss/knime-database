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

package org.knime.database.util.query;

import java.util.Map;

import net.sf.jsqlparser.expression.Alias;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.schema.Column;
import net.sf.jsqlparser.statement.select.SelectExpressionItem;
import net.sf.jsqlparser.statement.select.SelectItem;

/**
 * Visits all outer where columns and replaces their alias with the name from the corresponding inner column.
 *
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 */
public class OuterWhereColumnRenameExpressionVisitor extends InnerColumnTableReplaceVisitor {


    private Map<String, SelectExpressionItem> m_innerColMap;

    /**
     * Constructor.
     *
     * @param outerFromAlis alias of the outer from
     * @param innerColMap mapping between the outer alias name and the inner element that replaces the
     * outer column name
     *
     */
    OuterWhereColumnRenameExpressionVisitor(final Alias outerFromAlis,
        final Map<String, SelectExpressionItem> innerColMap) {
        super(outerFromAlis);
        m_innerColMap = innerColMap;
    }

    @Override
    public void visit(final Column column) {
        final String columnName = column.getColumnName();
        final SelectItem selectItem = m_innerColMap.get(columnName);
        if (selectItem instanceof SelectExpressionItem) {
            final SelectExpressionItem selectExpressionItem = (SelectExpressionItem)selectItem;
            final Alias alias = selectExpressionItem.getAlias();
            if  (alias != null && columnName.equals(alias.getName())) {
                //replace the outer alias with the real column name
                final Expression expression = selectExpressionItem.getExpression();
                if (expression instanceof Column) {
                    column.setColumnName(((Column)expression).getColumnName());
                } else {
                    column.setColumnName(expression.toString());
                }
            }
        }
        super.visit(column);
    }

}
