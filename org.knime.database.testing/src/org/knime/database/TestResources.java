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
public class TestResources {

	public static final String CSV_DIR = "src/csv/";

	public static final String FUNCTIONAL = "functional/";

	public static final String DATABASE_WRITER = "database_writer/";

	public static final String DB_WRITER_SINGLE_CSV_PATH = CSV_DIR + FUNCTIONAL + DATABASE_WRITER + "single/";

	public static final String DB_WRITER_BATCH_CSV_PATH = CSV_DIR + FUNCTIONAL + DATABASE_WRITER + "batch/";

	public static final String DB_WRITER_NO_CAT_CSV_PATH = CSV_DIR + FUNCTIONAL + DATABASE_WRITER + "not_categorized/";

	public static final String DB_WRITER_EXECUTOR_CSV_PATH = CSV_DIR + "database_writer_executor/";

	public static final String STATEMENT_GENERATION = "statement_generation/";

	public static final String DB_STATEMENT_PIVOT_CSV_PATH = CSV_DIR + STATEMENT_GENERATION + "pivot/";

	public static final String DB_STATEMENT_DISTINCT_CSV_PATH = CSV_DIR + STATEMENT_GENERATION + "distinct/";

}
