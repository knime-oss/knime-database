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

package org.knime.database.extension.oracle.agent.ddl;

import java.sql.JDBCType;

import org.knime.database.agent.ddl.DBCreateTableTypeMapping;
import org.knime.database.agent.ddl.DefaultDBCreateTableTypeMapping;

/**
 * Oracle implementation of the {@link DBCreateTableTypeMapping} interface.
 *
 * @author Mor Kalla
 */
public class OracleDBCreateTableTypeMapping extends DefaultDBCreateTableTypeMapping {

    /**
     * Constructs a {@link OracleDBCreateTableTypeMapping}.
     */
    public OracleDBCreateTableTypeMapping() {
        addType(JDBCType.BOOLEAN, "number(1)");
        addType(JDBCType.DOUBLE, "double precision");
        addType(JDBCType.TIME, "timestamp");
        addType(JDBCType.NUMERIC, "number(18)");
    }

}
