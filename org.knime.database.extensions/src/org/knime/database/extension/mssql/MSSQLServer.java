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

package org.knime.database.extension.mssql;

import org.knime.database.DBType;
import org.knime.database.DBTypeRegistry;

/**
 * Database-specific convenience constants and methods.
 * 
 * @author Noemi Balassa
 */
public final class MSSQLServer {
    /**
     * The {@link DBType} object corresponding to the database.
     */
    public static final DBType DB_TYPE = DBTypeRegistry.getInstance().getRegisteredDBType("mssqlserver").get();

    private MSSQLServer() {
        throw new UnsupportedOperationException();
    }
}
