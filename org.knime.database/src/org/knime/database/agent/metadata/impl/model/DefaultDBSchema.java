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

package org.knime.database.agent.metadata.impl.model;

import java.util.Collection;

import org.knime.database.agent.metadata.model.DBColumnContainer;
import org.knime.database.agent.metadata.model.DBSchema;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
public class DefaultDBSchema implements DBSchema {

    private final String m_name;

    private final Collection<DBColumnContainer> m_columnContainers;

    /**
     * Constructor for class DefaultDBSchema.
     * 
     * @param name
     * @param columnContainers
     */
    public DefaultDBSchema(final String name, final Collection<DBColumnContainer> columnContainers) {
        super();
        m_name = name;
        m_columnContainers = columnContainers;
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
    public Iterable<DBColumnContainer> getColumnContainers() {
        return m_columnContainers;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String toString() {
        return getName();
    }

}
