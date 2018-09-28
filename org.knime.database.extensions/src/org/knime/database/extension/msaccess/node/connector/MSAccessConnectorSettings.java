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
package org.knime.database.extension.msaccess.node.connector;

import org.knime.database.DBType;
import org.knime.database.dialect.DBSQLDialectFactory;
import org.knime.database.dialect.DBSQLDialectRegistry;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.extension.msaccess.MSAccess;
import org.knime.database.node.connector.DBLocationType;
import org.knime.database.node.connector.file.FileDBConnectorHelper;
import org.knime.database.node.connector.file.FileDBConnectorSettings;

/**
 * Settings model for the <em>MS Access connector node</em>.
 *
 * @author Gal Rubinstein
 */
public class MSAccessConnectorSettings extends FileDBConnectorSettings {

    private static final DBType DB_TYPE = MSAccess.DB_TYPE;

    private static final DBSQLDialectFactory DEFAULT_DIALECT_FACTORY =
        DBSQLDialectRegistry.getInstance().getDefaultFactoryFor(DB_TYPE);

    private static final String DEFAULT_PATH = "";

    private static final String URL_PREFIX = "jdbc:ucanaccess://";

    /**
     * Creates a {@link MSAccessConnectorSettings} object.
     * 
     * @param dbPath the path to the database file to read from otherwise {@code null}
     */
    public MSAccessConnectorSettings(final String dbPath) {
        super("msaccess-connection");

        setDBType(DB_TYPE.getId());

        setDialect(DEFAULT_DIALECT_FACTORY.getId());

        setLocation(DBLocationType.FILE);

        final DBDriverWrapper defaultDriver = DBDriverRegistry.getInstance().getLatestDriver(DB_TYPE);
        setDriver(defaultDriver == null ? null : defaultDriver.getDriverDefinition().getId());

        if (dbPath == null || dbPath.length() == 0) {
            setPath(DEFAULT_PATH);
        } else {
            setPath(dbPath);
        }

        setDBUrl(createJdbcUrl());
    }

    @Override
    protected String createJdbcUrl() {
        return URL_PREFIX + FileDBConnectorHelper.computeDatabasePath(getPath(), null);
    }

}
