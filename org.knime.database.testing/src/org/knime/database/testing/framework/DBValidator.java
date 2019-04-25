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

package org.knime.database.testing.framework;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLType;
import java.util.Comparator;
import java.util.Map;

import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.testing.framework.validator.DefaultDBValidator;

/**
 * Contains support methods for database integration testing.
 *
 * @author Viktor Buria
 */
public interface DBValidator {

    // Metadata constants
    /**
     * Metadata key to define a database table name.
     */
    String TABLE_NAME = "TABLE_NAME";

    /**
     * Metadata key to define a database table type.
     */
    String TABLE_TYPE = "TABLE_TYPE";

    /**
     * Metadata key to define a database table column name.
     */
    String COLUMN_NAME = "COLUMN_NAME";

    /**
     * Metadata key to define a database table type name.
     */
    String TYPE_NAME = "TYPE_NAME";

    /**
     * Metadata key to define a database table column size.
     */
    String COLUMN_SIZE = "COLUMN_SIZE";

    /**
     * Metadata key to define a database table column's nullable flag.
     */
    String NULLABLE = "NULLABLE";

    /**
     * Metadata to define for a database table primary key.
     */
    String PK_NAME = "PK_NAME";

    /**
     * Supplier interface for the {@link DBValidator} object.
     *
     * @param <V> the type of the {@link DBValidator}
     *
     * @author Viktor Buria
     */
    @FunctionalInterface
    public interface DBValidatorSupplier<V extends DBValidator> {
        /**
         * Creates a database validator object.
         *
         * @param connection the database {@link Connection} object
         * @return the {@link DBValidator} object
         * @throws SQLException if database is not available
         */
        V createValidator(Connection connection) throws SQLException;
    }

    /**
     * Consumer interface for the {@link DatabaseMetaData} object.
     *
     * @author Viktor Buria
     */
    @FunctionalInterface
    public interface MetadataConsumer {
        /**
         * Accept a database metadata.
         *
         * @param metaData the {@link DatabaseMetaData} object
         * @throws SQLException if database is not available
         */
        void accept(DatabaseMetaData metaData) throws SQLException;
    }

    /**
     * Creates database column object for the {@link DBValidator} methods.
     *
     * @param name a name of the database column
     * @param javaType the Java type for conversion
     * @return the new instance of the {@link DBValidator.Column}
     */
    static Column column(final String name, final Class<?> javaType) {
        return new Column(name, javaType);
    }

    /**
     * Verifies a database metadata by the given {@link MetadataConsumer}.
     *
     * @param consumer the {@link MetadataConsumer} object
     * @throws Exception if any exception has occurred during the verification
     */
    void verifyMetadata(MetadataConsumer consumer) throws Exception;

    /**
     * Provides a validation query to check a database connection.
     *
     * @return the SQL validation query
     */
    String getValidationQuery();

    /**
     * Returns whether the given table name exists in the database denoted by the connection.
     *
     * @param tableName the database table name
     * @return {@code true} if database table exists, otherwise {@code false}.
     * @throws SQLException if database is not available
     */
    Boolean hasTable(String tableName) throws SQLException;

    /**
     * Executes SQL query and returns number of rows from a result of the query execution.
     *
     * @param query the given SQL query string
     * @return number of rows in the returned result from database
     * @throws SQLException if database is not available
     */
    int queryRowNumbers(String query) throws SQLException;

    /**
     * Executes SQL query generated by the given table name and WHERE condition, than returns number of rows from a
     * result of the query execution.
     *
     * @param tableName the given SQL query string
     * @param whereClause the WHERE condition to apply
     * @return number of rows in the returned result from database
     * @throws SQLException if database is not available
     */

    int queryRowNumbers(String tableName, String whereClause) throws SQLException;

    /**
     * Gets a database product name.
     *
     * @return the database product name
     * @throws SQLException if database is not available
     */
    String getDatabaseProductName() throws SQLException;

    /**
     * Executes SQL query and return data as {@code Object} two-dimensional array.
     *
     * @param query the SQL query to be executed
     * @param rowSorter the {@link Comparator} function reorder the output data
     * @param columns the SELECT column names. All available columns will be used to produce an outcome in case of the
     *            empty array.
     * @return result of query execution as a two dimensional array
     * @throws SQLException if database throw an exception
     *
     * @deprecated please use the second version of the executeQuery() method to avoid discrepancy between various
     *             database and returns type.
     */
    @Deprecated
    Object[][] executeQuery(String query, Comparator<Object[]> rowSorter, String... columns) throws SQLException;

    /**
     * Executes SQL query and return data as {@code Object} two-dimensional array.
     *
     * @param query the SQL query to be executed
     * @param rowSorter the {@link Comparator} function reorder the output data
     * @param columns the SELECT column names and java type to convert. All available columns will be used to produce an
     *            outcome in case of the empty array.
     * @return result of query execution as a two-dimensional array
     * @throws SQLException if database throws an exception
     */
    Object[][] executeQuery(String query, Comparator<Object[]> rowSorter, Column... columns) throws SQLException;

    /**
     * Executes SQL query and parse a result with the help of {@code ResultSetFunction}.
     *
     * @param query the SQL query to be executed
     * @param resultParser the implementation of a result parser functional interface.
     * @param <R> the type of the execution result
     * @return a result of the query execution
     * @throws SQLException if database throw an exception
     */
    <R> R executeQuery(String query, DefaultDBValidator.ResultSetFunction<R> resultParser) throws SQLException;

    /**
     * Returns mapping between column names and column types from the given SQL query.
     *
     * @param dialect {@link DBSQLDialect} to use
     * @param query the SQL query as source
     * @return a {@link Map} of column names and column SQL types.
     * @throws SQLException if database is not available
     */
    Map<String, SQLType> getColumnTypeMappingFor(DBSQLDialect dialect, String query) throws SQLException;

    /**
     * Validates the columns from database.
     *
     * @param query the query to run
     * @param columns expected columns inside the query
     * @return the {@code true} if only the given columns are in the query
     * @throws SQLException if an error happens during the query running
     */
    boolean hasOnlyGivenColumns(String query, String... columns) throws SQLException;

    /**
     * Represents a functional interface to convert a <code>ResultSet</code> values into a proper format.
     *
     * @author Viktor Buria, KNIME
     * @param <R> the type of a resulting data structure
     */
    @FunctionalInterface
    interface ResultSetFunction<R> {
        /**
         * Apply this function to the {@link ResultSet} argument.
         *
         * @param rs the {@link ResultSet} for processing
         * @return the produced object as a result of {@link ResultSet} transformation
         * @throws SQLException if {@link ResultSet} has invalid data or data can not be retrieved.
         */
        R apply(ResultSet rs) throws SQLException;
    }

    /**
     * Container for database column name and Java type for conversion.
     *
     * @author Viktor Buria
     */
    class Column {

        private final String m_name;

        private final Class<?> m_javaType;

        /**
         * Constructs the {@link Column} object.
         *
         * @param name the column name
         * @param javaType the Java type for a data converter
         */
        public Column(final String name, final Class<?> javaType) {
            m_name = name;
            m_javaType = javaType;
        }

        /**
         * Gets database column name.
         *
         * @return the column name as {@link String}
         */
        public String getName() {
            return m_name;
        }

        /**
         * Gets Java type to convert data from the database column.
         *
         * @return the {@link Class} of Java type for a column conversion
         */
        public Class<?> getJavaType() {
            return m_javaType;
        }

    }

}
