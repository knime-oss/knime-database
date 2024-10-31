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

package org.knime.database.driver;

import static java.util.Collections.emptyList;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import static org.junit.Assume.assumeTrue;
import static org.mockito.Mockito.when;

import java.nio.file.Path;
import java.sql.Driver;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.core.util.Version;
import org.knime.database.DBType;
import org.knime.database.TestResources;
import org.knime.database.connection.DBConnectionManagerAttributes;
import org.knime.database.driver.DBDriverDefinition.Origin;
import org.knime.database.extension.h2.H2;
import org.knime.database.extension.postgres.Postgres;
import org.knime.database.extension.sqlite.SQLite;
import org.knime.database.testing.framework.AbstractTest;
import org.knime.database.testing.framework.DatabaseRegistry;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

@SuppressWarnings("javadoc")
public class DBDriverRegistryTest extends AbstractTest {
    private static final Pattern PATTERN_JAR_FILE_PATH = Pattern.compile(".+\\.jar");

    private static Map<String, DBDriverWrapper> createDriverMap(final DBDriverWrapper... wrappers) {
        final int size = Objects.requireNonNull(wrappers, "wrappers").length;
        switch (size) {
            case 0:
                return Collections.emptyMap();
            case 1:
                final DBDriverWrapper onlyWrapper = wrappers[0];
                return Collections.singletonMap(onlyWrapper.getDriverDefinition().getId(), onlyWrapper);
            default:
                final Map<String, DBDriverWrapper> map = new HashMap<>(size);
                for (final DBDriverWrapper wrapper : wrappers) {
                    map.put(wrapper.getDriverDefinition().getId(), wrapper);
                }
                return map;
        }
    }

    @Rule
    public MockitoRule m_mockitoRule = MockitoJUnit.rule();

    @Rule
    public ExpectedException m_expectedException = ExpectedException.none();

    @Mock
    private Driver m_dummyDriverMock;

    private DBDriverRegistry m_registry;

    @Before
    public void createIsolatedRegistry() {
        m_registry = DBDriverRegistry.getEmptyInstance();
    }

    @Test
    public void addValidDriverWrapper() {
        // Given
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(1);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(1);
        final DBDriverWrapper wrapper1 = createDriverWrapper("DEFINITION_ID_1", "DEFINITION_NAME_1",
            "DRIVER_CLASS_NAME_1", TestResources.DATABASE_TYPE_1);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(2);
        final DBDriverWrapper wrapper12 = createDriverWrapper("DEFINITION_ID_1_2", "DEFINITION_NAME_1_2",
            "DRIVER_CLASS_NAME_1_2", TestResources.DATABASE_TYPE_1);
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(2);
        final DBDriverWrapper wrapper2 = createDriverWrapper("DEFINITION_ID_2", "DEFINITION_NAME_2",
            "DRIVER_CLASS_NAME_2", TestResources.DATABASE_TYPE_2);
        // When
        m_registry.setUserDrivers(createDriverMap(wrapper1, wrapper12, wrapper2));
        // Then
        final List<DBDriverWrapper> drivers = m_registry.getDrivers(TestResources.DATABASE_TYPE_1);
        assertThat(drivers.size(), is(2));
        assertThat(drivers.get(0).getDriverDefinition().getVersion(), is(new Version(1, 1, 0)));
        assertThat(drivers.get(1).getDriverDefinition().getVersion(), is(new Version(1, 2, 0)));
    }

    @Test
    public void canReturnDriverClassFromDependency() {
        // Given
        final String h2ConnectionClassName = "org.h2.jdbc.JdbcConnection";
        final String id = DBDriverRegistry.getInstance().getLatestDriver(H2.DB_TYPE).getDriverDefinition().getId();
        final DBDriver driver = DBDriverRegistry.getInstance().getDriver(id).get();
        try {
            Class.forName(h2ConnectionClassName, false, driver.getClass().getClassLoader());
            fail("The class is available from the driver wrapper's class loader: " + h2ConnectionClassName);
        } catch (final ClassNotFoundException notFoundException) {
            // Expected.
        }
        // When
        final Optional<Class<?>> connectorClass = driver.getDriverClass(h2ConnectionClassName, false);
        // Then
        assertTrue(connectorClass.isPresent());
    }

    @Test
    public void canReturnDriverClassFromLibrary() {
        // Given
        final String postgreSqlConnectionClassName = "org.postgresql.jdbc.PgConnection";
        final String id =
            DBDriverRegistry.getInstance().getLatestDriver(Postgres.DB_TYPE).getDriverDefinition().getId();
        final DBDriver driver = DBDriverRegistry.getInstance().getDriver(id).get();
        try {
            Class.forName(postgreSqlConnectionClassName, false, driver.getClass().getClassLoader());
            fail("The class is available from the driver wrapper's class loader: " + postgreSqlConnectionClassName);
        } catch (final ClassNotFoundException notFoundException) {
            // Expected.
        }
        // When
        final Optional<Class<?>> connectorClass = driver.getDriverClass(postgreSqlConnectionClassName, false);
        // Then
        assertTrue(connectorClass.isPresent());
    }

