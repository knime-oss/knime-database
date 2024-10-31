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
package org.knime.database.agent.loader;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.nio.file.Files.newInputStream;
import static java.util.Collections.singleton;
import static org.hamcrest.Matchers.is;
import static org.junit.Assert.assertThat;
import static org.junit.Assume.assumeThat;
import static org.knime.database.testing.framework.DBSessionTestHelper.createDBSession;
import static org.knime.database.testing.framework.DatabaseRegistry.getFirstAvailableDatabaseOf;
import static org.knime.database.testing.framework.util.DBTestHelper.EXECUTION_MONITOR;
import static org.knime.database.testing.framework.util.DBTestHelper.getIntegerFor;
import static org.knime.database.testing.framework.validator.DBValidator.column;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.SQLException;
import java.util.Optional;

import org.junit.Test;
import org.knime.base.node.io.csvwriter.FileWriterSettings;
import org.knime.core.node.CanceledExecutionException;
import org.knime.database.agent.ddl.DBStructureManipulator;
import org.knime.database.agent.ddl.DropTableParameters;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBUniqueConstraint;
import org.knime.database.extension.deprecated.mysql.driver.MySQL5DriverLocator;
import org.knime.database.extension.h2.H2;
import org.knime.database.extension.mysql.MySQL;
import org.knime.database.extension.postgres.Postgres;
import org.knime.database.model.DBTable;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.session.DBSession;
import org.knime.database.testing.framework.AbstractTest;
import org.knime.database.testing.framework.Database;
import org.knime.database.testing.framework.validator.DBValidator;

/**
 * Database data loading tests.
 * <p>
 * Within the tests the {@link DBLoaderMode#MEMORY_STREAM MEMORY_STREAM} loader mode is used because only the stream
 * nature matters to the loader, we do not need to control the file handling aspect of the node model's execution.
 * </p>
 *
 * @author Noemi Balassa
 */
@SuppressWarnings("javadoc")
public class DBLoaderTest extends AbstractTest {
    private static final Path PATH_DATA_FOLDER = Paths.get("src", "csv", "agent", "loader");

    private static final Path PATH_DATA_FILE = PATH_DATA_FOLDER.resolve("loader_data.csv");

    private static final Path PATH_DATA_FILE_WITH_HEADERS = PATH_DATA_FOLDER.resolve("loader_data_with_headers.csv");

    private static final String TABLE_NAME_LOADER_TEST = "loader_test";

    private static final DBTable TABLE_LOADER_TEST = new DefaultDBTable(TABLE_NAME_LOADER_TEST);

    private static void assertLoadedData(final Database<?> database, final DBSession session) throws Exception {
        final DBValidator validator = database.getValidator();
        assertThat(validator.queryRowNumbers(TABLE_NAME_LOADER_TEST, ""), is(5));
        final Object[][] data = validator.executeQuery(
            session.getDialect().dataManipulation().createSelectStatement(null, TABLE_NAME_LOADER_TEST).getQuery(),
            null, column("id", int.class), column("content", String.class));
        assertThat(data[0][0], is(1));
        assertThat(data[0][1], is("one"));
        assertThat(data[1][0], is(2));
        assertThat(data[1][1], is("two"));
        assertThat(data[2][0], is(3));
        assertThat(data[2][1], is("three"));
        assertThat(data[3][0], is(4));
        assertThat(data[3][1], is("four"));
        assertThat(data[4][0], is(5));
        assertThat(data[4][1], is("five"));
    }

    private static AutoCloseable createTable(final DBSession session) throws CanceledExecutionException, SQLException {
        final DBColumn idColumn = new DBColumn("id", getIntegerFor(session), true);
        final DBStructureManipulator structureManipulator = session.getAgent(DBStructureManipulator.class);
        structureManipulator.createTable(EXECUTION_MONITOR,
            CreateTableParameters
                .builder(TABLE_LOADER_TEST, new DBColumn[]{idColumn, new DBColumn("content", "varchar(5)", false)},
                    new DBUniqueConstraint[]{new DBUniqueConstraint("loader_test_pk", singleton(idColumn), true)})
                .build());
        return () -> {
            structureManipulator.dropTable(EXECUTION_MONITOR, new DropTableParameters(TABLE_LOADER_TEST, false));
        };
    }

