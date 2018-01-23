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
import java.sql.SQLException;
import java.sql.Statement;

import org.knime.core.data.DataCell;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.MissingCell;
import org.knime.core.data.def.DefaultRow;
import org.knime.core.node.NodeLogger;
import org.knime.database.DBRowOutput;
import org.knime.database.agent.metadata.model.DBColumn;
import org.knime.database.datatype.converter.DB2KNIMETypeConverter;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
public class DefaultDBRowOutput implements DBRowOutput {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DefaultDBRowOutput.class);

    private final DataTableSpec m_knimeTableSpec;

    private final DBColumn[] m_dbTableSpec;

    private final ResultSet m_resultSet;

    private final DB2KNIMETypeConverter[] m_db2KNIMETypeConverters;

    private long m_rowCounter = 0;

    private boolean m_rowReadSinceLastHasNext = true;

    private boolean m_hasNext = false;

    private boolean m_connectionAlreadyClosed = false;

    /**
     * @param knimeTableSpec
     * @param dbTableSpec
     * @param resultSet
     * @param db2KNIMETypeConverters
     */
    public DefaultDBRowOutput(final DataTableSpec knimeTableSpec, final DBColumn[] dbTableSpec,
        final ResultSet resultSet, final DB2KNIMETypeConverter[] db2KNIMETypeConverters) {
        m_knimeTableSpec = knimeTableSpec;
        m_dbTableSpec = dbTableSpec;
        m_resultSet = resultSet;
        m_db2KNIMETypeConverters = db2KNIMETypeConverters;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void close() throws IOException {
        if (!m_connectionAlreadyClosed) {
            closeResultSet();
        }
    }

    /**
     * {@inheritDoc}
     */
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

    /**
     * {@inheritDoc}
     */
    @Override
    public DataRow next() {
        DataCell[] cells = new DataCell[m_db2KNIMETypeConverters.length];
        for (int i = 0; i < cells.length; i++) {
            try {
                int dbIdx = i + 1;
                cells[i] = m_db2KNIMETypeConverters[i].readValue(m_resultSet, dbIdx);
            } catch (SQLException | IOException ex) {
                cells[i] = new MissingCell(ex.getMessage());
                LOGGER.error("Exception reading value in column " + i + " of row" + m_rowCounter, ex);
            }
        }
        m_rowReadSinceLastHasNext = true;
        return new DefaultRow("Row" + m_rowCounter++, cells);
    }

    @SuppressWarnings("resource")
    private void closeResultSet() {
        try {
            Statement stmt = m_resultSet.getStatement();
            //TODO: This is not the pooled connection but the real connection which we should not use!!!!
            Connection connection = stmt.getConnection();
            m_resultSet.close();
            stmt.close();
            connection.close();
        } catch (SQLException ex) {
            LOGGER.warn("SQL Exception while closing result set: " + ex.getMessage(), ex);
        } finally {
            m_connectionAlreadyClosed = true;
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DataTableSpec getKNIMETableSpec() {
        return m_knimeTableSpec;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBColumn[] getDBTableSpec() {
        return m_dbTableSpec;
    }

}
