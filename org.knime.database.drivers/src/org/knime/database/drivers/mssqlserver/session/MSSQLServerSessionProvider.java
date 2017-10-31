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
import org.knime.database.api.DBMetaDataReader;
import org.knime.database.api.DBMetadataProvider;
import org.knime.database.api.DBReader;
import org.knime.database.api.DBSessionProviderParameters;
import org.knime.database.api.DBStatementGenerator;
import org.knime.database.api.DBStatementManipulator;
import org.knime.database.api.DBType;
import org.knime.database.api.DBWriter;
import org.knime.database.api.KNIMEDBProperties;
import org.knime.database.api.TransactionHandler;
import org.knime.database.api.impl.DefaultDBMetaDataReader;
import org.knime.database.api.impl.DefaultDBMetadataProvider;
import org.knime.database.api.impl.DefaultDBReader;
import org.knime.database.api.impl.writer.DefaultDBWriter;
import org.knime.database.common.session.DefaultDBSessionProvider;
import org.knime.database.connection.ConnectionProvider;
import org.knime.database.metadata.impl.DefaultDBMetadata;
import org.knime.database.structure.DBStructureManipulator;
import org.knime.database.structure.DefaultDBStructureManipulator;
import org.knime.database.types.registry.DBTypeConverterRegistry;
import org.knime.database.types.registry.DefaultDBTypeConverterRegistry;

/**
 *
 * @author Tobias Koetter, KNIME.com
 */
public class MSSQLServerSessionProvider extends DefaultDBSessionProvider {

	private MSSQLServerSessionProvider(final DBType dbType, final Version supportedDBVersion,
			final DBMetaDataReader dbMetaDataReader, final DBMetadataProvider dbMetadataProvider, final DBReader dbReader,
			final DBStructureManipulator dbStructureManipulator, final DBWriter dbWriter,
			final DBStatementManipulator dbStatementManipulator, final DBStatementGenerator dbStatementGenerator,
			final DBTypeConverterRegistry typeConverterRegistry) {
		super(dbType, supportedDBVersion, dbMetaDataReader, dbMetadataProvider, dbReader, dbStructureManipulator, dbWriter,
				dbStatementManipulator, dbStatementGenerator, typeConverterRegistry);
	}

	public static MSSQLServerSessionProvider create(final DBType dbType, final Version supportedDBVersion,
			final DBSessionProviderParameters sessionParameters) {
		final ConnectionProvider connectionProvider = sessionParameters.getConnectionProvider();
		final KNIMEDBProperties knimedbProperties = sessionParameters.getKnimedbProperties();
		final TransactionHandler transactionHandler = sessionParameters.getTransactionHandler();

		final DBReader dbReader = new DefaultDBReader(connectionProvider, knimedbProperties);

		final DBStatementManipulator statementManipulator = new MSSQLServerStatementManipulator();

		final DBStatementGenerator statementGenerator = new MSSQLServerStatementGenerator(statementManipulator);

		final DBStructureManipulator structureManipulator = new DefaultDBStructureManipulator(connectionProvider,
				knimedbProperties, transactionHandler, statementManipulator, statementGenerator);

		final DBTypeConverterRegistry typeConverterRegistry = new DefaultDBTypeConverterRegistry();
		final DBMetaDataReader dbMetaDataReader = new DefaultDBMetaDataReader(connectionProvider,
				statementManipulator, knimedbProperties, typeConverterRegistry);

		final DBMetadataProvider dbMetaDataProvider = new DefaultDBMetadataProvider(
				executionMonitor -> new DefaultDBMetadata(dbMetaDataReader, executionMonitor));

		final DBWriter dbWriter = new DefaultDBWriter(connectionProvider, knimedbProperties, typeConverterRegistry,
				statementGenerator);

		return new MSSQLServerSessionProvider(dbType, supportedDBVersion, dbMetaDataReader, dbMetaDataProvider, dbReader,
				structureManipulator, dbWriter, statementManipulator, statementGenerator, typeConverterRegistry);
	}

}
