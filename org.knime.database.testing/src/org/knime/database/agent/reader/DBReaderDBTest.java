package org.knime.database.agent.reader;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import org.hamcrest.CoreMatchers;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.knime.core.data.DataRow;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.SQLQuery;
import org.knime.database.agent.reader.impl.DefaultDBReader;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.connection.impl.DBConnectionManager;
import org.knime.database.datatype.mapping.DefaultDBTypeMappingRegistry;
import org.knime.database.dialect.DBSQLDialect;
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
@SuppressWarnings("javadoc")
public class DBReaderDBTest extends AbstractDBTest {

    @Mock
    private DBSession m_session;

    @Mock
    private ExecutionMonitor m_executionMonitor;

    @Mock
    private Connection m_connection;

    @Mock
    private DBConnectionManager m_dbConnectionManager;

    @Mock
    private DBSQLDialect m_dialect;

    @Before
    public void setUp() throws SQLException {
        MockitoAnnotations.initMocks(this);
        setDatabase(H2Database.builder().build());
    }

    @Test
    public void canReadDataFromH2DB() throws Exception {

        // given

        final AttributeValueRepository attributeValues =
            AttributeValueRepository.builder().withAttributeCollection(DBConnectionManager.getAttributes()).build();

        final String initScript = "CREATE TABLE USER(username VARCHAR (256)); "
            + "INSERT INTO USER(username) VALUES ('John'); " + "INSERT INTO USER(username) VALUES ('Sarah')";
        setDatabase(H2Database.builder().withInitialScript(initScript).build());

        Mockito.when(m_dbConnectionManager.getConnection(m_executionMonitor)).thenReturn(getDatabase().connect());

        Mockito.when(m_dbConnectionManager.getConnection(m_executionMonitor)).thenReturn(getDatabase().connect());

        Mockito.when(m_session.getAgent(DBReader.class))
            .thenReturn(new DefaultDBReader(m_dbConnectionManager, attributeValues, m_dialect));

        final DBReader dbReader = m_session.getAgent(DBReader.class);
        final SQLQuery sqlQuery = new SQLQuery("SELECT username FROM user");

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
        final List<String> dataRowList = dbReader.read(function, m_executionMonitor, sqlQuery,
            DefaultDBTypeMappingRegistry.getInstance().newDefaultExternalToKnimeMappingConfiguration());

        // then

        Assert.assertThat(dataRowList, CoreMatchers.hasItems("John", "Sarah"));

    }

}
