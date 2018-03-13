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

import java.util.Arrays;
import java.util.HashSet;

import org.hamcrest.Matchers;
import org.junit.Assert;
import org.junit.Test;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.agent.DBAgent;
import org.knime.database.agent.structuremanipulator.DBStructureManipulator;
import org.knime.database.dialect.CreateTableParameters;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBUniqueConstraint;
import org.knime.database.model.DBMetadata;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
@SuppressWarnings("javadoc")
public class DefaultMetadataProviderTest extends AbstractParametrizedDBTest {

    /**
     * Constructor for class DefaultMetadataProviderTest.
     *
     * @param testsetName
     * @param database
     */
    public DefaultMetadataProviderTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @Test
    @SuppressWarnings("boxing")
    public void canFetchMetadata() throws Exception {

        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {
            final DBAgent agent = session.getAgent();
            final DBMetadataProvider metadataProvider = agent.getDBMetadataProvider();

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DefaultDBTable table = new DefaultDBTable("users", "");
            final DBColumn userIdColumn = new DBColumn("userid", "INTEGER", false);
            final DBColumn userNameColumn = new DBColumn("username", "varchar(20)", false);
            final DBColumn[] dbColumns = new DBColumn[]{userIdColumn, userNameColumn};

            final CreateTableParameters tableParameters = CreateTableParameters
                .builder(table, dbColumns, new DBUniqueConstraint[]{new DBUniqueConstraint("primarykey", new HashSet<>(Arrays.asList(userIdColumn)), true)})
                .build();

            final DBStructureManipulator structureManipulator = agent.getDBStructureManipulator();
            structureManipulator.createTable(executionMonitor, tableParameters);

            metadataProvider.refresh(executionMonitor);
            final DBMetadata metadata = metadataProvider.getMetadata().get();

            Assert.assertNotNull(metadata);
            Assert.assertThat(metadata.getSchemas().iterator().hasNext(), Matchers.is(true));
        }

    }

}
