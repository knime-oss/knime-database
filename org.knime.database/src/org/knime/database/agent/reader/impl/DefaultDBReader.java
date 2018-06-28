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
import java.sql.JDBCType;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.SQLType;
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
import org.knime.database.connection.impl.DBConnectionManager;
import org.knime.database.datatype.converter.DB2KNIMETypeConverter;
import org.knime.database.datatype.converter.DB2KNIMETypeConverterFactory;
import org.knime.database.datatype.converter.registry.DBTypeConverterRegistry;
import org.knime.database.datatype.converter.registry.impl.DefaultDBTypeConverterRegistry;
import org.knime.database.model.DBColumn;

/**
 * This is the default implementation of the {@link DBReader} interface.
 *
 * @author Mor Kalla
 */
public class DefaultDBReader implements DBReader {

    private static final DBTypeConverterRegistry CONVERTER_REGISTRY = DefaultDBTypeConverterRegistry.getInstance();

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

    @Override
    public <R> R readTable(final ReaderFunction<R> function, final ExecutionMonitor exec, final SQLQuery query,
        final BinaryObjectCellFactory blobFactory, final DB2KNIMETypeConverterFactory... converterFactories)
        throws CanceledExecutionException, SQLException, IOException {

        exec.checkCanceled();

        try (Connection connection = m_connectionProvider.getConnection(exec);
                Statement stmt = connection.createStatement();
                ResultSet rs = stmt.executeQuery(query.getQuery());
                DBRowOutput result = readResult(exec, rs, blobFactory, converterFactories, 0)) {
            return function.apply(result);
        }

    }

    /**
     * Reads the result from the database.
     *
     * @param exec {@link ExecutionMonitor} to provide progress and cancellation
     * @param rs {@link ResultSet} to loop over
     * @param blobFactory {@link BinaryObjectCellFactory} to create binary cells in KNIME
     * @param converterFactories the {@link DB2KNIMETypeConverterFactory}s in the order of the returned columns
     * @param startRowIndex the initial row index
     * @return {@link DBRowOutput} the result of the {@link SQLQuery}
     * @throws CanceledExecutionException if the user has canceled the operation
     * @throws SQLException if something happens while reading from the database
     */
    protected DBRowOutput readResult(final ExecutionMonitor exec, final ResultSet rs,
        final BinaryObjectCellFactory blobFactory, final DB2KNIMETypeConverterFactory[] converterFactories,
        final long startRowIndex) throws CanceledExecutionException, SQLException {

        exec.checkCanceled();

        rs.setFetchSize(m_attributeValues.get(DBConnectionManager.ATTRIBUTE_FETCH_SIZE));

        final ResultSetMetaData resultSetMetaData = rs.getMetaData();

        final DB2KNIMETypeConverterFactory[] newConverterFactories = converterFactories.length != 0 ? converterFactories
            : getDefaultConvertersFactories(resultSetMetaData);

        final DB2KNIMETypeConverter[] converters =
            getConvertersFromConverterFactories(newConverterFactories, blobFactory, resultSetMetaData);

        final DataTableSpec knimeTableSpec =
            DBMetaDataHelper.createKNIMETableSpec(resultSetMetaData, newConverterFactories);

        final DBColumn[] dbTableSpec = DBMetaDataHelper.createDBTableSpec(resultSetMetaData);

        final DBRowOutput dbRowoutput =
            new DefaultDBRowOutput(knimeTableSpec, dbTableSpec, rs, converters, startRowIndex);
        return dbRowoutput;
    }

    private static DB2KNIMETypeConverterFactory[] getDefaultConvertersFactories(
        final ResultSetMetaData resultSetMetaData) throws SQLException {
        final int converterCount = resultSetMetaData.getColumnCount();

        final DB2KNIMETypeConverterFactory[] converterFactories = new DB2KNIMETypeConverterFactory[converterCount];
        for (int i = 0; i < converterCount; i++) {
            final int columnIndex = i + 1;
            final SQLType type = JDBCType.valueOf(resultSetMetaData.getColumnType(columnIndex));
            converterFactories[i] = CONVERTER_REGISTRY.getDB2KnimeDefaultConverter(type);
        }
        return converterFactories;
    }

    private DB2KNIMETypeConverter[] getConvertersFromConverterFactories(
        final DB2KNIMETypeConverterFactory[] converterFactories, final BinaryObjectCellFactory blobFactory,
        final ResultSetMetaData resultSetMetaData) throws SQLException {
        final int converterCount = converterFactories.length;

        final DB2KNIMETypeConverter[] converters = new DB2KNIMETypeConverter[converterCount];
        for (int i = 0; i < converterCount; i++) {
            converters[i] =
                converterFactories[i].getConverter(m_attributeValues, blobFactory, resultSetMetaData, i + 1);
        }
        return converters;
    }
}
