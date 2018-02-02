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

package org.knime.database.extension.db2.dialect;

import org.knime.database.DBType;
import org.knime.database.SQLQuery;
import org.knime.database.dialect.DBDialect;
import org.knime.database.dialect.DBDialectParameters;
import org.knime.database.dialect.impl.SQL92DBDialect;
import org.knime.database.model.DBSchemaObject;

/**
 * {@link DBDialect} for DB2 databases.
 * 
 * @author Noemi Balassa, KNIME.com
 */
public class DB2DBDialect extends SQL92DBDialect {
    // TODO: This dialect always supports case.

    /**
     * {@inheritDoc}
     */
    @Override
    public String getDescription() {
        return "IBM Db2 dialect";
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getName() {
        return "db2";
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean supports(final DBType databaseType) {
        return databaseType.getName().startsWith("db2");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SQLQuery[] getCreateTableAsSelectStatement(final DBSchemaObject schemaObject, final SQLQuery sql,
        final DBDialectParameters dialectParameters) {
        final String fullSchemaObjectName = createFullName(schemaObject, dialectParameters);
        return new SQLQuery[]{
            new SQLQuery("CREATE TABLE " + fullSchemaObjectName + " AS (" + sql.getQuery() + ") WITH NO DATA"),
            new SQLQuery("INSERT INTO " + fullSchemaObjectName + " (" + sql.getQuery() + ')')};
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SQLQuery getDropTableStatement(final DBSchemaObject schemaObject, final boolean cascade,
        final DBDialectParameters dialectParameters) {
        // Db2 does not support the cascade option.
        return super.getDropTableStatement(schemaObject, false, dialectParameters);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String ifNotExists() {
        return "IF NOT EXISTS";
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean supportsIfNotExists() {
        return true;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String temporary() {
        return "USER TEMPORARY";
    }

}
