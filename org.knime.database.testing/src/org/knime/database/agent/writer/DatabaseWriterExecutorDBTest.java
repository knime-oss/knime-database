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
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.streamable.RowInput;
import org.knime.database.SQLCommand;
import org.knime.database.agent.writer.impl.DefaultDBWriter;
import org.knime.database.agent.writer.impl.DefaultDMLStatusSender;
import org.knime.database.agent.writer.impl.DefaultDatabaseWriterExecutor;
import org.knime.database.agent.writer.impl.ExecutionData;
import org.knime.database.agent.writer.impl.FillProperties;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.extension.h2.H2;
import org.knime.database.testing.framework.AbstractDBTest;
import org.knime.database.testing.framework.db.H2Database;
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
@SuppressWarnings({"javadoc"})
public class DatabaseWriterExecutorDBTest extends AbstractDBTest {

    @Rule
    public MockitoRule m_mockitoRule = MockitoJUnit.rule();

    @Mock
    private ExecutionData m_executionData;

    @Mock
    private RowInput m_rowInput;

    private FillProperties m_fillProperties;

    private AttributeValueRepository m_attributeValues;

    private ExecutionMonitor m_executionMonitor;

    private Connection m_connection;

    private void initCommonParameters(final DataTableFromCSV dataTableFromCSV) throws InterruptedException {
        final List<DataRow> dataRowList = dataTableFromCSV.getDataRows();
        final DataTableSpec dataTableSpec = dataTableFromCSV.getDataTableSpec();

        Mockito.when(m_rowInput.getDataTableSpec()).thenReturn(dataTableSpec);
        Mockito.when(m_rowInput.poll()).thenAnswer(AdditionalAnswers.returnsElementsOf(dataRowList));

        m_attributeValues =
            AttributeValueRepository.builder().withAttributeCollection(DefaultDBWriter.ATTRIBUTES).build();
        m_executionMonitor = new ExecutionMonitor();
    }

    @Test
    public void canExecuteInsertQueryToDatabase_whenFailOnErrorIsFalse() throws InvalidSettingsException, IOException,
        SQLException, InterruptedException, CanceledExecutionException, ExecutionException {

        // given
        final String script =
            "CREATE TABLE \"users\" (userid NUMBER(8), username VARCHAR(20) UNIQUE, CONSTRAINT users_pk PRIMARY KEY (userid))";
        setDatabase(H2Database.builder().withInitialScript(script).build());

        m_connection = getDatabase().connect();
        final DataTableFromCSV dataTableFromCSV =
            createDataTableMockFromCSV(DB_WRITER_EXECUTOR_CSV_PATH + "singleInsertWithProblem.csv");
        initCommonParameters(dataTableFromCSV);
        m_executionData = new ExecutionData(m_connection, m_executionMonitor, 1, false,
            new SQLCommand("INSERT INTO \"users\" (username, userid) VALUES (? , ? )"), m_attributeValues);

        m_fillProperties = new FillProperties(m_rowInput, -1L, null, getKnimeToExternalMapping());

        final DefaultDatabaseWriterExecutor databaseWriterExecutor = new DefaultDatabaseWriterExecutor();

        final DefaultDMLStatusSender dmlStatusSender = new DefaultDMLStatusSender();

        // when
        databaseWriterExecutor.execute(m_executionData, m_fillProperties, dmlStatusSender);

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
        setDatabase(H2Database.builder().withInitialScript(script).build());

        m_connection = getDatabase().connect();
        final DataTableFromCSV dataTableFromCSV =
            createDataTableMockFromCSV(DB_WRITER_EXECUTOR_CSV_PATH + "singleInsertWithProblem.csv");
        initCommonParameters(dataTableFromCSV);
        m_executionData = new ExecutionData(m_connection, m_executionMonitor, 1, true,
            new SQLCommand("INSERT INTO users (username, userid) VALUES (? , ? )"), m_attributeValues);

        m_fillProperties = new FillProperties(m_rowInput, -1L, null, getKnimeToExternalMapping());

        final DefaultDatabaseWriterExecutor databaseWriterExecutor = new DefaultDatabaseWriterExecutor();

        final DefaultDMLStatusSender dmlStatusSender = new DefaultDMLStatusSender();

        // when
        try {
            databaseWriterExecutor.execute(m_executionData, m_fillProperties, dmlStatusSender);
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
        setDatabase(H2Database.builder().withInitialScript(script).build());

        m_connection = getDatabase().connect();
        final DataTableFromCSV dataTableFromCSV =
            createDataTableMockFromCSV(DB_WRITER_EXECUTOR_CSV_PATH + "singleInsertWithProblem.csv");
        initCommonParameters(dataTableFromCSV);
        m_executionData = new ExecutionData(m_connection, m_executionMonitor, 1, true,
            new SQLCommand("INSERT INTO users (username, userid) VALUES (? , ? )"), m_attributeValues);

        m_fillProperties = new FillProperties(m_rowInput, -1L, null, getKnimeToExternalMapping());

        final DefaultDatabaseWriterExecutor databaseWriterExecutor = new DefaultDatabaseWriterExecutor();

        final DefaultDMLStatusSender dmlStatusSender = new DefaultDMLStatusSender();

        // when
        databaseWriterExecutor.execute(m_executionData, m_fillProperties, dmlStatusSender);

    }

    private DataTypeMappingConfiguration<SQLType> getKnimeToExternalMapping() {
        return DBTypeMappingRegistry.getInstance().getDBTypeMappingService(H2.DB_TYPE)
            .newDefaultKnimeToExternalMappingConfiguration();
    }

}
