/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME GmbH, Konstanz, Germany
 *  Website: http://www.knime.org; Email: contact@knime.org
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
 *  KNIME and ECLIPSE being a combined program, KNIME GMBH herewith grants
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
 *   2017. szept. 22. (Mor_Kalla): created
 */
package org.knime.database.api.impl;

import java.io.IOException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import org.knime.core.data.DataCell;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.blob.BinaryObjectCellFactory;
import org.knime.core.data.def.DefaultRow;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.api.DBReader;
import org.knime.database.api.DBRowOutput;
import org.knime.database.api.KNIMEDBProperties;
import org.knime.database.api.SQLQuery;
import org.knime.database.metadata.model.DBColumn;
import org.knime.database.types.DB2KNIMETypeConverter;
import org.knime.database.types.DB2KNIMETypeConverterFactory;

/**
 *
 * @author Mor_Kalla
 */
public class DefaultDBReader implements DBReader {

    private KNIMEDBProperties m_knimeDBProperties;

    private Connection m_connection;

    /**
     * @param knimeDBProperties
     * @param connection
     */
    public DefaultDBReader(final Connection connection, final KNIMEDBProperties knimeDBProperties) {
        super();
        this.m_connection = connection;
        this.m_knimeDBProperties = knimeDBProperties;
    }

    /**
     * {@inheritDoc}
     *
     * @throws CanceledExecutionException
     */
    @Override
    public DBRowOutput readTable(final ExecutionMonitor exec, final SQLQuery query,
        final BinaryObjectCellFactory blobFactory, final DB2KNIMETypeConverterFactory[] converterFactories)
        throws CanceledExecutionException, SQLException, IOException {

        exec.checkCanceled();

        try (Statement stmt = m_connection.createStatement();
             ResultSet rs = stmt.executeQuery(query.getQuery())) {
            return readResult(exec, rs, blobFactory, converterFactories);
        }

    }

    /**
     * {@inheritDoc}
     *
     * @throws CanceledExecutionException
     */
    @Override
    public DBRowOutput readResult(final ExecutionMonitor exec, final ResultSet rs,
        final BinaryObjectCellFactory blobFactory, final DB2KNIMETypeConverterFactory[] converterFactories)
        throws CanceledExecutionException, SQLException, IOException {

        exec.checkCanceled();

        ResultSetMetaData resultSetMetaData;

        resultSetMetaData = rs.getMetaData();
        DB2KNIMETypeConverter[] converterArray =
            getConvertersFromConverterFactories(converterFactories, blobFactory, resultSetMetaData);

        DataTableSpec knimeTableSpec = DBMetaDataHelper.createKNIMETableSpec(resultSetMetaData, converterFactories);

        DBColumn[] dbTableSpec = DBMetaDataHelper.createDBTableSpec(resultSetMetaData);

        List<DataRow> dbRowList = readRows(rs, converterArray);
        DBRowOutput dbRowoutput = new DefaultDBRowOutput(dbRowList);

        return dbRowoutput;

    }

    private DB2KNIMETypeConverter[] getConvertersFromConverterFactories(
        final DB2KNIMETypeConverterFactory[] converterFactories, final BinaryObjectCellFactory blobFactory,
        final ResultSetMetaData resultSetMetaData) throws SQLException {
        int converterArrayLength = converterFactories.length;
        DB2KNIMETypeConverter[] converterArray = new DB2KNIMETypeConverter[converterArrayLength];

        for (int i = 0; i < converterArrayLength; i++) {
            converterArray[i] =
                converterFactories[i].getConverter(m_knimeDBProperties, blobFactory, resultSetMetaData, i + 1);
        }

        return converterArray;
    }

    private List<DataRow> readRows(final ResultSet rs, final DB2KNIMETypeConverter[] converterArray)
        throws SQLException, IOException {

        int currentRowNumber = 0;
        List<DataRow> dbRowList = new ArrayList<>();
        while (rs.next()) {
            currentRowNumber++;
            List<DataCell> dataCellList = readCells(rs, converterArray);
            DataRow dataRow = new DefaultRow("Row" + currentRowNumber, dataCellList);
            dbRowList.add(dataRow);
        }

        return dbRowList;
    }

    private List<DataCell> readCells(final ResultSet rs, final DB2KNIMETypeConverter[] converterArray)
        throws SQLException, IOException {
        List<DataCell> dataCellList = new ArrayList<>();

        for (int i = 0; i < converterArray.length; i++) {
            DataCell dataCell = converterArray[i].readValue(rs, i + 1);
            dataCellList.add(dataCell);
        }

        return dataCellList;
    }

}
