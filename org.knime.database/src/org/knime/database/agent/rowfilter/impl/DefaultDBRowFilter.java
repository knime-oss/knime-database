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

package org.knime.database.agent.rowfilter.impl;

import static java.util.Objects.requireNonNull;

import java.util.Iterator;
import java.util.Optional;

import org.knime.base.data.filter.row.dialog.model.AbstractElement;
import org.knime.base.data.filter.row.dialog.model.ColumnSpec;
import org.knime.base.data.filter.row.dialog.model.Condition;
import org.knime.base.data.filter.row.dialog.model.Group;
import org.knime.base.data.filter.row.dialog.model.Node;
import org.knime.base.data.filter.row.dialog.model.Operation;
import org.knime.base.data.filter.row.dialog.model.Operator;
import org.knime.base.data.filter.row.dialog.registry.OperatorKey;
import org.knime.base.data.filter.row.dialog.registry.OperatorRegistry;
import org.knime.core.node.InvalidSettingsException;
import org.knime.database.SQLPart;
import org.knime.database.SQLQuery;
import org.knime.database.agent.rowfilter.DBRowFilter;
import org.knime.database.agent.rowfilter.function.DBOperatorFunction;
import org.knime.database.agent.rowfilter.function.DBOperatorParameters;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBSortItem;
import org.knime.database.dialect.SortOrder;
import org.knime.database.session.DBSessionReference;

/**
 * Default implementation of {@link DefaultDBRowFilter}.
 *
 * @author Viktor Buria
 */
public class DefaultDBRowFilter implements DBRowFilter {

    private final DBSessionReference m_sessionReference;

    /**
     * Constructs a {@link DefaultDBRowFilter}.
     *
     * @param sessionReference the reference to the agent's session.
     */
    public DefaultDBRowFilter(final DBSessionReference sessionReference) {
        m_sessionReference = requireNonNull(sessionReference, "sessionReference");
    }

    @Override
    public SQLQuery createFilteredQuery(final SQLQuery query, final Node conditionTree,
        final OperatorRegistry<DBOperatorFunction> operationRegistry) throws InvalidSettingsException {
        final DBSQLDialect dialect = m_sessionReference.get().getDialect();
        final StringBuilder queryBuilder = new StringBuilder(dialect.dataManipulation().selectAll().getPart());
        queryBuilder.append(dialect.asTable("FROM ( " + query.getQuery() + " )", dialect.getTempTableName()));
        queryBuilder.append("\nWHERE");

        consumeNode(conditionTree, queryBuilder, operationRegistry);

        return new SQLQuery(queryBuilder.toString());
    }

    private void consumeNode(final Node node, final StringBuilder sb,
        final OperatorRegistry<DBOperatorFunction> operatorRegistry) throws InvalidSettingsException {
        final AbstractElement value = node.getElement();

        if (value instanceof Condition) {
            final Condition condition = (Condition)value;

            final ColumnSpec columnSpec = condition.getColumnSpec();

            final Operation operation = condition.getOperation();

            final Operator operator = operation.getOperator();

            final OperatorKey key = OperatorKey.key(columnSpec.getType(), operator);
            final Optional<DBOperatorFunction> function = operatorRegistry.findFunction(key);

            sb.append(" ")
                .append(function
                    .orElseThrow(() -> new InvalidSettingsException("Cann't find operator function by Key " + key))
                    .apply(new DBOperatorParameters(columnSpec, operator, operation.getValues(),
                        m_sessionReference.get().getDialect())));

        } else if (value instanceof Group) {
            final Group group = (Group)value;

            sb.append(" (");

            final Iterator<Node> iterator = node.getChildren().iterator();
            while (iterator.hasNext()) {

                consumeNode(iterator.next(), sb, operatorRegistry);

                if (iterator.hasNext()) {
                    sb.append(" ").append(group.getType().getName());
                }
            }
            sb.append(" )");
        }
    }

    @Override
    public SQLQuery createPossibleValuesQuery(final SQLQuery inputQuery, final ColumnSpec columnSpec) {
        final DBSQLDialect dialect = m_sessionReference.get().getDialect();
        final String columnName = columnSpec.getName();
        final SQLQuery query = dialect.dataManipulation().createDistinctSelectFromQuery(inputQuery, columnName);
        final SQLPart orderBy =
            dialect.dataManipulation().orderBy(new DBSortItem[]{new DBSortItem(columnName, SortOrder.ASCENDING)});
        return new SQLQuery(query.getQuery() + " " + orderBy.getPart());
    }

}
