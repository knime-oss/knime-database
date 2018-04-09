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
package org.knime.database.agent.node.manipulation.joiner.impl;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.knime.core.data.DataTableSpec;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.util.Pair;
import org.knime.database.DBType;
import org.knime.database.SQLPart;
import org.knime.database.SQLQuery;
import org.knime.database.agent.DBAgent;
import org.knime.database.agent.node.manipulation.joiner.DBJoinerAgent;
import org.knime.database.agent.node.manipulation.joiner.DBJoinerColumnMappingParameters;
import org.knime.database.agent.node.manipulation.joiner.DBJoinerQueryParameters;
import org.knime.database.agent.node.manipulation.joiner.TableIdentifier;
import org.knime.database.dialect.DBJoinFromClauseParameters;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBSQLDialectParameters;
import org.knime.database.model.impl.DefaultDBTable;

/**
 * Default implementation of {@code DBJoinerAgent}.
 *
 * @author Mor Kalla
 */
//TODO AP-9126 revise this part the basic question for me it's only the statement generation, it could be solved with
//new Joiner query generator one which is supports full join and one without full join
public class DefaultDBJoinerAgent implements DBJoinerAgent {

    private final DBSQLDialect m_dialect;

    private final DBSQLDialectParameters m_dialectParameters;

    private final DBAgent m_agent;

    /**
     * Constructor for DefaultDBJoinerAgent.
     *
     * @param agent the {@link DBAgent} object from the session
     */
    public DefaultDBJoinerAgent(final DBAgent agent) {
        m_dialect = agent.getDialect();
        m_dialectParameters = agent.getDialectParameters();
        m_agent = agent;
    }

    /**
     * Gets the {@code DBSQLDialect} object.
     *
     * @return the {@link DBSQLDialect} object from session
     */
    public DBSQLDialect getDialect() {
        return m_dialect;
    }

    /**
     * Gets the {@code DBSQLDialectParameters} object.
     *
     * @return the {@link DBSQLDialectParameters} object from session
     */
    public DBSQLDialectParameters getDialectParameters() {
        return m_dialectParameters;
    }

    @Override
    public SQLQuery createJoinQuery(final DBJoinerQueryParameters queryParameters) {

        if (isFullOuterJoin(queryParameters) && fullJoinNotSupported()) {
            return new DBUnionFullJoinerAgent(m_agent).createJoinQuery(queryParameters);
        } else {

            final DefaultDBTable leftTempTable = new DefaultDBTable(m_dialect.getTempTableName(m_dialectParameters));
            final DefaultDBTable rightTempTable = new DefaultDBTable(m_dialect.getTempTableName(m_dialectParameters));

            final String columns = getAllColumns(leftTempTable, rightTempTable, queryParameters.getLeftColumnMapping(),
                queryParameters.getRightColumnMapping());

            final String delimitedLeftTable = m_dialect.delimitTable(leftTempTable, m_dialectParameters);
            final String delimitedRightTable = m_dialect.delimitTable(rightTempTable, m_dialectParameters);

            final SQLPart selectClause = m_dialect.dataManipulation().selectColumns(columns);

            final String columnConnection = queryParameters.isMatchAllJoinOnColumns() ? "AND" : "OR";

            DBJoinFromClauseParameters joinParameters =
                new DBJoinFromClauseParameters(queryParameters.getLeftQuery(), queryParameters.getRightQuery(),
                    delimitedLeftTable, delimitedRightTable, queryParameters.getLeftJoinOnColumns(),
                    queryParameters.getRightJoinOnColumns(), queryParameters.getJoinKeyword(), columnConnection);

            final SQLPart fromClause = m_dialect.dataManipulation().fromWithJoin(joinParameters, m_dialectParameters);

            return new SQLQuery(selectClause + " " + fromClause);
        }
    }

    private boolean fullJoinNotSupported() {
        return (m_agent.getDBType() == DBType.MY_SQL || m_agent.getDBType() == DBType.H2);
    }

    private boolean isFullOuterJoin(final DBJoinerQueryParameters queryParameters) {
        return "FULL OUTER JOIN".equals(queryParameters.getJoinKeyword());
    }

