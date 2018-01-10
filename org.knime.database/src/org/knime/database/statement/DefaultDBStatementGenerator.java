/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME GmbH, Konstanz, Germany
 *  Website: http://www.knime.org; Email: contact@knime.org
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
 *  KNIME and ECLIPSE being a combined program, KNIME GMBH herewith grants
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
 *   Oct 11, 2017 (Viktor_Buria): created
 */
package org.knime.database.statement;

import java.util.Arrays;
import java.util.Objects;
import java.util.stream.Collectors;

import org.knime.database.api.SQLQuery;
import org.knime.database.api.statement.DBStatementGenerator;
import org.knime.database.api.statement.DBStatementManipulator;
import org.knime.database.api.statement.DBTableStatementCreator;
import org.knime.database.api.statement.pivot.PivotParameters;
import org.knime.database.api.statement.pivot.PivotStatementGenerator;
import org.knime.database.metadata.model.DBTableName;
import org.knime.database.structure.DefaultDBTableStatementCreator;

/**
 *
 * @author Viktor_Buria
 */
public class DefaultDBStatementGenerator implements DBStatementGenerator {

    /**
     * DBStatementManipulator
     */
    protected final DBStatementManipulator m_statementManipulator;

    /**
     * PivotStatementGenerator
     */
    protected final PivotStatementGenerator m_pivotStatementGenerator;

    /**
     * @param statementManipulator
     * @param pivotStatementGenerator
     */
    public DefaultDBStatementGenerator(final DBStatementManipulator statementManipulator,
        final PivotStatementGenerator pivotStatementGenerator) {
        m_statementManipulator = statementManipulator;
        m_pivotStatementGenerator = pivotStatementGenerator;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBTableStatementCreator getDBTableStatementCreator() {
        return new DefaultDBTableStatementCreator(m_statementManipulator);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SQLQuery getTableExistsStatement(final DBTableName table) {
        final String tableName = m_statementManipulator.getSQLTableName(table);
        return m_statementManipulator.forMetadataOnly(new SQLQuery("SELECT 1 as tmpcol FROM " + tableName));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SQLQuery getDropTableStatement(final DBTableName table, final boolean cascade) {
        final StringBuilder query = new StringBuilder("DROP TABLE ");
        query.append(m_statementManipulator.getSQLTableName(table));
        if (cascade) {
            query.append(" CASCADE");
        }
        return new SQLQuery(query.toString());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SQLQuery[] getCreateTableAsSelectStatement(final DBTableName table, final SQLQuery sql) {
        return new SQLQuery[]{new SQLQuery(
            String.format("CREATE TABLE %s AS (%s)", m_statementManipulator.getSQLTableName(table), sql.getQuery()))};
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SQLQuery createSelectTableStatement(final String schema, final String table) {
        return new SQLQuery("SELECT * FROM " + m_statementManipulator.getSQLTableName(schema, table) + "");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SQLQuery createInsertStatement(final DBTableName table, final String[] columnNames) {

        final String wildCards = Arrays.stream(columnNames).map(v -> "?").collect(Collectors.joining(","));
        final StringBuilder wildcard = new StringBuilder("(").append(wildCards).append(")");

        String columnNameString =
            Arrays.stream(columnNames).map(m_statementManipulator::quoteIdentifier).collect(Collectors.joining(", "));
        final String query = "INSERT INTO " + m_statementManipulator.getSQLTableName(table) + " (" + columnNameString
            + ") VALUES " + wildcard;

        return new SQLQuery(query);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SQLQuery createUpdateStatement(final DBTableName table, final String[] setColumns,
        final String[] whereColumns) {
        final StringBuilder query =
            new StringBuilder("UPDATE " + m_statementManipulator.getSQLTableName(table) + " SET ");

        final String setColumnString =
            Arrays.stream(setColumns).map(columnName -> m_statementManipulator.quoteIdentifier(columnName) + " = ?")
                .collect(Collectors.joining(","));
        query.append(setColumnString + " WHERE ");

        final String whereColumnString =
            Arrays.stream(whereColumns).map(columnName -> m_statementManipulator.quoteIdentifier(columnName) + " = ?")
                .collect(Collectors.joining(" AND "));
        query.append(whereColumnString);

        return new SQLQuery(query.toString());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SQLQuery createDeleteStatement(final DBTableName table, final String[] whereColumns) {
        final StringBuilder query =
            new StringBuilder("DELETE FROM " + m_statementManipulator.getSQLTableName(table) + " WHERE");

        final String whereColumnString =
            Arrays.stream(whereColumns).map(columnName -> m_statementManipulator.quoteIdentifier(columnName) + " = ?")
                .collect(Collectors.joining(" AND "));

        query.append(whereColumnString);

        return new SQLQuery(query.toString());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SQLQuery forMetadataOnly(final SQLQuery sql) {
        final String query = String.format("SELECT * FROM (%s) %s WHERE (1 = 0)", sql.getQuery(),
            m_statementManipulator.getTempTableName());
        return new SQLQuery(query);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SQLQuery createPivotStatement(final PivotParameters pivotParameters) {
        final String pivotStmt = m_pivotStatementGenerator.getPivotStatement(m_statementManipulator, pivotParameters);
        return new SQLQuery(pivotStmt);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SQLQuery createDistinctSelectFromQuery(final SQLQuery query, final String... columns) {
        Objects.requireNonNull(columns, "columns");

        final String columnNames =
            Arrays.stream(columns).map(m_statementManipulator::quoteIdentifier).collect(Collectors.joining(", "));

        if (columnNames.isEmpty()) {
            throw new IllegalArgumentException(
                String.format("Column names (%s) are not valid. ", Arrays.asList(columns)));
        }

        final String distinctQuery = String.format("SELECT DISTINCT %s FROM ( %s ) T", columnNames, query.getQuery());
        return new SQLQuery(distinctQuery);
    }

}
