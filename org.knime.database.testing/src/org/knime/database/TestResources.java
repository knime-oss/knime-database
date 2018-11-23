/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME AG, Zurich, Switzerland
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

package org.knime.database;

/**
 *
 * @author Mor Kalla, KNIME AG, Zurich, Switzerland
 */
@SuppressWarnings("javadoc")
public final class TestResources {

    private static final String CSV_DIR = "src/csv/";

    private static final String FUNCTIONAL = "functional/";

    private static final String DATABASE_WRITER = "database_writer/";

    public static final String DB_WRITER_SINGLE_CSV_PATH = CSV_DIR + FUNCTIONAL + DATABASE_WRITER + "single/";

    public static final String DB_WRITER_BATCH_CSV_PATH = CSV_DIR + FUNCTIONAL + DATABASE_WRITER + "batch/";

    public static final String DB_WRITER_NO_CAT_CSV_PATH = CSV_DIR + FUNCTIONAL + DATABASE_WRITER + "not_categorized/";

    public static final String DB_WRITER_EXECUTOR_CSV_PATH = CSV_DIR + "database_writer_executor/";

    public static final String DB_STATEMENT_GENERATION_CSV_PATH = CSV_DIR + "statement_generation/";

    public static final String DB_ROW_FILTER_CSV_PATH = CSV_DIR + "agent/row_filter/";

    private static final String GENERAL = "general/";

    public static final String GENERAL_PATH = CSV_DIR + FUNCTIONAL + GENERAL;

    public static final String DATA_TYPE_MAPPING = "data_type_mapping/";

    public static final String DATA_TYPE_MAPPING_CSV_PATH = CSV_DIR + FUNCTIONAL + DATA_TYPE_MAPPING;

    public static final DBType DATABASE_TYPE_1 = DBTypeRegistry.getInstance().getUnregisteredDBType("DBTYPE_1");

    public static final DBType DATABASE_TYPE_2 = DBTypeRegistry.getInstance().getUnregisteredDBType("DBTYPE_2");

    public static final DBType DATABASE_TYPE_UNKNOWN = DBTypeRegistry.getInstance().getUnregisteredDBType("UNKNOWN");

    private TestResources() {
        throw new UnsupportedOperationException();
    }

}
