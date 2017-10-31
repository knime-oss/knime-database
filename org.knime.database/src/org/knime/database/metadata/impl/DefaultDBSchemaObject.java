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

package org.knime.database.metadata.impl;

import java.util.Collection;

import org.knime.database.api.DBSchemaObject;
import org.knime.database.api.DBTableObject;
import org.knime.database.api.DBViewObject;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
public class DefaultDBSchemaObject implements DBSchemaObject {

    private final String m_name;
    private final Collection<DBTableObject> m_tables;
    private final Collection<DBViewObject> m_views;

    /**Constructor for class DefaultDBSchemaObject.
     * @param name
     * @param tables
     * @param views
     */
    public DefaultDBSchemaObject(final String name, final Collection<DBTableObject> tables,
        final Collection<DBViewObject> views) {
        m_name = name;
        m_tables = tables;
        m_views = views;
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
    public Collection<DBTableObject> getTables() {
        return m_tables;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Collection<DBViewObject> getViews() {
        return m_views;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String toString() {
        return m_name;
    }



}
