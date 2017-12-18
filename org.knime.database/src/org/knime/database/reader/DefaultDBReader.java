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
package org.knime.database.reader;

import java.io.IOException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;

import org.knime.core.data.DataTableSpec;
import org.knime.core.data.blob.BinaryObjectCellFactory;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.api.DBRowOutput;
import org.knime.database.api.SQLQuery;
import org.knime.database.api.impl.DBMetaDataHelper;
import org.knime.database.api.impl.DefaultDBRowOutput;
import org.knime.database.api.metadata.model.DBColumn;
import org.knime.database.api.reader.DBReader;
import org.knime.database.api.session.KNIMEDBProperties;
import org.knime.database.api.session.connection.ConnectionProvider;
import org.knime.database.types.DB2KNIMETypeConverter;
import org.knime.database.types.DB2KNIMETypeConverterFactory;

/**
 * This is the default implementation of the {@link DBReader} interface.
 * 
 * @author Mor Kalla, KNIME.com
 */
public class DefaultDBReader implements DBReader {

    private final ConnectionProvider m_connectionProvider;

    private final KNIMEDBProperties m_knimeDBProperties;

    /**
     * @param knimeDBProperties
     * @param connectionProvider
     */
    public DefaultDBReader(final ConnectionProvider connectionProvider, final KNIMEDBProperties knimeDBProperties) {
        m_connectionProvider = connectionProvider;
        m_knimeDBProperties = knimeDBProperties;
    }

    /**
     * {@inheritDoc}
     */
    @SuppressWarnings("resource") // the connection is closed in DefaultDBRowOutput
    @Override
    public DBRowOutput readTable(final ExecutionMonitor exec, final SQLQuery query,
        final BinaryObjectCellFactory blobFactory, final DB2KNIMETypeConverterFactory[] converterFactories)
        throws CanceledExecutionException, SQLException, IOException {

        exec.checkCanceled();

        Connection connection = m_connectionProvider.getConnection();
        Statement stmt = connection.createStatement();
        ResultSet rs = stmt.executeQuery(query.getQuery());

        return readResult(exec, rs, blobFactory, converterFactories);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBRowOutput readResult(final ExecutionMonitor exec, final ResultSet rs,
        final BinaryObjectCellFactory blobFactory, final DB2KNIMETypeConverterFactory[] converterFactories)
        throws CanceledExecutionException, SQLException, IOException {

        exec.checkCanceled();
        rs.setFetchSize(10000);
        ResultSetMetaData resultSetMetaData = rs.getMetaData();
        DB2KNIMETypeConverter[] converterArray =
            getConvertersFromConverterFactories(converterFactories, blobFactory, resultSetMetaData);

        DataTableSpec knimeTableSpec = DBMetaDataHelper.createKNIMETableSpec(resultSetMetaData, converterFactories);
        DBColumn[] dbTableSpec = DBMetaDataHelper.createDBTableSpec(resultSetMetaData);

        DBRowOutput dbRowoutput = new DefaultDBRowOutput(knimeTableSpec, dbTableSpec, rs, converterArray);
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

}
