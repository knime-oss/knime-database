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

import org.knime.core.data.DataCell;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.MissingCell;
import org.knime.core.data.RowKey;
import org.knime.core.data.def.DefaultRow;
import org.knime.core.node.NodeLogger;
import org.knime.database.DBRowOutput;
import org.knime.database.datatype.converter.DB2KNIMETypeConverter;
import org.knime.database.model.DBColumn;

/**
 * Default implementation of the {@code DBRowOutput} interface to encapsulate the result of a DB query.
 *
 * @author Mor Kalla
 */
public class DefaultDBRowOutput implements DBRowOutput {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DefaultDBRowOutput.class);

    private final DataTableSpec m_knimeTableSpec;

    private final DBColumn[] m_dbTableSpec;

    private final ResultSet m_resultSet;

    private final DB2KNIMETypeConverter[] m_db2KNIMETypeConverters;

    private long m_rowIndex;

    private boolean m_rowReadSinceLastHasNext = true;

    private boolean m_hasNext = false;

    private boolean m_connectionAlreadyClosed = false;

    /**
     * Constructs the {@code DefaultDBRowOutput} object.
     *
     * @param dataTableSpec the data table specification
     * @param dbTableSpec the array of {@linkplain DBColumn database columns}
     * @param resultSet the {@link ResultSet} to iterate throw
     * @param db2KNIMETypeConverters the array of database to KNIME type converters
     */
    public DefaultDBRowOutput(final DataTableSpec dataTableSpec, final DBColumn[] dbTableSpec,
        final ResultSet resultSet, final DB2KNIMETypeConverter[] db2KNIMETypeConverters) {
        this(dataTableSpec, dbTableSpec, resultSet, db2KNIMETypeConverters, 0);
    }

    /**
     * Constructs the {@code DefaultDBRowOutput} object with the initial row index.
     *
     * @param dataTableSpec the data table specification
     * @param dbTableSpec the array of {@linkplain DBColumn database columns}
     * @param resultSet the {@link ResultSet} to iterate throw
     * @param db2KNIMETypeConverters the array of database to KNIME type converters
     * @param rowIndex the initial row index wich must be greater then or equal to 0
     */
    public DefaultDBRowOutput(final DataTableSpec dataTableSpec, final DBColumn[] dbTableSpec,
        final ResultSet resultSet, final DB2KNIMETypeConverter[] db2KNIMETypeConverters, final long rowIndex) {
        m_knimeTableSpec = dataTableSpec;
        m_dbTableSpec = dbTableSpec;
        m_resultSet = resultSet;
        m_db2KNIMETypeConverters = db2KNIMETypeConverters;

        if (rowIndex < 0) {
            throw new IllegalArgumentException("The rowIndex argument must be greater then or equl to 0.");
        }
        m_rowIndex = rowIndex;
    }

    @Override
    public void close() throws IOException {
        if (!m_connectionAlreadyClosed) {
            closeResultSet();
        }
    }

    @Override
    public boolean hasNext() {
        boolean hasNext;

        if (m_connectionAlreadyClosed) {
            return false;
        }

        try {
            if (m_rowReadSinceLastHasNext) {
                m_hasNext = m_resultSet.next();
                hasNext = m_hasNext;
                m_rowReadSinceLastHasNext = false;

                if (!hasNext) {
                    closeResultSet();
                }

            } else {
                hasNext = m_hasNext;
            }

        } catch (SQLException e) {
            hasNext = false;
            closeResultSet();
        }

        return hasNext;

    }

    @Override
    public DataRow next() {
        final DataCell[] cells = new DataCell[m_db2KNIMETypeConverters.length];
        for (int i = 0; i < cells.length; i++) {
            try {
                final int dbIdx = i + 1;
                cells[i] = m_db2KNIMETypeConverters[i].readValue(m_resultSet, dbIdx);
            } catch (SQLException | IOException ex) {
                cells[i] = new MissingCell(ex.getMessage());
                LOGGER.error("Exception reading value in column " + i + " of row" + m_rowIndex, ex);
            }
        }
        m_rowReadSinceLastHasNext = true;
        return new DefaultRow(RowKey.createRowKey(m_rowIndex++), cells);
    }

    private void closeResultSet() {
        try {
            m_resultSet.close();
        } catch (SQLException ex) {
            LOGGER.warn("SQL Exception while closing result set: " + ex.getMessage(), ex);
        } finally {
            m_connectionAlreadyClosed = true;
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
