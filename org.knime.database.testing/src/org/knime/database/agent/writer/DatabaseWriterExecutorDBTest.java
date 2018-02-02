/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME.com, Zurich, Switzerland
 *
 * You may not modify, publish, transmit, transfer or sell, reproduce,
 * create derivative works from, distribute, perform, display, or in
 * any way exploit any of the content, in whole or in part, except as
 * otherwise expressly permitted in writing by the copyright owner or
 * as specified in the license file distributed with this product.
 *
 * If you have any questions please contact the copyright holder:
 * website: www.knime.com
 * email: contact@knime.com
 * ---------------------------------------------------------------------
 */

package org.knime.database.agent.writer;

import static org.knime.database.TestResources.DB_WRITER_EXECUTOR_CSV_PATH;
import static org.knime.database.testing.framework.util.DataTableFromCSV.createDataTableMockFromCSV;

import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.ExecutionException;

import org.hamcrest.Matchers;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.streamable.RowInput;
import org.knime.database.KNIMEDBProperties;
import org.knime.database.SQLQuery;
import org.knime.database.agent.writer.impl.DefaultDMLStatusAndWarningSender;
import org.knime.database.agent.writer.impl.DefaultDatabaseWriterExecutor;
import org.knime.database.agent.writer.impl.ExecutionData;
import org.knime.database.agent.writer.impl.FillProperties;
import org.knime.database.datatype.converter.registry.DBTypeConverterRegistry;
import org.knime.database.datatype.converter.registry.impl.DefaultDBTypeConverterRegistry;
import org.knime.database.testing.framework.AbstractDBTest;
import org.knime.database.testing.framework.db.H2Database;
import org.knime.database.testing.framework.util.DataTableFromCSV;
import org.mockito.AdditionalAnswers;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
@SuppressWarnings({"javadoc", "boxing"})
public class DatabaseWriterExecutorDBTest extends AbstractDBTest {

    @Rule
    public MockitoRule m_mockitoRule = MockitoJUnit.rule();

    @Mock
    private ExecutionData m_executionData;

    @Mock
    private RowInput m_rowInput;

    private FillProperties m_fillProperties;

    private KNIMEDBProperties m_knimeDbProps;

    private ExecutionMonitor m_executionMonitor;

    private Connection m_connection;

    private void initCommonParameters(final DataTableFromCSV dataTableFromCSV) throws InterruptedException {
        final List<DataRow> dataRowList = dataTableFromCSV.getDataRows();
        final DataTableSpec dataTableSpec = dataTableFromCSV.getDataTableSpec();

        Mockito.when(m_rowInput.getDataTableSpec()).thenReturn(dataTableSpec);
        Mockito.when(m_rowInput.poll()).thenAnswer(AdditionalAnswers.returnsElementsOf(dataRowList));

        m_knimeDbProps = new KNIMEDBProperties(1, "", new SQLQuery("SELECT"));
        m_executionMonitor = new ExecutionMonitor();
    }

    @Test
    public void canExecuteInsertQueryToDatabase_whenFailOnErrorIsFalse()
        throws IOException, SQLException, InterruptedException, CanceledExecutionException, ExecutionException {

        // given
        final String script = "CREATE TABLE \"users\" (userid NUMBER(8), username VARCHAR(20) UNIQUE, CONSTRAINT users_pk PRIMARY KEY (userid))";
        m_database = H2Database.builder().withInitialScript(script).build();
        m_connection = m_database.connect();
        final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV(DB_WRITER_EXECUTOR_CSV_PATH + "singleInsertWithProblem.csv");
        initCommonParameters(dataTableFromCSV);
        m_executionData =
            new ExecutionData(m_connection, m_executionMonitor, 1, false, new SQLQuery("INSERT INTO \"users\" (username, userid) VALUES (? , ? )"));

        final DBTypeConverterRegistry dbTypeConverterRegistry = DefaultDBTypeConverterRegistry.getInstance();
        m_fillProperties = new FillProperties(dbTypeConverterRegistry, m_knimeDbProps, m_rowInput);

        final DefaultDatabaseWriterExecutor databaseWriterExecutor = new DefaultDatabaseWriterExecutor();

        final DefaultDMLStatusAndWarningSender dmlStatusAndWarningSender = new DefaultDMLStatusAndWarningSender();

        // when
        databaseWriterExecutor.execute(m_executionData, m_fillProperties, dmlStatusAndWarningSender);

        // then
        final int actualRowNumbers = m_database.getValidator().queryRowNumbers("users", "");
        Assert.assertThat(actualRowNumbers, Matchers.is(2));
    }

