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

package org.knime.database.agent;

import org.knime.database.api.agent.KNIMEDBProperties;
import org.knime.database.api.agent.connection.JdbcProperties;
import org.knime.database.api.agent.driver.DBDriverLocator;

/**
 * Base class for Database Driver Locators
 *
 * @author Viktor Buria, KNIME
 */
public abstract class AbstractDriverLocator implements DBDriverLocator {

    private final KNIMEDBProperties m_knimedbProperties;

    private final JdbcProperties m_jdbcProperties;

    /**
     * Constructor
     *
     * @param knimedbProperties
     * @param jdbcProperties
     */
    public AbstractDriverLocator(final KNIMEDBProperties knimedbProperties, final JdbcProperties jdbcProperties) {
        m_knimedbProperties = knimedbProperties;
        m_jdbcProperties = jdbcProperties;
    }

    @Override
    public KNIMEDBProperties getKNIMEDBProperties() {
        return m_knimedbProperties;
    }

    @Override
    public JdbcProperties getJdbcProperties() {
        return m_jdbcProperties;
    }

}
