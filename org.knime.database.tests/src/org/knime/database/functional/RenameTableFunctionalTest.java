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
        final ExecutionMonitor executionMonitor = new ExecutionMonitor();
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(database, executionMonitor)) {

            final DefaultDBTable sourceTable = new DefaultDBTable("users");
            final DefaultDBTable targetTable = new DefaultDBTable("tmp");

            try (Connection connection = session.getConnectionProvider().getConnection(executionMonitor);
                    Statement stmt = connection.createStatement()) {
                stmt.execute(
                    String.format("CREATE TABLE %s (userid INTEGER)", session.getDialect().createFullName(sourceTable)));
                stmt.execute(String.format("INSERT INTO %s VALUES(1)", session.getDialect().createFullName(sourceTable)));
            }

            // when
            final DBStructureManipulator structureManipulator = session.getAgent(DBStructureManipulator.class);

            structureManipulator.renameTable(executionMonitor, sourceTable, targetTable);
            final boolean tableExist =
                session.getAgent(DBMetadataReader.class).isExistingTable(executionMonitor, targetTable);

            // then
            Assert.assertTrue(tableExist);
        }
    }
}
