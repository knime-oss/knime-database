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
package org.knime.database.agent.reader.impl;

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
import org.knime.database.DBRowOutput;
import org.knime.database.SQLQuery;
import org.knime.database.agent.metadata.DBMetaDataHelper;
import org.knime.database.agent.reader.DBReader;
import org.knime.database.agent.reader.ReaderFunction;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.connection.ConnectionProvider;
import org.knime.database.datatype.converter.DB2KNIMETypeConverter;
import org.knime.database.datatype.converter.DB2KNIMETypeConverterFactory;
import org.knime.database.model.DBColumn;

/**
 * This is the default implementation of the {@link DBReader} interface.
 *
 * @author Mor Kalla, KNIME.com
 */
public class DefaultDBReader implements DBReader {

    // TODO: AP-9135: should be provided by Attributes
    private static final int DEFAULT_FETCH_SIZE = 10_000;

    private final AttributeValueRepository m_attributeValues;

    private final ConnectionProvider m_connectionProvider;

    /**
     * Constructs default implementation of {@code DBReader} interface.
     *
     * @param connectionProvider the provider of database connections
     * @param attributeValues the attribute repository
     */
    public DefaultDBReader(final ConnectionProvider connectionProvider,
        final AttributeValueRepository attributeValues) {
        m_connectionProvider = connectionProvider;
        m_attributeValues = attributeValues;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public <R> R readTable(final ReaderFunction<R> function, final ExecutionMonitor exec, final SQLQuery query,
        final BinaryObjectCellFactory blobFactory, final DB2KNIMETypeConverterFactory... converterFactories)
        throws CanceledExecutionException, SQLException, IOException {

        exec.checkCanceled();

        try (Connection connection = m_connectionProvider.getConnection();
                Statement stmt = connection.createStatement();
                ResultSet rs = stmt.executeQuery(query.getQuery());
                DBRowOutput result = readResult(exec, rs, blobFactory, converterFactories, 0)) {
            return function.apply(result);
        }

    }

    /**
     * @param exec {@link ExecutionMonitor} to provide progress and cancellation
     * @param rs {@link ResultSet} to loop over
     * @param blobFactory {@link BinaryObjectCellFactory} to create binary cells in KNIME
     * @param converterFactories the {@link DB2KNIMETypeConverterFactory}s in the order of the returned columns
     * @param startRowId the initial value of row counter
     * @return {@link DBRowOutput} the result of the {@link SQLQuery}
     * @throws CanceledExecutionException if the user has canceled the operation
     * @throws SQLException
     */
    protected DBRowOutput readResult(final ExecutionMonitor exec, final ResultSet rs,
        final BinaryObjectCellFactory blobFactory, final DB2KNIMETypeConverterFactory[] converterFactories,
        final long startRowId) throws CanceledExecutionException, SQLException {

        exec.checkCanceled();

        rs.setFetchSize(DEFAULT_FETCH_SIZE);

        ResultSetMetaData resultSetMetaData = rs.getMetaData();
        DB2KNIMETypeConverter[] converters =
            getConvertersFromConverterFactories(converterFactories, blobFactory, resultSetMetaData);

        DataTableSpec knimeTableSpec = DBMetaDataHelper.createKNIMETableSpec(resultSetMetaData, converterFactories);
        DBColumn[] dbTableSpec = DBMetaDataHelper.createDBTableSpec(resultSetMetaData);

        DBRowOutput dbRowoutput = new DefaultDBRowOutput(knimeTableSpec, dbTableSpec, rs, converters);
        dbRowoutput.setRowCounter(startRowId);
        return dbRowoutput;
    }

    private DB2KNIMETypeConverter[] getConvertersFromConverterFactories(
        final DB2KNIMETypeConverterFactory[] converterFactories, final BinaryObjectCellFactory blobFactory,
        final ResultSetMetaData resultSetMetaData) throws SQLException {
        int converterArrayLength = converterFactories.length;
        DB2KNIMETypeConverter[] converterArray = new DB2KNIMETypeConverter[converterArrayLength];

        for (int i = 0; i < converterArrayLength; i++) {
            converterArray[i] =
                converterFactories[i].getConverter(m_attributeValues, blobFactory, resultSetMetaData, i + 1);
        }

        return converterArray;
    }

}