    @Test
    public void loadDataIntoH2() throws Exception {
        // Given
        final Optional<Database<?>> optionalDatabase = getFirstAvailableDatabaseOf(H2.DB_TYPE);
        assumeThat(optionalDatabase.isPresent(), is(true));
        final Database<?> database = optionalDatabase.get();
        try (CloseableDBSession session = createDBSession(database, EXECUTION_MONITOR);
                AutoCloseable tableDropper = createTable(session)) {
            // When
            final FileWriterSettings fileWriterSettings = new FileWriterSettings();
            fileWriterSettings.setCharacterEncoding(UTF_8.name());
            // H2 requires the column names in the file.
            // The settings reflect this, even if they are not used for writing the CSV file.
            fileWriterSettings.setWriteColumnHeader(true);
            session.getAgent(DBLoader.class).load(EXECUTION_MONITOR, new DBLoadTableFromFileParameters<>(null,
                PATH_DATA_FILE_WITH_HEADERS.toString(), TABLE_LOADER_TEST, fileWriterSettings));
            // Then
            assertLoadedData(database, session);
        }
    }

    @Test
    public void loadDataIntoMySql5() throws Exception {
        // Given
        final Optional<Database<?>> optionalDatabase = getFirstAvailableDatabaseOf(MySQL.DB_TYPE, MySQL5DriverLocator.DRIVER_ID);
        assumeThat(optionalDatabase.isPresent(), is(true));
        final Database<?> database = optionalDatabase.get();
        assumeThat(database.getId(), is(MySQL5DriverLocator.DRIVER_ID)); // ensure we don't run this on mysql8
        try (CloseableDBSession session = createDBSession(database, EXECUTION_MONITOR);
                AutoCloseable tableDropper = createTable(session)) {
            // When
            final FileWriterSettings fileWriterSettings = new FileWriterSettings();
            fileWriterSettings.setCharacterEncoding(UTF_8.name());
            // MySQL requires NULL to be represented as "\N" in imported text files:
            // https://dev.mysql.com/doc/refman/5.5/en/null-values.html
            // The settings reflect this, even if they are not used for writing the CSV file.
            fileWriterSettings.setMissValuePattern("\\N");
            session.getAgent(DBLoader.class).load(EXECUTION_MONITOR, new DBLoadTableFromStreamParameters<>(
                DBLoaderMode.MEMORY_STREAM, newInputStream(PATH_DATA_FILE), TABLE_LOADER_TEST, fileWriterSettings));
            // Then
            assertLoadedData(database, session);
        }
    }

    @Test
    public void loadDataIntoPostgreSql() throws Exception {
        // Given
        final Optional<Database<?>> optionalDatabase = getFirstAvailableDatabaseOf(Postgres.DB_TYPE);
        assumeThat(optionalDatabase.isPresent(), is(true));
        final Database<?> database = optionalDatabase.get();
        try (CloseableDBSession session = createDBSession(database, EXECUTION_MONITOR);
                AutoCloseable tableDropper = createTable(session)) {
            // When
            final FileWriterSettings fileWriterSettings = new FileWriterSettings();
            fileWriterSettings.setCharacterEncoding(UTF_8.name());
            session.getAgent(DBLoader.class).load(EXECUTION_MONITOR, new DBLoadTableFromStreamParameters<>(
                DBLoaderMode.MEMORY_STREAM, newInputStream(PATH_DATA_FILE), TABLE_LOADER_TEST, fileWriterSettings));
            // Then
            assertLoadedData(database, session);
        }
    }
}
