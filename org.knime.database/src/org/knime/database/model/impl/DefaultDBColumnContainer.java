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

package org.knime.database.model.impl;

import java.sql.SQLException;
import java.sql.SQLType;
import java.util.Arrays;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.database.DBDataObject;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.model.DBColumn;
import org.knime.database.model.DBColumnContainer;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
public class DefaultDBColumnContainer implements DBColumnContainer {

    private Iterable<DBColumn> m_columns;

    private DBMetadataReader m_metadataReader;

    private final String m_tableName;

    private final String m_schemaName;

    /**
     * Constructor for {@link DefaultDBColumnContainer}.
     *
     * @param tableName
     */
    public DefaultDBColumnContainer(final String tableName) {
        this(tableName, null);
    }

    /**
     * Constructor for {@link DefaultDBColumnContainer}.
     *
     * @param tableName
     * @param schemaName
     */
    public DefaultDBColumnContainer(final String tableName, final String schemaName) {
        m_tableName = tableName;
        m_schemaName = schemaName;
    }

    /**
     * @param metadataReader the metadataReader to set
     */
    public void setMetadataReader(final DBMetadataReader metadataReader) {
        m_metadataReader = metadataReader;
    }

    @Override
    public String getName() {
        return m_tableName;
    }

    @Override
    public String getSchemaName() {
        return m_schemaName;
    }

    @Override
    public String toString() {
        return getName();
    }

    @Override
    public boolean isColumnsFetchedAlready() {
        return m_columns != null;
    }

    @Override
    public synchronized Iterable<DBColumn> getStoredColumns(final ExecutionMonitor executionMonitor) {
        return m_columns;
    }

    @Override
    public Iterable<DBColumn> fetchColumns(final ExecutionMonitor executionMonitor,
        final DataTypeMappingConfiguration<SQLType> dataTypeMappingConfiguration)
        throws CanceledExecutionException, InvalidSettingsException, SQLException {
        DBDataObject dbDataObject = null;
        dbDataObject = m_metadataReader.getDBDataObject(
            executionMonitor, m_schemaName, m_tableName, dataTypeMappingConfiguration);
        m_columns = Arrays.asList(dbDataObject.getDBTableSpec().getColumns());
        return m_columns;
    }

}
