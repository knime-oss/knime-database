/*
 * ------------------------------------------------------------------------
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
 * ------------------------------------------------------------------------
 */

package org.knime.database.agent.reader;

import static org.knime.database.connection.DBConnectionManagerAttributes.ATTRIBUTE_TIME_ZONE;
import static org.knime.database.connection.DBConnectionManagerAttributes.ATTRIBUTE_TRANSACTION_ENABLED;
import static org.knime.database.testing.framework.DatabaseRegistry.getH2Builder;
import static org.knime.database.testing.framework.util.DBTestHelper.EXECUTION_MONITOR;
import static org.knime.database.testing.framework.util.DBTestHelper.FILE_STORE_FACTORY_CREATOR;

import java.sql.SQLException;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import org.hamcrest.CoreMatchers;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.knime.core.data.DataRow;
import org.knime.database.SQLQuery;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.agent.metadata.impl.DefaultDBMetadataReader;
import org.knime.database.agent.reader.impl.DefaultDBReader;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.connection.impl.DBConnectionManager;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.extension.h2.H2;
import org.knime.database.session.DBSession;
import org.knime.database.session.DBSessionReference;
import org.knime.database.testing.framework.AbstractDBTest;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;

/**
 *
 * @author Mor Kalla
 */
@SuppressWarnings({"javadoc", "deprecation"})
public class DBReaderDBTest extends AbstractDBTest {

    @Mock
    private AttributeValueRepository m_attributeValues;

    @Mock
    private DBSession m_session;

    @Mock
    private DBConnectionManager m_dbConnectionManager;

    @Mock
    private DBSQLDialect m_dialect;

    @Before
    public void setUp() throws SQLException {
        MockitoAnnotations.initMocks(this);
        setDatabase(getH2Builder().build());
    }

    @Test
    public void canReadDataFromH2DB() throws Exception {

        // given
        final String initScript = "CREATE TABLE USERS(username VARCHAR (256)); "
            + "INSERT INTO USERS(username) VALUES ('John'); " + "INSERT INTO USERS(username) VALUES ('Sarah')";
        setDatabase(getH2Builder().withInitialScript(initScript).build());

        Mockito.when(m_dbConnectionManager.getConnection(EXECUTION_MONITOR)).thenReturn(getDatabase().connect());

        Mockito.when(m_session.getConnectionProvider()).thenReturn(m_dbConnectionManager);
        Mockito.when(m_session.getDialect()).thenReturn(m_dialect);
        final DBSessionReference sessionReference = new DBSessionReference() {
            @Override
            public boolean isReferentInitialized() {
                return true;
            }

            @Override
            public DBSession get() {
                return m_session;
            }
        };
        final DBMetadataReader metadataReader = new DefaultDBMetadataReader(sessionReference);
        Mockito.when(m_session.getAgent(DBMetadataReader.class)).thenReturn(metadataReader);
        Mockito.when(m_attributeValues.get(ATTRIBUTE_TIME_ZONE)).thenReturn(ZoneId.of("UTC"));
        Mockito.when(m_attributeValues.get(ATTRIBUTE_TRANSACTION_ENABLED)).thenReturn(true);
        Mockito.when(m_session.getAttributeValues()).thenReturn(m_attributeValues);
        Mockito.when(m_session.getAgent(DBReader.class)).thenReturn(new DefaultDBReader(sessionReference));

        Mockito.when(m_dialect.getUnqualifiedColumnName("USERNAME")).thenReturn("USERNAME");

        final DBReader dbReader = m_session.getAgent(DBReader.class);
        final SQLQuery sqlQuery = new SQLQuery("SELECT username FROM users");

        final ReaderFunction<List<String>> function = dbRowOutput -> {
            final List<String> dataRowList = new ArrayList<>();

            //test that multiple calls to hasNext() have no effect
            dbRowOutput.hasNext();
            dbRowOutput.hasNext();

            while (dbRowOutput.hasNext()) {
                final DataRow dataRow = dbRowOutput.next();
                dataRowList.add(dataRow.getCell(0).toString());
            }

            //test that a call to hasNext() after reading all rows has no effect
            dbRowOutput.hasNext();
            return dataRowList;
        };

        // when
        final List<String> dataRowList =
            dbReader.read(EXECUTION_MONITOR, FILE_STORE_FACTORY_CREATOR, function, sqlQuery,
                DBTypeMappingRegistry.getInstance().getDBTypeMappingService(H2.DB_TYPE)
                .newDefaultExternalToKnimeMappingConfiguration());

        // then
        Assert.assertThat(dataRowList, CoreMatchers.hasItems("John", "Sarah"));

    }

}
