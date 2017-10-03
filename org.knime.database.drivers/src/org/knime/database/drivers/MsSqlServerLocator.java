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

package org.knime.database.drivers;

import java.net.URL;

import org.knime.database.api.DBType;

/*
 * Class providing information about the MS SQL driver for fetching the driver over extension point
 */
public class MsSqlServerLocator implements DBDriverLocator {

	@Override
	public String getDriverName() {
		return "Embedded MS SQL Server driver";
	}

	@Override
	public String[] getDriverFiles() {
		return new String[] { "lib/jtds-1.3.1.jar" };
	}

	@Override
	public String getDriverClassName() {
		return "net.sourceforge.jtds.jdbc.Driver";
	}

	@Override
	public DBType getDBType() {
		return DBType.MS_SQL_SERVER;
	}
}
