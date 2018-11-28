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

package org.knime.database.agent.writer;

import static org.knime.database.testing.framework.util.DBTestHelper.getIntegerFor;
import static org.knime.database.testing.framework.util.DataTableFromCSV.createDataTableMockFromCSV;

import java.io.IOException;
import java.sql.SQLException;
import java.sql.SQLType;
import java.util.Arrays;
import java.util.HashSet;
import java.util.concurrent.ExecutionException;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.database.agent.ddl.DBStructureManipulator;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBUniqueConstraint;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.session.DBSession;
import org.knime.database.testing.framework.util.DataTableFromCSV;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;

/**
 *
 * @author Mor Kalla
 */
public final class DBWriterTestHelper {

    private DBWriterTestHelper() {
        throw new UnsupportedOperationException();
    }

    /**
     *
     * @param executionMonitor the {@link ExecutionMonitor} object
     * @param dbWriter the {@link DBWriter} object
     * @param knimeToExternal the configuration that contains the data type mapping rules
     * @param table the {@link DefaultDBTable} object
     * @param path the file path to read from
     * @param batchSize the batch size
     * @param failOnError the fail on error option
     * @throws InvalidSettingsException if there is no data type mapping for any of the parameter columns
     * @throws SQLException if something happens during execution in the database
     * @throws CanceledExecutionException if the user cancels
     * @throws ExecutionException if there is a problem while polling rows
     * @throws IOException if something happens while reading data
     */
    public static void insertData(final ExecutionMonitor executionMonitor, final DBWriter dbWriter,
        final DataTypeMappingConfiguration<SQLType> knimeToExternal, final DefaultDBTable table, final String path,
        final int batchSize, final boolean failOnError)
        throws InvalidSettingsException, SQLException, CanceledExecutionException, ExecutionException, IOException {

        final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV(path);
        final InputData inputData = dataTableFromCSV.getInputDataForWriter();
        final UIParameters uiParameters = new UIParameters(batchSize, failOnError);

        final InsertParameters insertParameters =
            new InsertParameters(uiParameters, inputData, new String[]{"userid", "username"}, knimeToExternal);

        dbWriter.insert(executionMonitor, table, insertParameters);
    }

    /**
     * Creates a table.
     *
     * @param session the {@link DBSession} object
     * @param executionMonitor the {@link ExecutionMonitor} object
     * @param table the {@link DefaultDBTable} object
     * @throws CanceledExecutionException if the user cancels
     * @throws SQLException if something happens in the database
     */
    public static void createTable(final DBSession session, final ExecutionMonitor executionMonitor,
        final DefaultDBTable table) throws CanceledExecutionException, SQLException {

        final DBColumn userIdColumn = new DBColumn("userid", getIntegerFor(session), false);
        final DBColumn userNameColumn = new DBColumn("username", "varchar(20)", false);
        final DBColumn[] dbColumns = new DBColumn[]{userIdColumn, userNameColumn};

        final CreateTableParameters tableParameters =
            CreateTableParameters
                .builder(table, dbColumns,
                    new DBUniqueConstraint[]{
                        new DBUniqueConstraint("primarykey", new HashSet<>(Arrays.asList(userIdColumn)), true)})
                .build();

        final DBStructureManipulator structureManipulator = session.getAgent(DBStructureManipulator.class);
        structureManipulator.createTable(executionMonitor, tableParameters);
    }

}
