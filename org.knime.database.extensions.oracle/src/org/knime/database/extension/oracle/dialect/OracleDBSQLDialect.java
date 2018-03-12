/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME.com, Zurich, Switzerland
 *
 * You may not modify, publish, transmit, transfer or sell, reproduce,
 * create derivative works from, distribute, perform, display, or in
 * any way exploit any of the content, in whole or in part, except as
 * otherwise expressly permitted in writing by the copyright owner or
 * as specified in the license file distributed with this product.
 *
 * If you have any questions please contact the copyright holder:
 * website: www.knime.com
 * email: contact@knime.com
 * ---------------------------------------------------------------------
 */

package org.knime.database.extension.oracle.dialect;

import java.util.Arrays;
import java.util.stream.Collectors;

import org.apache.commons.lang3.ArrayUtils;
import org.knime.database.DBType;
import org.knime.database.SQLQuery;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBSQLDialectParameters;
import org.knime.database.dialect.impl.SQL92DBSQLDialect;
import org.knime.database.model.DBSchemaObject;

/**
 * {@link DBSQLDialect} for Oracle databases.
 *
 * @author Noemi Balassa, KNIME.com
 */
public class OracleDBSQLDialect extends SQL92DBSQLDialect {
    // TODO: This dialect always supports case.

    /**
     * {@inheritDoc}
     */
    @Override
    public String getDescription() {
        return "Oracle SQL dialect";
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getName() {
        return "oracle";
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean supports(final DBType databaseType) {
        return databaseType.getName().startsWith("oracle");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SQLQuery[] getCreateTableAsSelectStatement(final DBSchemaObject schemaObject, final SQLQuery sql,
        final DBSQLDialectParameters dialectParameters) {
        return new SQLQuery[]{new SQLQuery(
            "CREATE TABLE " + createFullName(schemaObject, dialectParameters) + " AS (" + sql.getQuery() + ')')};
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SQLQuery[] createMergeStatement(final DBSchemaObject schemaObject, final String[] setColumns,
        final String[] whereColumns, final DBSQLDialectParameters dialectParameters) {

        final String[] columns = ArrayUtils.addAll(setColumns, whereColumns);
        final StringBuilder query = new StringBuilder("MERGE INTO ")
            .append(createFullName(schemaObject, dialectParameters)).append(" d USING ( SELECT ")
            .append(Arrays.stream(columns).map(column -> "? " + delimitIdentifier(column, dialectParameters))
                .collect(Collectors.joining(",")))
            .append(" FROM dual) t ON (")
            .append(Arrays.stream(whereColumns).map(column -> delimitIdentifier(column, dialectParameters))
                .map(column -> "d." + column + "= t." + column).collect(Collectors.joining(" AND ")))
            .append(") WHEN MATCHED THEN UPDATE SET ")
            .append(Arrays.stream(setColumns).map(column -> delimitIdentifier(column, dialectParameters))
                .map(column -> "d." + column + "= t." + column).collect(Collectors.joining(",")))
            .append("WHEN NOT MATCHED THEN INSERT (")
            .append(Arrays.stream(columns).map(column -> delimitIdentifier(column, dialectParameters))
                .collect(Collectors.joining(",")))
            .append(") VALUES (")
            .append(Arrays.stream(columns).map(column -> "t." + delimitIdentifier(column, dialectParameters))
                .collect(Collectors.joining(",")))
            .append(")");
        return new SQLQuery[]{new SQLQuery(query.toString())};

    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SQLQuery getDropTableStatement(final DBSchemaObject schemaObject, final boolean cascade,
        final DBSQLDialectParameters dialectParameters) {
        final StringBuilder statement =
            new StringBuilder("DROP TABLE ").append(createFullName(schemaObject, dialectParameters));
        if (cascade) {
            statement.append(" CASCADE CONSTRAINTS");
        }
        return new SQLQuery(statement.toString());
    }
}
