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

package org.knime.database.testing.framework.util;

import java.sql.SQLException;
import java.sql.SQLType;
import java.util.concurrent.ExecutionException;

import org.knime.core.data.filestore.FileStoreFactory;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.streamable.RowInput;
import org.knime.database.agent.ddl.DBStructureManipulator;
import org.knime.database.agent.reader.FileStoreFactoryCreator;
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
     * A dummy value of the {@link ExecutionContext}.
     */
    public static final ExecutionMonitor EXECUTION_MONITOR = new ExecutionMonitor();

    /**
     * A dummy value of the {@link FileStoreFactory}.
     */
    public static final FileStoreFactory FILE_STORE_FACTORY = FileStoreFactory.createNotInWorkflowFileStoreFactory();

    /**
     * A dummy value of the {@link FileStoreFactoryCreator}.
     */
    public static final FileStoreFactoryCreator FILE_STORE_FACTORY_CREATOR =
            FileStoreFactoryCreator.createNotInWorkflowCreator();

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
