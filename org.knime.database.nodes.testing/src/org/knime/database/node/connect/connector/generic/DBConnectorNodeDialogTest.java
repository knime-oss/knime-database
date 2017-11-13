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

package org.knime.database.node.connect.connector.generic;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import javax.swing.JFrame;

import org.junit.BeforeClass;
import org.junit.Ignore;
import org.junit.Test;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication.AuthenticationType;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.workflow.NodeContainer;
import org.knime.core.node.workflow.NodeContext;
import org.knime.database.node.connect.connector.generic.domain.DBSessionSettings;
import org.mockito.Mockito;

@SuppressWarnings("javadoc")
public class DBConnectorNodeDialogTest {

	@BeforeClass
	public static void setUpContainer() {
		final NodeContainer nodeContainer = Mockito.mock(NodeContainer.class);
		NodeContext.pushContext(nodeContainer);
	}

	@Test
	public void canCreateDialogPane() {
		final DBConnectorNodeFactory factory = new DBConnectorNodeFactory();
		assertTrue(factory.hasDialog());
		final DBConnectorNodeDialog dialogPane = (DBConnectorNodeDialog) factory.createNodeDialogPane();
		assertNotNull(dialogPane);
	}

	@Test
	@Ignore("For a manual testing only!")
	public void showDialogPane() throws InterruptedException, NotConfigurableException {

		final DBConnectorNodeDialog dialog = new DBConnectorNodeDialog();

		final NodeSettings settings = new NodeSettings("some_key");
		final DBSessionSettings sessionSettings = new DBSessionSettings();
		sessionSettings.setDbTypeName("h2");
		sessionSettings.setDriverName("driver");
		sessionSettings.setDBUrl("jdbc:h2:mem:test");
		sessionSettings.saveTo(settings);

		final SettingsModelAuthentication modelAuthentication = new SettingsModelAuthentication("authentication",
				AuthenticationType.USER_PWD);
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