    @Test(expected = SQLException.class)
    public void canExecuteInsertQueryToDatabase_whenFailOnErrorIsTrue()
        throws IOException, SQLException, InterruptedException, CanceledExecutionException, ExecutionException {

        // given
        final String script = "CREATE TABLE users (userid NUMBER(8), username VARCHAR(20) UNIQUE, CONSTRAINT users_pk PRIMARY KEY (userid))";
        m_database = H2Database.builder().withInitialScript(script).build();
        m_connection = m_database.connect();
        final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV(DB_WRITER_EXECUTOR_CSV_PATH + "singleInsertWithProblem.csv");
        initCommonParameters(dataTableFromCSV);
        m_executionData = new ExecutionData(m_connection, m_executionMonitor, 1, true, new SQLQuery("INSERT INTO users (username, userid) VALUES (? , ? )"));

        final DBTypeConverterRegistry dbTypeConverterRegistry = DefaultDBTypeConverterRegistry.getInstance();
        m_fillProperties = new FillProperties(dbTypeConverterRegistry, m_knimeDbProps, m_rowInput);

        final DefaultDatabaseWriterExecutor databaseWriterExecutor = new DefaultDatabaseWriterExecutor();

        final DefaultDMLStatusAndWarningSender dmlStatusAndWarningSender = new DefaultDMLStatusAndWarningSender();

        // when
        try {
            databaseWriterExecutor.execute(m_executionData, m_fillProperties, dmlStatusAndWarningSender);
        } catch (final SQLException e) {
            // then
            final int actualRowNumbers = m_database.getValidator().queryRowNumbers("users", "");
            Assert.assertThat(actualRowNumbers, Matchers.is(0));

            throw e;
        }

    }

    @Test(expected = SQLException.class)
    public void isPreparedStatementisClosed_whenFailOnErrorIsTrue()
        throws IOException, SQLException, InterruptedException, CanceledExecutionException, ExecutionException {

        // given
        final String script = "CREATE TABLE users (userid NUMBER(8), username VARCHAR(20) UNIQUE, CONSTRAINT users_pk PRIMARY KEY (userid))";
        m_database = H2Database.builder().withInitialScript(script).build();
        m_connection = m_database.connect();
        final DataTableFromCSV dataTableFromCSV = createDataTableMockFromCSV(DB_WRITER_EXECUTOR_CSV_PATH + "singleInsertWithProblem.csv");
        initCommonParameters(dataTableFromCSV);
        m_executionData = new ExecutionData(m_connection, m_executionMonitor, 1, true, new SQLQuery("INSERT INTO users (username, userid) VALUES (? , ? )"));

        final DBTypeConverterRegistry dbTypeConverterRegistry = DefaultDBTypeConverterRegistry.getInstance();
        m_fillProperties = new FillProperties(dbTypeConverterRegistry, m_knimeDbProps, m_rowInput);

        final DefaultDatabaseWriterExecutor databaseWriterExecutor = new DefaultDatabaseWriterExecutor();

        final DefaultDMLStatusAndWarningSender dmlStatusAndWarningSender = new DefaultDMLStatusAndWarningSender();

        // when
        databaseWriterExecutor.execute(m_executionData, m_fillProperties, dmlStatusAndWarningSender);

    }

}
