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

import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.knime.database.DBType;
import org.knime.database.SQLQuery;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBSQLDialectParameters;
import org.knime.database.dialect.impl.SQL92DBSQLDialect;
import org.knime.database.model.DBSchemaObject;

/**
 * {@link DBSQLDialect} for DB2 databases.
 *
 * @author Noemi Balassa, KNIME.com
 */
public class Db2DBSQLDialect extends SQL92DBSQLDialect {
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

    @Override
    protected void appendTableDefinitionStart(final StringBuilder statement, final CreateTableParameters parameters,
        final DBSQLDialectParameters dialectParameters) {
        final DBSchemaObject schemaObject = parameters.getTableName();
        final String tableName;
        if (parameters.isTemporary()) {
            statement.append("DECLARE ");
            statement.append(temporary()).append(' ');
            tableName = enrichTempTableName(schemaObject.getName(), dialectParameters);
        } else {
            statement.append("CREATE ");
            tableName = schemaObject.getName();
        }
        statement.append("TABLE ");
        statement.append(createFullName(schemaObject.getSchemaName(), tableName, dialectParameters));
    }

    @Override
    protected void appendColumnDefinitions(final StringBuilder statement, final CreateTableParameters parameters,
        final DBSQLDialectParameters dialectParameters) {

        final Set<String> constrainedColumns = Stream.of(parameters.getUniqueConstraints())
            .flatMap(c -> c.getColumns().stream()).map(DBColumn::getName).collect(Collectors.toSet());

        boolean separate = false;
        for (final DBColumn column : parameters.getColumns()) {
            if (separate) {
                statement.append(", ");
            } else {
                separate = true;
            }
            statement.append(delimitIdentifier(column.getName(), dialectParameters)).append(' ')
                .append(column.getType());
            // Append the "NOT NULL" modifier for columns used in unique constraints.
            // https://www.ibm.com/support/knowledgecenter/en/SSEPEK_10.0.0/codes/src/tpc/n542.html
            if (column.isNotNull() || constrainedColumns.contains(column.getName())) {
                statement.append(" NOT NULL");
            }
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SQLQuery[] getCreateTableAsSelectStatement(final DBSchemaObject schemaObject, final SQLQuery sql,
        final DBSQLDialectParameters dialectParameters) {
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
        final DBSQLDialectParameters dialectParameters) {
        // Db2 does not support the cascade option.
        return super.getDropTableStatement(schemaObject, false, dialectParameters);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String temporary() {
        return "GLOBAL TEMPORARY";
    }

}
