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
 *   2018. ápr. 5. (Mor Kalla): created
 */
package org.knime.database.agent.node.manipulation.joiner.impl;

import org.knime.database.SQLPart;
import org.knime.database.SQLQuery;
import org.knime.database.agent.DBAgent;
import org.knime.database.agent.node.manipulation.joiner.DBJoinerQueryParameters;
import org.knime.database.dialect.DBJoinFromClauseParameters;
import org.knime.database.model.impl.DefaultDBTable;

/**
 * Implementation of {@code DBJoinerAgent} that don't use full join keyword.
 *
 * @author Mor Kalla
 */
public class DBUnionFullJoinerAgent extends DefaultDBJoinerAgent {

    /**
     * Constructor for DBUnionFullJoinerAgent.
     *
     * @param agent the {@link DBAgent} object from session
     */
    public DBUnionFullJoinerAgent(final DBAgent agent) {
        super(agent);
    }

    @Override
    public SQLQuery createJoinQuery(final DBJoinerQueryParameters queryParameters) {
        final DefaultDBTable leftTempTable = new DefaultDBTable(getDialect().getTempTableName(getDialectParameters()));
        final DefaultDBTable rightTempTable = new DefaultDBTable(getDialect().getTempTableName(getDialectParameters()));

        final String columns = getAllColumns(leftTempTable, rightTempTable, queryParameters.getLeftColumnMapping(),
            queryParameters.getRightColumnMapping());

        final String delimitedLeftTable = getDialect().delimitTable(leftTempTable, getDialectParameters());
        final String delimitedRightTable = getDialect().delimitTable(rightTempTable, getDialectParameters());

        final SQLPart selectClause = getDialect().dataManipulation().selectColumns(columns);

        final SQLPart leftFromClause =
            getFromClauseWithJoin(queryParameters, delimitedLeftTable, delimitedRightTable, "LEFT JOIN");

        final SQLPart rightFromClause =
            getFromClauseWithJoin(queryParameters, delimitedLeftTable, delimitedRightTable, "RIGHT JOIN");

        return new SQLQuery(selectClause + " " + leftFromClause + " UNION " + selectClause + rightFromClause);
    }

    private SQLPart getFromClauseWithJoin(final DBJoinerQueryParameters queryParameters,
        final String delimitedLeftTable, final String delimitedRightTable, final String joinKeyword) {
        DBJoinFromClauseParameters joinParameters =
            getParameters(queryParameters, delimitedLeftTable, delimitedRightTable, joinKeyword);

        final SQLPart fromClause = getDialect().dataManipulation().fromWithJoin(joinParameters, getDialectParameters());
        return fromClause;
    }

    private DBJoinFromClauseParameters getParameters(final DBJoinerQueryParameters queryParameters,
        final String delimitedLeftTable, final String delimitedRightTable, final String joinKeyword) {

        final String columnConnection = queryParameters.isMatchAllJoinOnColumns() ? "AND" : "OR";

        return new DBJoinFromClauseParameters(queryParameters.getLeftQuery(), queryParameters.getRightQuery(),
            delimitedLeftTable, delimitedRightTable, queryParameters.getLeftJoinOnColumns(),
            queryParameters.getRightJoinOnColumns(), joinKeyword, columnConnection);
    }

}
