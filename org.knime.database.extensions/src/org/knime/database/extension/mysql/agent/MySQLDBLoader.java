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
import static java.nio.file.Files.newOutputStream;
import static java.util.Collections.unmodifiableMap;
import static org.knime.base.node.io.csvwriter.FileWriterSettings.escapeString;

import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.knime.base.node.io.csvwriter.CSVWriter;
import org.knime.base.node.io.csvwriter.FileWriterSettings;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.streamable.RowInput;
import org.knime.core.util.FileUtil;
import org.knime.database.agent.loader.DBLoadTableParameters;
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

    private final DBSession m_session;

    /**
     * Constructs a {@link MySQLDBLoader} object.
     *
     * @param session the session to create the agent for.
     */
    public MySQLDBLoader(final DBSession session) {
        m_session = Objects.requireNonNull(session, "session");
    }

    @Override
    public void load(final ExecutionMonitor executionMonitor, final RowInput rowInput, final Object parameters)
        throws CanceledExecutionException, IOException, SQLException {
        @SuppressWarnings("unchecked")
        final DBLoadTableParameters<FileWriterSettings> loadParameters =
            (DBLoadTableParameters<FileWriterSettings>)parameters;
        // Create the data file
        final Optional<FileWriterSettings> additionalSettings = loadParameters.getAdditionalSettings();
        if (!additionalSettings.isPresent()) {
            throw new IllegalArgumentException("Missing file writer settings.");
        }
        final FileWriterSettings fileWriterSettings = additionalSettings.get();
        final String characterEncoding = fileWriterSettings.getCharacterEncoding();
        final Charset charset =
            characterEncoding == null ? Charset.defaultCharset() : Charset.forName(characterEncoding);
        final String databaseCharsetName = CHARACTER_SET_NAME_MAPPING.get(charset);
        if (databaseCharsetName == null) {
            throw new IllegalArgumentException("Unsupported character set: " + charset.name());
        }
        final Path temporaryFile = FileUtil.createTempFile("knime2mysql", ".csv").toPath();
        try {
            try (CSVWriter writer =
                new CSVWriter(new OutputStreamWriter(newOutputStream(temporaryFile), charset), fileWriterSettings)) {
                writer.write(rowInput, executionMonitor);
            } catch (final InterruptedException interruptedException) {
                final CanceledExecutionException canceledException = new CanceledExecutionException();
                canceledException.initCause(interruptedException);
                throw canceledException;
            }
            // Load from the file
            final DBSession session = m_session;
            try (Connection connection = session.getConnectionProvider().getConnection(executionMonitor);
                    Statement statement = connection.createStatement()) {
                final StringBuilder sqlBuffer =
                    new StringBuilder("LOAD DATA LOCAL INFILE '").append(temporaryFile.toString().replace("\\", "\\\\"))
                        .append("' INTO TABLE ").append(session.getDialect().createFullName(loadParameters.getTable()))
                        .append(" CHARACTER SET ").append(databaseCharsetName) // Forced line break.
                        .append(" FIELDS TERMINATED BY '").append(escapeString(fileWriterSettings.getColSeparator()))
                        .append('\'');
                final String quote = fileWriterSettings.getQuoteBegin();
                if (!StringUtils.isBlank(quote)) {
                    sqlBuffer.append(" OPTIONALLY ENCLOSED BY '").append(quote).append('\'');
                }
                String lineSeparator = fileWriterSettings.getLineEndingMode().getEndString();
                if (lineSeparator == null) {
                    lineSeparator = System.getProperty("line.separator");
                }
                sqlBuffer.append(" LINES TERMINATED BY '")
                    .append(lineSeparator.replace("\n", "\\n").replace("\r", "\\r")).append('\'');
                statement.execute(sqlBuffer.toString());
            }
        } finally {
            Files.delete(temporaryFile);
        }
    }

}
