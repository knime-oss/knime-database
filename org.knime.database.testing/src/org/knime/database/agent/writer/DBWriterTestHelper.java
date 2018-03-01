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

import static org.knime.database.testing.framework.util.DataTableFromCSV.createDataTableMockFromCSV;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.concurrent.ExecutionException;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.agent.structuremanipulator.DBStructureManipulator;
import org.knime.database.agent.writer.impl.DefaultRowInput;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBUniqueConstraint;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.session.DBSession;
import org.knime.database.testing.framework.util.DataTableFromCSV;

/**
 *
 * @author Mor Kalla
 */

@SuppressWarnings("javadoc")
public final class DBWriterTestHelper {

    private DBWriterTestHelper() {
        throw new UnsupportedOperationException();
    }

    public static void insertData(final ExecutionMonitor executionMonitor, final DefaultDBTable table, final DBWriter dbWriter, final String path,
        final int batchSize, final boolean failOnError) throws SQLException, CanceledExecutionException, ExecutionException, IOException {
        final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV(path);
        final DefaultRowInput rowInput = new DefaultRowInput(dataTableFromCSV.getDataTableSpec(), dataTableFromCSV.getDataRows());
        final InsertParameters insertParameters = new InsertParameters(batchSize, failOnError, rowInput, new String[]{"userid", "username"});
        dbWriter.insert(executionMonitor, table, insertParameters);
    }

    public static void createTable(final DBSession session, final ExecutionMonitor executionMonitor, final DefaultDBTable table)
        throws CanceledExecutionException, SQLException {

        final DBColumn userIdColumn = new DBColumn("userid", "INTEGER", false);
        final DBColumn userNameColumn = new DBColumn("username", "varchar(20)", false);
        final DBColumn[] dbColumns = new DBColumn[]{userIdColumn, userNameColumn};

        final CreateTableParameters tableParameters = CreateTableParameters
            .builder(table, dbColumns, new DBUniqueConstraint[]{new DBUniqueConstraint("primarykey", new HashSet<>(Arrays.asList(userIdColumn)), true)})
            .build();

        final DBStructureManipulator structureManipulator = session.getAgent().getDBStructureManipulator();
        structureManipulator.createTable(executionMonitor, tableParameters);
    }

}
