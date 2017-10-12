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

import org.knime.database.metadata.model.DBSchemaObject;

/**
 *
 * @author Mor_Kalla
 */
public class DefaultDBSchemaObject implements DBSchemaObject {

    private final String m_name;
    private final String m_schema;

    /**
     * @param name
     * @param schema
     */
    public DefaultDBSchemaObject(final String name, final String schema) {
        super();
        m_name = name;
        m_schema = schema;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getName() {
        return m_name;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getSchemaName() {
        return m_schema;
    }


}
