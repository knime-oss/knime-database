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
package org.knime.database.extension.mysql.agent;

import static java.nio.charset.StandardCharsets.ISO_8859_1;
import static java.nio.charset.StandardCharsets.US_ASCII;
import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.Collections.unmodifiableMap;
import static java.util.Objects.requireNonNull;
import static org.knime.base.node.io.csvwriter.FileWriterSettings.escapeString;
import static org.knime.database.util.CsvFiles.getCharsetFrom;
import static org.knime.database.util.CsvFiles.getLineSeparatorFrom;

import java.nio.charset.Charset;
import java.sql.Connection;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.knime.base.node.io.csvwriter.FileWriterSettings;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.NodeLogger;
import org.knime.database.agent.loader.DBLoadTableFileParameters;
import org.knime.database.agent.loader.DBLoader;
import org.knime.database.session.DBSession;

/**
 * MySQL data loader.
 *
 * @author Noemi Balassa
 */
public class MySQLDBLoader implements DBLoader {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(MySQLDBLoader.class);

    private static final Map<Charset, String> CHARACTER_SET_NAME_MAPPING;
    static {
        final Map<Charset, String> map = new HashMap<>();
        map.put(ISO_8859_1, "latin1");
        map.put(US_ASCII, "ascii");
        map.put(UTF_8, "utf8");
        CHARACTER_SET_NAME_MAPPING = unmodifiableMap(map);
    }

    private static String getDatabaseCharsetName(final Charset charset) {
        final String databaseCharsetName = CHARACTER_SET_NAME_MAPPING.get(charset);
        if (databaseCharsetName == null) {
            throw new IllegalArgumentException("Unsupported character set: " + charset.name());
        }
        return databaseCharsetName;
    }

    private final DBSession m_session;

    /**
     * Constructs a {@link MySQLDBLoader} object.
     *
     * @param session the session to create the agent for.
     */
    public MySQLDBLoader(final DBSession session) {
        m_session = requireNonNull(session, "session");
    }

    @Override
    public void load(final ExecutionMonitor executionMonitor, final Object parameters) throws Exception {
        @SuppressWarnings("unchecked")
        final DBLoadTableFileParameters<FileWriterSettings> loadParameters =
            (DBLoadTableFileParameters<FileWriterSettings>)parameters;
        final Optional<FileWriterSettings> additionalSettings = loadParameters.getAdditionalSettings();
        if (!additionalSettings.isPresent()) {
            throw new IllegalArgumentException("Missing file writer settings.");
        }
        final FileWriterSettings fileWriterSettings = additionalSettings.get();
        final String databaseCharsetName = getDatabaseCharsetName(getCharsetFrom(fileWriterSettings));
        final DBSession session = m_session;
        try (Connection connection = session.getConnectionProvider().getConnection(executionMonitor);
                Statement statement = connection.createStatement()) {
            final StringBuilder sqlBuffer =
                new StringBuilder("LOAD DATA LOCAL INFILE '").append(loadParameters.getFilePath().replace("\\", "\\\\"))
                    .append("' INTO TABLE ").append(session.getDialect().createFullName(loadParameters.getTable()))
                    .append(" CHARACTER SET ").append(databaseCharsetName) // Forced line break.
                    .append(" FIELDS TERMINATED BY '").append(escapeString(fileWriterSettings.getColSeparator()))
                    .append('\'');
            final String quote = fileWriterSettings.getQuoteBegin();
            if (!StringUtils.isBlank(quote)) {
                sqlBuffer.append(" OPTIONALLY ENCLOSED BY '").append(quote).append('\'');
            }
            sqlBuffer.append(" LINES TERMINATED BY '")
                .append(getLineSeparatorFrom(fileWriterSettings).replace("\n", "\\n").replace("\r", "\\r"))
                .append('\'');
            statement.execute(sqlBuffer.toString());
        }
    }

}
