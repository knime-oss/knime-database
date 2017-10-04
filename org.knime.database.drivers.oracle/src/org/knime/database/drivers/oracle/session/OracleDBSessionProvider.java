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

package org.knime.database.drivers.oracle.session;

import org.knime.core.util.Version;
import org.knime.database.api.DBMetaDataReader;
import org.knime.database.api.DBReader;
import org.knime.database.api.DBSessionProvider;
import org.knime.database.api.DBStatementGenerator;
import org.knime.database.api.DBStatementManipulator;
import org.knime.database.api.DBType;
import org.knime.database.api.DBWriter;
import org.knime.database.structure.DBStructureManipulator;
import org.knime.database.types.registry.DBTypeConverterRegistry;

/**
 *
 * @author Tobias Koetter, KNIME.com
 */
public class OracleDBSessionProvider implements DBSessionProvider {

	/**Oracle {@link DBType}.*/
	public static final DBType TYPE = new DBType("Oracle");


	@Override
	public DBType getDBType() {
		return TYPE;
	}

	@Override
	public DBMetaDataReader getDBMetaDataReader() {
		// TK_TODO Auto-generated method stub
		return null;
	}

	@Override
	public DBReader getDBReader() {
		// TK_TODO Auto-generated method stub
		return null;
	}

	@Override
	public DBStructureManipulator getDBStructureManipulator() {
		// TK_TODO Auto-generated method stub
		return null;
	}

	@Override
	public DBWriter getDBWriter() {
		// TK_TODO Auto-generated method stub
		return null;
	}

	@Override
	public DBStatementManipulator getDBStatmentManipulator() {
		// TK_TODO Auto-generated method stub
		return null;
	}

	@Override
	public DBStatementGenerator getDBStatmentGenerator() {
		// TK_TODO Auto-generated method stub
		return null;
	}

	@Override
	public DBTypeConverterRegistry getTypeConverterRegistry() {
		// TK_TODO Auto-generated method stub
		return null;
	}

	@Override
	public Version getSupportedDBVersion() {
		// TK_TODO Auto-generated method stub
		return new Version(12, 0, 0);
	}

}
