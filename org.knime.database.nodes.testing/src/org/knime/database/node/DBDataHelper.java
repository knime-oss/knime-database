/* ------------------------------------------------------------------
 * are protected by copyright law. All rights reserved.
 * This source code, its documentation and all appendant files
 *
 * Copyright by KNIME AG, Zurich, Switzerland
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

package org.knime.database.node;

import java.sql.JDBCType;

import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.database.api.DBDataObject;
import org.knime.database.api.DBTableSpec;
import org.knime.database.api.SQLQuery;
import org.knime.database.api.impl.DefaultDBColumn;
import org.knime.database.api.impl.DefaultDBTableSpec;
import org.knime.database.metadata.model.DBColumn;

public class DBDataHelper {

	public static DBDataObject createDBDataObject(final String sql, final String[] names, final DataType[] knimeTypes,
			final JDBCType[] jdbcTypes) {

		final SQLQuery query = new SQLQuery(sql);
		final DataTableSpec knimeSpec = new DataTableSpec(names, knimeTypes);

		final DBColumn[] columns = new DBColumn[names.length];
		for (int i = 0; i < names.length; i++) {
			columns[i] = new DefaultDBColumn(names[i], jdbcTypes[i], jdbcTypes[i].toString());
		}
		final DBTableSpec dbSpec = new DefaultDBTableSpec(columns);

		return new DBDataObject(query, knimeSpec, dbSpec);
	}

}
