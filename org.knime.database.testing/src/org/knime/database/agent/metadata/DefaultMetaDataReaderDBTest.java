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
import org.knime.database.DBType;
import org.knime.database.SQLQuery;
import org.knime.database.agent.metadata.impl.DefaultDBMetaDataReader;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.datatype.converter.registry.DBTypeConverterRegistry;
import org.knime.database.datatype.converter.registry.impl.DefaultDBTypeConverterRegistry;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBSQLDialectParameters;
import org.knime.database.dialect.DBSQLDialectRegistry;
import org.knime.database.testing.framework.AbstractDBTest;
import org.knime.database.testing.framework.db.H2Database;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

/**
 *
 * @author Mor Kalla, KNIME AG, Zurich, Switzerland
 */
@SuppressWarnings({"javadoc", "boxing"})
public class DefaultMetaDataReaderDBTest extends AbstractDBTest {

    @Rule
    public MockitoRule m_mockitoRule = MockitoJUnit.rule();

    @Mock
    private ExecutionMonitor m_executionMonitor;

    private DBSQLDialect m_dialect;

    private DBSQLDialectParameters m_dialectParameters;

    private DBTypeConverterRegistry m_typeRegistry;

    @Test
    public void canGetDBDataObject() throws Exception {

        // given
        final String script = "CREATE TABLE users (userid NUMBER(8), username VARCHAR(20))";
        setDatabase(H2Database.builder().withInitialScript(script).build());

        m_dialect = DBSQLDialectRegistry.getInstance().getDefaultDialectFor(DBType.H2);
        m_dialectParameters = new DBSQLDialectParameters(AttributeValueRepository.builder().withAttributeCollections(m_dialect.getAttributes()).build());
        m_typeRegistry = DefaultDBTypeConverterRegistry.getInstance();

        // when
        final DBMetaDataReader metaDataReader = new DefaultDBMetaDataReader(getDatabase().connectionProvider(), m_dialect, m_dialectParameters, m_typeRegistry);

        final SQLQuery query = new SQLQuery("SELECT * FROM users");
        final DBDataObject actual = metaDataReader.getDBDataObject(m_executionMonitor, query);

        // then
        final DBTableSpec dbTableSpec = actual.getDBTableSpec();
        Assert.assertThat(dbTableSpec.getColumnCount(), Matchers.is(2));
        Assert.assertThat(dbTableSpec.getColumns()[1].getName(), Matchers.is("USERNAME"));

    }

}
