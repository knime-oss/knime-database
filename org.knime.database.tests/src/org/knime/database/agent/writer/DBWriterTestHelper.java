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

package org.knime.database.agent.writer;

import static org.knime.database.testing.framework.util.DBTestHelper.getIntegerFor;
import static org.knime.database.testing.framework.util.DataTableFromCSV.createDataTableMockFromCSV;

import java.io.IOException;
import java.sql.JDBCType;
import java.sql.SQLException;
import java.sql.SQLType;
import java.util.Arrays;
import java.util.HashSet;
import java.util.concurrent.ExecutionException;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.database.agent.ddl.DBStructureManipulator;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBUniqueConstraint;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.session.DBSession;
import org.knime.database.testing.framework.util.DataTableFromCSV;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;

/**
 * Helper methods for writing database writer tests.
 *
 * @author Mor Kalla
 */
public final class DBWriterTestHelper {

    private DBWriterTestHelper() {
        throw new UnsupportedOperationException();
    }

    /**
     * Inserts data into a table from a CSV file.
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

    /**
     * Creates a table with extreme double values.
     *
     * @param session the {@link DBSession} object
     * @param executionMonitor the {@link ExecutionMonitor} object
     * @param table the {@link DefaultDBTable} object
     * @throws CanceledExecutionException if the user cancels
     * @throws SQLException if something happens in the database
     */
    public static void createExtremeTable(final DBSession session, final ExecutionMonitor executionMonitor,
        final DefaultDBTable table) throws CanceledExecutionException, SQLException {

        final DBTypeMappingService<?, ?> typeMappingService = DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());
        final String typeString = typeMappingService.getColumnType(JDBCType.DOUBLE);
        final DBColumn userIdColumn = new DBColumn("userid", typeString, false);
        final DBColumn userNameColumn = new DBColumn("username", "varchar(20)", false);
        final DBColumn[] dbColumns = new DBColumn[]{userIdColumn, userNameColumn};

        final CreateTableParameters tableParameters =
            CreateTableParameters.builder(table, dbColumns, new DBUniqueConstraint[0]).build();

        final DBStructureManipulator structureManipulator = session.getAgent(DBStructureManipulator.class);
        structureManipulator.createTable(executionMonitor, tableParameters);
    }

}
