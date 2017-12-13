/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME GmbH, Konstanz, Germany
 *  Website: http://www.knime.org; Email: contact@knime.org
 *
 *  This program is free software; you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License, Version 3, as
 *  published by the Free Software Foundation.
 *
 *  This program is distributed in the hope that it will be useful, but
 *  WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with this program; if not, see <http://www.gnu.org/licenses>.
 *
 *  Additional permission under GNU GPL version 3 section 7:
 *
 *  KNIME interoperates with ECLIPSE solely via ECLIPSE's plug-in APIs.
 *  Hence, KNIME and ECLIPSE are both independent programs and are not
 *  derived from each other. Should, however, the interpretation of the
 *  GNU GPL Version 3 ("License") under any applicable laws result in
 *  KNIME and ECLIPSE being a combined program, KNIME GMBH herewith grants
 *  you the additional permission to use and propagate KNIME together with
 *  ECLIPSE with only the license terms in place for ECLIPSE applying to
 *  ECLIPSE and the GNU GPL Version 3 applying for KNIME, provided the
 *  license terms of ECLIPSE themselves allow for the respective use and
 *  propagation of ECLIPSE together with KNIME.
 *
 *  Additional permission relating to nodes for KNIME that extend the Node
 *  Extension (and in particular that are based on subclasses of NodeModel,
 *  NodeDialog, and NodeView) and that only interoperate with KNIME through
 *  standard APIs ("Nodes"):
 *  Nodes are deemed to be separate and independent programs and to not be
 *  covered works.  Notwithstanding anything to the contrary in the
 *  License, the License does not apply to Nodes, you are not required to
 *  license Nodes under the License, and you are granted a license to
 *  prepare and propagate Nodes, in each case even if such Nodes are
 *  propagated with or for interoperation with KNIME.  The owner of a Node
 *  may freely choose the license terms applicable to such Node, including
 *  when such Node is propagated with or for interoperation with KNIME.
 * ---------------------------------------------------------------------
 *
 * History
 *   07.11.2015 (koetter): created
 */
package org.knime.database.io.reader;

import java.io.Closeable;
import java.io.IOException;
import java.sql.ResultSet;
import java.sql.SQLException;

import org.apache.commons.lang3.exception.ExceptionUtils;
import org.knime.core.data.DataCell;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.MissingCell;
import org.knime.core.data.RowIterator;
import org.knime.core.data.RowKey;
import org.knime.core.data.blob.BinaryObjectCellFactory;
import org.knime.core.data.def.DefaultRow;
import org.knime.core.node.NodeLogger;
import org.knime.database.types.DB2KNIMETypeConverter;

/**
 * RowIterator via a database ResultSet.
 * 
 * @author Tobias Koetter, KNIME.com
 */
@SuppressWarnings("javadoc")
public class TypeConverterRowIterator extends RowIterator implements Closeable {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(TypeConverterRowIterator.class);

    protected final ResultSet m_result;

    private boolean m_hasExceptionReported = false;

    private long m_rowCounter = 0;

    protected final DataTableSpec m_spec;

    protected final BinaryObjectCellFactory m_blobFactory;

    private DB2KNIMETypeConverter[] m_converter;

    public TypeConverterRowIterator(final DataTableSpec spec, final DB2KNIMETypeConverter[] converter,
        final BinaryObjectCellFactory blobFactory, final ResultSet result, final long startRowId) {
        m_spec = spec;
        m_converter = converter;
        m_blobFactory = blobFactory;
        m_result = result;
        m_rowCounter = startRowId;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean hasNext() {
        boolean ret = false;
        try {
            ret = m_result.next();
        } catch (SQLException sql) {
            ret = false;
        }
        if (!ret) {
            closeRS();
        }
        return ret;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DataRow next() {
        DataCell[] cells = new DataCell[m_converter.length];
        for (int i = 0; i < cells.length; i++) {
            try {
                int dbIdx = i + 1;
                cells[i] = m_converter[i].readValue(m_result, dbIdx);
            } catch (SQLException | IOException ex) {
                handlerException("Exception reading value in column " + i + " of row" + m_rowCounter, ex);
                cells[i] = new MissingCell(ex.getMessage());
            }
        }
        return new DefaultRow(RowKey.createRowKey(m_rowCounter++), cells);
    }

    protected void handlerException(final String msg, final Exception ex) {
        if (m_hasExceptionReported) {
            LOGGER.debug(msg + ex.getMessage(), ex);
        } else {
            m_hasExceptionReported = true;
            Throwable cause = ExceptionUtils.getRootCause(ex);
            if (cause == null) {
                cause = ex;
            }
            LOGGER.error(
                msg + cause.getMessage() + " - all further errors are suppressed " + "and reported on debug level only",
                ex);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void close() throws IOException {
        closeRS();
    }

    private void closeRS() {
        try {
            m_result.close();
        } catch (SQLException ex) {
            Throwable cause = ExceptionUtils.getRootCause(ex);
            if (cause == null) {
                cause = ex;
            }

            LOGGER.error("SQL Exception while closing result set: " + ex.getMessage(), ex);
        }
    }
}