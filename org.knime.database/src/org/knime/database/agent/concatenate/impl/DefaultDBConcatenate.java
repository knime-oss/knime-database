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

package org.knime.database.agent.concatenate.impl;

import static java.util.Objects.requireNonNull;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.StringJoiner;
import java.util.stream.Collectors;

import org.knime.database.SQLQuery;
import org.knime.database.agent.concatenate.DBConcatenate;
import org.knime.database.agent.concatenate.DBConcatenateObject;
import org.knime.database.agent.concatenate.DBConcatenateQueryParameters;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.session.DBSessionReference;

/**
 * Default implementation of {@code DBConcatenate}.
 *
 * @author Zkriya Rakhimberdiyev
 * @since 4.6
 */
public class DefaultDBConcatenate implements DBConcatenate {

    private final DBSessionReference m_sessionReference;

    /**
     * Constructor for DefaultDBConcatenate.
     *
     * @param sessionReference the reference to the agent's session.
     */
    public DefaultDBConcatenate(final DBSessionReference sessionReference) {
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
    public boolean hasIntersectOfColumns(final DBConcatenateQueryParameters queryParameters) {
        return !(intersectOfColumns(queryParameters.getConcatenateObjects())).isEmpty();
    }

    @Override
    public SQLQuery createConcatenateQuery(final DBConcatenateQueryParameters queryParameters) {

        final DBSQLDialect dialect = getDialect();
        final List<DBConcatenateObject> concatenateObjects = queryParameters.getConcatenateObjects();

        final StringJoiner joiner = new StringJoiner(
            queryParameters.isUnionOfRows() ? "\nUNION\n" : "\nUNION ALL\n");

        for (int i = 0; i < concatenateObjects.size(); i++) {

            final String tempTableName = dialect.getTempTableName();
            String delimitedColumns = null;

            if (queryParameters.isIntersectOfColumns()) {
                delimitedColumns = getDelimitedIntersectOfColumns(tempTableName, concatenateObjects);
            } else {
                delimitedColumns = getDelimitedUnionOfColumns(tempTableName, concatenateObjects, i);
            }

            final StringBuilder queryBuilder =
                new StringBuilder(dialect.dataManipulation().selectColumns(delimitedColumns) + " FROM ");

            final SQLQuery query = concatenateObjects.get(i).getQuery();

            queryBuilder.append(dialect.asTable("(" + query.getQuery() + "\n)", tempTableName) + " ");

            joiner.add(queryBuilder);
        }

        return new SQLQuery(joiner.toString());
    }

    private String getDelimitedIntersectOfColumns(final String tableName,
        final List<DBConcatenateObject> concatenateObjects) {

        final Set<String> selectColumns = intersectOfColumns(concatenateObjects);
        return selectColumns.stream().map(c -> delimit(tableName, c)).collect(Collectors.joining(", "));
    }

    /**
     * Gets delimited union of columns for single SELECT statement.
     *
     * @param tableName table name
     * @param concatenateObjects list of {@link DBConcatenateObject} to union columns
     * @param index index of current {@link DBConcatenateObject}
     * @return the united delimited table columns
     */
    protected String getDelimitedUnionOfColumns(final String tableName,
        final List<DBConcatenateObject> concatenateObjects, final int index) {

        final DBSQLDialect dialect = getDialect();
        final Set<String> selectColumns = unionOfColumns(concatenateObjects);

        return selectColumns.stream().map(c -> {
            if (containsColumnName(concatenateObjects.get(index), c)) {
                return delimit(tableName, c);
            } else {
                return dialect.asColumn("NULL", c);
            }
        }).collect(Collectors.joining(", "));
    }

    /**
     * Gets delimited table and column.
     *
     * @param tableName table name to delimit
     * @param columnName column name to delimit
     * @return the delimited table name and column name
     */
    protected String delimit(final String tableName, final String columnName) {
        final DBSQLDialect dialect = getDialect();

        return String.format("%s.%s", dialect.delimit(tableName), dialect.delimit(columnName));
    }

    private static Set<String> intersectOfColumns(final List<DBConcatenateObject> concatenateObjects) {
        final Set<String> result = new LinkedHashSet<>(List.of(concatenateObjects.get(0).getColumnNames()));

        for (int i = 1; i < concatenateObjects.size(); i++) {
            result.retainAll(List.of(concatenateObjects.get(i).getColumnNames()));
        }

        return result;
    }

    /**
     * Gets unique column names from list of {@link DBConcatenateObject}.
     *
     * @param concatenateObjects list of {@link DBConcatenateObject}
     * @return set of column names
     */
    protected static Set<String> unionOfColumns(final List<DBConcatenateObject> concatenateObjects) {
        final Set<String> result = new LinkedHashSet<>();

        for (DBConcatenateObject concatenateObject : concatenateObjects) {
            result.addAll(List.of(concatenateObject.getColumnNames()));
        }

        return result;
    }

    /**
     * Gets whether {@link DBConcatenateObject} contains column name.
     *
     * @param concatenateObject {@link DBConcatenateObject}
     * @param columnName column name
     * @return the {@code true} when data object contains column name, otherwise {@code false}
     */
    protected static boolean containsColumnName(final DBConcatenateObject concatenateObject, final String columnName) {
        return Set.of(concatenateObject.getColumnNames()).contains(columnName);
    }
}
