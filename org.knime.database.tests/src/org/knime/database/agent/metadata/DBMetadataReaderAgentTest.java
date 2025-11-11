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

package org.knime.database.agent.metadata;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.arrayWithSize;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.equalToIgnoringCase;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import static org.junit.Assume.assumeThat;
import static org.junit.Assume.assumeTrue;
import static org.knime.database.testing.framework.util.DBTestHelper.getIntegerFor;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.Serializable;
import java.sql.Connection;
import java.sql.JDBCType;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.SQLType;
import java.sql.Statement;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.hamcrest.Matchers;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.DBDataObject;
import org.knime.database.DBTableSpec;
import org.knime.database.DBType;
import org.knime.database.SQLCommand;
import org.knime.database.SQLQuery;
import org.knime.database.TestResources;
import org.knime.database.agent.ddl.DBStructureManipulator;
import org.knime.database.agent.metadata.impl.DefaultDBMetadataReader;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBUniqueConstraint;
import org.knime.database.extension.h2.H2;
import org.knime.database.extension.msaccess.MSAccess;
import org.knime.database.extension.mssql.MSSQLServer;
import org.knime.database.extension.oracle.Oracle;
import org.knime.database.extension.postgres.Postgres;
import org.knime.database.extension.sqlite.SQLite;
import org.knime.database.model.DBCatalog;
import org.knime.database.model.DBMetadata;
import org.knime.database.model.DBSchema;
import org.knime.database.model.DBTable;
import org.knime.database.model.DBView;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.session.DBSession;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;
import org.knime.database.testing.framework.util.DBTestHelper;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

/**
 *
 * @author Gal Rubinstein
 */
@SuppressWarnings({"javadoc"})
public class DBMetadataReaderAgentTest extends AbstractParametrizedDBTest {

    private static final ExecutionMonitor EXECUTION_MONITOR = new ExecutionMonitor();

    public DBMetadataReaderAgentTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @Rule
    public MockitoRule m_mockitoRule = MockitoJUnit.rule();

    @Test
    public void canGetSQLKeywords() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            // when
            final String[] keywords = session.getMetadata().getSQLKeywords();

