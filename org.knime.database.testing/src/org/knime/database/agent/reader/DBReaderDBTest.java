package org.knime.database.agent.reader;

import java.sql.Connection;
import java.sql.JDBCType;
import java.sql.SQLException;
import java.sql.SQLType;
import java.util.ArrayList;
import java.util.List;

import org.hamcrest.CoreMatchers;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataType;
import org.knime.core.data.blob.BinaryObjectCellFactory;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.SQLQuery;
import org.knime.database.agent.reader.impl.DefaultDBReader;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.connection.impl.DBConnectionManager;
import org.knime.database.datatype.converter.DB2KNIMETypeConverter;
import org.knime.database.datatype.converter.DB2KNIMETypeConverterFactory;
import org.knime.database.session.DBSession;
import org.knime.database.testing.framework.AbstractDBTest;
import org.knime.database.testing.framework.db.H2Database;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;

/**
 *
 * @author Mor Kalla
 */
@SuppressWarnings({"javadoc", "static-access"})
public class DBReaderDBTest extends AbstractDBTest {

    @Mock
    private DBSession m_session;

    @Mock
    private ExecutionMonitor m_executionMonitor;

    @Mock
    private DB2KNIMETypeConverterFactory m_db2KNIMETypeConverterFactory;

    @Mock
    private DB2KNIMETypeConverter m_db2KNIMETypeConverter;

    @Mock
    private Connection m_connection;

    @Mock
    private DBConnectionManager m_dbConnectionManager;

    @Before
    public void setUp() throws SQLException {
        MockitoAnnotations.initMocks(this);
        setDatabase(H2Database.builder().build());
    }

    @Test
    public void canReadDataFromH2DB() throws Exception {

        // given

        Mockito.when(
            m_db2KNIMETypeConverterFactory.getConverter(Mockito.any(), Mockito.any(), Mockito.any(), Mockito.anyInt()))
            .thenReturn(m_db2KNIMETypeConverter);

        final DataType dataType = DataType.getType(StringCell.class);
        Mockito.when(m_db2KNIMETypeConverterFactory.getKNIMEType()).thenReturn(dataType);

        final StringCell stringCellJohn = new StringCell("John");
        final StringCell stringCellSarah = new StringCell("Sarah");

        Mockito.when(m_db2KNIMETypeConverter.readValue(Mockito.any(), Mockito.anyInt())).thenReturn(stringCellJohn,
            stringCellSarah);

        final AttributeValueRepository attributeValues =
            AttributeValueRepository.builder().withAttributeCollection(DBConnectionManager.getAttributes()).build();

        final String initScript = "CREATE TABLE USER(username VARCHAR (256)); "
            + "INSERT INTO USER(username) VALUES ('John'); " + "INSERT INTO USER(username) VALUES ('Sarah')";
        setDatabase(H2Database.builder().withInitialScript(initScript).build());

        Mockito.when(m_dbConnectionManager.getConnection(m_executionMonitor)).thenReturn(getDatabase().connect());

        Mockito.when(m_session.getAgent(DBReader.class))
            .thenReturn(new DefaultDBReader(m_dbConnectionManager, attributeValues));

        final SQLType sqlType = JDBCType.VARCHAR;
        Mockito.when(m_db2KNIMETypeConverterFactory.getSupportedSQLType()).thenReturn(sqlType);

        final DB2KNIMETypeConverterFactory[] db2KNIMETypeConverterFactories = {m_db2KNIMETypeConverterFactory};
        final DBReader dbReader = m_session.getAgent(DBReader.class);
        final SQLQuery sqlQuery = new SQLQuery("SELECT username FROM user");
        final BinaryObjectCellFactory blobFactory = new BinaryObjectCellFactory();

        final ReaderFunction<List<String>> function = dbRowOutput -> {
            final List<String> dataRowList = new ArrayList<>();

            dbRowOutput.hasNext();
            dbRowOutput.hasNext();

            while (dbRowOutput.hasNext()) {
                final DataRow dataRow = dbRowOutput.next();
                dataRowList.add(dataRow.getCell(0).toString());
            }

            dbRowOutput.hasNext();
            return dataRowList;
        };

        // when
        final List<String> dataRowList =
            dbReader.readTable(function, m_executionMonitor, sqlQuery, blobFactory, db2KNIMETypeConverterFactories);

        // then

        Assert.assertThat(dataRowList, CoreMatchers.hasItems("John", "Sarah"));

    }

}
