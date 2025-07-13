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

package org.knime.database.stucture;

import static java.lang.Boolean.FALSE;
import static java.lang.Boolean.TRUE;
import static org.hamcrest.CoreMatchers.is;
import static org.junit.Assert.assertThat;
import static org.knime.database.testing.framework.DatabaseRegistry.getH2Builder;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.HashSet;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.SQLQuery;
import org.knime.database.agent.DBAgentRegistry;
import org.knime.database.agent.ddl.DBStructureManipulator;
import org.knime.database.agent.ddl.DropTableParameters;
import org.knime.database.agent.ddl.impl.DefaultDBStructureManipulator;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.connection.ConnectionProvider;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBSQLDialectFactory;
import org.knime.database.dialect.DBSQLDialectFactoryParameters;
import org.knime.database.dialect.DBSQLDialectRegistry;
import org.knime.database.dialect.DBUniqueConstraint;
import org.knime.database.extension.h2.H2;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.session.DBSession;
import org.knime.database.session.DBSessionReference;
import org.knime.database.testing.framework.AbstractDBTest;
import org.knime.database.testing.framework.validator.DBValidator;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

/**
 *
 * @author Viktor Buria
 */
@SuppressWarnings({"javadoc", "deprecation"})
public class DefaultDBStructureManipulatorDBTest extends AbstractDBTest {

    private static final String CREATE_TABLE_SCRIPT =
        "CREATE TABLE PUBLIC.TEST_TABLE (COL1 INTEGER NOT NULL, COL2 CHAR(25), "
            + "COL3 VARCHAR(25) NOT NULL, COL4 DATE, PRIMARY KEY (COL1))";

    @Rule
    public MockitoRule m_mockitoRule = MockitoJUnit.rule();

    @Mock
    private ExecutionMonitor m_executionMonitor;

    private DBSessionReference m_sessionReference;

    @Before
    public void setUp() {
        final DBSQLDialectFactory dialectFactory = DBSQLDialectRegistry.getInstance().getDefaultFactoryFor(H2.DB_TYPE);
        final DBSession session = Mockito.mock(DBSession.class);
        final var factory = DBAgentRegistry.getInstance().getFactory(H2.DB_TYPE, DBStructureManipulator.class);
        final var attributeValueRepositoryBuilder = AttributeValueRepository.builder();
        attributeValueRepositoryBuilder.withAttributeCollection(factory.getAttributes(DBStructureManipulator.class));
        final AttributeValueRepository attributeValues =
                attributeValueRepositoryBuilder.withAttributeCollection(dialectFactory.getAttributes()).build();
        Mockito.when(session.getAttributeValues()).thenReturn(attributeValues);
        final DBSessionReference sessionReference = new DBSessionReference() {
            @Override
            public boolean isReferentInitialized() {
                return true;
            }

            @Override
            public DBSession get() {
                return session;
            }
        };
        final DBSQLDialect dialect = dialectFactory.createDialect(new DBSQLDialectFactoryParameters(sessionReference));
        Mockito.when(session.getDialect()).thenReturn(dialect);
        m_sessionReference = sessionReference;
    }

    private DefaultDBStructureManipulator createStructureManipulator(final ConnectionProvider connectionProvider) {
        final DBSessionReference sessionReference = m_sessionReference;
        Mockito.when(sessionReference.get().getConnectionProvider()).thenReturn(connectionProvider);
        return new DefaultDBStructureManipulator(sessionReference);
    }

    @Test
    public void canDropTable() throws CanceledExecutionException, SQLException {
        // given
        setDatabase(getH2Builder().withInitialScript(CREATE_TABLE_SCRIPT).build());
        assertThat(getValidator().hasTable("TEST_TABLE"), is(TRUE));

        final DBStructureManipulator structureManipulator =
            createStructureManipulator(getDatabase().connectionProvider());
        final DefaultDBTable table = new DefaultDBTable("TEST_TABLE", "PUBLIC");
        final DropTableParameters parameters = new DropTableParameters(table, false);

        // when
        structureManipulator.dropTable(m_executionMonitor, parameters);

        // then
        assertThat(getValidator().hasTable("TEST_TABLE"), is(FALSE));
    }

