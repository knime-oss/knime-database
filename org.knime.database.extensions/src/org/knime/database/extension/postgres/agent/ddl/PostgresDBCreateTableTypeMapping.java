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

package org.knime.database.extension.postgres.agent.ddl;

import java.sql.JDBCType;

import org.knime.database.agent.ddl.DBCreateTableTypeMapping;
import org.knime.database.agent.ddl.DefaultDBCreateTableTypeMapping;

/**
 * PostgreSQL implementation of the {@link DBCreateTableTypeMapping} interface.
 *
 * @author Mor Kalla
 */
public class PostgresDBCreateTableTypeMapping extends DefaultDBCreateTableTypeMapping {

    /**
     * Constructs a {@link PostgresDBCreateTableTypeMapping}.
     */
    public PostgresDBCreateTableTypeMapping() {
        addType(JDBCType.DOUBLE, "double precision");
    }

}
