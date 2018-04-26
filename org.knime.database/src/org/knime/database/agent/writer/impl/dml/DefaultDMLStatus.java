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
package org.knime.database.agent.writer.impl.dml;

import java.sql.SQLException;

import org.knime.core.data.DataRow;
import org.knime.database.agent.writer.dml.DMLStatus;

/**
 * Default implementation of {@code DMLStatus} interface to provide result of a database  manipulation operation.
 *
 * @author Mor Kalla
 */
public class DefaultDMLStatus implements DMLStatus {

    private final DataRow m_row;

    private final int m_noOfRowsAffected;

    private final SQLException m_warning;

    /**
     * Constructs the instance of {@code DefaultDMLStatus}.
     *
     * @param row the {@link DataRow}
     * @param noOfRowsAffected the number of affected rows by a database manipulation operation.
     */
    public DefaultDMLStatus(final DataRow row, final int noOfRowsAffected) {
        this(row, noOfRowsAffected, null);
    }

    /**
     * Constructs the instance of {@code DefaultDMLStatus} with an thrown {@code SQLException}.
     *
     * @param row the {@link DataRow}
     * @param noOfRowsAffected the number of affected rows by a database manipulation operation.
     * @param warning the instance of thrown {@link SQLException}
     */
    public DefaultDMLStatus(final DataRow row, final int noOfRowsAffected, final SQLException warning) {
        m_row = row;
        m_noOfRowsAffected = noOfRowsAffected;
        m_warning = warning;
    }

    @Override
    public int getNoOfRowsAffected() {
        return m_noOfRowsAffected;
    }

    @Override
    public DataRow getRow() {
        return m_row;
    }

    @Override
    public SQLException getWarning() {
        return m_warning;
    }

    @Override
    public boolean hasWarning() {
        return m_warning != null;
    }

}
