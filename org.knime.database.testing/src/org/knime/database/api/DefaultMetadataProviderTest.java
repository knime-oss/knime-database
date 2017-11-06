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

package org.knime.database.api;

import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.HashSet;

import org.junit.Assert;
import org.junit.Ignore;
import org.junit.Test;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.api.impl.DBTableName;
import org.knime.database.metadata.model.DBMetadata;
import org.knime.database.metadata.model.DBSchema;
import org.knime.database.metadata.model.DBTable;
import org.knime.database.metadata.model.DBView;
import org.knime.database.structure.CreateTableParameters;
import org.knime.database.structure.DBColumn;
import org.knime.database.structure.DBKey;
import org.knime.database.structure.DBStructureManipulator;
import org.knime.database.test.AbstractParametrizedDBTest;
import org.knime.database.test.DBSessionTestHelper;
import org.knime.database.test.Database;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
@SuppressWarnings("javadoc")
public class DefaultMetadataProviderTest extends AbstractParametrizedDBTest {


	/**Constructor for class DefaultMetadataProviderTest.
	 * @param testsetName
	 * @param database
	 */
	public DefaultMetadataProviderTest(final String testsetName, final Database<?> database) {
		super(testsetName, database);
	}

	@Test
	public void test() {
		assertTrue(true);
	}

	@Test
	@Ignore
	public void canFetchMetadata() throws Exception {

		try (final CloseableDBSession session = DBSessionTestHelper.createDBSession(m_database)){
			final DBMetadataProvider metadataProvider = session.getDBMetadataProvider();

			final ExecutionMonitor executionMonitor = new ExecutionMonitor();

			final DBTableName table = new DBTableName("users", "");
			final DBColumn userIdColumn = new DBColumn("userid", "INTEGER", false);
			final DBColumn userNameColumn = new DBColumn("username", "varchar(20)", false);
			final DBColumn[] dbColumns =  new DBColumn[] { userIdColumn, userNameColumn };

			final CreateTableParameters tableParameters = CreateTableParameters.builder(table, dbColumns,
					new DBKey[] {new DBKey("primarykey",new HashSet<>(Arrays.asList(userIdColumn)), true)}).build();

			final DBStructureManipulator structureManipulator = session.getDBStructureManipulator();
			structureManipulator.createTable(executionMonitor, tableParameters);

			metadataProvider.refresh(executionMonitor);
			final DBMetadata metadata = metadataProvider.getMetadata();

			Assert.assertNotNull(metadata);

			System.out.println("---------------------------------------------");
			System.out.println("DBNAME: " + metadata.getDatabaseName());
			for (final DBSchema schema : metadata.getSchemas()) {
				System.out.println("\tschema: "+schema.getName());
				for (final DBTable dbtable : schema.getTables()) {
					System.out.println("\t\t table: "+dbtable.getName());
				}
				for (final DBView view : schema.getViews()) {
					System.out.println("\t\t view: "+view.getName());
				}
			}
			System.out.println("---------------------------------------------");

		}

	}

}
