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
package org.knime.database.agent.reader;

import java.io.IOException;
import java.sql.ResultSet;
import java.sql.SQLException;

import org.knime.core.data.blob.BinaryObjectCellFactory;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.DBRowOutput;
import org.knime.database.SQLQuery;
import org.knime.database.datatype.converter.DB2KNIMETypeConverterFactory;

/**
 *
 * @author Tobias Koetter, KNIME
 */
public interface DBReader {

    //constructor with DBConnection, KNIMEProperties

    /**
     * @param readerFunction behavior that how reader should process the data
     * @param exec {@link ExecutionMonitor} to provide progress and cancellation
     * @param query the {@link SQLQuery} to execute
     * @param blobFactory {@link BinaryObjectCellFactory} to create binary cells in KNIME
     * @param converterFactories the {@link DB2KNIMETypeConverterFactory}s in the order of the returned columns
     * @return R parameter, that given in the exact ReaderFunction
     * @throws CanceledExecutionException if the user has canceled the operation
     * @throws SQLException
     * @throws IOException
     */
    <R> R readTable(final ReaderFunction<R> readerFunction, ExecutionMonitor exec, SQLQuery query,
        final BinaryObjectCellFactory blobFactory, DB2KNIMETypeConverterFactory... converterFactories)
        throws CanceledExecutionException, SQLException, IOException;

    //maybe only protected
    /**
     * @param exec {@link ExecutionMonitor} to provide progress and cancellation
     * @param rs {@link ResultSet} to loop over
     * @param blobFactory {@link BinaryObjectCellFactory} to create binary cells in KNIME
     * @param converterFactories the {@link DB2KNIMETypeConverterFactory}s in the order of the returned columns
     * @return {@link DBRowOutput} the result of the {@link SQLQuery}
     * @throws CanceledExecutionException if the user has canceled the operation
     * @throws SQLException
     * @throws IOException
     */
    DBRowOutput readResult(ExecutionMonitor exec, ResultSet rs, final BinaryObjectCellFactory blobFactory,
        DB2KNIMETypeConverterFactory[] converterFactories) throws CanceledExecutionException, SQLException, IOException;

    //    RowOutput readBatchTable(ExecutionMonitor exec, SQLQuery queryWithWildcard, RowInput input,
    //        KNIME2DBTypeConverter[] knime2db, DB2KNIMETypeConverterFactory[] converter);
    //Don't know if this is the right place for it

    //Class will handle all query execution that provides cancellation
}
