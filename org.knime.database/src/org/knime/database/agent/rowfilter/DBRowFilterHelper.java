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
package org.knime.database.agent.rowfilter;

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
import org.knime.database.agent.rowfilter.function.DBOperatorFunction;
import org.knime.database.agent.rowfilter.function.DBOperatorParameters;
import org.knime.database.dialect.DBSQLDialect;

/**
 * Class that consumes a db row filter configuration.
 *
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 * @since 4.6
 */
public final class DBRowFilterHelper {

    private DBRowFilterHelper() {
        //prevent object creation

    }

    /**
     * Method that converts the input node into the <i>WHERE</i> clause of a DB statement.
     *
     * @param rootNode the filter node to start with
     * @param operatorRegistry the {@link OperatorRegistry} with {@link DBOperatorFunction}s to use
     * @param dialect the {@link DBSQLDialect} to use
     * @return the <i>WHERE</i> clause based on the given root node e.g.
     * <code>WHERE (COL1=10 AND COL" =30)</code>
     * @throws InvalidSettingsException if the {@link OperatorRegistry} does not contain one of the used nodes
     */
    public static String createWhereClause(final Node rootNode,
        final OperatorRegistry<DBOperatorFunction> operatorRegistry, final DBSQLDialect dialect)
                throws InvalidSettingsException {
        if (rootNode == null) {
            return "";
        }
        final StringBuilder queryBuilder = new StringBuilder("WHERE");
        consumeNode(rootNode, queryBuilder, operatorRegistry, dialect);
        return queryBuilder.toString();
    }

    private static void consumeNode(final Node node, final StringBuilder sb,
        final OperatorRegistry<DBOperatorFunction> operatorRegistry, final DBSQLDialect dialect)
                throws InvalidSettingsException {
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
                    .orElseThrow(() -> new InvalidSettingsException("Can't find operator function for Key " + key))
                    .apply(new DBOperatorParameters(columnSpec, operator, operation.getValues(), dialect)));

        } else if (value instanceof Group) {
            final Group group = (Group)value;

            sb.append(" (");

            final Iterator<Node> iterator = node.getChildren().iterator();
            while (iterator.hasNext()) {

                consumeNode(iterator.next(), sb, operatorRegistry, dialect);

                if (iterator.hasNext()) {
                    sb.append(" ").append(group.getType().getName());
                }
            }
            sb.append(" )");
        }
    }
}
