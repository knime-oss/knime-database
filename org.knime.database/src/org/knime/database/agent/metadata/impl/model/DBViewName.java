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

import org.knime.database.agent.metadata.model.DBView;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
public class DBViewName extends DefaultDBColumnContainer implements DBView {

    /**
     * Constructor for class DBViewName.
     * 
     * @param viewName
     */
    public DBViewName(final String viewName) {
        super(viewName);
    }

    /**
     * Constructor for class DBTableName.
     *
     * @param viewName
     * @param schemaName
     */
    public DBViewName(final String viewName, final String schemaName) {
        super(viewName, schemaName);
    }

}
