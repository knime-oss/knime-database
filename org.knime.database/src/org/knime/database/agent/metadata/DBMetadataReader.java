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

package org.knime.database.agent.metadata;

import java.sql.JDBCType;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.SQLType;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.database.DBDataObject;
import org.knime.database.DBTableSpec;
import org.knime.database.SQLQuery;
import org.knime.database.model.DBCatalog;
import org.knime.database.model.DBColumnContainer;
import org.knime.database.model.DBMetadata;
import org.knime.database.model.DBSchema;
import org.knime.database.model.DBTable;
import org.knime.database.model.impl.DefaultDBCatalog;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;

/**
 * Database metadata reader interface.
 *
 * @author Tobias Koetter, KNIME
 */
public interface DBMetadataReader {

    /**Default fallback SQLType that is returned for all non-standard JDBC SQLTypes.*/
    SQLType FALLBACK_SQL_TYPE = JDBCType.OTHER;

    /**
     * Gets the underlying database name.
     *
     * @param exec {@link ExecutionMonitor} to provide progress and cancellation
     * @return the underlying database name
     * @throws CanceledExecutionException if the user has canceled the operation
     * @throws SQLException if the database throws an error
     */
    String getDatabaseName(ExecutionMonitor exec) throws CanceledExecutionException, SQLException;

    /**
     * Generates a {@link DBDataObject} based on input SQL query and data type mapping configuration.
     *
     * @param exec {@link ExecutionMonitor} to provide progress
     * @param query {@link SQLQuery} to retrieve the {@link DBDataObject} for
     * @param externalToKnime the configuration that contains the data type mapping rules
     * @return the {@link DBDataObject} for the given {@link SQLQuery}
     * @throws CanceledExecutionException if the user has canceled the operation
     * @throws InvalidSettingsException if there is no data type mapping for any of the result columns
     * @throws SQLException if the database throws an error
     */
    DBDataObject getDBDataObject(ExecutionMonitor exec, SQLQuery query,
        DataTypeMappingConfiguration<SQLType> externalToKnime)
        throws CanceledExecutionException, InvalidSettingsException, SQLException;

    /**
     * Generates a {@link DBDataObject} based on a {@link DBColumnContainer}.
     *
     * @param exec {@link ExecutionMonitor} to provide progress
     * @param container the {@link DBColumnContainer} to get the specification for
     * @param externalToKnime the configuration that contains the data type mapping rules
     * @return the {@link DBDataObject} for the given {@link SQLQuery}
     * @throws CanceledExecutionException if the user has canceled the operation
     * @throws InvalidSettingsException if there is no data type mapping for any of the result columns
     * @throws SQLException on database metadata analysis failure
     * @since 4.4
     */
    default DBDataObject getDBDataObject(final ExecutionMonitor exec, final DBColumnContainer container,
        final DataTypeMappingConfiguration<SQLType> externalToKnime)
        throws CanceledExecutionException, InvalidSettingsException, SQLException {
        if (supportsCatalogs()) {
            throw new IllegalStateException("Method needs to be overwritten if catalogs are supported");
        }
        return getDBDataObject(exec, container.getSchemaName(), container.getName(), externalToKnime);
    }

    /**
     * Generates a {@link DBDataObject} based on a schema and table name.
     *
     * @param exec {@link ExecutionMonitor} to provide progress
     * @param table the name of the table to base the object on
     * @param schema the schema name to base the object on.
     * @param externalToKnime the configuration that contains the data type mapping rules
     * @return the {@link DBDataObject} for the given {@link SQLQuery}
     * @throws CanceledExecutionException if the user has canceled the operation
     * @throws InvalidSettingsException if there is no data type mapping for any of the result columns
     * @throws SQLException on database metadata analysis failure
     * @see #getDBDataObject(ExecutionMonitor, DBColumnContainer, DataTypeMappingConfiguration)
     */
    @Deprecated
    DBDataObject getDBDataObject(ExecutionMonitor exec, String schema, String table,
        DataTypeMappingConfiguration<SQLType> externalToKnime)
        throws CanceledExecutionException, InvalidSettingsException, SQLException;

    /**
     * Gets a list of schema from the underlying database. Should only be used if {@link #supportsCatalogs()}
     * returns <code>false</code>.
     *
     * @param exec {@link ExecutionMonitor} to provide progress and cancellation
     * @return a list of schema from the underlying database
     * @throws CanceledExecutionException on client cancellation
     * @throws SQLException on database error
     * @see #getDBCatalogs(ExecutionMonitor)
     * @see #supportsCatalogs()
     */
    List<DBSchema> getDBSchemas(ExecutionMonitor exec) throws CanceledExecutionException, SQLException;

