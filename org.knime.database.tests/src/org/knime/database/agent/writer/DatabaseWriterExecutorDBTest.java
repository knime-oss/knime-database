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

package org.knime.database.agent.writer;

import static org.knime.database.TestResources.DB_WRITER_EXECUTOR_CSV_PATH;
import static org.knime.database.connection.transaction.LocalTransaction.CompletionAction.COMMIT;
import static org.knime.database.testing.framework.DatabaseRegistry.getH2Builder;
import static org.knime.database.testing.framework.util.DBTestHelper.EXECUTION_MONITOR;
import static org.knime.database.testing.framework.util.DataTableFromCSV.createDataTableMockFromCSV;

import java.io.IOException;
import java.sql.SQLException;
import java.sql.SQLType;
import java.util.List;
import java.util.concurrent.ExecutionException;

import org.hamcrest.Matchers;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.streamable.RowInput;
import org.knime.database.SQLCommand;
import org.knime.database.agent.writer.impl.DefaultDBWriter;
import org.knime.database.agent.writer.impl.DefaultDMLStatusSender;
import org.knime.database.agent.writer.impl.DefaultDatabaseWriterExecutor;
import org.knime.database.agent.writer.impl.ExecutionData;
import org.knime.database.agent.writer.impl.FillProperties;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.connection.DBConnectionManagerAttributes;
import org.knime.database.connection.transaction.LocalTransaction;
import org.knime.database.connection.transaction.TransactionManagingConnection;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.extension.h2.H2;
import org.knime.database.session.DBSession;
import org.knime.database.testing.framework.AbstractDBTest;
import org.knime.database.testing.framework.util.DataTableFromCSV;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.mockito.AdditionalAnswers;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

/**
 *
 * @author Mor Kalla
 */
@SuppressWarnings({"javadoc", "deprecation"})
public class DatabaseWriterExecutorDBTest extends AbstractDBTest {

    @Rule
    public MockitoRule m_mockitoRule = MockitoJUnit.rule();

    @Mock
    private RowInput m_rowInput;

    private FillProperties m_fillProperties;

    private TransactionManagingConnection m_connection;

    @Mock
    private DBSession m_session;

    private void initCommonParameters(final DataTableFromCSV dataTableFromCSV) throws InterruptedException {
        final List<DataRow> dataRowList = dataTableFromCSV.getDataRows();
        final DataTableSpec dataTableSpec = dataTableFromCSV.getDataTableSpec();

        Mockito.when(m_rowInput.getDataTableSpec()).thenReturn(dataTableSpec);
        Mockito.when(m_rowInput.poll()).thenAnswer(AdditionalAnswers.returnsElementsOf(dataRowList));

        Mockito.when(m_session.getAttributeValues())
            .thenReturn(AttributeValueRepository.builder()
                .withAttributeCollections(DBConnectionManagerAttributes.getAttributes(), DefaultDBWriter.ATTRIBUTES)
                .build());
    }

    @Test
    public void canExecuteInsertQueryToDatabase_whenFailOnErrorIsFalse() throws InvalidSettingsException, IOException,
        SQLException, InterruptedException, CanceledExecutionException, ExecutionException {

        // given
        final String script =
            "CREATE TABLE \"users\" (userid NUMBER(8), username VARCHAR(20) UNIQUE, CONSTRAINT users_pk PRIMARY KEY (userid))";
        setDatabase(getH2Builder().withInitialScript(script).build());

        m_connection = getDatabase().connect();
        final DataTableFromCSV dataTableFromCSV =
            createDataTableMockFromCSV(DB_WRITER_EXECUTOR_CSV_PATH + "singleInsertWithProblem.csv");
        initCommonParameters(dataTableFromCSV);

        m_fillProperties = new FillProperties(m_rowInput, -1L, null, getKnimeToExternalMapping());

        final DefaultDatabaseWriterExecutor databaseWriterExecutor = new DefaultDatabaseWriterExecutor();

        final DefaultDMLStatusSender dmlStatusSender = new DefaultDMLStatusSender();

        // when
        try (LocalTransaction localTransaction = m_connection.beginLocalTransaction(COMMIT)) {
            final ExecutionData executionData = new ExecutionData(m_connection, localTransaction, EXECUTION_MONITOR, 1,
                false, new SQLCommand("INSERT INTO \"users\" (username, userid) VALUES (? , ? )"), m_session);
            databaseWriterExecutor.execute(executionData, m_fillProperties, dmlStatusSender);
        }

        // then
        final int actualRowNumbers = getValidator().queryRowNumbers("users", "");
        Assert.assertThat(actualRowNumbers, Matchers.is(2));
    }

