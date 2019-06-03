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

package org.knime.database.dialect;

import org.knime.database.model.DBTable;

/**
 * Container object for collecting data to create a new table in a database. A Builder design pattern has been used to
 * create immutable container and provide a better code extensibility.
 *
 * @author Viktor Buria
 */
public final class CreateTableParameters {

    private final DBTable m_table;

    private final DBColumn[] m_columns;

    private final DBUniqueConstraint[] m_uniqueConstraints;

    private final boolean m_temporary;

    private final boolean m_ifNotExists;

    private final String m_additionalSQLStatement;

    /**
     * Provide a new Builder object.
     *
     * @param table the optionally qualified table name.
     * @return a new {@link Builder} instance.
     */
    public static Builder builder(final DBTable table) {
        return new Builder(table);
    }

    /**
     * Provide a new Builder object.
     *
     * @param table table name to create
     * @param columns columns of the table
     * @param uniqueConstraints the unique constraints of the table.
     * @return new instance of Builder
     */
    public static Builder builder(final DBTable table, final DBColumn[] columns,
        final DBUniqueConstraint[] uniqueConstraints) {
        return new Builder(table).withColumns(columns).withUniqueConstraints(uniqueConstraints);
    }

    private CreateTableParameters(final DBTable table, final DBColumn[] columns,
        final DBUniqueConstraint[] uniqueConstraints, final boolean temporary, final boolean ifNotExists,
        final String additionalSQLStatement) {
        if (columns == null || columns.length == 0) {
            throw new IllegalArgumentException("At least one column must be defined");
        }
        m_table = table;
        m_columns = columns;
        m_uniqueConstraints = uniqueConstraints;
        m_temporary = temporary;
        m_ifNotExists = ifNotExists;
        m_additionalSQLStatement = additionalSQLStatement;
    }

    /**
     * Gets the table name.
     *
     * @return a {@link DBTable} object
     */
    public DBTable getTableName() {
        return m_table;
    }

    /**
     * Gets the columns of the table.
     *
     * @return an array of {@link DBColumn} objects
     */
    public DBColumn[] getColumns() {
        return m_columns;
    }

    /**
     * Gets the unique constraints of the table.
     *
     * @return an array of {@link DBUniqueConstraint} objects
     */
    public DBUniqueConstraint[] getUniqueConstraints() {
        return m_uniqueConstraints;
    }

    /**
     * Gets {@code true} if the table is temporary.
     *
     * @return option to create temporary table
     */
    public boolean isTemporary() {
        return m_temporary;
    }

    //TODO revise, if it not exists?
    /**
     * Gets {@code true} if the table is not exists.
     *
     * @return option to create the table only if it does not exist
     */
    public boolean isIfNotExists() {
        return m_ifNotExists;
    }

    /**
     * Gets the additional SQL statement to append to the statement.
     *
     * @return additional SQL statement appended to the create table statement
     */
    public String getAdditionalSQLStatement() {
        return m_additionalSQLStatement;
    }

    /**
     * Builder class for the {@link CreateTableParameters}.
     *
     * @author Viktor Buria
     */
    public static final class Builder {

        private static final DBColumn[] NO_COLUMNS = {};

        private static final DBUniqueConstraint[] NO_CONSTRAINTS = {};

        private String m_additionalSQLStatement;

        private DBColumn[] m_columns = NO_COLUMNS;

        private boolean m_ifNotExists;

        private final DBTable m_table;

        private boolean m_temporary;

        private DBUniqueConstraint[] m_uniqueConstraints = NO_CONSTRAINTS;

        private Builder(final DBTable table) {
            m_table = table;
        }

        /**
         * Creates a new {@link CreateTableParameters} object.
         *
         * @return immutable instance of {link@ CreateTableParameters}
         */
        public CreateTableParameters build() {
            return new CreateTableParameters(m_table, m_columns, m_uniqueConstraints, m_temporary, m_ifNotExists,
                m_additionalSQLStatement);
        }

        /**
         * Adds additional SQL statement option to the {@link Builder}.
         *
         * @param sqlStatement additional SQL statement appended to the create table statement
         * @return this
         */
        public Builder withAdditionalSQLStatement(final String sqlStatement) {
            m_additionalSQLStatement = sqlStatement;
            return this;
        }

        /**
         * Sets all the columns of the table.
         *
         * @param columns the columns of the table to be built.
         * @return this builder.
         */
        public Builder withColumns(final DBColumn... columns) {
            m_columns = columns;
            return this;
        }

        /**
         * Adds if not exists option to the {@link Builder}.
         *
         * @param ifNotExists option to create the table only if it does not exist
         * @return this
         */
        public Builder withIfNotExists(final boolean ifNotExists) {
            m_ifNotExists = ifNotExists;
            return this;
        }

        /**
         * Adds temporary option to the {@link Builder}.
         *
         * @param temporary {@code boolean} indicator to create a temporary table.
         * @return this
         */
        public Builder withTemporary(final boolean temporary) {
            m_temporary = temporary;
            return this;
        }

        /**
         * Sets all the unique constraints of the table.
         *
         * @param uniqueConstraints the unique constraints of the table to be built.
         * @return this builder.
         */
        public Builder withUniqueConstraints(final DBUniqueConstraint... uniqueConstraints) {
            m_uniqueConstraints = uniqueConstraints;
            return this;
        }

    }

}
