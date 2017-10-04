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
 *   2017. szept. 26. (Mor_Kalla): created
 */
package org.knime.database.api.impl;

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
import org.knime.database.api.DBRowOutput;
import org.knime.database.metadata.model.DBColumn;
import org.knime.database.types.DB2KNIMETypeConverter;

/**
 *
 * @author Mor_Kalla
 */
public class DefaultDBRowOutput implements DBRowOutput {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DefaultDBRowOutput.class);

    private DataTableSpec m_knimeTableSpec;
    private DBColumn[] m_dbTableSpec;

    private ResultSet m_resultSet;
    private DB2KNIMETypeConverter[] m_db2KNIMETypeConverters;
    private long m_rowCounter = 0;

    /**
     * @param knimeTableSpec
     * @param dbTableSpec
     * @param resultSet
     * @param db2KNIMETypeConverters
     */
    public DefaultDBRowOutput(final DataTableSpec knimeTableSpec, final DBColumn[] dbTableSpec,  final ResultSet resultSet,
                              final DB2KNIMETypeConverter[] db2KNIMETypeConverters) {
        this.m_knimeTableSpec = knimeTableSpec;
        this.m_dbTableSpec = dbTableSpec;
        this.m_resultSet = resultSet;
        this.m_db2KNIMETypeConverters = db2KNIMETypeConverters;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void close() throws IOException {
        try {
            ////TODO: Call the closeResultSet method here!!!
            m_resultSet.close();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }

    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean hasNext() {
        boolean ret = false;

        try {
            ////TODO: isLast is optional and should be replaced by the next() method see DBRowIteratorImpl which uses an internal field to manage the state
            ret =  !m_resultSet.isLast();
        } catch (SQLException e) {
            ret = false;
            closeResultSet();
        }

        return ret;

    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DataRow next() {
        try {
            m_resultSet.next();
        } catch (SQLException e) {
            closeResultSet();
        }

        DataCell[] cells = new DataCell[m_db2KNIMETypeConverters.length];
        for (int i = 0; i < cells.length; i++) {
            try {
                int dbIdx = i + 1;
                cells[i] = m_db2KNIMETypeConverters[i].readValue(m_resultSet, dbIdx);
            } catch (SQLException|IOException ex) {

                LOGGER.error("Exception reading value in column " + i + " of row" + m_rowCounter, ex);
                //handlerException("Exception reading value in column " + i + " of row" + m_rowCounter, ex);
                cells[i] = new MissingCell(ex.getMessage());
            }
        }
        return new DefaultRow("Row" + m_rowCounter++, cells);
    }

    private void closeResultSet() {
        try {
            Statement stmt = m_resultSet.getStatement();
            Connection connection = stmt.getConnection();
            m_resultSet.close();
            stmt.close();
            connection.close();
        } catch (SQLException e) {
            //TODO: do not throw any exception but log a warning!!!
            throw new RuntimeException(e);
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