            // then
            assertThat(keywords, Matchers.notNullValue());
            assertThat(keywords, Matchers.arrayWithSize(Matchers.greaterThan(0)));
        }
    }

    @Test
    public void canGetFunctions() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            // when
            final String[] functions = session.getMetadata().getSQLFunctions();

            // then
            assertThat(functions, Matchers.notNullValue());
            assertThat(functions, Matchers.arrayWithSize(Matchers.greaterThan(0)));
        }
    }

    @Test
    public void canReadDatabaseName() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            final String expectedDbName;
            try (Connection connection = session.getConnectionProvider().getConnection(EXECUTION_MONITOR);) {
                expectedDbName = connection.getMetaData().getDatabaseProductName();
            }

            final DBMetadataReader metadataReader = session.getAgent(DBMetadataReader.class);

            // when
            final String dbName = metadataReader.getDatabaseName(EXECUTION_MONITOR);

            // then
            assertThat(dbName, Matchers.equalTo(expectedDbName));
        }
    }

    @Test
    public void canReadDatabaseCatalogs_withMultiDbDisabled() throws Exception {
        // given
        final Map<String, Serializable> attributeValues = DBSessionTestHelper.createAttributeValues();
        attributeValues.put(DefaultDBMetadataReader.ATTRIBUTE_CAPABILITY_MULTI_DBS.getId(), Boolean.FALSE);
        try (CloseableDBSession session =
                DBSessionTestHelper.createDBSession(getDatabase(), attributeValues, EXECUTION_MONITOR)) {

            final DBMetadataReader metadataReader = session.getAgent(DBMetadataReader.class);

            // then
            assertThat(metadataReader.supportsCatalogs(), Matchers.is(false));

            Assert.assertThrows(IllegalStateException.class, () -> metadataReader.getDBCatalogs(EXECUTION_MONITOR));
        }
    }

    @Test
    public void canReadDatabaseCatalogs_withMultiDbEnabled() throws Exception {
        // given
        final Map<String, Serializable> attributeValues = DBSessionTestHelper.createAttributeValues();
        try (CloseableDBSession session =
                DBSessionTestHelper.createDBSession(getDatabase(), attributeValues, EXECUTION_MONITOR)) {
            final DBMetadataReader metadataReader = session.getAgent(DBMetadataReader.class);
            //As of version 4.4, only MS SQL Server and Snowflake support multi dbs
            assumeTrue(metadataReader.supportsCatalogs());

            // then

            final List<DBCatalog> catalogs = metadataReader.getDBCatalogs(EXECUTION_MONITOR);
            assertThat(catalogs.size(), Matchers.greaterThan(1));
            final Set<String> catalogsNames =
                    catalogs.stream().map(catalog -> catalog.getName()).collect(Collectors.toSet());
            final Set<String> expectedNames;
            if (MSSQLServer.DB_TYPE.equals(getType())) {
                //check if master and tempdb are part of the catalogs
                expectedNames = Set.of("master", "tempdb");
            } else if (TestResources.SNOWFLAKE_DB_TYPE.equals(getType().getId())) {
                expectedNames = Set.of("KNIME_JENKINS", "UTIL_DB", "SNOWFLAKE_SAMPLE_DATA");
            } else {
                throw new IllegalStateException("No default databases defined for " + getType());
            }
            assertTrue(catalogsNames.containsAll(expectedNames));
        }
    }

    @Test
    public void canFetchChildrenOfDatabaseCatalogs() throws Exception {
        // given
        final Map<String, Serializable> attributeValues = DBSessionTestHelper.createAttributeValues();
        try (CloseableDBSession session =
                DBSessionTestHelper.createDBSession(getDatabase(), attributeValues, EXECUTION_MONITOR)) {
            final DBMetadataReader metadataReader = session.getAgent(DBMetadataReader.class);
            //As of version 4.4, only MS SQL Server and Snowflake support multi dbs
            assumeTrue(metadataReader.supportsCatalogs());

            // then

            //enforce refresh
            metadataReader.refreshMetadata(EXECUTION_MONITOR);
            //loop through catalogs and check fetch time
            final List<DBCatalog> catalogs = metadataReader.getDBCatalogs(EXECUTION_MONITOR);
            assertThat(catalogs.size(), Matchers.greaterThan(1));
            for (DBCatalog catalog : catalogs) {
                checkInitialTimestamp(catalog.getFetchTime());
                assertFalse(catalog.childrenFetchedAlready());
                //enforce refresh
                catalog.fetchChildren(EXECUTION_MONITOR);
                checkFetchTimeRefreshed(catalog.getFetchTime());
                assertTrue(catalog.childrenFetchedAlready());
            }
        }
    }


    @Test
    public void canFetchChildrenOfSchemasEtc() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            //initial preparation
            createTable(session, "user0");
            if (!MSAccess.DB_TYPE.equals(getType())) {
                //As of version 4.0.4, UCanAccess does not support views
                createView(session, "user_view1", createTable(session, "user1"));
            }
            final DataTypeMappingConfiguration<SQLType> typeMapping = createExternalToKnimeMapping();

            final DBMetadataReader metadataReader = session.getAgent(DBMetadataReader.class);

            // when
            Optional<DBMetadata> optionalMetadata = metadataReader.getMetadata();
            metadataReader.refreshMetadata(EXECUTION_MONITOR);
            optionalMetadata = metadataReader.getMetadata();
            assertTrue(optionalMetadata.isPresent());
            final DBMetadata metadata = optionalMetadata.get();
            checkFetchTimeRefreshed(metadata.getTimestamp().toInstant());

            //if this is a multi catalog db, fetch the schemas from each catalog
            if (metadata.supportsCatalogs()) {
                for (DBCatalog catalog : metadata.getCatalogs()) {
                    catalog.fetchChildren(EXECUTION_MONITOR);
                }
            }

            final Iterable<DBSchema> schemas = metadata.getSchemas();
            for (DBSchema schema : schemas) {
                checkInitialTimestamp(schema.getFetchTime());
                assertFalse(schema.childrenFetchedAlready());
                //enforce refresh
                schema.fetchChildren(EXECUTION_MONITOR);
                checkFetchTimeRefreshed(schema.getFetchTime());
                assertTrue(schema.childrenFetchedAlready());
                final Iterable<DBTable> tables = schema.getTables();
                for (DBTable table : tables) {
                    checkInitialTimestamp(table.getFetchTime());
                    assertFalse(table.childrenFetchedAlready());
                    //enforce refresh
                    table.fetchColumns(EXECUTION_MONITOR, typeMapping);
                    checkFetchTimeRefreshed(table.getFetchTime());
                    assertTrue(table.childrenFetchedAlready());
                }
                final Iterable<DBView> views = schema.getViews();
                for (DBView view : views) {
                    checkInitialTimestamp(view.getFetchTime());
                    assertFalse(view.childrenFetchedAlready());
                    //enforce refresh
                    view.fetchColumns(EXECUTION_MONITOR, typeMapping);
                    checkFetchTimeRefreshed(view.getFetchTime());
                    assertTrue(view.childrenFetchedAlready());
                }
            }
        }
    }

    @Test
    public void canReadDatabaseSchemas() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            final DBMetadataReader metadataReader = session.getAgent(DBMetadataReader.class);

            // when
            final List<DBSchema> dbSchemas = metadataReader.getDBSchemas(EXECUTION_MONITOR);

            // then
            assertThat(dbSchemas.size(), Matchers.greaterThan(0));

            final String schemaName = expectedSchemaName();

            Assert.assertTrue(dbSchemas.stream().filter(Objects::nonNull)
                .anyMatch(schema -> schemaName.equals(schema.getName().toUpperCase())));
        }
    }

    @Test
    public void canGetTablesFromDatabaseSchema() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            final DBMetadataReader metadataReader = session.getAgent(DBMetadataReader.class);

            createTable(session, "user0");

            // when
            final List<DBSchema> dbSchemas = metadataReader.getDBSchemas(EXECUTION_MONITOR);

            // then
            final String schemaName = expectedSchemaName();

            final DBSchema dbSchema = dbSchemas.stream()
                .filter(schema -> schemaName.equals(schema.getName().toUpperCase())).findAny().orElse(null);

            assertThat(dbSchema, Matchers.notNullValue());

            // fetch children to populate tables
            dbSchema.fetchChildren(EXECUTION_MONITOR);
            // has table "USER"
            final List<DBTable> tables = new ArrayList<>();
            dbSchema.getTables().forEach(t -> {
                if ("USER0".equalsIgnoreCase(t.getName())) {
                    tables.add(t);
                }
            });
            assertThat(tables, Matchers.hasSize(1));
        }
    }

    @Test
    public void canGetViewsFromDatabaseSchema() throws Exception {
        //As of version 4.0.4, UCanAccess does not support views
        assumeThat(getType(), not(equalTo(MSAccess.DB_TYPE)));

        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            final DBMetadataReader metadataReader = session.getAgent(DBMetadataReader.class);

            createView(session, "user_view1", createTable(session, "user1"));

            // when
            final List<DBSchema> dbSchemas = metadataReader.getDBSchemas(EXECUTION_MONITOR);

            // then
            final String schemaName = expectedSchemaName();

            final DBSchema dbSchema = dbSchemas.stream()
                .filter(schema -> schemaName.equals(schema.getName().toUpperCase())).findAny().orElse(null);

            assertThat(dbSchema, Matchers.notNullValue());

            // fetch children to populate views
            dbSchema.fetchChildren(EXECUTION_MONITOR);
            // has view "USER_VIEW"
            final List<DBView> views = new ArrayList<>();
            dbSchema.getViews().forEach(v -> {
                if ("USER_VIEW1".equalsIgnoreCase(v.getName())) {
                    views.add(v);
                }
            });
            assertThat(views, Matchers.hasSize(1));
        }
    }

    @Test
    public void canGetDBDataObjectBySchemaAndTable() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            final DefaultDBTable table = createTable(session, "user2");

            final DBMetadataReader metadataReader = session.getAgent(DBMetadataReader.class);

            // when
            final DBDataObject actual =
                    metadataReader.getDBDataObject(EXECUTION_MONITOR, table, createExternalToKnimeMapping());

            // then
            final DBTableSpec dbTableSpec = actual.getDBTableSpec();
            assertThat(dbTableSpec.getColumnCount(), Matchers.is(2));
            assertThat(dbTableSpec.getColumns()[1].getName(), Matchers.equalToIgnoringCase("USERNAME"));
        }
    }

    @Test
    public void canGetDBDataObjectByQuery() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            final DefaultDBTable table = createTable(session, "user3");

            final DBMetadataReader metadataReader = session.getAgent(DBMetadataReader.class);

            final SQLQuery query = session.getDialect().dataManipulation().createSelectStatement(table);

            // when
            final DBDataObject actual =
                metadataReader.getDBDataObject(EXECUTION_MONITOR, query, createExternalToKnimeMapping());

            // then
            final DBTableSpec dbTableSpec = actual.getDBTableSpec();
            assertThat(dbTableSpec.getColumnCount(), Matchers.is(2));
            assertThat(dbTableSpec.getColumns()[1].getName(), Matchers.equalToIgnoringCase("USERNAME"));
        }
    }

    @Test
    public void canGetDBDataObjectByQueryAndDataTypeMapping() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            final DefaultDBTable table = createTable(session, "user4");

            final DBMetadataReader metadataReader = session.getAgent(DBMetadataReader.class);

            final SQLQuery query = session.getDialect().dataManipulation().createSelectStatement(table);

            // when
            final DBDataObject actual =
                metadataReader.getDBDataObject(EXECUTION_MONITOR, query, createExternalToKnimeMapping());

            // then
            final DBTableSpec dbTableSpec = actual.getDBTableSpec();
            assertThat(dbTableSpec.getColumnCount(), Matchers.is(2));
            assertThat(dbTableSpec.getColumns()[1].getName(), Matchers.equalToIgnoringCase("USERNAME"));
        }
    }

    @Test
    public void canGetDBTableSpec() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {
            final DBTable table = createTable(session, "user5");
            final DBMetadataReader metadataReader = session.getAgent(DBMetadataReader.class);
            // when
            final DBTableSpec tableSpecification = metadataReader.getDBTableSpec(EXECUTION_MONITOR, table);
            // then
            assertThat(tableSpecification, is(notNullValue()));
            assertThat(tableSpecification.getColumnCount(), is(2));
            final org.knime.database.model.DBColumn[] columns = tableSpecification.getColumns();
            assertThat(columns, is(arrayWithSize(2)));
            final org.knime.database.model.DBColumn firstColumn = columns[0];
            assertThat(firstColumn, is(notNullValue()));
            assertThat(firstColumn.getName(), is(equalToIgnoringCase("userid")));
            final SQLType intTypeFromDB;
            if (Oracle.DB_TYPE.equals(getType())) {
                intTypeFromDB = JDBCType.NUMERIC;
            } else if (TestResources.SNOWFLAKE_DB_TYPE.equals(getType().getId())) {
                intTypeFromDB = JDBCType.BIGINT;
            } else {
                intTypeFromDB = JDBCType.INTEGER;
            }
            assertThat(firstColumn.getColumnType(), is(intTypeFromDB));
            final org.knime.database.model.DBColumn secondColumn = columns[1];
            assertThat(secondColumn, is(notNullValue()));
            assertThat(secondColumn.getName(), is(equalToIgnoringCase("username")));
            assertThat(secondColumn.getColumnType(), is(JDBCType.VARCHAR));
        }
    }


    @Test
    public void canGetDBTableSpec_withNonStandardSQLType() throws Exception {
        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            final String fakeColumnLabel = "FAKE_KNIME_COLUMN_LABEL";
            final String fakeColumnTypeName = "FAKE_KNIME_TYPE";
            final int fakeColumnType = -999999;
            try {
                JDBCType.valueOf(fakeColumnType);
                fail(fakeColumnType + " should be an none standard JDBC type");
            } catch (IllegalArgumentException ex) {
                //this is expected
            }
            final ResultSetMetaData dbMetaData = mock(ResultSetMetaData.class);
            when(dbMetaData.getColumnCount()).thenReturn(1);
            when(dbMetaData.getColumnLabel(1)).thenReturn(fakeColumnLabel);
            when(dbMetaData.getColumnTypeName(1)).thenReturn(fakeColumnTypeName);
            when(dbMetaData.getColumnType(1)).thenReturn(fakeColumnType);

            final DBMetadataReader metadataReader = session.getAgent(DBMetadataReader.class);
            // when
            final DBTableSpec tableSpecification = metadataReader.getDBTableSpec(EXECUTION_MONITOR, dbMetaData);
            // then
            assertThat(tableSpecification, is(notNullValue()));
            assertThat(tableSpecification.getColumnCount(), is(1));
            final org.knime.database.model.DBColumn[] columns = tableSpecification.getColumns();
            assertThat(columns, is(arrayWithSize(1)));
            final org.knime.database.model.DBColumn specialColumn = columns[0];
            assertThat(specialColumn, is(notNullValue()));
            assertThat(specialColumn.getName(), is(equalToIgnoringCase(fakeColumnLabel)));
            assertThat(specialColumn.getColumnTypeName(), is(equalTo(fakeColumnTypeName)));
            assertThat(specialColumn.getColumnType(), is(equalTo(DBMetadataReader.FALLBACK_SQL_TYPE)));
        }
    }

    private static void checkFetchTimeRefreshed(final Instant fetchTime) {
        // check that the fetch time is recent (within the last 10 seconds)
        assertTrue(Duration.between(fetchTime, Instant.now()).toSeconds() < 10);
    }

    private static void checkInitialTimestamp(final Instant fetchTime) {
        assertEquals(Instant.ofEpochMilli(0), fetchTime);
    }

    private String expectedSchemaName() {
        final DBType type = getType();
        final String schemaName;
        if (H2.DB_TYPE.equals(type) || Postgres.DB_TYPE.equals(type) || MSAccess.DB_TYPE.equals(type)) {
            schemaName = "PUBLIC";

        } else if (SQLite.DB_TYPE.equals(type)) {
            schemaName = "DEFAULT";

        } else if (MSSQLServer.DB_TYPE.equals(type)) {
            schemaName = "DBO";

        } else if (TestResources.SNOWFLAKE_DB_TYPE.equals(getType().getId())) {
            //the schema that is provided via the database-default.properties file
            return "KNIME_JENKINS";
        } else {
            schemaName = "KNIME01";
        }
        return schemaName;
    }

    private static DefaultDBTable createTable(final DBSession session, final String tableName)
        throws CanceledExecutionException, SQLException {

        final DefaultDBTable table = new DefaultDBTable(tableName);

        final DBColumn[] columns =
            {new DBColumn("userid", getIntegerFor(session), true), new DBColumn("username", "VARCHAR(20)", true)};

        DBTestHelper.createTable(session, table, columns);

        return table;
    }

    private static DefaultDBTable createView(final CloseableDBSession session, final String viewName,
        final DefaultDBTable tableToClone) throws CanceledExecutionException, SQLException {

        final DefaultDBTable view = new DefaultDBTable(viewName);
        try (Connection conn = session.getConnectionProvider().getConnection(EXECUTION_MONITOR);
                Statement stmt = conn.createStatement()) {

            final SQLQuery query = session.getDialect().dataManipulation().createSelectStatement(tableToClone);

            stmt.execute(
                String.format("create view %s as %s", session.getDialect().createFullName(view), query.getQuery()));
        }
        return view;
    }

    @Test
    public void canFetchMetadata() throws Exception {

        // given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {

            final DefaultDBTable table = new DefaultDBTable("user", "");
            final DBColumn userIdColumn = new DBColumn("userid", "INTEGER", false);
            final DBColumn userNameColumn = new DBColumn("username", "varchar(20)", false);
            final DBColumn[] dbColumns = new DBColumn[]{userIdColumn, userNameColumn};

            final CreateTableParameters tableParameters = CreateTableParameters
                .builder(table, dbColumns,
                    new DBUniqueConstraint[]{
                        new DBUniqueConstraint("primarykey", new HashSet<>(Arrays.asList(userIdColumn)), true)})
                .build();

            final DBStructureManipulator structureManipulator = session.getAgent(DBStructureManipulator.class);

            structureManipulator.createTable(EXECUTION_MONITOR, tableParameters);

            final DBMetadataReader metadataReader = session.getAgent(DBMetadataReader.class);

            // when
            metadataReader.refreshMetadata(EXECUTION_MONITOR);
            final DBMetadata metadata = metadataReader.getMetadata().get();

            //if this is a multi catalog db, fetch the schemas from each catalog
            if (metadata.supportsCatalogs()) {
                for (DBCatalog catalog : metadata.getCatalogs()) {
                    catalog.fetchChildren(EXECUTION_MONITOR);
                }
            }
            // then
            Assert.assertNotNull(metadata);
            assertThat(metadata.getSchemas().iterator().hasNext(), Matchers.is(true));
        }

    }

    @Test
    public void canFetchNoneStandardTableTypes_withPostgresOnly() throws Exception  {
        final DBType type = getType();
        if (Postgres.DB_TYPE.equals(type)) {
            //works only for PostgreSQL where materialized views are part of the none standard (TABLE,VIEW) table type
            //MATERIALIZED VIEW
            // given
            try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase(), EXECUTION_MONITOR)) {
                //create materialized view
                final DefaultDBTable createdView = new DefaultDBTable("materialized_user_view", "");
                final DBSQLDialect d = session.getDialect();
                final String s = "CREATE MATERIALIZED VIEW " + d.createFullName(createdView) + " AS SELECT 1 AS MYCOL";
                session.getAgent(DBStructureManipulator.class).executeStatements(EXECUTION_MONITOR, new SQLCommand(s));

                // when
                final DBMetadataReader metadataReader = session.getAgent(DBMetadataReader.class);
                final List<DBSchema> dbSchemas = metadataReader.getDBSchemas(EXECUTION_MONITOR);

                // then
                final String schemaName = expectedSchemaName();

                final DBSchema dbSchema = dbSchemas.stream()
                    .filter(schema -> schemaName.equals(schema.getName().toUpperCase())).findAny().orElse(null);

                assertThat(dbSchema, Matchers.notNullValue());

                //fetch the children first to populate the views
                dbSchema.fetchChildren(EXECUTION_MONITOR);

                // has view "materialized_user_view"
                final List<DBView> viewsWithMatchingName = new ArrayList<>();
                dbSchema.getViews().forEach(v -> {
                    //check if the view exists
                    if (createdView.getName().equalsIgnoreCase(v.getName())) {
                        //check that the type is different from standard TABLE and VIEW
                        assertThat(v.getTypeName().get(), Matchers.equalToIgnoringCase("MATERIALIZED VIEW"));
                        viewsWithMatchingName.add(v);
                    }
                });
                assertThat(viewsWithMatchingName, Matchers.hasSize(1));
            }
        }
    }

}
