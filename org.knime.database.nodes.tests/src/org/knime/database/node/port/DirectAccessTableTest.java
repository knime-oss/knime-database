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

package org.knime.database.node.port;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.knime.database.node.TestConstants.EXTERNAL_TO_KNIME_MAPPING_DATA;
import static org.knime.database.node.TestConstants.KNIME_TO_EXTERNAL_MAPPING_DATA;
import static org.knime.database.node.TestConstants.TEST_SESSION_ID;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.sql.JDBCType;
import java.sql.SQLException;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.knime.core.data.DataRow;
import org.knime.core.data.DirectAccessTable;
import org.knime.core.data.DirectAccessTable.UnknownRowCountException;
import org.knime.core.data.RowKey;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.DBDataObject;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.node.testing.framework.helper.DBHelper;
import org.knime.database.node.testing.framework.helper.DataHelper;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.session.DBSession;

/**
 * Test the correct implementation of the {@link DirectAccessTable} interface in {@link DBDataPortObject}.
 *
 * @author Martin Horn, KNIME GmbH, Konstanz, Germany
 */
@SuppressWarnings("javadoc")
public class DirectAccessTableTest {

    private DBDataPortObject m_dbDataPortObject;

    @BeforeEach
    public void createTableAndDBDataPortObject() throws CanceledExecutionException, SQLException {
        DBHelper.registerDefaultDBSession();
        DBHelper.execute("CREATE TABLE user_table (userid INTEGER, username varchar(20))");
        DBHelper.execute("INSERT INTO USER_TABLE VALUES (1, 'John')");
        DBHelper.execute("INSERT INTO USER_TABLE VALUES (2, 'Anna')");
        DBHelper.execute("INSERT INTO USER_TABLE VALUES (3, 'Emma')");

        final DBDataObject dataObj = DataHelper.dbDataObjectBuilder("SELECT * FROM PUBLIC.USER_TABLE")
            .with("USERID", IntCell.TYPE, JDBCType.INTEGER).with("USERNAME", StringCell.TYPE, JDBCType.VARCHAR).build();
        m_dbDataPortObject = new DBDataPortObject(TEST_SESSION_ID, KNIME_TO_EXTERNAL_MAPPING_DATA,
            EXTERNAL_TO_KNIME_MAPPING_DATA, dataObj);
    }

    @AfterEach
    public void disposeDatabase() throws SQLException {
        DBHelper.disposeDatabase();
    }

    @Test
    public void testGetDataTableSpec() {
        assertThat("Unexpected data table spec", m_dbDataPortObject.getDataTableSpec(),
            is(m_dbDataPortObject.getData().getKNIMETableSpec()));
    }

    @Test
    public void testGetAllRows() {
        final List<DataRow> rows = m_dbDataPortObject.getRows(0, 3, new ExecutionMonitor());
        assertThat("Unexpected number of rows", rows.size(), is(3));
        assertThat("Unexpected row", rows.get(0).getCell(1).toString(), is("John"));
        assertThat("Unexpected row", rows.get(2).getCell(1).toString(), is("Emma"));
    }

    @Test
    public void testGetRowsWithOffset() {
        final List<DataRow> rows = m_dbDataPortObject.getRows(1, 2, new ExecutionMonitor());
        assertThat("Unexpected number of rows", rows.size(), is(2));
        assertThat("Unexpected row", rows.get(0).getCell(1).toString(), is("Anna"));
        assertThat("Unexpected row", rows.get(1).getCell(1).toString(), is("Emma"));

        assertThat("Wrong row key", rows.get(0).getKey(), is(RowKey.createRowKey(1L)));
    }

    @Test
    public void testGetRowsWithExceedingLength() {
        final List<DataRow> rows = m_dbDataPortObject.getRows(1, 3, new ExecutionMonitor());
        assertThat("Unexpected number of rows", rows.size(), is(2));
        assertThat("Unexpected row", rows.get(0).getCell(1).toString(), is("Anna"));
        assertThat("Unexpected row", rows.get(1).getCell(1).toString(), is("Emma"));

        assertThat("Wrong row key", rows.get(0).getKey(), is(RowKey.createRowKey(1L)));
    }

    @Test
    public void testGetRowsWithTooLargeFromIndex() {
        final List<DataRow> rows = m_dbDataPortObject.getRows(4, 3, new ExecutionMonitor());
        assertThat("Result list expected to be empty", rows.isEmpty(), is(true));
    }

    @Test
    public void testGetRowsForDBThatDoesNotSupportOffset() {
        final DBDataPortObject dbDataPortObject = new DBDataPortObject(TEST_SESSION_ID, KNIME_TO_EXTERNAL_MAPPING_DATA,
            EXTERNAL_TO_KNIME_MAPPING_DATA, m_dbDataPortObject.getData()) {

            @Override
            public DBSession getDBSession() {
                final DBSession session = super.getDBSession();
                final DBSession dbSessionMock = mock(DBSession.class);
                final DBSQLDialect dialectMock = mock(DBSQLDialect.class);
                final DBSQLDialect.DataManipulationLanguage langMock =
                    mock(DBSQLDialect.DataManipulationLanguage.class);
                when(dbSessionMock.getAgent(any())).thenAnswer(a -> session.getAgent(a.getArgument(0)));
                when(dbSessionMock.getDialect()).thenReturn(dialectMock);
                when(dialectMock.dataManipulation()).thenReturn(langMock);
                when(langMock.createLimitQueryWithOffset(any(), anyLong(), anyLong()))
                    .thenThrow(UnsupportedOperationException.class);
                when(langMock.createLimitQuery(any(), anyLong())).thenAnswer(a -> {
                    return session.getDialect().dataManipulation().createLimitQuery(a.getArgument(0), a.getArgument(1));
                });
                return dbSessionMock;
            }
        };
        final List<DataRow> rows = dbDataPortObject.getRows(1, 2, new ExecutionMonitor());
        assertThat("Unexpected number of rows", rows.size(), is(2));
        assertThat("Unexpected row", rows.get(0).getCell(1).toString(), is("Anna"));
        assertThat("Unexpected row", rows.get(1).getCell(1).toString(), is("Emma"));

        assertThat("Wrong row key", rows.get(0).getKey(), is(RowKey.createRowKey(1L)));
    }

    @Test
    public void testGetRowsOutOfBounds() {
        // when
        IndexOutOfBoundsException exception = assertThrows(IndexOutOfBoundsException.class,
            () -> m_dbDataPortObject.getRows(-1, 2, new ExecutionMonitor()));

        // then
        assertEquals("Length and/or offset can not be negative.", exception.getMessage(),
            "Should have the correct exception message");
    }

    @Test
    public void testGetRowCount() throws UnknownRowCountException {
        // when
        UnknownRowCountException exception =
            assertThrows(UnknownRowCountException.class, () -> m_dbDataPortObject.getRowCount());

        // then
        assertEquals("No row count for db table available - might be too expensive to calculate",
            exception.getMessage(), "Should have the correct exception message");
    }

}
