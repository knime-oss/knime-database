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
 *   Oct 5, 2017 (Viktor_Buria): created
 */
package org.knime.database.dialect.impl;

import org.apache.commons.lang3.StringUtils;
import org.knime.database.SQLQuery;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBKey;
import org.knime.database.dialect.DBStatementManipulator;
import org.knime.database.dialect.DBTableStatementCreator;
import org.knime.database.model.impl.DefaultDBTable;

/**
 * Default implementation of {@link DBTableStatementCreator} interface
 *
 * @author Viktor_Buria
 */
public class DefaultDBTableStatementCreator implements DBTableStatementCreator {

    /**
     * An instance of {@link DBStatementManipulator} class to create an SQL statement
     */
    protected final DBStatementManipulator m_statementManipulator;

    /**
     * Constructor
     *
     * @param statementManipulator the {@link DBStatementManipulator} object to create an SQL statement
     */
    public DefaultDBTableStatementCreator(final DBStatementManipulator statementManipulator) {
        m_statementManipulator = statementManipulator;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SQLQuery getCreateTableStatment(final CreateTableParameters parameters) {
        final StringBuilder builder = new StringBuilder();
        builder
            .append(
                getCreateTableFragment(parameters.getTableName(), parameters.isTemporary(), parameters.isIfNotExists()))
            .append(" (").append(getColumnDefinitionFragment(parameters.getColumns()));
        if (parameters.getKeys().length == 0) {
            builder.append(")");
        } else {
            builder.append(", ").append(getTableConstraintsFragment(parameters.getKeys())).append(")");
        }
        if (!StringUtils.isBlank(parameters.getAdditionalSQLStatement())) {
            builder.append(" ").append(parameters.getAdditionalSQLStatement());
        }
        builder.append(m_statementManipulator.terminalCharacter());
        return new SQLQuery(builder.toString());

    }

    /**
     * @param table contains schema and table
     * @param isTemporal <code>true</code> if the table is temporary table, otherwise <code>false</code>
     * @param ifNotExists <code>true</code> if the "ifNotExists" flag should be used, otherwise <code>false</code>
     * @return create table fragment
     */
    protected String getCreateTableFragment(final DefaultDBTable table, final boolean isTemporal,
        final boolean ifNotExists) {
        final String tableName =
            isTemporal ? m_statementManipulator.enrichTempTableName(table.getName()) : table.getName();
        final String fullTableName = m_statementManipulator.getSQLTableName(table.getSchemaName(), tableName);
        final String temporaryFragment = isTemporal ? m_statementManipulator.temporary() : "";
        final String ifNotExistsFragment = ifNotExists ? m_statementManipulator.ifNotExists() : "";
        return String.format("CREATE %s TABLE %s %s", temporaryFragment, ifNotExistsFragment, fullTableName);
    }

    /**
     * Creates column definitions statement to create a table in database
     *
     * @param columns columns of the table
     * @return column definitions statement
     */
    protected String getColumnDefinitionFragment(final DBColumn[] columns) {
        final StringBuilder builder = new StringBuilder();
        for (DBColumn column : columns) {
            final String notNullFragment = column.isNotNull() ? "NOT NULL" : "";
            builder.append(String.format("%s %s %s, ", m_statementManipulator.quoteIdentifier(column.getName()),
                column.getType(), notNullFragment));
        }

        // removes the tailing ", "
        return builder.substring(0, builder.lastIndexOf(","));
    }

    /**
     * Creates key constraints statement to create a table in database
     *
     * @param keys keys of the table
     * @return table constraints fragment
     */
    protected String getTableConstraintsFragment(final DBKey[] keys) {
        final StringBuilder builder = new StringBuilder();
        for (DBKey key : keys) {
            final String keyName = m_statementManipulator.quoteIdentifier(key.getName());
            final String keyConstraint = key.isPrimaryKey() ? "PRIMARY KEY" : "UNIQUE";
            builder.append(String.format("CONSTRAINT %s %s (", keyName, keyConstraint));

            for (final DBColumn col : key.getColumns()) {
                final String columnName = m_statementManipulator.quoteIdentifier(col.getName());
                builder.append(String.format("%s, ", columnName));
            }

            // replace last "," character with ")"
            builder.replace(builder.lastIndexOf(","), builder.length(), ")").append(", ");
        }

        // removes the tailing ", "
        return builder.substring(0, builder.lastIndexOf(","));
    }

}
