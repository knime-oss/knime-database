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

package org.knime.database.agent.joiner.impl;

import static java.util.Objects.requireNonNull;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.knime.core.data.DataTableSpec;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.util.Pair;
import org.knime.database.SQLPart;
import org.knime.database.SQLQuery;
import org.knime.database.agent.joiner.DBJoiner;
import org.knime.database.agent.joiner.DBJoinerColumnMappingParameters;
import org.knime.database.agent.joiner.DBJoinerQueryParameters;
import org.knime.database.agent.joiner.TableIdentifier;
import org.knime.database.dialect.DBJoinFromClauseParameters;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.session.DBSessionReference;

/**
 * Default implementation of {@code DBJoiner}.
 *
 * @author Mor Kalla
 */
public class DefaultDBJoiner implements DBJoiner {

    private final DBSessionReference m_sessionReference;

    /**
     * Constructor for DefaultDBJoiner.
     *
     * @param sessionReference the reference to the agent's session.
     */
    public DefaultDBJoiner(final DBSessionReference sessionReference) {
        m_sessionReference = requireNonNull(sessionReference, "sessionReference");
    }

    /**
     * Gets the {@code DBSQLDialect} object.
     *
     * @return the {@link DBSQLDialect} object from session
     */
    public DBSQLDialect getDialect() {
        return m_sessionReference.get().getDialect();
    }

    @Override
    public SQLQuery createJoinQuery(final DBJoinerQueryParameters queryParameters) {
        final DBSQLDialect dialect = getDialect();
        final DefaultDBTable leftTempTable = new DefaultDBTable(dialect.getTempTableName());
        final DefaultDBTable rightTempTable = new DefaultDBTable(dialect.getTempTableName());

        final String columns = getAllColumns(leftTempTable, rightTempTable, queryParameters.getLeftColumnMapping(),
            queryParameters.getRightColumnMapping());

        final String delimitedLeftTable = dialect.createFullName(leftTempTable);
        final String delimitedRightTable = dialect.createFullName(rightTempTable);

        final SQLPart selectClause = dialect.dataManipulation().selectColumns(columns);

        final String columnConnection = queryParameters.isMatchAllJoinOnColumns() ? " AND " : " OR ";

        final DBJoinFromClauseParameters joinParameters =
            new DBJoinFromClauseParameters(queryParameters.getLeftQuery(), queryParameters.getRightQuery(),
                delimitedLeftTable, delimitedRightTable, queryParameters.getLeftJoinOnColumns(),
                queryParameters.getRightJoinOnColumns(), queryParameters.getJoinType(), columnConnection);

        final SQLPart fromClause = dialect.dataManipulation().fromWithJoin(joinParameters);

        return new SQLQuery(selectClause + " " + fromClause);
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
        final DBSQLDialect dialect = getDialect();
        return mapping.keySet().stream().map(c -> dialect.columnAs(table, c, mapping.get(c)))
            .collect(Collectors.joining(","));
    }

    @Override
    public Pair<Map<String, String>, Map<String, String>> createJoinResultOutputColumnMappings(
        final DataTableSpec leftSpec, final DataTableSpec rightSpec, final DBJoinerColumnMappingParameters parameters)
        throws InvalidSettingsException {

        final Map<String, String> leftMap = new LinkedHashMap<>();
        final Map<String, String> rightMap = new LinkedHashMap<>();
        addColumns(TableIdentifier.TABLE_LEFT, leftMap, rightMap, parameters);
        addColumns(TableIdentifier.TABLE_RIGHT, leftMap, rightMap, parameters);

        return new Pair<>(leftMap, rightMap);
    }

    private static void addColumns(final TableIdentifier tableIdentifier, final Map<String, String> leftMap,
        final Map<String, String> rightMap, final DBJoinerColumnMappingParameters parameters)
        throws InvalidSettingsException {

        final List<String> columnsToFilter = parameters.getFilterColumns(tableIdentifier);
        final String[] selectedColumns = parameters.getColumns(tableIdentifier);

        for (String column : selectedColumns) {
            if (!columnsToFilter.contains(column)) {
                final String newName = uniqueColumnName(column, leftMap.values(), rightMap.values(), parameters);
                storeNewName(leftMap, rightMap, TableIdentifier.TABLE_LEFT == tableIdentifier, column, newName);
            }
        }
    }

    private static void storeNewName(final Map<String, String> leftMap, final Map<String, String> rightMap,
        final boolean isLeft, final String column, final String newName) {
        if (newName != null) {
            if (isLeft) {
                leftMap.put(column, newName);
            } else {
                rightMap.put(column, newName);
            }
        }
    }

    private static String uniqueColumnName(final String name, final Collection<String> leftNames,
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

    private static String handleDuplicateName(final String originalName, final int suffixNumber,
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
