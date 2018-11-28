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
import java.sql.ResultSet;
import java.sql.SQLException;

import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.RowKey;
import org.knime.core.data.convert.map.MappingFramework;
import org.knime.core.data.convert.map.ProductionPath;
import org.knime.core.node.NodeLogger;
import org.knime.database.DBRowOutput;
import org.knime.database.datatype.mapping.DBDestination;
import org.knime.database.datatype.mapping.DBParameter;
import org.knime.database.datatype.mapping.DBSource;
import org.knime.database.model.DBColumn;

/**
 * Default implementation of the {@code DBRowOutput} interface to encapsulate the result of a DB query.
 *
 * @author Mor Kalla
 */
public class DefaultDBRowOutput implements DBRowOutput {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DefaultDBRowOutput.class);

    private boolean m_beforeNext = false;

    private final DBColumn[] m_dbTableSpec;

    private final DataTableSpec m_knimeTableSpec;

    private final ProductionPath[] m_paths;

    private long m_rowIndex;

    private final DBSource m_dbSource;

    private DBParameter<DBDestination, DBSource>[] m_parameters;

    private boolean m_resultSetClosed;

    /**
     * Constructs the {@code DefaultDBRowOutput} object.
     *
     * @param dataTableSpec the data table specification
     * @param dbTableSpec the array of {@linkplain DBColumn database columns}
     * @param resultSet the {@link ResultSet} to iterate throw
     * @param paths the array of {@link ProductionPath}s
     * @param parameter {@link DBParameter} that need to be in sync with the {@link ProductionPath}s
     */
    public DefaultDBRowOutput(final DataTableSpec dataTableSpec, final DBColumn[] dbTableSpec,
        final ResultSet resultSet, final ProductionPath[] paths,
        final DBParameter<DBDestination, DBSource>[] parameter) {
        this(dataTableSpec, dbTableSpec, resultSet, paths, parameter, 0);
    }

    /**
     * Constructs the {@code DefaultDBRowOutput} object with the initial row index.
     *
     * @param dataTableSpec the data table specification
     * @param dbTableSpec the array of {@linkplain DBColumn database columns}
     * @param resultSet the {@link ResultSet} to iterate throw
     * @param paths the array of {@link ProductionPath}s
     * @param parameters {@link DBParameter}s that need to be in sync with the {@link ProductionPath}s
     * @param rowIndex the initial row index which must be greater then or equal to 0
     */
    public DefaultDBRowOutput(final DataTableSpec dataTableSpec, final DBColumn[] dbTableSpec,
        final ResultSet resultSet, final ProductionPath[] paths, final DBParameter<DBDestination,
        DBSource>[] parameters, final long rowIndex) {
        m_knimeTableSpec = dataTableSpec;
        m_dbTableSpec = dbTableSpec;
        m_dbSource = new DBSource(resultSet);
        m_paths = paths;
        m_parameters = parameters;
        if (m_paths.length != m_parameters.length) {
            throw new IllegalArgumentException("Production paths and parameters should have the same length");
        }
        if (rowIndex < 0) {
            throw new IllegalArgumentException("The rowIndex argument must be greater then or equal to 0.");
        }
        m_rowIndex = rowIndex;
    }

    @Override
    public void close() throws IOException {
        if (!m_resultSetClosed) {
            closeResultSet();
        }
    }

    @Override
    public boolean hasNext() {
        if (m_resultSetClosed) {
            return false;
        }

        if (m_beforeNext) {
            return true;
        }

        try {
            final boolean hasNext = m_dbSource.next();
            if (hasNext) {
                m_beforeNext = true;
            } else {
                closeResultSet();
            }
            return hasNext;
        } catch (SQLException e) {
            LOGGER.error("Exception checking for more rows from database: " + e.getMessage(), e);
            closeResultSet();
            throw new IllegalStateException(e);
        }
    }

    @Override
    public DataRow next() {
        final DataRow result;
        try {
            result = MappingFramework.map(RowKey.createRowKey(m_rowIndex++), m_dbSource, m_paths, m_parameters, null);
        } catch (final Exception exception) {
            LOGGER.error("Exception reading data row: " + exception.getMessage(), exception);
            throw new IllegalStateException(exception.getMessage(), exception);
        }
        // Advance only if successful
        m_beforeNext = false;
        return result;
    }

    private void closeResultSet() {
        try {
            m_dbSource.close();
        } catch (IOException ex) {
            LOGGER.warn("SQL Exception while closing result set: " + ex.getMessage(), ex);
        } finally {
            m_resultSetClosed = true;
        }
    }

    @Override
    public DataTableSpec getKNIMETableSpec() {
        return m_knimeTableSpec;
    }

    @Override
    public DBColumn[] getDBTableSpec() {
        return m_dbTableSpec;
    }

    @Override
    public long getRowIndex() {
        return m_rowIndex;
    }

}
