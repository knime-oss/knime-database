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

package org.knime.database.drivers.mssqlserver.session;

import org.knime.core.util.Version;
import org.knime.database.api.DBSessionProvider;
import org.knime.database.api.DBSessionProviderFactory;
import org.knime.database.api.DBSessionParameters;
import org.knime.database.api.DBStatementGenerator;
import org.knime.database.api.DBStatementManipulator;
import org.knime.database.api.DBType;
import org.knime.database.api.PivotStatementGenerator;
import org.knime.database.api.impl.pivot.DefaultPivotStatementGenerator;
import org.knime.database.common.session.DefaultDBSessionProvider;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
public class MSSQLServerSessionProviderFactory implements DBSessionProviderFactory {

	/**
	 * {@inheritDoc}
	 */
	@Override
	public DBType getDBType() {
		return DBType.MS_SQL_SERVER;
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public Version getSupportedDBVersion() {
		return new Version(1, 3, 0);
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public DBSessionProvider createSessionProvider(final DBSessionParameters sessionParameters) {
		final DefaultDBSessionProvider.Builder builder = DefaultDBSessionProvider.builder(getDBType(),
				getSupportedDBVersion(), sessionParameters);

		final DBStatementManipulator statementManipulator = new MSSQLServerStatementManipulator(sessionParameters.getKnimedbProperties());
		final PivotStatementGenerator pivotStatementGenerator = new DefaultPivotStatementGenerator();
		final DBStatementGenerator statementGenerator = new MSSQLServerStatementGenerator(statementManipulator,
				pivotStatementGenerator);

		return builder.withDbStatementManipulator(statementManipulator).withDbStatementGenerator(statementGenerator)
				.build();
	}

}
