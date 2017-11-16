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
package org.knime.database.api.impl;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.JDBCType;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.SQLType;
import java.sql.Statement;
import java.util.Objects;

import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataColumnSpecCreator;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.util.Pair;
import org.knime.database.api.DBDataObject;
import org.knime.database.api.DBMetaDataReader;
import org.knime.database.api.DBStatementManipulator;
import org.knime.database.api.KNIMEDBProperties;
import org.knime.database.api.SQLQuery;
import org.knime.database.connection.ConnectionProvider;
import org.knime.database.metadata.model.DBColumn;
import org.knime.database.types.DB2KNIMETypeConverterFactory;
import org.knime.database.types.registry.DBTypeConverterRegistry;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
public class DefaultDBMetaDataReader implements DBMetaDataReader {

    private final ConnectionProvider m_connectionProvider;

    private final KNIMEDBProperties m_knimedbProperties;

    private final DBStatementManipulator m_dbStatementManipulator;

    private final DBTypeConverterRegistry m_typeConverter;

    /**
     * @param connectionProvider
     * @param dbStatementManipulator
     * @param knimedbProperties
     * @param typeConverter
     */
    public DefaultDBMetaDataReader(final ConnectionProvider connectionProvider,
        final DBStatementManipulator dbStatementManipulator, final KNIMEDBProperties knimedbProperties,
        final DBTypeConverterRegistry typeConverter) {
        Objects.nonNull(connectionProvider);
        Objects.nonNull(dbStatementManipulator);
        Objects.nonNull(knimedbProperties);
        Objects.nonNull(typeConverter);
        m_connectionProvider = connectionProvider;
        m_dbStatementManipulator = dbStatementManipulator;
        m_knimedbProperties = knimedbProperties;
        m_typeConverter = typeConverter;
    }

    @Override
    public DatabaseMetaData readDatabaseMetaData(final ExecutionMonitor exec)
        throws CanceledExecutionException, SQLException {
        try (Connection connection = m_connectionProvider.getConnection();) {
            return connection.getMetaData();
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBDataObject getDBDataObject(final ExecutionMonitor exec, final SQLQuery query)
        throws CanceledExecutionException, SQLException {
        final SQLQuery forMetadataOnly = m_dbStatementManipulator.forMetadataOnly(query);
        try (Connection connection = m_connectionProvider.getConnection();
                final Statement stmt = connection.createStatement();
                final ResultSet rs = stmt.executeQuery(forMetadataOnly.getQuery());) {
            final Pair<DBColumn[], DataColumnSpec[]> specs = getDBAndKNIMETableSpec(rs, null);
            return new DBDataObject(query, new DataTableSpec(specs.getSecond()),
                new DefaultDBTableSpec(specs.getFirst()));
        }
    }

    //TK_TODO: Have a look at the DBMetaDataHelper class which does somethign similar!!!

    private Pair<DBColumn[], DataColumnSpec[]> getDBAndKNIMETableSpec(final ResultSet rs,
        final DB2KNIMETypeConverterFactory[] converterFactories) throws SQLException {
        final ResultSetMetaData metaData = rs.getMetaData();
        final int columnCount = metaData.getColumnCount();
        final DBColumn[] dbCols = new DBColumn[columnCount];
        final DataColumnSpec[] knimeCols = new DataColumnSpec[columnCount];
        final DataColumnSpecCreator knimeSpecCreator = new DataColumnSpecCreator("DUMMY", StringCell.TYPE);
        for (int i = 0; i < columnCount; i++) {
            final int dbColIdx = i + 1;
            final SQLType sqlType = JDBCType.valueOf(metaData.getColumnType(dbColIdx));
            final String columnName = metaData.getColumnName(dbColIdx);
            dbCols[i] = new DefaultDBColumn(columnName, sqlType, metaData.getColumnTypeName(dbColIdx));
            knimeSpecCreator.setName(columnName);
            final DB2KNIMETypeConverterFactory converter;
            if (converterFactories == null) {
                //TODO decide if we using only the default
                converter = m_typeConverter.getConverters(m_knimedbProperties, sqlType)[0];
            } else {
                converter = converterFactories[i];
            }
            knimeSpecCreator.setType(converter.getKNIMEType());
            knimeCols[i] = knimeSpecCreator.createSpec();
        }
        return new Pair<>(dbCols, knimeCols);
    }
}
