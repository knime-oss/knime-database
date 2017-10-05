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
package org.knime.database.api.impl;

import org.knime.core.data.DataRow;
import org.knime.database.api.DMLStatus;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
public class DefaultDMLStatus implements DMLStatus {

    private DataRow m_row;
    private long m_noOfRowsAffected;

    /**
     * @param row
     * @param noOfRowsAffected
     */
    public DefaultDMLStatus(final DataRow row, final long noOfRowsAffected) {
        super();
        m_row = row;
        m_noOfRowsAffected = noOfRowsAffected;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public long getNoOfRowsAffected() {
        return m_noOfRowsAffected;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DataRow getRow() {
        return m_row;
    }

}
