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

package org.knime.database.agent.writer.impl;

import java.util.Iterator;
import java.util.List;

import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.streamable.RowInput;

/**
 * Default implementation of {@link RowInput}.
 *
 * @author Mor Kalla
 */
public class DefaultRowInput extends RowInput {

    private DataTableSpec m_dataTableSpec;

    private List<DataRow> m_dataRowList;

    private Iterator<DataRow> m_iterator;

    /**
     * Constructs a {@link DefaultRowInput} object.
     *
     * @param dataTableSpec {@link DataTableSpec} object
     * @param dataRowList the list of {@link DataRow}
     */
    public DefaultRowInput(final DataTableSpec dataTableSpec, final List<DataRow> dataRowList) {
        m_dataTableSpec = dataTableSpec;
        m_dataRowList = dataRowList;
    }

    @Override
    public DataTableSpec getDataTableSpec() {
        return m_dataTableSpec;
    }

    @Override
    public DataRow poll() throws InterruptedException {
        if (m_iterator == null) {
            m_iterator = m_dataRowList.iterator();
        }

        if (m_iterator.hasNext()) {
            return m_iterator.next();
        }
        return null;
    }

    @Override
    public void close() {
        //TODO implement me
    }

}
