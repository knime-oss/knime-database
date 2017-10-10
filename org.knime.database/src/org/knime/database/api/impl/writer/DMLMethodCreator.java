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

package org.knime.database.api.impl.writer;

import org.knime.database.metadata.model.DBSchemaObject;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
public interface DMLMethodCreator {

    /**
     * @param table
     * @param columnNames
     * @return the insert statement
     */
    public String createInsertStatement(final DBSchemaObject table, final String[] columnNames);

    /**
     * @param whereColumns
     * @param setColumns
     * @param table
     * @return update statement
     */
    public String createUpdateStatement(final DBSchemaObject table, final String[] setColumns, final String[] whereColumns);

    /**
     * @param table
     * @param whereColumns
     * @return the delete statement
     */
    public String createDeleteStatement(final DBSchemaObject table, final String[] whereColumns);

}
