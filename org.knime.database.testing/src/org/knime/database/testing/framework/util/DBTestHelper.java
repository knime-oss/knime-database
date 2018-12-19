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

package org.knime.database.testing.framework.util;

import java.sql.SQLException;
import java.sql.SQLType;
import java.util.concurrent.ExecutionException;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.streamable.RowInput;
import org.knime.database.agent.ddl.DBStructureManipulator;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.agent.writer.InputData;
import org.knime.database.agent.writer.InsertParameters;
import org.knime.database.agent.writer.UIParameters;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBUniqueConstraint;
import org.knime.database.extension.msaccess.MSAccess;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;

/**
 * Utilities to support database testing by providing basic operations like database table creation and inserting test
 * data into database.
 *
 * @author Viktor Buria
 */
public final class DBTestHelper {

    /**
     * A dummy value of the {@link ExecutionMonitor}.
     */
    public static final ExecutionMonitor EXECUTION_MONITOR = new ExecutionMonitor();

    private DBTestHelper() {
        throw new UnsupportedOperationException();
    }

    /**
     * Gets string representation of INTEGER SQL Type by the given session.
     * 
     * @param session the {@link DBSession} object
     * @return the INTEGER SQL type as {@link String}
     */
    public static String getIntegerFor(final DBSession session) {
        return MSAccess.DB_TYPE.equals(session.getDBType()) ? "LONG" : "INTEGER";
    }

    /**
     * Creates table in a database.
     *
     * @param session the {@link DBSession} object
     * @param table the name of new table
     * @param columns the columns definition
     * @throws CanceledExecutionException if operation has been canceled by user
     * @throws SQLException if exceptional cases happens on the database side
     */
    public static void createTable(final DBSession session, final DefaultDBTable table, final DBColumn... columns)
        throws CanceledExecutionException, SQLException {
        final CreateTableParameters tableParams =
            CreateTableParameters.builder(table, columns, new DBUniqueConstraint[]{}).build();
        session.getAgent(DBStructureManipulator.class).createTable(EXECUTION_MONITOR, tableParams);
    }

    /**
     * Inserts data into the table.
     *
     * @param session the {@link DBSession} object
     * @param knimeToExternal the configuration that contains the data type mapping rules
     * @param table the name of table
     * @param rowInput the {@link RowInput} container with data for insert operation
     * @param setColumns columns to insert
     * @throws InvalidSettingsException if there is no data type mapping for any of the parameter columns
     * @throws SQLException if exceptional cases happens on the database side
     * @throws CanceledExecutionException if operation has been canceled by user
     * @throws ExecutionException if there is a problem while polling rows
     */
    public static void insertData(final DBSession session, final DataTypeMappingConfiguration<SQLType> knimeToExternal,
        final DefaultDBTable table, final RowInput rowInput, final String[] setColumns)
        throws InvalidSettingsException, SQLException, CanceledExecutionException, ExecutionException {

        final InsertParameters insertParameters =
            new InsertParameters(new UIParameters(10, true), new InputData(rowInput, -1L), setColumns, knimeToExternal);

        final DBWriter dbWriter = session.getAgent(DBWriter.class);
        dbWriter.insert(EXECUTION_MONITOR, table, insertParameters);
    }

}
