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

package org.knime.database.common.session;

import org.knime.core.util.Version;
import org.knime.database.api.DBMetaDataReader;
import org.knime.database.api.DBReader;
import org.knime.database.api.DBSessionProvider;
import org.knime.database.api.DBSessionProviderParameters;
import org.knime.database.api.DBStatementGenerator;
import org.knime.database.api.DBStatementManipulator;
import org.knime.database.api.DBType;
import org.knime.database.api.DBWriter;
import org.knime.database.api.KNIMEDBProperties;
import org.knime.database.api.SQLDialect;
import org.knime.database.api.TransactionHandler;
import org.knime.database.api.impl.DefaultDBMetaDataReader;
import org.knime.database.api.impl.DefaultDBReader;
import org.knime.database.api.impl.DefaultDBStatementGenerator;
import org.knime.database.api.impl.DefaultDBStatementManipulator;
import org.knime.database.api.impl.writer.DMLMethodCreator;
import org.knime.database.api.impl.writer.DefaultDBWriter;
import org.knime.database.api.impl.writer.DefaultDMLMethodCreator;
import org.knime.database.connection.ConnectionProvider;
import org.knime.database.dialect.DefaultDialect;
import org.knime.database.structure.DBStructureManipulator;
import org.knime.database.structure.DefaultDBStructureManipulator;
import org.knime.database.types.registry.DBTypeConverterRegistry;
import org.knime.database.types.registry.DefaultDBTypeConverterRegistry;

/**
 *
 * @author Tobias Koetter, KNIME.com
 */
public class DefaultDBSessionProvider implements DBSessionProvider {

    private final DBType m_dbType;

    private final Version m_supportedDBVersion;

    private final DBMetaDataReader m_dbMetaDataReader;

    private final DBReader m_dbReader;

    private final DBStructureManipulator m_dbStructureManipulator;

    private final DBWriter m_dbWriter;

    private final DBStatementManipulator m_dbStatementManipulator;

    private final DBStatementGenerator m_dbStatementGenerator;

    private final DBTypeConverterRegistry m_typeConverterRegistry;

    protected DefaultDBSessionProvider(final DBType dbType, final Version supportedDBVersion,
        final DBMetaDataReader dbMetaDataReader, final DBReader dbReader,
        final DBStructureManipulator dbStructureManipulator, final DBWriter dbWriter,
        final DBStatementManipulator dbStatementManipulator, final DBStatementGenerator dbStatementGenerator,
        final DBTypeConverterRegistry typeConverterRegistry) {
        m_dbType = dbType;
        m_supportedDBVersion = supportedDBVersion;
        m_dbMetaDataReader = dbMetaDataReader;
        m_dbReader = dbReader;
        m_dbStructureManipulator = dbStructureManipulator;
        m_dbWriter = dbWriter;
        m_dbStatementManipulator = dbStatementManipulator;
        m_dbStatementGenerator = dbStatementGenerator;
        m_typeConverterRegistry = typeConverterRegistry;
    }

    @Override
    public DBType getDBType() {
        return m_dbType;
    }

    @Override
    public Version getSupportedDBVersion() {
        return m_supportedDBVersion;
    }

    @Override
    public DBMetaDataReader getDBMetaDataReader() {
        return m_dbMetaDataReader;
    }

    @Override
    public DBReader getDBReader() {
        return m_dbReader;
    }

    @Override
    public DBStructureManipulator getDBStructureManipulator() {
        return m_dbStructureManipulator;
    }

    @Override
    public DBWriter getDBWriter() {
        return m_dbWriter;
    }

    @Override
    public DBStatementManipulator getDBStatmentManipulator() {
        return m_dbStatementManipulator;
    }

    @Override
    public DBStatementGenerator getDBStatmentGenerator() {
        return m_dbStatementGenerator;
    }

    @Override
    public DBTypeConverterRegistry getTypeConverterRegistry() {
        return m_typeConverterRegistry;
    }

    public static DefaultDBSessionProvider create(final DBType dbType, final Version supportedDBVersion,
        final DBSessionProviderParameters sessionParameters) {
        final ConnectionProvider connectionProvider = sessionParameters.getConnectionProvider();
        final KNIMEDBProperties knimedbProperties = sessionParameters.getKnimedbProperties();
        final TransactionHandler transactionHandler = sessionParameters.getTransactionHandler();


        final DBReader dbReader = new DefaultDBReader(connectionProvider, knimedbProperties);

        final SQLDialect sqlDialect = new DefaultDialect();

        final DBStatementManipulator dbStatementManipulator = new DefaultDBStatementManipulator();

        final DBStatementGenerator dbStatementGenerator =
            new DefaultDBStatementGenerator(sqlDialect, dbStatementManipulator);

        final DBStructureManipulator dbStructureManipulator = new DefaultDBStructureManipulator(connectionProvider,
            knimedbProperties, transactionHandler, sqlDialect, dbStatementGenerator.getDBTableStatmentCreator(),
            dbStatementManipulator);

        final DMLMethodCreator dmlMethodCreator = new DefaultDMLMethodCreator(dbStatementManipulator);

        final DBTypeConverterRegistry typeConverterRegistry = new DefaultDBTypeConverterRegistry();
        final DBMetaDataReader dbMetaDataReader = new DefaultDBMetaDataReader(connectionProvider,
            dbStatementManipulator, knimedbProperties, typeConverterRegistry);
        final DBWriter dbWriter =
            new DefaultDBWriter(connectionProvider, knimedbProperties, typeConverterRegistry, dmlMethodCreator);

        return new DefaultDBSessionProvider(dbType, supportedDBVersion, dbMetaDataReader, dbReader,
            dbStructureManipulator, dbWriter, dbStatementManipulator, dbStatementGenerator, typeConverterRegistry);
    }

}
