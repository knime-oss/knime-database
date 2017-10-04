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

package org.knime.database.session;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;

import java.util.Collection;

import org.junit.Test;
import org.knime.database.api.DBSessionProvider;
import org.knime.database.api.DBType;

public class DBSessionProviderRegistryTest {

	@Test
	public void testSession() {
		final DBSessionProviderRegistry registry = DBSessionProviderRegistry.getInstance();
		final Collection<DBType> dbTypes = registry.getRegisteredDBTypes();
		assertFalse(dbTypes.isEmpty());
		for (final DBType dbType : dbTypes) {
			final Collection<DBSessionProvider> collection = registry.get(dbType);
			assertNotNull(collection);
			assertFalse(collection.isEmpty());
			assertNotNull(registry.getDefault(dbType));
		}
	}
}
