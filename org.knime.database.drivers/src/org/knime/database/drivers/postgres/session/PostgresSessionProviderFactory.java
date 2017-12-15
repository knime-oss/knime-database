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

package org.knime.database.drivers.postgres.session;

import org.knime.core.util.Version;
import org.knime.database.api.DBSessionProvider;
import org.knime.database.api.DBSessionProviderFactory;
import org.knime.database.api.DBSessionParameters;
import org.knime.database.api.DBStatementGenerator;
import org.knime.database.api.DBStatementManipulator;
import org.knime.database.api.DBType;
import org.knime.database.api.DBWriter;
import org.knime.database.api.PivotStatementGenerator;
import org.knime.database.api.impl.DefaultDBStatementGenerator;
import org.knime.database.api.impl.DefaultDBStatementManipulator;
import org.knime.database.api.impl.pivot.CasePivotStatementGenerator;
import org.knime.database.api.impl.writer.DefaultDBWriter;
import org.knime.database.api.impl.writer.PostgresDatabaseWriterExecutor;
import org.knime.database.common.session.DefaultDBSessionProvider;
import org.knime.database.types.registry.DBTypeConverterRegistry;
import org.knime.database.types.registry.DefaultDBTypeConverterRegistry;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
public class PostgresSessionProviderFactory implements DBSessionProviderFactory {

	/**
	 * {@inheritDoc}
	 */
	@Override
	public DBType getDBType() {
		return DBType.POSTGRES;
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public Version getSupportedDBVersion() {
		return new Version(9, 4, 0);
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public DBSessionProvider createSessionProvider(final DBSessionParameters sessionParameters) {
		final DefaultDBSessionProvider.Builder builder = DefaultDBSessionProvider.builder(getDBType(),
				getSupportedDBVersion(), sessionParameters);

		final DBTypeConverterRegistry typeConverterRegistry = new DefaultDBTypeConverterRegistry();
		final DBStatementManipulator statementManipulator = new DefaultDBStatementManipulator(sessionParameters.getKnimedbProperties());
		final PivotStatementGenerator pivotStatementGenerator = new CasePivotStatementGenerator();
		final DBStatementGenerator statementGenerator = new DefaultDBStatementGenerator(statementManipulator,
				pivotStatementGenerator);
		final PostgresDatabaseWriterExecutor postgresWriterExecutor = new PostgresDatabaseWriterExecutor();
		final DBWriter dbWriter = new DefaultDBWriter(sessionParameters.getConnectionProvider(),
				sessionParameters.getKnimedbProperties(), typeConverterRegistry, statementGenerator,
				postgresWriterExecutor);

		return builder.withTypeConverterRegistry(typeConverterRegistry).withDbStatementManipulator(statementManipulator)
				.withDbStatementGenerator(statementGenerator).withDbWriter(dbWriter).build();
	}

}