    @Test(expected = SQLException.class)
    public void canExecuteInsertQueryToDatabase_whenFailOnErrorIsTrue() throws InvalidSettingsException, IOException,
        SQLException, InterruptedException, CanceledExecutionException, ExecutionException {

        // given
        final String script =
            "CREATE TABLE users (userid NUMBER(8), username VARCHAR(20) UNIQUE, CONSTRAINT users_pk PRIMARY KEY (userid))";
        setDatabase(getH2Builder().withInitialScript(script).build());

        m_connection = getDatabase().connect();
        final DataTableFromCSV dataTableFromCSV =
            createDataTableMockFromCSV(DB_WRITER_EXECUTOR_CSV_PATH + "singleInsertWithProblem.csv");
        initCommonParameters(dataTableFromCSV);

        m_fillProperties = new FillProperties(m_rowInput, -1L, null, getKnimeToExternalMapping());

        final DefaultDatabaseWriterExecutor databaseWriterExecutor = new DefaultDatabaseWriterExecutor();

        final DefaultDMLStatusSender dmlStatusSender = new DefaultDMLStatusSender();

        // when
        try (LocalTransaction localTransaction = m_connection.beginLocalTransaction(COMMIT)) {
            final ExecutionData executionData = new ExecutionData(m_connection, localTransaction, EXECUTION_MONITOR, 1,
                true, new SQLCommand("INSERT INTO users (username, userid) VALUES (? , ? )"), m_session);
            databaseWriterExecutor.execute(executionData, m_fillProperties, dmlStatusSender);
        } catch (final SQLException e) {
            // then
            final int actualRowNumbers = getValidator().queryRowNumbers("users", "");
            Assert.assertThat(actualRowNumbers, Matchers.is(0));

            throw e;
        }

    }

    @Test(expected = SQLException.class)
    public void isPreparedStatementisClosed_whenFailOnErrorIsTrue() throws InvalidSettingsException, IOException,
        SQLException, InterruptedException, CanceledExecutionException, ExecutionException {

        // given
        final String script =
            "CREATE TABLE users (userid NUMBER(8), username VARCHAR(20) UNIQUE, CONSTRAINT users_pk PRIMARY KEY (userid))";
        setDatabase(getH2Builder().withInitialScript(script).build());

        m_connection = getDatabase().connect();
        final DataTableFromCSV dataTableFromCSV =
            createDataTableMockFromCSV(DB_WRITER_EXECUTOR_CSV_PATH + "singleInsertWithProblem.csv");
        initCommonParameters(dataTableFromCSV);

        m_fillProperties = new FillProperties(m_rowInput, -1L, null, getKnimeToExternalMapping());

        final DefaultDatabaseWriterExecutor databaseWriterExecutor = new DefaultDatabaseWriterExecutor();

        final DefaultDMLStatusSender dmlStatusSender = new DefaultDMLStatusSender();

        // when
        try (LocalTransaction localTransaction = m_connection.beginLocalTransaction(COMMIT)) {
            final ExecutionData executionData = new ExecutionData(m_connection, localTransaction, EXECUTION_MONITOR, 1,
                true, new SQLCommand("INSERT INTO users (username, userid) VALUES (? , ? )"), m_session);
            databaseWriterExecutor.execute(executionData, m_fillProperties, dmlStatusSender);
        }
    }

    private static DataTypeMappingConfiguration<SQLType> getKnimeToExternalMapping() {
        return DBTypeMappingRegistry.getInstance().getDBTypeMappingService(H2.DB_TYPE)
            .newDefaultKnimeToExternalMappingConfiguration();
    }

}
