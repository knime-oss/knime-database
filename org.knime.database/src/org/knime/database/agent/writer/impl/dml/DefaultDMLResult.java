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

import java.util.ArrayList;
import java.util.List;

import org.knime.database.agent.writer.dml.DMLResult;

/**
 * The default implementation of {@link DMLResult}.
 *
 * @author Mor Kalla
 */
public class DefaultDMLResult implements DMLResult {

    private List<String> m_warning;

    /**
     * Constructs a {@link DefaultDMLResult} object.
     *
     */
    public DefaultDMLResult() {
        m_warning = new ArrayList<>();
    }

    /**
     * Adds a warning to the result.
     *
     * @param warning the warning to add
     */
    public void addWarning(final String warning) {
        m_warning.add(warning);
    }

    @Override
    public String[] getWarnings() {
        return m_warning.stream().toArray(String[]::new);
    }

    @Override
    public boolean hasWarnings() {
        return m_warning.size() != 0;
    }

}
