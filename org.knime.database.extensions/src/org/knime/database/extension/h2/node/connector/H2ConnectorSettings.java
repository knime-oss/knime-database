/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME GmbH, Konstanz, Germany
 *  Website: http://www.knime.org; Email: contact@knime.org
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
 *  KNIME and ECLIPSE being a combined program, KNIME GMBH herewith grants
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
 * ---------------------------------------------------------------------
 *
 * History
 *   Nov 11, 2017 (viktor): created
 */
package org.knime.database.extension.h2.node.connector;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLDecoder;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

import org.h2.util.StringUtils;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.util.pathresolve.ResolverUtil;
import org.knime.database.DBType;
import org.knime.database.dialect.DBSQLDialectFactory;
import org.knime.database.dialect.DBSQLDialectRegistry;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.extension.h2.H2;
import org.knime.database.node.connector.DBLocationType;
import org.knime.database.node.connector.file.FileDBConnectorSettings;

/**
 * DTO to exchange the settings between the H2 Database Connector's dialog and the model entities.
 *
 * @author Viktor Buria
 */
public class H2ConnectorSettings extends FileDBConnectorSettings {

    private static final DBType DB_TYPE = H2.DB_TYPE;

    private static final DBSQLDialectFactory DEFAULT_DIALECT_FACTORY =
        DBSQLDialectRegistry.getInstance().getDefaultFactoryFor(DB_TYPE);

    private static final String DEFAULT_PATH = "";

    private static final String DEFAULT_IN_MEMORY_DATABASE_NAME = "temporary";

    private static final String URL_PREFIX = "jdbc:h2:";

    private static final String[] FILE_EXTENSIONS = {".h2.db", ".mv.db"};

    /**
     * Creates a {@link H2ConnectorSettings} object.
     * @param dbPath the file path to the db file to read from otherwise <code>null</code>
     */
    public H2ConnectorSettings(final String dbPath) {
        super("h2-connection");

        setDBType(DB_TYPE.getId());

        setDialect(DEFAULT_DIALECT_FACTORY.getName());

        final DBDriverWrapper defaultDriver =
                DBDriverRegistry.getInstance().getDrivers(DB_TYPE).stream().findFirst().orElse(null);
        setDriver(defaultDriver == null ? null : defaultDriver.getDriverDefinition().getName());


        setInMemoryDatabase(DEFAULT_IN_MEMORY_DATABASE_NAME);

        if (!StringUtils.isNullOrEmpty(dbPath)) {
            setLocation(DBLocationType.FILE);
            setPath(dbPath);
        } else {
            setPath(DEFAULT_PATH);
        }

        setDBUrl(createJdbcUrl());
    }

    @Override
    public void validateSettings(final NodeSettingsRO settings) throws InvalidSettingsException {
        super.validateSettings(settings);

        if (getLocation() == DBLocationType.FILE && createJdbcUrl() == null) {
            throw new InvalidSettingsException(
                "Database file must be a local file, but " + getPath() + " seems to be a remote file");
        }
    }

    /**
     * Returns the database-specific JDBC URL.
     *
     * @return the JDBC URL based on the given file path
     */
    @Override
    protected String createJdbcUrl() {
        return getLocation() == DBLocationType.FILE ? createJdbcUrl(getPath())
            : URL_PREFIX + "mem:" + getInMemoryDatabase();
    }

    private String createJdbcUrl(final String dbPath) {
        String path;
        try {
            final URL url = new URL(dbPath);
            final URI uri =
                new URI(url.getProtocol(), url.getHost(), URLDecoder.decode(url.getPath(), UTF_8.name()), null);

            File resolveURItoLocalFile = ResolverUtil.resolveURItoLocalFile(uri);
            if (resolveURItoLocalFile == null) {
                // Database file must be a local file, but URL seems to be a remote file.
                return null;
            }
            resolveURItoLocalFile = resolveURItoLocalFile.getCanonicalFile();

            path = removeFileExtension(resolveURItoLocalFile.getAbsolutePath());
        } catch (IOException | URISyntaxException e) {
            path = removeFileExtension(dbPath);
        }
        return URL_PREFIX + path;
    }

    private String removeFileExtension(final String path) {
        final String pathInLowerCase = path.toLowerCase(Locale.ENGLISH);

        final Optional<String> fileExtension =
            Arrays.stream(FILE_EXTENSIONS).filter(pathInLowerCase::endsWith).findFirst();

        return fileExtension.isPresent() ? path.substring(0, path.length() - fileExtension.get().length()) : path;
    }

}
