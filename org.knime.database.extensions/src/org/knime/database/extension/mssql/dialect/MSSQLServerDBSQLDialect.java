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

package org.knime.database.extension.mssql.dialect;

import java.util.Objects;

import org.knime.database.DBType;
import org.knime.database.SQLQuery;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBSQLDialectParameters;
import org.knime.database.dialect.impl.SQL92DBSQLDialect;
import org.knime.database.model.DBSchemaObject;

/**
 * {@link DBSQLDialect} for Microsoft SQL Server databases.
 *
 * @author Noemi Balassa, KNIME.com
 */
public class MSSQLServerDBSQLDialect extends SQL92DBSQLDialect {
    // TODO: This dialect always supports case.

    /**
     * {@inheritDoc}
     */
    @Override
    public String getDescription() {
        return "Microsoft SQL Server SQL dialect";
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getName() {
        return "mssqlserver";
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean supports(final DBType databaseType) {
        return databaseType.getName().startsWith("mssqlserver");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String enrichTempTableName(final String tempTable, final DBSQLDialectParameters dialectParameters) {
        final String trimmedTempTable = Objects.requireNonNull(tempTable, "tempTable").trim();
        if (trimmedTempTable.isEmpty()) {
            if (tempTable.isEmpty()) {
                throw new IllegalArgumentException("tempTable must not be empty.");
            }
            throw new IllegalArgumentException("tempTable must not contain whitespace only.");
        }
        final String result;
        if (trimmedTempTable.startsWith("#")) {
            // TODO: A warning may make sense:
            // "Leading # does not have to be set manually. This might have an unexpected effect."
            result = trimmedTempTable;
        } else {
            result = "#" + trimmedTempTable;
        }
        return result;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SQLQuery[] getCreateTableAsSelectStatement(final DBSchemaObject schemaObject, final SQLQuery sql,
        final DBSQLDialectParameters dialectParameters) {
        return new SQLQuery[]{new SQLQuery("SELECT * INTO " + createFullName(schemaObject, dialectParameters)
            + " FROM (" + sql.getQuery() + ") AS " + getTempTableName(dialectParameters))};
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SQLQuery getDropTableStatement(final DBSchemaObject schemaObject, final boolean cascade,
        final DBSQLDialectParameters dialectParameters) {
        // MS SQL Server does not support the cascade option.
        return super.getDropTableStatement(schemaObject, false, dialectParameters);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String temporary() {
        return "";
    }

}
