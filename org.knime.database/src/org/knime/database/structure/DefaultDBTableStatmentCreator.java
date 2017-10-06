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
 *   Oct 5, 2017 (Viktor_Buria): created
 */
package org.knime.database.structure;

import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.knime.database.api.DBStatementManipulator;
import org.knime.database.api.SQLQuery;
import org.knime.database.metadata.model.DBSchemaObject;

/**
 *
 * @author Viktor_Buria
 */
public class DefaultDBTableStatmentCreator implements DBTableStatmentCreator {

    private final DBStatementManipulator m_statementManipulator;

    private final SqlDialect m_dialect;

    private final DBSchemaObject m_schemaObject;

    private final DBColumn[] m_columns;

    private final DBKey[] m_keys;

    private final boolean m_temporary;

    private final boolean m_ifNotExists;

    private final String m_additionalSQLStatement;

    public DefaultDBTableStatmentCreator(final SqlDialect dialect, final DBStatementManipulator statementManipulator,
        final CreateTableParameters parameters, final String additionalSQLStatement) {
        m_statementManipulator = statementManipulator;
        m_dialect = dialect;
        m_schemaObject = parameters.getSchemaObject();
        m_columns = parameters.getColumns();
        m_keys = parameters.getKeys();
        m_temporary = parameters.isTemporary();
        m_ifNotExists = parameters.isIfNotExists();
        m_additionalSQLStatement = additionalSQLStatement;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Optional<SQLQuery> getTableExistsStatment() {
        return Optional.of(new SQLQuery("SELECT 1 as tmpcol FROM " + m_schemaObject.getFullName()));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SQLQuery getCreateTableStatment() {

        final StringBuilder builder = new StringBuilder();
        builder.append(getCreateTableFragment(m_schemaObject, m_temporary, m_ifNotExists)).append(" (")
            .append(getColumnDefinitionFragment(m_columns));
        if (m_keys.length == 0) {
            builder.append(")");
        } else {
            builder.append(", ").append(getTableConstraintsFragment(m_keys)).append(")");
        }
        if (!StringUtils.isBlank(m_additionalSQLStatement)) {
            builder.append(" ").append(m_additionalSQLStatement);
        }
        builder.append(m_dialect.terminalCharacter());
        return new SQLQuery(builder.toString());

    }

    /**
     * @param schema schema of the table
     * @param tableName name of the table
     * @param isTempTable <code>true</code> if the table is temporary table, otherwise <code>false</code>
     * @param ifNotExists <code>true</code> if the "ifNotExists" flag should be used, otherwise <code>false</code>
     * @return create table fragment
     * @throws Exception if an option is not supported
     */
    protected String getCreateTableFragment(final DBSchemaObject schemaObject, final boolean isTemporal,
        final boolean ifNotExists) {
        final String temporaryFragment = isTemporal ? m_dialect.temporary() : "";
        final String ifNotExistsFragment = ifNotExists ? "IF NOT EXISTS" : "";
        return String.format("CREATE %s TABLE %s %s", temporaryFragment, ifNotExistsFragment,
            schemaObject.getFullName());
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

    public static Builder builder(final SqlDialect sqlDialect,
        final DBStatementManipulator statementManipulator) {
        return new DefaultDBTableStatmentCreator.DefaultBuilder(sqlDialect, statementManipulator);
    }

    public static class DefaultBuilder implements Builder {

        private final SqlDialect m_dialect;

        private final DBStatementManipulator m_statementManipulator;

        private DBSchemaObject m_schemaObject;

        private DBColumn[] m_columns;

        private DBKey[] m_keys;

        private boolean m_temporary = false;

        private boolean m_ifNotExists = false;

        private String m_additionalSQLStatement;

        public DefaultBuilder(final SqlDialect sqlDialect, final DBStatementManipulator statementManipulator) {
            m_dialect = sqlDialect;
            m_statementManipulator = statementManipulator;
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public DefaultBuilder build(final SqlDialect sqlDialect, final DBStatementManipulator statementManipulator) {
            // TK_TODO Auto-generated method stub
            return null;
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public DefaultBuilder withTable(final DBSchemaObject schemaObject) {
            // TK_TODO Auto-generated method stub
            return null;
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public DefaultBuilder withColumns(final DBColumn[] columns) {
            // TK_TODO Auto-generated method stub
            return null;
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public DefaultBuilder withKeys(final DBKey[] keys) {
            // TK_TODO Auto-generated method stub
            return null;
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public DefaultBuilder withTemporary() {
            // TK_TODO Auto-generated method stub
            return null;
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public DefaultBuilder withNotExists() {
            // TK_TODO Auto-generated method stub
            return null;
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public DefaultBuilder withAdditionalSQLStatement(final String additionalStatement) {
            // TK_TODO Auto-generated method stub
            return null;
        }


    }

}
