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

import java.sql.JDBCType;

import org.knime.database.agent.ddl.DBCreateTableTypeMapping;
import org.knime.database.agent.ddl.DefaultDBCreateTableTypeMapping;

/**
 * MSSQL implementation of the {@link DBCreateTableTypeMapping} interface.
 *
 * @author Mor Kalla
 */
public class MSSQLDBCreateTableTypeMapping extends DefaultDBCreateTableTypeMapping {

    /**
     * Constructs a {@link MSSQLDBCreateTableTypeMapping}.
     */
    public MSSQLDBCreateTableTypeMapping() {
        addType(JDBCType.BOOLEAN, "bit");
        addType(JDBCType.DOUBLE, "double precision");
        addType(JDBCType.TIMESTAMP, "datetime");
    }

}
