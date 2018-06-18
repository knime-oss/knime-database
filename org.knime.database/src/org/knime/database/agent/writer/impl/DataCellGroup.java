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

import java.util.Arrays;

import org.knime.core.data.DataCell;

/**
 * The container object for data cells.
 *
 * @author Mor Kalla
 */
public class DataCellGroup {

    private DataCell[] m_dataCells;

    /**
     * Constructs a {@link DataCellGroup} object.
     *
     * @param dataCells the {@link DataCell}s
     *
     */
    public DataCellGroup(final DataCell[] dataCells) {
        m_dataCells = dataCells;
    }

    @Override
    public boolean equals(final Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null) {
            return false;
        }
        if (getClass() != obj.getClass()) {
            return false;
        }
        final DataCellGroup other = (DataCellGroup)obj;
        if (!Arrays.equals(m_dataCells, other.m_dataCells)) {
            return false;
        }
        return true;
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(m_dataCells);
    }

}