    /**
     * Returns <code>true</code> if the database supports multiple catalogs.
     *
     * @return <code>true</code> if the database supports multiple database catalogs otherwise <code>false</code>
     * @since 4.4
     * @see #getDBCatalogs(ExecutionMonitor)
     * @see #getDBSchemas(ExecutionMonitor)
     */
    default boolean supportsCatalogs() {
        return false;
    }

    /**
     * Gets a list of catalogs from the underlying database. Should only be used if {@link #supportsCatalogs()}
     * returns <code>true</code>.
     *
     * @param exec {@link ExecutionMonitor} to provide progress and cancellation
     * @return a list of {@link DBCatalog}s of the underlying database
     * @throws CanceledExecutionException on client cancellation
     * @throws SQLException on database error
     * @see #getDBSchemas(ExecutionMonitor)
     * @see #supportsCatalogs()
     * @since 4.4
     */
    default List<DBCatalog> getDBCatalogs(final ExecutionMonitor exec)
            throws CanceledExecutionException, SQLException {
        final List<DBSchema> dbSchemas = getDBSchemas(exec);
        return Collections.singletonList(new DefaultDBCatalog(dbSchemas));
    }

    /**
     * Gets the specification of a database table.
     *
     * @param exec the {@link ExecutionMonitor} for propagating progress information and detecting cancellation.
     * @param table the table whose specification to get.
     * @return a {@link DBTableSpec} object.
     * @throws CanceledExecutionException if the execution of the operation has been canceled.
     * @throws SQLException if a database error occurs.
     * @see #FALLBACK_SQL_TYPE
     */
    DBTableSpec getDBTableSpec(ExecutionMonitor exec, DBTable table) throws CanceledExecutionException, SQLException;


    /**
     * Gets the specification of a database table.
     *
     * @param exec the {@link ExecutionMonitor} for propagating progress information and detecting cancellation.
     * @param table the table whose specification to get.
     * @return a {@link DBTableSpec} object.
     * @throws CanceledExecutionException if the execution of the operation has been canceled.
     * @throws SQLException if a database error occurs.
     * @see #FALLBACK_SQL_TYPE
     * @since 5.2
     */
    default DBTableSpec getDBTableSpec(final ExecutionMonitor exec, final DBColumnContainer table)
            throws CanceledExecutionException, SQLException {
        return getDBTableSpec(exec, new DefaultDBTable(table));
    }

    /**
     * Gets the specification of a database table made of the columns in a {@link ResultSet} object.
     *
     * @param exec the {@link ExecutionMonitor} for propagating progress information and detecting cancellation.
     * @param metadata the {@link ResultSetMetaData} object providing information about the columns in a
     *            {@link ResultSet} object.
     * @return a {@link DBTableSpec} object.
     * @throws CanceledExecutionException if the execution of the operation has been canceled.
     * @throws SQLException if a database error occurs.
     * @see #FALLBACK_SQL_TYPE
     */
    DBTableSpec getDBTableSpec(ExecutionMonitor exec, ResultSetMetaData metadata)
        throws CanceledExecutionException, SQLException;

    /**
     * Gets the specification of a database table.
     *
     * @param exec the {@link ExecutionMonitor} for propagating progress information and detecting cancellation.
     * @param schema the optional schema of the table.
     * @param table the name of the table.
     * @return a {@link DBTableSpec} object.
     * @throws CanceledExecutionException if the execution of the operation has been canceled.
     * @throws SQLException if a database error occurs.
     * @see #FALLBACK_SQL_TYPE
     * @deprecated use {@link #getDBTableSpec(ExecutionMonitor, DBTable)} instead
     */
    @Deprecated
    DBTableSpec getDBTableSpec(ExecutionMonitor exec, String schema, String table)
        throws CanceledExecutionException, SQLException;

    /**
     * Get the metadata.
     *
     * @return the {@link DBMetadata} if already fetched from the database.
     * @see #refreshMetadata(ExecutionMonitor)
     */
    Optional<DBMetadata> getMetadata();

    /**
     * Checks whether a table exist in the database.
     *
     * @param exec {@link ExecutionMonitor} to provide progress
     * @param table table to search for.
     * @return {@code true} id table is found, {@code false} otherwise.
     * @throws CanceledExecutionException if user cancels the execution
     * @throws SQLException if the database throws an error
     */
    boolean isExistingTable(ExecutionMonitor exec, DBTable table) throws CanceledExecutionException, SQLException;

    /**
     * Fetch the metadata from the database.
     *
     * @param executionMonitor the {@link ExecutionMonitor}
     * @return the {@link DBMetadata}
     *
     * @throws SQLException if a database throw an exception
     * @throws CanceledExecutionException if operation has been canceled
     */
    DBMetadata refreshMetadata(ExecutionMonitor executionMonitor) throws SQLException, CanceledExecutionException;

}