    @Test
    public void canReturnDriverFilesForDependency() {
        // Given
        final String id = DBDriverRegistry.getInstance().getLatestDriver(H2.DB_TYPE).getDriverDefinition().getId();
        final DBDriver driver = DBDriverRegistry.getInstance().getDriver(id).get();
        // When
        final Collection<Path> driverFiles = driver.getDriverFiles();
        // Then
        assertThat(driverFiles, is(notNullValue()));
        assertThat(driverFiles, is(not(empty())));
        for (final Path path : driverFiles) {
            assertTrue(PATTERN_JAR_FILE_PATH.matcher(path.toString()).matches());
        }
    }

    @Test
    public void canReturnDriverFilesFromFileSystem() {
        // Given
        // The call to DatabaseRegistry makes sure the driver is added if it is enabled.
        final String id = DBDriverRegistry.getInstance().getLatestDriver(SQLite.DB_TYPE).getDriverDefinition().getId();
        assumeTrue(DatabaseRegistry.getFirstAvailableDatabaseOf(SQLite.DB_TYPE, id).isPresent());
        final DBDriver driver = DBDriverRegistry.getInstance().getDriver(id).get();
        // When
        final Collection<Path> driverFiles = driver.getDriverFiles();
        // Then
        assertThat(driverFiles, is(notNullValue()));
        assertThat(driverFiles, is(not(empty())));
        for (final Path path : driverFiles) {
            assertTrue(PATTERN_JAR_FILE_PATH.matcher(path.toString()).matches());
        }
    }

    @Test
    public void canReturnDriverFilesFromLibrary() {
        // Given
        final String id = DBDriverRegistry.getInstance().getLatestDriver(Postgres.DB_TYPE).getDriverDefinition().getId();
        final DBDriver driver = DBDriverRegistry.getInstance().getDriver(id).get();
        // When
        final Collection<Path> driverFiles = driver.getDriverFiles();
        // Then
        assertThat(driverFiles, is(notNullValue()));
        assertThat(driverFiles, is(not(empty())));
        for (final Path path : driverFiles) {
            assertTrue(PATTERN_JAR_FILE_PATH.matcher(path.toString()).matches());
        }
    }

    @Test
    public void canReturnDriversByDBType() {
        // Given
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(1);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(1);
        final DBDriverWrapper wrapper = createDriverWrapper("DEFINITION_ID_1", "DEFINITION_NAME_1",
            "DRIVER_CLASS_NAME_1", TestResources.DATABASE_TYPE_1);
        m_registry.setUserDrivers(createDriverMap(wrapper));
        // When
        final List<DBDriverWrapper> drivers = m_registry.getDrivers(TestResources.DATABASE_TYPE_1);
        // Then
        assertThat(drivers, is(notNullValue()));
        assertThat(drivers, hasSize(1));
        assertThat(drivers.get(0), is(equalTo(wrapper)));
    }

    @Test
    public void canReturnAllDriversForDefaultDBType() {
        // Given
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(1);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(1);
        final DBDriverWrapper wrapper1 = createDriverWrapper("DEFINITION_ID_1", "DEFINITION_NAME_1",
            "DRIVER_CLASS_NAME_1", TestResources.DATABASE_TYPE_1);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(2);
        final DBDriverWrapper wrapper2 = createDriverWrapper("DEFINITION_ID_2", "DEFINITION_NAME_2",
            "DRIVER_CLASS_NAME_2", TestResources.DATABASE_TYPE_2);
        m_registry.setUserDrivers(createDriverMap(wrapper1, wrapper2));
        // When
        final List<DBDriverWrapper> drivers = m_registry.getDrivers(DBType.DEFAULT);
        // Then
        assertThat(drivers, is(notNullValue()));
        assertThat(drivers, hasSize(2));
        assertThat(drivers, contains(wrapper1, wrapper2));
    }

    @Test
    public void fetchHighestDriverVersionForDbType() {
        // Given
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(1);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(1);
        final DBDriverWrapper wrapper1 = createDriverWrapper("DEFINITION_ID_1", "DEFINITION_NAME_1",
            "DRIVER_CLASS_NAME", TestResources.DATABASE_TYPE_1);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(2);
        final DBDriverWrapper wrapper12 = createDriverWrapper("DEFINITION_ID_1_2", "DEFINITION_NAME_1_2",
            "DRIVER_CLASS_NAME", TestResources.DATABASE_TYPE_1);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(3);
        final DBDriverWrapper wrapper13 = createDriverWrapper("DEFINITION_ID_1_3", "DEFINITION_NAME_1_3",
            "DRIVER_CLASS_NAME", TestResources.DATABASE_TYPE_1);
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(2);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(2);
        final DBDriverWrapper wrapper22Deprecated = createDriverWrapper("DEFINITION_ID_2_2", "DEFINITION_NAME_2_2",
            "DRIVER_CLASS_NAME", TestResources.DATABASE_TYPE_1, true);
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(2);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(2);
        final DBDriverWrapper wrapper2OtherDB = createDriverWrapper("DEFINITION_ID_2_Other", "DEFINITION_NAME_2_Other",
            "DRIVER_CLASS_NAME_2", TestResources.DATABASE_TYPE_2);
        m_registry
            .setUserDrivers(createDriverMap(wrapper1, wrapper12, wrapper13, wrapper22Deprecated, wrapper2OtherDB));
        // When
        final DBDriverWrapper latestDriver = m_registry.getLatestDriver(wrapper1.getDriverDefinition().getDBType());
        // Then
        assertThat(latestDriver, is(wrapper13));
    }

