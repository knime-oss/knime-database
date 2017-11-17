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

package org.knime.database.node.connect.connector.generic;

import static org.hamcrest.Matchers.is;
import static org.junit.Assert.assertThat;

import java.util.Collections;
import java.util.Map;

import org.junit.Test;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettings;

@SuppressWarnings("javadoc")
public class DBSessionSettingsTest {

	@Test
	public void canSaveAndLoadSessionSettings() throws InvalidSettingsException {
		// given
		final DBSessionSettings originalSessionSettings = new DBSessionSettings();
		originalSessionSettings.setSessionID("session id");
		originalSessionSettings.setDBTypeName("db type");
		originalSessionSettings.setDriverName("driver name");
		originalSessionSettings.setDBUrl("db url");
		final Map<String, String> jdbcProperties = Collections.singletonMap("jdbc_key", "jdbc_value");
		originalSessionSettings.setJdbcProperties(jdbcProperties);
		final Map<String, String> advancedProperties = Collections.singletonMap("advanced_key", "advanced_value");
		originalSessionSettings.setAdvancedProperties(advancedProperties);

		/// when
		final NodeSettings settings = new NodeSettings("unique_key");
		originalSessionSettings.saveSettingsTo(settings);

		final DBSessionSettings actualSessionSettings = new DBSessionSettings();
		actualSessionSettings.loadSettingsFrom(settings);

		// then
		assertThat(actualSessionSettings.getSessionID(), is(originalSessionSettings.getSessionID()));
		assertThat(actualSessionSettings.getDBTypeName(), is(originalSessionSettings.getDBTypeName()));
		assertThat(actualSessionSettings.getDriverName(), is(originalSessionSettings.getDriverName()));
		assertThat(actualSessionSettings.getDBUrl(), is(originalSessionSettings.getDBUrl()));
		assertThat(actualSessionSettings.getJdbcProperties(), is(originalSessionSettings.getJdbcProperties()));
		assertThat(actualSessionSettings.getAdvancedProperties(), is(originalSessionSettings.getAdvancedProperties()));
	}

}