    @Test
    public void canCreateTable() throws Exception {
        // given
        setDatabase(getH2Builder().build());
        assertThat(getValidator().hasTable("TEST_TABLE"), is(FALSE));

        final DefaultDBStructureManipulator structureManipulator =
            createStructureManipulator(getDatabase().connectionProvider());

        final DefaultDBTable table = new DefaultDBTable("TEST_TABLE", "PUBLIC");
        final DBColumn[] columns = new DBColumn[]{new DBColumn("user_name", "VARCHAR(250)", true)};
        final DBUniqueConstraint[] keys = new DBUniqueConstraint[]{};

        final CreateTableParameters tableParameters = CreateTableParameters.builder(table, columns, keys).build();

        // when
        structureManipulator.createTable(m_executionMonitor, tableParameters);

        // then
        getValidator().hasTable("TEST_TABLE");
        getValidator().verifyMetadata(metadata -> {
            try (ResultSet rs = metadata.getColumns(null, null, "TEST_TABLE", null)) {
                assertThat(rs.next(), is(TRUE));
                assertThat(rs.getString(DBValidator.COLUMN_NAME), is("user_name"));
                assertThat(rs.getString(DBValidator.TYPE_NAME), is("CHARACTER VARYING"));
                assertThat(rs.getInt(DBValidator.COLUMN_SIZE), is(250));
                assertThat(rs.getBoolean(DBValidator.NULLABLE), is(FALSE));
                assertThat(rs.next(), is(FALSE));
            }
        });
    }

    @Test
    public void canCreateTableWithPK() throws Exception {
        // given
        setDatabase(getH2Builder().build());
        assertThat(getValidator().hasTable("TEST_TABLE"), is(FALSE));

        final DefaultDBStructureManipulator structureManipulator =
            createStructureManipulator(getDatabase().connectionProvider());

        final DefaultDBTable table = new DefaultDBTable("TEST_TABLE", "PUBLIC");
        final DBColumn[] columns = new DBColumn[]{new DBColumn("user_name", "VARCHAR(250)", true)};
        final DBUniqueConstraint[] keys = {new DBUniqueConstraint("pk", new HashSet<>(Arrays.asList(columns)), true)};
        final CreateTableParameters tableParameters = CreateTableParameters.builder(table, columns, keys).build();

        // when
        structureManipulator.createTable(m_executionMonitor, tableParameters);

        // then
        assertThat(getValidator().hasTable("TEST_TABLE"), is(TRUE));
        getValidator().verifyMetadata(metadata -> {
            try (ResultSet rs = metadata.getPrimaryKeys(null, null, "TEST_TABLE")) {
                assertThat(rs.next(), is(TRUE));
                assertThat(rs.getString(DBValidator.PK_NAME), is("pk"));
                assertThat(rs.getString(DBValidator.TABLE_NAME), is("TEST_TABLE"));
                assertThat(rs.getString(DBValidator.COLUMN_NAME), is("user_name"));
                assertThat(rs.next(), is(FALSE));
            }
        });
    }

    @Test
    public void canCreateTemporaryTable() throws Exception {
        // given
        setDatabase(getH2Builder().build());
        assertThat(getValidator().hasTable("TEST_TABLE"), is(FALSE));

        final DefaultDBStructureManipulator structureManipulator =
            createStructureManipulator(getDatabase().connectionProvider());

        final DefaultDBTable table = new DefaultDBTable("TEMP_TABLE", "PUBLIC");
        final DBColumn[] columns = new DBColumn[]{new DBColumn("user_name", "VARCHAR(250)", true)};
        final DBUniqueConstraint[] keys = new DBUniqueConstraint[0];
        final CreateTableParameters tableParameters =
            CreateTableParameters.builder(table, columns, keys).withTemporary(true).build();

        // when
        structureManipulator.createTable(m_executionMonitor, tableParameters);

        // then
        assertThat(getValidator().hasTable("TEMP_TABLE"), is(TRUE));
    }