    @Test
    public void addInvalidDBDriverWrapper() {
        // Given
        m_expectedException.expect(IllegalArgumentException.class);
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(1);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(1);
        final DBDriverWrapper invalidWrapper =
            createDriverWrapper("", "DEFINITION_WITHOUT_ID_NAME", "DRIVER_CLASS_NAME_1", TestResources.DATABASE_TYPE_1);
        // When
        m_registry.setUserDrivers(createDriverMap(invalidWrapper));
        // Then
        assertThat(m_registry.getDrivers(TestResources.DATABASE_TYPE_1), is(empty()));
    }

    @Test
    public void sameDefinitionId() {
        // Given
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(1);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(1);
        final DBDriverWrapper wrapper1 = createDriverWrapper("DEFINITION_ID_1", "DEFINITION_NAME_1",
            "DRIVER_CLASS_NAME_1", TestResources.DATABASE_TYPE_1);
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(2);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(2);
        final DBDriverWrapper wrapper2 = createDriverWrapper("DEFINITION_ID_1", "DEFINITION_NAME_1",
            "DRIVER_CLASS_NAME_2", TestResources.DATABASE_TYPE_2);
        m_registry.setUserDrivers(createDriverMap(wrapper1, wrapper2)); // wrapper2 replaces wrapper1
        // When
        final DBDriverWrapper driverFound = m_registry.getDriver(wrapper1.getDriverDefinition().getId()).get();
        final List<DBDriverWrapper> type1Drivers = m_registry.getDrivers(TestResources.DATABASE_TYPE_1);
        final List<DBDriverWrapper> type2Drivers = m_registry.getDrivers(TestResources.DATABASE_TYPE_2);
        // Then
        assertThat(driverFound, is(wrapper2));
        assertThat(type1Drivers, is(notNullValue()));
        assertThat(type1Drivers, is(empty()));
        assertThat(type2Drivers, is(notNullValue()));
        assertThat(type2Drivers, hasSize(1));
        assertThat(type2Drivers, contains(wrapper2));
    }

    @Test
    public void notRegistered() {
        // Given
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(1);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(1);
        final DBDriverWrapper wrapper1 = createDriverWrapper("DEFINITION_ID_1", "DEFINITION_NAME_1",
            "DRIVER_CLASS_NAME_1", TestResources.DATABASE_TYPE_1);
        when(m_dummyDriverMock.getMajorVersion()).thenReturn(2);
        when(m_dummyDriverMock.getMinorVersion()).thenReturn(2);
        final DBDriverWrapper wrapper2 = createDriverWrapper("DEFINITION_ID_2", "DEFINITION_NAME_2",
            "DRIVER_CLASS_NAME_2", TestResources.DATABASE_TYPE_2);
        m_registry.setUserDrivers(createDriverMap(wrapper1, wrapper2));
        // When
        final Optional<DBDriverWrapper> driver = m_registry.getDriver("NOT_REGISTERED_ID");
        // Then
        assertFalse(driver.isPresent());
    }

    private DBDriverWrapper createDriverWrapper(final String id, final String name, final String driverClassName,
        final DBType dbType) {
        return createDriverWrapper(id, name, driverClassName, dbType, false);
    }

    private DBDriverWrapper createDriverWrapper(final String id, final String name, final String driverClassName,
        final DBType dbType, final boolean deprecated) {
        final DBDriverLocator locator = new AbstractDriverLocator(DBConnectionManagerAttributes.getAttributes()) {
            @Override
            public String getURLTemplate() {
                return "";
            }

            @Override
            public DBType getDBType() {
                return dbType;
            }

            @Override
            public String getDriverId() {
                return id;
            }

            @Override
            public String getDriverName() {
                return name;
            }

            @Override
            public String getDriverClassName() {
                return driverClassName;
            }

            @Override
            public Collection<String> getDriverPaths() {
                return null;
            }

            @Override
            public Origin getOrigin() {
                return Origin.CONFIG;
            }

            @Override
            public boolean isDeprecated() {
                return deprecated;
            }
        };
        return new DBDriverWrapper(locator, emptyList(), m_dummyDriverMock);
    }
}
