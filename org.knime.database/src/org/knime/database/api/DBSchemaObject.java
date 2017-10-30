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

package org.knime.database.api;

import java.util.Collection;

import org.knime.database.metadata.model.DBObject;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
public interface DBSchemaObject extends DBObject {

    public Collection<DBTableObject> getTables();

    public Collection<DBViewObject> getViews();


}