    @Test
    public void canCreateTableWithIfNotExists() throws Exception {
        // given
        setDatabase(getH2Builder().withInitialScript(CREATE_TABLE_SCRIPT).build());
        assertThat(getValidator().hasTable("TEST_TABLE"), is(TRUE));

        final DefaultDBStructureManipulator structureManipulator =
            createStructureManipulator(getDatabase().connectionProvider());

        final DefaultDBTable table = new DefaultDBTable("TEMP_TABLE", "PUBLIC");
        final DBColumn[] columns = new DBColumn[]{new DBColumn("user_name", "VARCHAR(250)", true)};
        final DBUniqueConstraint[] keys = new DBUniqueConstraint[0];
        final CreateTableParameters tableParameters =
            CreateTableParameters.builder(table, columns, keys).withIfNotExists(true).build();

        // when
        structureManipulator.createTable(m_executionMonitor, tableParameters);

        // then
        assertThat(getValidator().hasTable("TEMP_TABLE"), is(TRUE));
    }

    @Test
    public void canCreateTableWithAdditionalSQLStatement() throws Exception {
        // given
        setDatabase(getH2Builder().build());
        assertThat(getValidator().hasTable("TEST_TABLE"), is(FALSE));

        final DefaultDBStructureManipulator structureManipulator =
            createStructureManipulator(getDatabase().connectionProvider());

        final DefaultDBTable table = new DefaultDBTable("TEMP_TABLE", "PUBLIC");
        final DBColumn[] columns = new DBColumn[]{new DBColumn("user_name", "VARCHAR(250)", true)};
        final DBUniqueConstraint[] keys = new DBUniqueConstraint[0];
        final CreateTableParameters tableParameters =
            CreateTableParameters.builder(table, columns, keys).withAdditionalSQLStatement("; SELECT 1").build();

        // when
        structureManipulator.createTable(m_executionMonitor, tableParameters);

        // then
        assertThat(getValidator().hasTable("TEMP_TABLE"), is(TRUE));
    }

    @Test
    public void canCreateTableAsSelect() throws Exception {
        // given
        setDatabase(getH2Builder().withInitialScript(CREATE_TABLE_SCRIPT).build());
        assertThat(getValidator().hasTable("TEST_TABLE"), is(TRUE));

        final DefaultDBStructureManipulator structureManipulator =
            createStructureManipulator(getDatabase().connectionProvider());

        final DefaultDBTable table = new DefaultDBTable("CREATE_AS_SELECT_TABLE", "PUBLIC");
        final SQLQuery query = new SQLQuery("SELECT COL1, COL2 FROM PUBLIC.TEST_TABLE");

        // when
        structureManipulator.createTableAsSelect(m_executionMonitor, table, query);

        // then
        assertThat(getValidator().hasTable("CREATE_AS_SELECT_TABLE"), is(TRUE));
        getValidator().verifyMetadata(metadata -> {
            try (ResultSet rs = metadata.getColumns(null, null, "CREATE_AS_SELECT_TABLE", null)) {
                assertThat(rs.next(), is(TRUE));
                assertThat(rs.getString(DBValidator.COLUMN_NAME), is("COL1"));
                assertThat(rs.getString(DBValidator.TYPE_NAME), is("INTEGER"));
                assertThat(rs.getBoolean(DBValidator.NULLABLE), is(TRUE));
                assertThat(rs.next(), is(TRUE));
                assertThat(rs.getString(DBValidator.COLUMN_NAME), is("COL2"));
                assertThat(rs.getString(DBValidator.TYPE_NAME), is("CHARACTER"));
                assertThat(rs.getBoolean(DBValidator.NULLABLE), is(TRUE));
                assertThat(rs.next(), is(FALSE));
            }
            try (ResultSet rs = metadata.getPrimaryKeys(null, null, "CREATE_AS_SELECT_TABLE")) {
                assertThat(rs.next(), is(FALSE));
            }
        });
    }

}
