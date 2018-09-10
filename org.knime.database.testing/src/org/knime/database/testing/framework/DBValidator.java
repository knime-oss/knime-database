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

package org.knime.database.testing.framework;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Comparator;

import org.knime.database.testing.framework.validator.DefaultDBValidator;

/**
 * Provude support methods for a database integration testing.
 *
 * @author Viktor Buria
 */
@SuppressWarnings("javadoc")
public interface DBValidator {

    // Metadata constants
    String TABLE_NAME = "TABLE_NAME";

    String TABLE_TYPE = "TABLE_TYPE";

    String COLUMN_NAME = "COLUMN_NAME";

    String TYPE_NAME = "TYPE_NAME";

    String COLUMN_SIZE = "COLUMN_SIZE";

    String NULLABLE = "NULLABLE";

    String PK_NAME = "PK_NAME";

    @FunctionalInterface
    public interface DBValidatorSupplier<V extends DBValidator> {
        V createValidator(Connection connection) throws SQLException;
    }

    @FunctionalInterface
    public interface MetadataConsumer {
        void verify(DatabaseMetaData metaData) throws SQLException;
    }

    void verifyMetadata(MetadataConsumer consumer) throws Exception;

    String getValidationQuery();

    /**
     * Returns whether the given table name exists in the database denoted by the connection.
     *
     * @param tableName
     * @return
     * @throws SQLException
     */
    Boolean hasTable(String tableName) throws SQLException;

    int queryRowNumbers(String query) throws SQLException;

    int queryRowNumbers(String tableName, String whereClause) throws SQLException;

    String getDatabaseProductName() throws SQLException;

    /**
     * Executes SQL query and return data as {@code Object} two-dimensional array.
     *
     * @param query the SQL query to be executed
     * @param rowSorter the {@link Comparator} function reorder the output data
     * @param columns the SELECT column names. All available columns will be used to produce an outcome in case of the
     *            empty array.
     * @return
     * @throws SQLException if database throw an exception
     */
    Object[][] executeQuery(String query, Comparator<Object[]> rowSorter, String... columns) throws SQLException;

    /**
     * Executes SQL query and parse a result with the help of {@code ResultSetFunction}.
     *
     * @param query the SQL query to be executed
     * @param resultParser the implementation of a result parser functional interface.
     * @return
     * @throws SQLException if database throw an exception
     */
    <R> R executeQuery(String query, DefaultDBValidator.ResultSetFunction<R> resultParser) throws SQLException;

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

}
