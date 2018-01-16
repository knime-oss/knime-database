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
import java.sql.SQLException;

/**
 *
 * @author Viktor Buria, KNIME.com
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

    void verifyMetadata(final MetadataConsumer consumer) throws Exception;

    String getValidationQuery();

    /**
     * Returns whether the given table name exists in the database denoted by the connection.
     *
     * @param tableName
     * @return
     * @throws SQLException
     */
    Boolean hasTable(String tableName) throws SQLException;

    int queryRowNumbers(String tableName, String whereClause) throws SQLException;

    String getDatabaseProductName() throws SQLException;

}
