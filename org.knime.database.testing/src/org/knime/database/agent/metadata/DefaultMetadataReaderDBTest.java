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

package org.knime.database.agent.metadata;

import org.hamcrest.Matchers;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.DBDataObject;
import org.knime.database.DBTableSpec;
import org.knime.database.SQLQuery;
import org.knime.database.agent.metadata.impl.DefaultDBMetadataReader;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBSQLDialectFactory;
import org.knime.database.dialect.DBSQLDialectFactoryParameters;
import org.knime.database.dialect.DBSQLDialectRegistry;
import org.knime.database.extension.h2.H2;
import org.knime.database.session.DBSession;
import org.knime.database.session.DBSessionReference;
import org.knime.database.testing.framework.AbstractDBTest;
import org.knime.database.testing.framework.db.H2Database;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

/**
 *
 * @author Mor Kalla
 */
@SuppressWarnings({"javadoc"})
public class DefaultMetadataReaderDBTest extends AbstractDBTest {

    @Rule
    public MockitoRule m_mockitoRule = MockitoJUnit.rule();

    @Mock
    private ExecutionMonitor m_executionMonitor;

    private DBSQLDialect m_dialect;

    @Test
    public void canGetDBDataObject() throws Exception {

        // given
        final String script = "CREATE TABLE users (userid NUMBER(8), username VARCHAR(20))";
        setDatabase(H2Database.builder().withInitialScript(script).build());

        final DBSQLDialectFactory dialectFactory = DBSQLDialectRegistry.getInstance().getDefaultFactoryFor(H2.DB_TYPE);
        final AttributeValueRepository attributeValues = AttributeValueRepository.builder().withAttributeCollection(dialectFactory.getAttributes()).build();
        final DBSession session = Mockito.mock(DBSession.class);
        Mockito.when(session.getAttributeValues()).thenReturn(attributeValues);
        final DBSessionReference sessionReference = Mockito.mock(DBSessionReference.class);
        Mockito.when(sessionReference.get()).thenReturn(session);
        m_dialect = dialectFactory.createDialect(new DBSQLDialectFactoryParameters(sessionReference));

        // when
        final DBMetadataReader metadataReader = new DefaultDBMetadataReader(getDatabase().connectionProvider(), m_dialect);

        final SQLQuery query = new SQLQuery("SELECT * FROM users");
        final DBDataObject actual = metadataReader.getDBDataObject(m_executionMonitor, query);

        // then
        final DBTableSpec dbTableSpec = actual.getDBTableSpec();
        Assert.assertThat(dbTableSpec.getColumnCount(), Matchers.is(2));
        Assert.assertThat(dbTableSpec.getColumns()[1].getName(), Matchers.is("USERNAME"));

    }

}