    /**
     * Gets all columns with delimit and with expressions in one string concatenate with , char.
     *
     * @param leftTable the left table for join query
     * @param rightTable the right table for join query
     * @param leftColumnMapping the left column mapping for join query. The key is the original column name the value is
     *            the expression.
     * @param rightColumnMapping the right column mapping for join query. The key is the original column name the value
     *            is the expression.
     * @return all columns concatenated with a , char
     */
    protected String getAllColumns(final DefaultDBTable leftTable, final DefaultDBTable rightTable,
        final Map<String, String> leftColumnMapping, final Map<String, String> rightColumnMapping) {

        final String leftColumns = getColumns(leftTable, leftColumnMapping);
        final String rightColumns = getColumns(rightTable, rightColumnMapping);
        return Stream.of(leftColumns, rightColumns).filter(s -> !s.isEmpty()).collect(Collectors.joining(","));
    }

    private String getColumns(final DefaultDBTable table, final Map<String, String> mapping) {
        return mapping.keySet().stream().map(c -> m_dialect.columnAs(table, c, mapping.get(c), m_dialectParameters))
            .collect(Collectors.joining(","));
    }

    @Override
    public Pair<Map<String, String>, Map<String, String>> createOutputColumnMappings(final DataTableSpec leftSpec,
        final DataTableSpec rightSpec, final DBJoinerColumnMappingParameters parameters)
        throws InvalidSettingsException {

        final Map<String, String> leftMap = new LinkedHashMap<>();
        final Map<String, String> rightMap = new LinkedHashMap<>();
        addColumns(TableIdentifier.TABLE_LEFT, leftSpec, leftMap, rightMap, parameters);
        addColumns(TableIdentifier.TABLE_RIGHT, rightSpec, leftMap, rightMap, parameters);

        return new Pair<>(leftMap, rightMap);
    }

    private void addColumns(final TableIdentifier tableIdentifier, final DataTableSpec spec,
        final Map<String, String> leftMap, final Map<String, String> rightMap,
        final DBJoinerColumnMappingParameters parameters) throws InvalidSettingsException {

        final List<String> columnsToFilter = parameters.getFilterColumns(tableIdentifier);
        String[] selectedColumns = parameters.getColumns(tableIdentifier);

        for (String column : selectedColumns) {
            if (!columnsToFilter.contains(column)) {
                String newName = uniqueColumnName(column, leftMap.values(), rightMap.values(), parameters);
                storeNewName(leftMap, rightMap, TableIdentifier.TABLE_LEFT == tableIdentifier, column, newName);
            }
        }
    }

    private void storeNewName(final Map<String, String> leftMap, final Map<String, String> rightMap,
        final boolean isLeft, final String column, final String newName) {
        if (newName != null) {
            if (isLeft) {
                leftMap.put(column, newName);
            } else {
                rightMap.put(column, newName);
            }
        }
    }

    private String uniqueColumnName(final String name, final Collection<String> leftNames,
        final Collection<String> rightNames, final DBJoinerColumnMappingParameters parameters)
        throws InvalidSettingsException {

        String newName = name;

        int i = 1;
        while (leftNames.contains(newName) || rightNames.contains(newName)) {
            newName = handleDuplicateName(name, i, parameters);
            if (newName == null) {
                return null;
            }
            i++;
        }
        return newName;
    }

    private String handleDuplicateName(final String originalName, final int suffixNumber,
        final DBJoinerColumnMappingParameters parameters) throws InvalidSettingsException {
        switch (parameters.getDuplicateHandling()) {
            case FILTER:
                return null;
            case DO_NOT_EXECUTE:
                throw new InvalidSettingsException(
                    "Duplicate columns found, the node will not execute. Fix it on the \"Columns Selection\" tab");
            case APPEND_SUFFIX_AUTOMATIC:
                return originalName + " (#" + suffixNumber + ")";
            case APPEND_SUFFIX:
                String newName = originalName;
                for (int j = 0; j < suffixNumber; j++) {
                    newName = newName.concat(parameters.getCustomSuffix());
                }
                return newName;
            default:
                return null;
        }
    }

}
