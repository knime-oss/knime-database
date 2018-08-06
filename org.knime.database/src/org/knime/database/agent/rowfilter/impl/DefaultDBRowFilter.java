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
 *   Jun 20, 2018 (Mor Kalla): created
 */
package org.knime.database.agent.rowfilter.impl;

import org.knime.core.node.ExecutionMonitor;
import org.knime.database.SQLQuery;
import org.knime.database.agent.rowfilter.Condition;
import org.knime.database.agent.rowfilter.ConditionElement;
import org.knime.database.agent.rowfilter.ConditionGroup;
import org.knime.database.agent.rowfilter.DBRowFilter;
import org.knime.database.agent.rowfilter.filter.registry.ConditionFilterRegistry;
import org.knime.database.agent.rowfilter.filter.registry.DatabaseConditionFilterRegistry;
import org.knime.database.agent.rowfilter.type.validator.DatabaseTypeValidatorRegistry;
import org.knime.database.agent.rowfilter.type.validator.TypeValidatorRegistry;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.session.DBSession;

/**
 * Implementation of {@link DefaultDBRowFilter}.
 *
 * @author Mor Kalla
 */
public class DefaultDBRowFilter implements DBRowFilter {

    private final ConditionFilterRegistry m_conditionFilterRegistry = new DatabaseConditionFilterRegistry();

    private final TypeValidatorRegistry m_typeValidatorRegistry = new DatabaseTypeValidatorRegistry();

    private final DBSQLDialect m_dialect;

    /**
     * Constructs a {@link DefaultDBRowFilter}.
     *
     * @param session the {@link DBSession} object.
     */
    public DefaultDBRowFilter(final DBSession session) {
        m_dialect = session.getDialect();
    }

    @Override
    public SQLQuery createFilteredQuery(final ExecutionMonitor exec, final SQLQuery query,
        final Condition conditionTree) throws Exception {

        final StringBuilder queryBuilder = new StringBuilder(m_dialect.dataManipulation().selectAll().getPart());
        queryBuilder.append("FROM ( " + query.getQuery() + "\n ) " + m_dialect.getTempTableName() + " ");
        queryBuilder.append("WHERE ");

        if (conditionTree.isGroup()) {
            appendGroup((ConditionGroup)conditionTree, queryBuilder);
        } else {
            appendElement((ConditionElement)conditionTree, queryBuilder);
        }

        return new SQLQuery(queryBuilder.toString());
    }

    private void appendGroup(final ConditionGroup group, final StringBuilder queryBuilder) {
        queryBuilder.append("( ");

        boolean first = true;

        for (Condition condition : group.getChildren()) {

            if (first) {
                first = false;
            } else {
                queryBuilder.append(group.getConnectionOperator().toString() + " ");
            }

            if (condition.isGroup()) {
                appendGroup((ConditionGroup)condition, queryBuilder);
            } else {
                appendElement((ConditionElement)condition, queryBuilder);
            }
        }

        queryBuilder.append(") ");
    }

    private void appendElement(final ConditionElement element, final StringBuilder queryBuilder) {
        queryBuilder.append(m_dialect.delimit(element.getFieldName()));
        queryBuilder.append(" ");
        queryBuilder.append(getFilledSQLPart(element));
        queryBuilder.append(" ");
    }

    private static String getFilledSQLPart(final ConditionElement element) {

        String sqlString = element.getSQLString();

        for (Object o : element.getValues()) {
            sqlString = sqlString.replaceFirst("\\?", o.toString());
        }

        return sqlString;
    }

    @Override
    public ConditionFilterRegistry getConditionFilterRegistry() {
        return m_conditionFilterRegistry;
    }

    @Override
    public TypeValidatorRegistry getTypeValidatorRegistry() {
        return m_typeValidatorRegistry;
    }

}
