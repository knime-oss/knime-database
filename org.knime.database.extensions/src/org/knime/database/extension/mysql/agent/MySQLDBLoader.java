/*
 * ------------------------------------------------------------------------
 *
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
 * ---------------------------------------------------------------------
 */
package org.knime.database.extension.mysql.agent;

import static java.lang.invoke.MethodHandles.publicLookup;
import static java.lang.invoke.MethodType.methodType;
import static java.nio.charset.StandardCharsets.ISO_8859_1;
import static java.nio.charset.StandardCharsets.US_ASCII;
import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.Collections.unmodifiableMap;
import static java.util.Objects.requireNonNull;
import static org.knime.base.node.io.csvwriter.FileWriterSettings.escapeString;
import static org.knime.database.util.CsvFiles.getCharsetFrom;
import static org.knime.database.util.CsvFiles.getLineSeparatorFrom;

import java.io.InputStream;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles.Lookup;
import java.nio.charset.Charset;
import java.sql.Connection;
import java.sql.JDBCType;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.knime.base.node.io.csvwriter.FileWriterSettings;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.NodeLogger;
import org.knime.database.DBTableSpec;
import org.knime.database.agent.loader.DBLoadTableFromFileParameters;
import org.knime.database.agent.loader.DBLoadTableFromStreamParameters;
import org.knime.database.agent.loader.DBLoadTableParameters;
import org.knime.database.agent.loader.DBLoader;
import org.knime.database.agent.loader.DBLoaderMode;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.driver.DBDriver;
import org.knime.database.model.DBColumn;
import org.knime.database.model.DBTable;
import org.knime.database.session.DBSession;
import org.knime.database.session.DBSessionReference;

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

    private String createSql(final DBLoadTableParameters<FileWriterSettings> loadParameters, final DBSession session,
        final boolean remote, final boolean stream) {
        final FileWriterSettings fileWriterSettings = loadParameters.getAdditionalSettings().get();
        final String databaseCharsetName = getDatabaseCharsetName(getCharsetFrom(fileWriterSettings));
        final StringBuilder sqlBuffer = new StringBuilder("LOAD DATA ");
        if (!remote) {
            sqlBuffer.append("LOCAL ");
        }
        sqlBuffer.append("INFILE '");
        if (!stream) {
            final DBLoadTableFromFileParameters<FileWriterSettings> loadFromFileParameters =
                (DBLoadTableFromFileParameters<FileWriterSettings>)loadParameters;
            sqlBuffer.append(loadFromFileParameters.getFilePath().replace("\\", "\\\\"));
        }
        sqlBuffer.append("' INTO TABLE ").append(session.getDialect().createFullName(loadParameters.getTable()))
            .append("\nCHARACTER SET ").append(databaseCharsetName) // Forced line break.
            .append("\nFIELDS TERMINATED BY '").append(escapeString(fileWriterSettings.getColSeparator())).append('\'');
        final String quote = fileWriterSettings.getQuoteBegin();
        if (!StringUtils.isBlank(quote)) {
            sqlBuffer.append("\nOPTIONALLY ENCLOSED BY '").append(quote).append('\'');
        }
        sqlBuffer.append("\nLINES TERMINATED BY '")
            .append(getLineSeparatorFrom(fileWriterSettings).replace("\n", "\\n").replace("\r", "\\r")).append('\'');
        sqlBuffer.append(getColumnNamesForBooleanColumns(loadParameters.getTable()));
        return sqlBuffer.toString();
    }

    /**
     * Returns either the column and variable names to properly load boolean columns as described here
     * https://dba.stackexchange.com/questions/80727/
     * converting-falsestring-to-falseboolean-during-load-data-local-infile or an empty string if the table does not
     * contain any boolean columns.
     *
     * @param table the {@link DBTable} with the columns to check
     * @return either the column and variable names to properly load boolean columns or an empty string if the table
     *         does not contain any boolean columns
     */
    private String getColumnNamesForBooleanColumns(final DBTable table) {
        final DBSession session = m_sessionReference.get();
        final DBSQLDialect dialect = session.getDialect();
        final DBMetadataReader metadataReader = session.getAgent(DBMetadataReader.class);
        try {
            final DBTableSpec spec = metadataReader.getDBTableSpec(new ExecutionMonitor(), table);
            final StringBuilder sb = new StringBuilder();
            sb.append("\n(");
            boolean first = true;
            final List<DBColumn> booleanCols = new ArrayList<>(spec.getColumnCount());
            for (final DBColumn col : spec.getColumns()) {
                if (first) {
                    first = false;
                } else {
                    sb.append(", ");
                }
                if (JDBCType.BIT.equals(col.getColumnType())) {
                    sb.append("@var" + booleanCols.size());
                    booleanCols.add(col);
                } else {
                    sb.append(dialect.delimit(col.getName()));
                }
            }
            sb.append(")\n");
            if (booleanCols.isEmpty()) {
                //return empty string if input table does not contain any boolean columns
                return "";
            }
            sb.append("SET ");
            first = true;
            for (int i = 0; i < booleanCols.size(); i++) {
                if (first) {
                    first = false;
                } else {
                    sb.append(",\n");
                }
                final DBColumn booleanCol = booleanCols.get(i);
                sb.append(dialect.delimit(booleanCol.getName()));
                sb.append(" = (@var" + i + " = '" + Boolean.toString(true) + "')");
            }
            return sb.toString();
        } catch (CanceledExecutionException | SQLException ex) {
            LOGGER.warn("Unable to get table specification to check for boolean columns.", ex);
            return "";
        }
    }

    private static String getDatabaseCharsetName(final Charset charset) {
        final String databaseCharsetName = CHARACTER_SET_NAME_MAPPING.get(charset);
        if (databaseCharsetName == null) {
            throw new IllegalArgumentException("Unsupported character set: " + charset.name());
        }
        return databaseCharsetName;
    }

    private static SQLException streamDriverTypeException() {
        return new SQLException("The required driver type could not be found. Loading from a stream is not possible.");
    }

    private final DBSessionReference m_sessionReference;

    /**
     * Constructs a {@link MySQLDBLoader} object.
     *
     * @param sessionReference the reference to the agent's session.
     */
    public MySQLDBLoader(final DBSessionReference sessionReference) {
        m_sessionReference = requireNonNull(sessionReference, "sessionReference");
    }

    @Override
    @SuppressWarnings("resource")
    public void load(final ExecutionMonitor executionMonitor, final Object parameters) throws Exception {
        @SuppressWarnings("unchecked")
        final DBLoadTableParameters<FileWriterSettings> loadParameters =
            (DBLoadTableParameters<FileWriterSettings>)requireNonNull(parameters, "parameters");
        final DBLoaderMode mode = requireNonNull(loadParameters.getMode(), "parameters.mode");
        final boolean stream = mode.hasNature(DBLoaderMode.Nature.STREAM);
        if (!loadParameters.getAdditionalSettings().isPresent()) {
            throw new IllegalArgumentException("Missing file writer settings.");
        }
        final DBSession session = m_sessionReference.get();
        final String sql = createSql(loadParameters, session, mode.hasNature(DBLoaderMode.Nature.REMOTE_FILE), stream);
        try (Connection connection = session.getConnectionProvider().getConnection(executionMonitor)) {
            if (stream) {
                final DBLoadTableFromStreamParameters<FileWriterSettings> loadFromStreamParameters =
                    (DBLoadTableFromStreamParameters<FileWriterSettings>)loadParameters;
                final DBDriver driver = session.getDriver();
                final Optional<Class<?>> optionalNativeStatementClass =
                    driver.getDriverClass("com.mysql.jdbc.StatementImpl", false);
                final Class<?> nativeStatementClass = optionalNativeStatementClass.isPresent()
                    // MySQL 5
                    ? optionalNativeStatementClass.get()
                    // MySQL 8
                    : driver.getDriverClass("com.mysql.cj.jdbc.StatementImpl", false)
                        .orElseThrow(MySQLDBLoader::streamDriverTypeException);
                final Lookup lookup = publicLookup();
                try (Statement statement = connection.createStatement()) {
                    final Statement nativeStatement = (Statement)statement.unwrap(nativeStatementClass);
                    final MethodHandle setLocalInfileInputStreamHandle = lookup.findVirtual(nativeStatementClass,
                        "setLocalInfileInputStream", methodType(void.class, InputStream.class));
                    setLocalInfileInputStreamHandle.invokeWithArguments(nativeStatement,
                        loadFromStreamParameters.getInputStream());
                    try {
                        statement.execute(sql);
                    } finally {
                        setLocalInfileInputStreamHandle.invokeWithArguments(nativeStatement, null);
                    }
                }
            } else {
                try (Statement statement = connection.createStatement()) {
                    statement.execute(sql);
                }
            }
        } catch (final Throwable throwable) {
            if (throwable instanceof Exception) {
                throw (Exception)throwable;
            } else {
                throw new SQLException(throwable.getMessage(), throwable);
            }
        }
    }

}
