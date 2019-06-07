/*
 * ------------------------------------------------------------------------
 *  Copyright by KNIME AG, Zurich, Switzerland
 *  Website: http://www.knime.com; Email: contact@knime.com
 *
 *  This program is free software; you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License, Version 3, as
 *  published by the Free Software Foundation.
 *
 *  This program is distributed in the hope that it will be useful, but
 *  WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with this program; if not, see <http://www.gnu.org/licenses>.
 *
 *  Additional permission under GNU GPL version 3 section 7:
 *
 *  KNIME interoperates with ECLIPSE solely via ECLIPSE's plug-in APIs.
 *  Hence, KNIME and ECLIPSE are both independent programs and are not
 *  derived from each other. Should, however, the interpretation of the
 *  GNU GPL Version 3 ("License") under any applicable laws result in
 *  KNIME and ECLIPSE being a combined program, KNIME AG herewith grants
 *  you the additional permission to use and propagate KNIME together with
 *  ECLIPSE with only the license terms in place for ECLIPSE applying to
 *  ECLIPSE and the GNU GPL Version 3 applying for KNIME, provided the
 *  license terms of ECLIPSE themselves allow for the respective use and
 *  propagation of ECLIPSE together with KNIME.
 *
 *  Additional permission relating to nodes for KNIME that extend the Node
 *  Extension (and in particular that are based on subclasses of NodeModel,
 *  NodeDialog, and NodeView) and that only interoperate with KNIME through
 *  standard APIs ("Nodes"):
 *  Nodes are deemed to be separate and independent programs and to not be
 *  covered works.  Notwithstanding anything to the contrary in the
 *  License, the License does not apply to Nodes, you are not required to
 *  license Nodes under the License, and you are granted a license to
 *  prepare and propagate Nodes, in each case even if such Nodes are
 *  propagated with or for interoperation with KNIME.  The owner of a Node
 *  may freely choose the license terms applicable to such Node, including
 *  when such Node is propagated with or for interoperation with KNIME.
 * ------------------------------------------------------------------------
 */

package org.knime.database.extension.sqlite.node.connector;

import org.knime.core.node.InvalidSettingsException;
import org.knime.database.DBType;
import org.knime.database.dialect.DBSQLDialectFactory;
import org.knime.database.dialect.DBSQLDialectRegistry;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.extension.sqlite.SQLite;
import org.knime.database.node.connector.DBLocationType;
import org.knime.database.node.connector.file.FileDBConnectorHelper;
import org.knime.database.node.connector.file.FileDBConnectorSettings;

/**
 * Settings model for the <em>SQLite connector node</em>.
 *
 * @author Viktor Buria
 */
public class SQLiteDBConnectorSettings extends FileDBConnectorSettings {

    private static final DBType DB_TYPE = SQLite.DB_TYPE;

    private static final DBSQLDialectFactory DEFAULT_DIALECT_FACTORY =
        DBSQLDialectRegistry.getInstance().getDefaultFactoryFor(DB_TYPE);

    private static final String DEFAULT_PATH = "";

    private static final String DEFAULT_IN_MEMORY_DATABASE_NAME = "temporary";

    private static final String URL_PREFIX = "jdbc:sqlite:";

    /**
     * Creates a {@link SQLiteDBConnectorSettings} object.
     *
     * @param dbPath the path to the database file to read from otherwise {@code null}
     */
    public SQLiteDBConnectorSettings(final String dbPath) {
        super("sqlite-connection");

        setDBType(DB_TYPE.getId());

        setDialect(DEFAULT_DIALECT_FACTORY.getId());

        final DBDriverWrapper defaultDriver = DBDriverRegistry.getInstance().getLatestDriver(DB_TYPE);
        setDriver(defaultDriver == null ? null : defaultDriver.getDriverDefinition().getId());

        setInMemoryDatabase(DEFAULT_IN_MEMORY_DATABASE_NAME);

        if (dbPath == null || dbPath.length() == 0) {
            setPath(DEFAULT_PATH);
        } else {
            setLocation(DBLocationType.FILE);
            setPath(dbPath);
        }

        try {
            setDBUrl(createJdbcUrl());
        } catch (InvalidSettingsException ex) {
            //this shouldn't happen
            throw new IllegalStateException(ex);
        }
    }

    /**
     * Returns the database-specific JDBC URL.
     *
     * @return the JDBC URL based on the given file path
     */
    @Override
    protected String createJdbcUrl() throws InvalidSettingsException {
        return getLocation() == DBLocationType.FILE
            ? URL_PREFIX + FileDBConnectorHelper.computeDatabasePath(getPath(), null)
            : URL_PREFIX + "file:" + getInMemoryDatabase() + "?mode=memory&cache=shared";
    }

}
