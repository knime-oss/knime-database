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

import org.junit.Assert;
import org.junit.Test;
import org.knime.database.metadata.model.DBMetadata;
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
	public void canFetchMetadata() throws Exception {

		try (final DBSession session = DBSessionTestHelper.createDBSession(m_database)){
			final DBMetadataProvider metadataProvider = session.getDBMetadataProvider();
			metadataProvider.refresh();
			final DBMetadata metadata = metadataProvider.getMetadata();

			Assert.assertNotNull(metadata);

			System.out.println("---------------------------------------------");
			System.out.println("DBNAME: " + metadata.getDatabaseName());
			for (final DBSchemaObject schema : metadata.getSchemas()) {
				System.out.println("\tschema: "+schema.getName());
				for (final DBTableObject table : schema.getTables()) {
					System.out.println("\t\t table: "+table.getName());
				}
				for (final DBViewObject view : schema.getViews()) {
					System.out.println("\t\t view: "+view.getName());
				}
			}
			System.out.println("---------------------------------------------");

		}

	}

}
