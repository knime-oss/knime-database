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
 *
 * History
 *   Sep 21, 2017 (Tobias): created
 */
package org.knime.database.agent.metadata;

import java.sql.DatabaseMetaData;
import java.sql.SQLException;
import java.sql.SQLType;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.database.DBDataObject;
import org.knime.database.SQLQuery;
import org.knime.database.datatype.mapping.DataTypeMappingConfiguration;

/**
 *
 * @author Tobias Koetter, KNIME
 */
public interface DBMetadataReader {

    /**
     * Gets the SQL keywords from database.
     *
     * @return the array of SQL keywords
     * @throws SQLException
     */
    String[] getSQLKeywords() throws SQLException;

    /**
     * Gets all type of functions from database.
     *
     * @return the array of SQL functions
     * @throws SQLException on database metadata analysis failure
     */
    String[] getFunctions() throws SQLException;

    /**
     * @param exec {@link ExecutionMonitor} to provide progress and cancellation
     * @return the {@link DatabaseMetaData}
     * @throws CanceledExecutionException if the user has canceled the operation
     * @throws SQLException
     */
    DatabaseMetaData readDatabaseMetaData(ExecutionMonitor exec) throws CanceledExecutionException, SQLException;
    ////TK_TODO: We shouldn't expose the DatabaseMetaData itself since it requires a connection that needs to stay open

    //    /**
    //     * @param exec {@link ExecutionMonitor} to provide progress and cancellation
    //     * @param query the {@link SQLQuery} to retrieve the {@link ResultSetMetaData} for
    //     * @return the {@link DatabaseMetaData}
    //     * @throws CanceledExecutionException if the user has canceled the operation
    //     * @throws SQLException
    //     */
    //    ResultSetMetaData readQueryMetaData(ExecutionMonitor exec, SQLQuery query)
    //    throws CanceledExecutionException, SQLException;

    /**
     * @param exec {@link ExecutionContext} to provide progress
     * @param query {@link SQLQuery} to retrieve the {@link DBDataObject} for
     * @return the {@link DBDataObject} for the given {@link SQLQuery}
     * @throws CanceledExecutionException if the user has canceled the operation
     * @throws InvalidSettingsException if there is no data type mapping for any of the result columns
     * @throws SQLException
     */
    DBDataObject getDBDataObject(ExecutionMonitor exec, SQLQuery query)
        throws CanceledExecutionException, InvalidSettingsException, SQLException;

    /**
     * @param exec {@link ExecutionContext} to provide progress
     * @param query {@link SQLQuery} to retrieve the {@link DBDataObject} for
     * @param dataTypeMappingConfiguration the configuration that contains the data type mapping rules
     * @return the {@link DBDataObject} for the given {@link SQLQuery}
     * @throws CanceledExecutionException if the user has canceled the operation
     * @throws InvalidSettingsException if there is no data type mapping for any of the result columns
     * @throws SQLException
     */
    DBDataObject getDBDataObject(ExecutionMonitor exec, SQLQuery query,
        DataTypeMappingConfiguration<SQLType> dataTypeMappingConfiguration)
        throws CanceledExecutionException, InvalidSettingsException, SQLException;

    /**
     * Generates a {@link DBDataObject} based on a schema and table name
     *
     * @param exec {@link ExecutionContext} to provide progress
     * @param tableName the name of the table to base the object on
     * @param schemaName the schema name to base the object on.
     * @return the {@link DBDataObject} for the given {@link SQLQuery}
     * @throws CanceledExecutionException if the user has canceled the operation
     * @throws InvalidSettingsException if there is no data type mapping for any of the result columns
     * @throws SQLException on database metadata analysis failure
     */
    DBDataObject getDBDataObject(ExecutionMonitor exec, String schemaName, String tableName)
        throws CanceledExecutionException, InvalidSettingsException, SQLException;

}
