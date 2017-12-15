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
import org.knime.database.api.DBMetadataProvider;
import org.knime.database.api.DBSessionParameters;
import org.knime.database.api.DBSessionProvider;
import org.knime.database.api.DBSessionProviderFactory;
import org.knime.database.api.DBStatementGenerator;
import org.knime.database.api.DBStatementManipulator;
import org.knime.database.api.DBType;
import org.knime.database.api.PivotStatementGenerator;
import org.knime.database.api.impl.DefaultDBMetaDataReader;
import org.knime.database.api.impl.DefaultDBMetadataProvider;
import org.knime.database.api.impl.pivot.DefaultPivotStatementGenerator;
import org.knime.database.common.session.DefaultDBSessionProvider;
import org.knime.database.types.registry.DBTypeConverterRegistry;
import org.knime.database.types.registry.DefaultDBTypeConverterRegistry;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
public class OracleDBSessionProviderFactory implements DBSessionProviderFactory {

	/**
	 * {@inheritDoc}
	 */
	@Override
	public DBType getDBType() {
		return DBType.ORACLE;
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public Version getSupportedDBVersion() {
		return new Version(12, 1, 0);
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public DBSessionProvider createSessionProvider(final DBSessionParameters sessionParameters) {
		final DefaultDBSessionProvider.Builder builder = DefaultDBSessionProvider.builder(getDBType(),
				getSupportedDBVersion(), sessionParameters);

		final DBStatementManipulator statementManipulator = new OracleStatementManipulator(sessionParameters.getKnimedbProperties());
		final PivotStatementGenerator pivotStatementGenerator = new DefaultPivotStatementGenerator();
		final DBStatementGenerator statementGenerator = new OracleStatementGenerator(statementManipulator,
				pivotStatementGenerator);
		final DBTypeConverterRegistry typeConverterRegistry = new DefaultDBTypeConverterRegistry();
		final DBMetaDataReader dbMetaDataReader = new DefaultDBMetaDataReader(sessionParameters.getConnectionProvider(),
				statementManipulator, typeConverterRegistry);
		final DBMetadataProvider dbMetadataProvider = new DefaultDBMetadataProvider(
				executionMonitor -> new OracleDBMetadata(dbMetaDataReader, executionMonitor));

		return builder.withDbStatementManipulator(statementManipulator).withDbStatementGenerator(statementGenerator)
				.withTypeConverterRegistry(typeConverterRegistry).withDbMetaDataReader(dbMetaDataReader)
				.withDbMetadataProvider(dbMetadataProvider).build();
	}

}
