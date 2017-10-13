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

    private final String m_tableName;

    private final String m_schemaName;

    /**
     * Constructor for class DefaultDBSchemaObject.
     *
     * @param tableName
     */
    public DefaultDBSchemaObject(final String tableName) {
        this(tableName, null);
    }

    /**
     * Constructor for class DefaultDBSchemaObject.
     *
     * @param tableName
     * @param schemaName
     */
    public DefaultDBSchemaObject(final String tableName, final String schemaName) {
        m_tableName = tableName;
        m_schemaName = schemaName;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getName() {
        return m_tableName;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getSchemaName() {
        return m_schemaName;
    }

}
