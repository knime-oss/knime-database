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

package org.knime.database.agent.metadata.impl.model;

import java.sql.SQLException;
import java.util.Arrays;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.DBDataObject;
import org.knime.database.SQLQuery;
import org.knime.database.agent.metadata.DBMetaDataReader;
import org.knime.database.agent.metadata.model.DBColumn;
import org.knime.database.agent.metadata.model.DBColumnContainer;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
public class DefaultDBColumnContainer implements DBColumnContainer {

    private Iterable<DBColumn> m_columns;

    private DBMetaDataReader m_metadataReader;

    private final String m_tableName;

    private final String m_schemaName;

    /**
     * Constructor for class DBTableName.
     *
     * @param tableName
     */
    public DefaultDBColumnContainer(final String tableName) {
        this(tableName, null);
    }

    /**
     * Constructor for class DBTableName.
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
    public void setMetadataReader(final DBMetaDataReader metadataReader) {
        m_metadataReader = metadataReader;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getName() {
        return m_tableName;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getSchemaName() {
        return m_schemaName;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String toString() {
        return getName();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isColumnsFetchedAlready() {
        return m_columns != null;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public synchronized Iterable<DBColumn> getStoredColumns(final ExecutionMonitor executionMonitor) {
        return m_columns;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Iterable<DBColumn> fetchColumns(final ExecutionMonitor executionMonitor) {
        DBDataObject dbDataObject = null;
        try {
            dbDataObject =
                m_metadataReader.getDBDataObject(executionMonitor, new SQLQuery("SELECT * FROM " + getName()));
        } catch (CanceledExecutionException | SQLException e) {
            e.printStackTrace();
            return null;
        }

        m_columns = Arrays.asList(dbDataObject.getDBTableSpec().getColumns());
        return m_columns;
    }

}
