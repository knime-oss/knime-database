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

package org.knime.database.metadata;

import java.util.Arrays;
import java.util.HashSet;

import org.hamcrest.Matchers;
import org.junit.Assert;
import org.junit.Test;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.agent.metadata.DBMetadataProvider;
import org.knime.database.agent.metadata.impl.model.DBTableName;
import org.knime.database.agent.metadata.model.DBMetadata;
import org.knime.database.api.structure.DBStructureManipulator;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.structure.CreateTableParameters;
import org.knime.database.structure.DBColumn;
import org.knime.database.structure.DBKey;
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

        try (final CloseableDBSession session = DBSessionTestHelper.createDBSession(m_database)) {
            final DBMetadataProvider metadataProvider = session.getDBMetadataProvider();

            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DBTableName table = new DBTableName("users", "");
            final DBColumn userIdColumn = new DBColumn("userid", "INTEGER", false);
            final DBColumn userNameColumn = new DBColumn("username", "varchar(20)", false);
            final DBColumn[] dbColumns = new DBColumn[]{userIdColumn, userNameColumn};

            final CreateTableParameters tableParameters =
                CreateTableParameters.builder(table, dbColumns, new DBKey[]{new DBKey("primarykey", new HashSet<>(Arrays.asList(userIdColumn)), true)}).build();

            final DBStructureManipulator structureManipulator = session.getDBStructureManipulator();
            structureManipulator.createTable(executionMonitor, tableParameters);

            metadataProvider.refresh(executionMonitor);
            final DBMetadata metadata = metadataProvider.getMetadata().get();

            Assert.assertNotNull(metadata);
            Assert.assertThat(metadata.getSchemas().iterator().hasNext(), Matchers.is(true));

        }

    }

}
