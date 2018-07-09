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

import org.knime.core.data.DataTableSpec;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.util.Pair;
import org.knime.database.DBDataObject;
import org.knime.database.DBTableSpec;
import org.knime.database.SQLQuery;
import org.knime.database.agent.metadata.DBMetaDataHelper;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.connection.ConnectionProvider;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.model.DBColumn;
import org.knime.database.model.impl.DefaultDBColumn;

/**
 * Default {@link DBMetadataReader} implementation.
 *
 * @author Mor Kalla
 */
public class DefaultDBMetadataReader implements DBMetadataReader {

    private final ConnectionProvider m_connectionProvider;

    private final DBSQLDialect m_dialect;

    private static Pair<DBColumn[], DataTableSpec> getDBAndKNIMETableSpec(final ResultSet rs,
        final DataTypeMappingConfiguration<SQLType> dataTypeMappingConfiguration)
        throws InvalidSettingsException, SQLException {
        final ResultSetMetaData metaData = rs.getMetaData();
        final int columnCount = metaData.getColumnCount();
        final DBColumn[] dbCols = new DBColumn[columnCount];
        for (int i = 0; i < columnCount; i++) {
            final int dbColIdx = i + 1;
            final SQLType sqlType = JDBCType.valueOf(metaData.getColumnType(dbColIdx));
            final String columnName = metaData.getColumnLabel(dbColIdx);
            dbCols[i] = new DefaultDBColumn(columnName, sqlType, metaData.getColumnTypeName(dbColIdx));
        }
        final DBTableSpec tableSpec = new DefaultDBTableSpec(dbCols);
        final DataTableSpec spec = DBMetaDataHelper.createKNIMETableSpec(tableSpec,
            dataTypeMappingConfiguration.getProductionPathsFor(tableSpec.toExternalDataTableSpec()));
        return new Pair<>(dbCols, spec);
    }

    /**
     * @param connectionProvider
     * @param dialect the {@link DBSQLDialect} to use for statement creation.
     */
    public DefaultDBMetadataReader(final ConnectionProvider connectionProvider, final DBSQLDialect dialect) {
        m_connectionProvider = Objects.requireNonNull(connectionProvider, "connectionProvider");
        m_dialect = Objects.requireNonNull(dialect, "dialect");
    }

    @Override
    public DatabaseMetaData readDatabaseMetaData(final ExecutionMonitor exec)
        throws CanceledExecutionException, SQLException {
        try (Connection connection = m_connectionProvider.getConnection(exec);) {
            return connection.getMetaData();
        }
    }

    @Override
    public DBDataObject getDBDataObject(final ExecutionMonitor exec, final SQLQuery query)
        throws CanceledExecutionException, InvalidSettingsException, SQLException {
        return getDBDataObject(exec, query,
            DBTypeMappingRegistry.getInstance().getExtendedDefaultExternalToKnimeMappingConfiguration());
    }

    @Override
    public DBDataObject getDBDataObject(final ExecutionMonitor exec, final SQLQuery query,
        final DataTypeMappingConfiguration<SQLType> dataTypeMappingConfiguration)
        throws CanceledExecutionException, InvalidSettingsException, SQLException {
        exec.checkCanceled();
        final SQLQuery forMetadataOnly = m_dialect.dataManipulation().forMetadataOnly(query);
        exec.checkCanceled();
        try (Connection connection = m_connectionProvider.getConnection(exec);
                Statement stmt = connection.createStatement();
                ResultSet rs = stmt.executeQuery(forMetadataOnly.getQuery());) {
            exec.checkCanceled();
            final Pair<DBColumn[], DataTableSpec> specs = getDBAndKNIMETableSpec(rs, dataTypeMappingConfiguration);
            exec.checkCanceled();
            return new DBDataObject(query, specs.getSecond(), new DefaultDBTableSpec(specs.getFirst()));
        }
    }

    /**
     * {@inheritDoc}
     *
     * @throws SQLException if a database error occurs.
     */
    @Override
    public String[] getSQLKeywords() throws SQLException {
        try (Connection connection = m_connectionProvider.getConnection(null)) {
            return connection.getMetaData().getSQLKeywords().split(",");
        }
    }

    @Override
    public String[] getFunctions() throws SQLException {
        try (Connection connection = m_connectionProvider.getConnection(null)) {
            final DatabaseMetaData metaData = connection.getMetaData();
            return new StringBuilder(metaData.getNumericFunctions()).append(metaData.getStringFunctions())
                .append(metaData.getSystemFunctions()).append(metaData.getTimeDateFunctions()).toString().split(",");

        }
    }

    @Override
    public DBDataObject getDBDataObject(final ExecutionMonitor exec, final String schemaName, final String tableName)
        throws CanceledExecutionException, InvalidSettingsException, SQLException {
        return getDBDataObject(exec, m_dialect.dataManipulation().createSelectStatement(schemaName, tableName));
    }
}
