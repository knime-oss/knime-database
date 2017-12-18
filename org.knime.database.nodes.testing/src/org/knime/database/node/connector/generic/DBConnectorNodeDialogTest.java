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

package org.knime.database.node.connector.generic;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.util.HashMap;
import java.util.Map;

import javax.swing.JFrame;

import org.junit.Ignore;
import org.junit.Test;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication.AuthenticationType;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.api.session.KNIMEDBProperties;
import org.knime.database.node.AbstractNodeDialogTest;
import org.knime.database.node.connector.generic.DBConnectorNodeDialog;
import org.knime.database.node.connector.generic.DBConnectorNodeFactory;
import org.knime.database.node.connector.generic.DBSessionSettings;

@SuppressWarnings("javadoc")
public class DBConnectorNodeDialogTest extends AbstractNodeDialogTest<DBConnectorNodeDialog> {

	@Override
	public DBConnectorNodeDialog createNodeDialog() {
		final DBConnectorNodeFactory factory = new DBConnectorNodeFactory();
		assertTrue(factory.hasDialog());
		return (DBConnectorNodeDialog) factory.createNodeDialogPane();
	}

	@Test
	public void canCreateDialogPane() {
		final DBConnectorNodeDialog dialogPane = createNodeDialog();
		assertNotNull(dialogPane);
	}

	@Test
	@Ignore("For a manual testing only!")
	public void showDialogPane() throws InterruptedException, NotConfigurableException {

		final DBConnectorNodeDialog dialog = createNodeDialog();

		final NodeSettings settings = new NodeSettings("some_key");
		final DBSessionSettings sessionSettings = new DBSessionSettings();
		sessionSettings.setDBTypeName("h2");
		sessionSettings.setDriverName("driver");
		sessionSettings.setDBUrl("jdbc:h2:mem:test");

		final KNIMEDBProperties knimedbProperties = KNIMEDBProperties.DEFAULT_PROPERTIES;
		sessionSettings.setAdvancedProperties(knimedbProperties.asMap());

		final Map<String, String> jdbcProperties = new HashMap<>();
		jdbcProperties.put("some_key", "some_value");
		sessionSettings.setJdbcProperties(jdbcProperties);

		sessionSettings.saveSettingsTo(settings);

		final SettingsModelAuthentication modelAuthentication = new SettingsModelAuthentication("authentication", AuthenticationType.USER_PWD);
		modelAuthentication.saveSettingsTo(settings);

		final PortObjectSpec[] specs = new PortObjectSpec[0];
		dialog.loadSettingsFrom(settings, specs);

		final JFrame frame = new JFrame();
		frame.setTitle(" DBConnectorNodeModelDialog");
		frame.setSize(400, 500);
		frame.setLocationRelativeTo(null);
		frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

		frame.add(dialog.getPanel());

		frame.setVisible(true);
		Thread.sleep(600_000);
	}

}
