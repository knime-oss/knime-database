/*
 * ------------------------------------------------------------------------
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
 * ------------------------------------------------------------------------
 */

package org.knime.database.agent.reader;

import java.io.IOException;
import java.sql.SQLException;
import java.sql.SQLType;

import org.knime.core.data.DataRow;
import org.knime.core.data.container.CellFactory;
import org.knime.core.data.container.CloseableRowIterator;
import org.knime.core.data.convert.map.ProductionPath;
import org.knime.core.data.filestore.FileStoreFactory;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.streamable.RowInput;
import org.knime.core.node.streamable.RowOutput;
import org.knime.database.DBTableSpec;
import org.knime.database.SQLQuery;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;

/**
 * Database agent for reading.
 *
 * @author Tobias Koetter, KNIME
 */
public interface DBReader {

    /**
     * Reads the table from database.
     * @param exec {@link ExecutionMonitor} to provide progress and cancellation
     * @param fileStoreFactory {@link FileStoreFactory} which may be used for creating {@link CellFactory}s.
     * @param readerFunction behavior that how reader should process the data
     * @param query the {@link SQLQuery} to execute
     * @param externalToKnime the configuration that contains the data type mapping rules
     * @param <R> generic type for return value
     * @return {@code R}, based on the exact ReaderFunction
     * @throws CanceledExecutionException if the user has canceled the operation
     * @throws InvalidSettingsException if there is no data type mapping for any of the result columns
     * @throws SQLException if something happens while reading from database
     * @throws IOException if an I/O error occurs
     */
    <R> R read(ExecutionMonitor exec, FileStoreFactory fileStoreFactory, ReaderFunction<R> readerFunction,
        SQLQuery query, DataTypeMappingConfiguration<SQLType> externalToKnime)
        throws CanceledExecutionException, InvalidSettingsException, SQLException, IOException;

    /**
     * Reads the table from database using the given {@link ProductionPath}s indipendend from the returned
     * column specifications.
     * @param exec {@link ExecutionMonitor} to provide progress and cancellation
     * @param fileStoreFactory {@link FileStoreFactory} which may be used for creating {@link CellFactory}s.
     * @param readerFunction behavior that how reader should process the data
     * @param query the {@link SQLQuery} to execute
     * @param dbTableSpec {@link DBTableSpec} that is expected
     * @param productionPaths the {@link ProductionPath}s to use
     * @param <R> generic type for return value
     * @return {@code R}, based on the exact ReaderFunction
     * @throws CanceledExecutionException if the user has canceled the operation
     * @throws InvalidSettingsException if there is no data type mapping for any of the result columns
     * @throws SQLException if something happens while reading from database
     * @throws IOException if an I/O error occurs
     */
    <R> R read(ExecutionMonitor exec, FileStoreFactory fileStoreFactory, ReaderFunction<R> readerFunction,
        SQLQuery query, DBTableSpec dbTableSpec, ProductionPath[] productionPaths)
                throws CanceledExecutionException, InvalidSettingsException, SQLException, IOException;

    /**
     * Creates an instance of {@code OutputConfig}.
     *
     * @param exec {@link ExecutionMonitor} to provide progress and cancellation
     * @param fileStoreFactory {@link FileStoreFactory} which may be used for creating {@link CellFactory}s.
     * @param inputConfig the input parameters object for the {@link DBReader}
     * @param knimeToExternal the configuration that contains the input data type mapping rules
     * @param externalToKnime the configuration that contains the output data type mapping rules
     * @param query the SQL query to execute
     * @return the {@link OutputConfig} object to define output
     * @throws CanceledExecutionException if the operation has been canceled
     * @throws InvalidSettingsException if there is no data type mapping for any of the result columns
     * @throws SQLException if database is not available or SQL query can't be executed
     */
    OutputConfig createOutputConfig(ExecutionMonitor exec, FileStoreFactory fileStoreFactory,
        InputConfig inputConfig, DataTypeMappingConfiguration<SQLType> knimeToExternal,
        DataTypeMappingConfiguration<SQLType> externalToKnime, SQLQuery query)
        throws CanceledExecutionException, InvalidSettingsException, SQLException;

    /**
     * Reads data in loop for each input row from the <em>dataInput</em>.
     *
     * @param exec the current {@link ExecutionContext}
     * @param inputConfig the input parameters object for the {@link DBReader}
     * @param knimeToExternal the configuration that contains the input data type mapping rules
     * @param dataInput the input data for a parameterized SQL statement
     * @param outputConfig the output parameters object for the {@link DBReader}
     * @param dataOutput the data container for an output result
     * @param errorOutput the data container for errors
     * @throws Exception if the operation is canceled or an error occurs
     */
    void read(ExecutionMonitor exec, InputConfig inputConfig,
        DataTypeMappingConfiguration<SQLType> knimeToExternal, RowInput dataInput,
        OutputConfig outputConfig, RowOutput dataOutput, RowOutput errorOutput) throws Exception;


    /**
     * Returns a iterator over {@link DataRow}s read from the database. Make sure to close the returned iterator if not
     * advanced till the end.
     *
     * @param query the {@link SQLQuery} to execute
     * @param externalToKnime the configuration that contains the data type mapping rules
     * @return the closeable row iterator - make sure to close it if not advanced to the end
     * @throws SQLException if something happens while reading from the database
     * @throws InvalidSettingsException if there is no data type mapping for any of the result columns
     */
    CloseableRowIterator readIterator(SQLQuery query, DataTypeMappingConfiguration<SQLType> externalToKnime)
        throws SQLException, InvalidSettingsException;

}
