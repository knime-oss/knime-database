/*
 * ------------------------------------------------------------------------
 *  Copyright by KNIME AG, Zurich, Switzerland
 *  Website: http://www.knime.com; Email: contact@knime.com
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
 *  KNIME and ECLIPSE being a combined program, KNIME AG herewith grants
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
 * ------------------------------------------------------------------------
 */

package org.knime.database.agent.reader.impl;

import java.io.IOException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.NoSuchElementException;

import org.knime.core.data.DataCell;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.RowKey;
import org.knime.core.data.container.CellFactory;
import org.knime.core.data.convert.datacell.JavaToDataCellConverter;
import org.knime.core.data.convert.map.CellValueProducer;
import org.knime.core.data.convert.map.MappingException;
import org.knime.core.data.convert.map.ProductionPath;
import org.knime.core.data.def.DefaultRow;
import org.knime.core.data.filestore.FileStoreFactory;
import org.knime.core.node.NodeLogger;
import org.knime.database.DBRowOutput;
import org.knime.database.DBTableSpec;
import org.knime.database.agent.reader.FileStoreFactoryCreator;
import org.knime.database.datatype.mapping.DBDestination;
import org.knime.database.datatype.mapping.DBParameters;
import org.knime.database.datatype.mapping.DBSource;

/**
 * Default implementation of the {@code DBRowOutput} interface to encapsulate the result of a DB query.
 *
 * @author Mor Kalla
 */
public class DefaultDBRowOutput implements DBRowOutput {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DefaultDBRowOutput.class);

    private boolean m_beforeNext = false;

    private final DBTableSpec m_dbTableSpec;

    private final DataTableSpec m_knimeTableSpec;

    private final ProductionPath[] m_paths;

    private long m_rowIndex;

    private final DBSource m_dbSource;

    private final DBParameters<DBDestination, DBSource>[] m_parameters;

    private boolean m_resultSetClosed;

    private final FileStoreFactory[] m_fileStoreFactory;

    private final JavaToDataCellConverter<?>[] m_converters;

    private final CellValueProducer<DBSource, ?, DBParameters<DBDestination, DBSource>>[] m_producers;

    /**
     * Constructs the {@code DefaultDBRowOutput} object.
     *
     * @param fileStoreFactory {@link FileStoreFactoryCreator} which may be used for creating {@link CellFactory}s.
     * @param dataTableSpec the data table specification
     * @param dbTableSpec the database table specification
     * @param resultSet the {@link ResultSet} to iterate throw
     * @param paths the array of {@link ProductionPath}s
     * @param parameter {@link DBParameters} that need to be in sync with the {@link ProductionPath}s
     */
    public DefaultDBRowOutput(final FileStoreFactoryCreator fileStoreFactory, final DataTableSpec dataTableSpec,
        final DBTableSpec dbTableSpec, final ResultSet resultSet, final ProductionPath[] paths,
        final DBParameters<DBDestination, DBSource>[] parameter) {
        this(fileStoreFactory, dataTableSpec, dbTableSpec, resultSet, paths, parameter, 0);
    }

    /**
     * Constructs the {@code DefaultDBRowOutput} object with the initial row index.
     *
     * @param fileStoreFactory {@link FileStoreFactoryCreator} which may be used for creating {@link CellFactory}s.
     * @param dataTableSpec the data table specification
     * @param dbTableSpec the database table specification
     * @param resultSet the {@link ResultSet} to iterate throw
     * @param paths the array of {@link ProductionPath}s
     * @param parameters {@link DBParameters}s that need to be in sync with the {@link ProductionPath}s
     * @param rowIndex the initial row index which must be greater then or equal to 0
     */
    @SuppressWarnings("unchecked")
    public DefaultDBRowOutput(final FileStoreFactoryCreator fileStoreFactory, final DataTableSpec dataTableSpec,
        final DBTableSpec dbTableSpec, final ResultSet resultSet, final ProductionPath[] paths,
        final DBParameters<DBDestination, DBSource>[] parameters, final long rowIndex) {
        m_knimeTableSpec = dataTableSpec;
        m_dbTableSpec = dbTableSpec;
        m_dbSource = new DBSource(resultSet);
        m_paths = paths;
        m_parameters = parameters;
        final int mappingLength = m_paths.length;
        if (mappingLength != m_parameters.length) {
            throw new IllegalArgumentException("Production paths and parameters should have the same length");
        }
        if (rowIndex < 0) {
            throw new IllegalArgumentException("The rowIndex argument must be greater then or equal to 0.");
        }
        m_fileStoreFactory = new FileStoreFactory[mappingLength];
        for (int i = 0; i < mappingLength; i++) {
            m_fileStoreFactory[i] = fileStoreFactory.create(i + "-");
        }
        m_rowIndex = rowIndex;

        m_converters = new JavaToDataCellConverter[mappingLength];
        m_producers = new CellValueProducer[mappingLength];
        for (int i = 0; i < mappingLength; i++) {
            m_converters[i] = m_paths[i].m_converterFactory.create(m_fileStoreFactory[i]);
            m_producers[i] =
                (CellValueProducer<DBSource, ?, DBParameters<DBDestination, DBSource>>)m_paths[i].m_producerFactory
                    .create();
        }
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
        if (!hasNext()) {
            throw new NoSuchElementException();
        }
        try {
            final int colCount = m_converters.length;
            final DataCell[] cells = new DataCell[colCount];
            for (int i = 0; i < colCount; i++) {
                final JavaToDataCellConverter<?> converter = m_converters[i];
                final CellValueProducer<DBSource, ?, DBParameters<DBDestination, DBSource>> producer = m_producers[i];
                try {
                    cells[i] = converter.convertUnsafe(producer.produceCellValue(m_dbSource, m_parameters[i]));
                } catch (final Exception e) {
                    final Throwable cause = e.getCause();
                    final String message = cause != null ? cause.getMessage() : "Data type mapping exception";
                    throw new MappingException(message, cause != null ? cause : e);
                }
            }
            // Advance only if successful
            m_beforeNext = false;
            return new DefaultRow(RowKey.createRowKey(m_rowIndex++), cells);
        } catch (final Exception exception) {
            LOGGER.error("Exception reading data row: " + exception.getMessage(), exception);
            throw new IllegalStateException(exception.getMessage(), exception);
        }
    }

    @Override
    public void skipNext() {
        if (!hasNext()) {
            throw new NoSuchElementException();
        }
        m_beforeNext = false;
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
    public DBTableSpec getDBTableSpec() {
        return m_dbTableSpec;
    }

    @Override
    public long getRowIndex() {
        return m_rowIndex;
    }

}
