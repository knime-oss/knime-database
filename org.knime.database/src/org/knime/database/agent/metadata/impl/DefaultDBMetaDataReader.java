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
package org.knime.database.agent.metadata.impl;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.JDBCType;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.SQLType;
import java.sql.Statement;
import java.util.Objects;

import org.knime.core.data.DataColumnSpecCreator;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.util.Pair;
import org.knime.database.DBDataObject;
import org.knime.database.SQLQuery;
import org.knime.database.agent.metadata.DBMetaDataReader;
import org.knime.database.connection.ConnectionProvider;
import org.knime.database.datatype.converter.DB2KNIMETypeConverterFactory;
import org.knime.database.datatype.converter.registry.DBTypeConverterRegistry;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBSQLDialectParameters;
import org.knime.database.model.DBColumn;
import org.knime.database.model.impl.DefaultDBColumn;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
public class DefaultDBMetaDataReader implements DBMetaDataReader {

    private final ConnectionProvider m_connectionProvider;

    private final DBSQLDialect m_dialect;

    private final DBSQLDialectParameters m_dialectParameters;

    private final DBTypeConverterRegistry m_typeConverter;

    /**
     * @param connectionProvider
     * @param dialect the {@link DBSQLDialect} to use for statement creation.
     * @param dialectParameters the dialect-specific parameters controlling statement creation.
     * @param typeConverter
     */
    public DefaultDBMetaDataReader(final ConnectionProvider connectionProvider, final DBSQLDialect dialect,
        final DBSQLDialectParameters dialectParameters, final DBTypeConverterRegistry typeConverter) {
        m_connectionProvider = Objects.requireNonNull(connectionProvider, "connectionProvider");
        m_dialect = Objects.requireNonNull(dialect, "dialect");
        m_dialectParameters = Objects.requireNonNull(dialectParameters, "dialectParameters");
        m_typeConverter = Objects.requireNonNull(typeConverter, "typeConverter");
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
        exec.checkCanceled();
        final SQLQuery forMetadataOnly = m_dialect.dataManipulation().forMetadataOnly(query, m_dialectParameters);
        exec.checkCanceled();
        try (Connection connection = m_connectionProvider.getConnection();
                Statement stmt = connection.createStatement();
                ResultSet rs = stmt.executeQuery(forMetadataOnly.getQuery());) {
            exec.checkCanceled();
            final Pair<DBColumn[], DataTableSpec> specs = getDBAndKNIMETableSpec(rs, null);
            exec.checkCanceled();
            return new DBDataObject(query, specs.getSecond(), new DefaultDBTableSpec(specs.getFirst()));
        }
    }

    private Pair<DBColumn[], DataTableSpec> getDBAndKNIMETableSpec(final ResultSet rs,
        final DB2KNIMETypeConverterFactory[] converterFactories) throws SQLException {
        final ResultSetMetaData metaData = rs.getMetaData();
        final int columnCount = metaData.getColumnCount();
        final DBColumn[] dbCols = new DBColumn[columnCount];
        DataTableSpec spec = null;
        for (int i = 0; i < columnCount; i++) {
            final int dbColIdx = i + 1;
            final SQLType sqlType = JDBCType.valueOf(metaData.getColumnType(dbColIdx));
            String columnName = metaData.getColumnName(dbColIdx);
            dbCols[i] = new DefaultDBColumn(columnName, sqlType, metaData.getColumnTypeName(dbColIdx));
            final DB2KNIMETypeConverterFactory converter;
            if (converterFactories == null) {
                //TODO decide if we using only the default
                converter = m_typeConverter.getConverters(sqlType)[0];
            } else {
                converter = converterFactories[i];
            }

            final DataType newType = converter.getKNIMEType();
            spec = addNewColumnToTableSpec(spec, columnName, newType);

        }
        return new Pair<>(dbCols, spec);
    }

    /**
     * @param spec the given @{link DataTableSpec}
     * @param columnName the new column's name
     * @param type the new column's type
     * @return the given @{link DataTableSpec} with the new column
     */
    public static DataTableSpec addNewColumnToTableSpec(final DataTableSpec spec, final String columnName,
        final DataType type) {
        if (spec == null) {
            return new DataTableSpec("database", new DataColumnSpecCreator(columnName, type).createSpec());
        } else {
            String newColumnName = DataTableSpec.getUniqueColumnName(spec, columnName);
            return new DataTableSpec("database", spec,
                new DataTableSpec(new DataColumnSpecCreator(newColumnName, type).createSpec()));
        }

    }

    /**
     * {@inheritDoc}
     *
     * @throws SQLException
     */
    @Override
    public String[] getSQLKeywords() throws SQLException {
        try (Connection connection = m_connectionProvider.getConnection()) {
            return connection.getMetaData().getSQLKeywords().split(",");
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String[] getFunctions() throws SQLException {
        try (Connection connection = m_connectionProvider.getConnection()) {
            DatabaseMetaData metadata = connection.getMetaData();
            return new StringBuilder(metadata.getNumericFunctions()).append(metadata.getStringFunctions())
                .append(metadata.getSystemFunctions()).append(metadata.getTimeDateFunctions()).toString().split(",");

        }
    }

}
