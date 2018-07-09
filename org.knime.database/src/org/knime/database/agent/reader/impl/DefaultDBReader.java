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
import java.sql.SQLType;
import java.sql.Statement;

import org.knime.core.data.DataTableSpec;
import org.knime.core.data.convert.map.ProductionPath;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.database.DBRowOutput;
import org.knime.database.SQLQuery;
import org.knime.database.agent.metadata.DBMetaDataHelper;
import org.knime.database.agent.metadata.impl.DefaultDBTableSpec;
import org.knime.database.agent.reader.DBReader;
import org.knime.database.agent.reader.ReaderFunction;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.connection.ConnectionProvider;
import org.knime.database.connection.impl.DBConnectionManagerAttributes;
import org.knime.database.datatype.mapping.DBParameter;
import org.knime.database.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.database.datatype.mapping.ExternalDataTableSpec;
import org.knime.database.model.DBColumn;

/**
 * This is the default implementation of the {@link DBReader} interface.
 *
 * @author Mor Kalla
 */
public class DefaultDBReader implements DBReader {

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
        final DataTypeMappingConfiguration<SQLType> dataTypeMappingConfiguration)
        throws CanceledExecutionException, InvalidSettingsException, SQLException, IOException {

        exec.checkCanceled();

        try (Connection connection = m_connectionProvider.getConnection(exec);
                Statement stmt = connection.createStatement();
                ResultSet rs = stmt.executeQuery(query.getQuery());
                DBRowOutput result = readResult(exec, rs, dataTypeMappingConfiguration, 0)) {
            return function.apply(result);
        }
    }

    /**
     * Reads the result from the database.
     *
     * @param exec {@link ExecutionMonitor} to provide progress and cancellation
     * @param rs {@link ResultSet} to loop over
     * @param dataTypeMappingConfiguration the configuration that contains the data type mapping rules
     * @param startRowIndex the initial row index
     * @return {@link DBRowOutput} the result of the {@link SQLQuery}
     * @throws CanceledExecutionException if the user has canceled the operation
     * @throws InvalidSettingsException if there is no data type mapping for any of the result columns
     * @throws SQLException if something happens while reading from the database
     */
    protected DBRowOutput readResult(final ExecutionMonitor exec, final ResultSet rs,
        final DataTypeMappingConfiguration<SQLType> dataTypeMappingConfiguration, final long startRowIndex)
        throws CanceledExecutionException, InvalidSettingsException, SQLException {
        exec.checkCanceled();
        rs.setFetchSize(m_attributeValues.get(DBConnectionManagerAttributes.ATTRIBUTE_FETCH_SIZE));
        final ResultSetMetaData resultSetMetaData = rs.getMetaData();
        final DBColumn[] dbColSpec = DBMetaDataHelper.createDBTableSpec(resultSetMetaData);
        final DefaultDBTableSpec dbTableSpec = new DefaultDBTableSpec(dbColSpec);
        final ExternalDataTableSpec<SQLType> externalDataTableSpec = dbTableSpec.toExternalDataTableSpec();
        final ProductionPath[] productionPaths =
            dataTypeMappingConfiguration.getProductionPathsFor(externalDataTableSpec);
        final DBParameter[] dataTypeMappingParameters = DBParameter.createDefault(productionPaths.length);
        final DataTableSpec knimeTableSpec = DBMetaDataHelper.createKNIMETableSpec(dbTableSpec, productionPaths);
        final DBRowOutput dbRowoutput = new DefaultDBRowOutput(knimeTableSpec, dbColSpec, rs, productionPaths,
            dataTypeMappingParameters, startRowIndex);
        return dbRowoutput;
    }

}
