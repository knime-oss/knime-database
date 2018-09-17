/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME AG, Zurich, Switzerland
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
package org.knime.database.functional;

import java.sql.Connection;
import java.sql.Statement;

import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.agent.ddl.DBStructureManipulator;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

/**
 * 
 * @author Gal Rubinstein
 */
@SuppressWarnings("javadoc")
public class RenameTableFunctionalTest extends AbstractParametrizedDBTest {

    public RenameTableFunctionalTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @Rule
    public MockitoRule m_mockitoRule = MockitoJUnit.rule();

    @Test
    public void canRenameATable() throws Exception {
        // given
        final Database<?> database = getDatabase();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(database)) {
            final ExecutionMonitor executionMonitor = new ExecutionMonitor();

            final DefaultDBTable sourceTable = new DefaultDBTable("users");
            final DefaultDBTable targetTable = new DefaultDBTable("tmp");

            try (Connection connection = session.getConnectionProvider().getConnection(executionMonitor);
                    Statement stmt = connection.createStatement()) {
                stmt.execute(
                    String.format("CREATE TABLE %s (userid INTEGER)", session.getDialect().delimitTable(sourceTable)));
                stmt.execute(String.format("INSERT INTO %s VALUES(1)", session.getDialect().delimitTable(sourceTable)));
            }

            // when
            final DBStructureManipulator structureManipulator = session.getAgent(DBStructureManipulator.class);

            structureManipulator.renameTable(executionMonitor, sourceTable, targetTable);
            final boolean tableExist =
                session.getAgent(DBMetadataReader.class).isTableExist(executionMonitor, targetTable);

            // then            
            Assert.assertTrue(tableExist);
        }
    }
}
