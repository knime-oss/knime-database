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

import org.knime.database.agent.writer.dml.DMLWarning;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
public class DefaultDMLWarning implements DMLWarning {

    private String m_warning;

    private SQLException m_cause;

    /**
     * Constructor for class DefaultDMLWarning.
     * 
     * @param warning
     * @param cause
     */
    public DefaultDMLWarning(final String warning, final SQLException cause) {
        super();
        m_warning = warning;
        m_cause = cause;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getWarning() {
        return m_warning;
    }

    /**
     * @return the cause
     */
    @Override
    public SQLException getCause() {
        return m_cause;
    }

}
