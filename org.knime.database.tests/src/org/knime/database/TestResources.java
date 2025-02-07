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

    public static final String SNOWFLAKE_DB_TYPE = "snowflake";

    private TestResources() {
        throw new UnsupportedOperationException();
    }

}
