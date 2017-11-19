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

import static org.hamcrest.Matchers.arrayWithSize;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.Assert.assertThat;

import java.util.Optional;

import org.junit.Test;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication.AuthenticationType;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.api.DBSession;
import org.knime.database.api.DBSessionID;
import org.knime.database.api.DBType;
import org.knime.database.api.KNIMEDBProperties;
import org.knime.database.node.AbstractNodeModelTest;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.session.DBSessionCache;

@SuppressWarnings({ "javadoc" })
public class DBConnectorNodeModelTest extends AbstractNodeModelTest<DBConnectorNodeModel> {

	private static final DBSessionID H2_SESSION_ID = new DBSessionID("test_h2_session");

	@Override
	protected NodeFactory<DBConnectorNodeModel> createNodeFactory() {
		return new DBConnectorNodeFactory();
	}

	@Test
	public void canCreateNode() throws Throwable {
		// when
		final PortObjectSpec[] configuredPrtSpecs = createNode();

		// then
		assertThat(configuredPrtSpecs, arrayWithSize(1));
		assertThat(configuredPrtSpecs[0], nullValue());
	}

	@Test(expected = InvalidSettingsException.class)
	public void shouldThrowExeption_whenExecuteNodeBeforeConfig() throws Throwable {
		// given
		createNode();

		// when
		executeNode(new PortObject[] { null });
	}

	@Test
	public void canConfigureNode() throws Throwable {
		// given
		createNode();
		final NodeSettings settings = new NodeSettings("congiure_node_settings");
		openConfigureDialog(settings);

		// when
		applyH2ValidSettings(settings);
		final PortObjectSpec[] actualPortSpec = applyConfiureDialog(settings, new PortObjectSpec[0]);

		// then
		assertThat(actualPortSpec, arrayWithSize(1));
		assertThat(actualPortSpec[0], nullValue());
		assertDBSessionNotPresent();
	}

	@Test
	public void canExecuteNode() throws Throwable {
		// given
		createNode();
		final NodeSettings settings = new NodeSettings("execute_node_settings");
		openConfigureDialog(settings);
		applyH2ValidSettings(settings);
		applyConfiureDialog(settings, new PortObjectSpec[0]);

		// when
		final PortObject[] actualPorts = executeNode(new PortObject[] { null });

		// then
		assertThat(actualPorts, arrayWithSize(2));
		final DBSessionPortObject dbPortObject = (DBSessionPortObject) actualPorts[1];
		assertThat(dbPortObject.getSessionID(), equalTo(H2_SESSION_ID));
		assertDBSessionExists();
	}

	@Test
	public void canResetNode() throws Throwable {
		// given
		createNode();
		final NodeSettings settings = new NodeSettings("execute_node_settings");
		openConfigureDialog(settings);
		applyH2ValidSettings(settings);
		applyConfiureDialog(settings, new PortObjectSpec[0]);

		executeNode(new PortObject[] { null });
		assertDBSessionExists();

		// when
		resetNode(new PortObjectSpec[0]);

		// then
		assertDBSessionNotPresent();
	}

	@Test
	public void canDeleteNode() throws Throwable {
		// given
		createNode();
		final NodeSettings settings = new NodeSettings("execute_node_settings");
		openConfigureDialog(settings);
		applyH2ValidSettings(settings);
		applyConfiureDialog(settings, new PortObjectSpec[0]);

		executeNode(new PortObject[] { null });
		assertDBSessionExists();

		// when
		deleteNode();

		// then
		assertDBSessionNotPresent();
	}

	private void assertDBSessionNotPresent() {
		final Optional<DBSession> session = DBSessionCache.getInstance().get(H2_SESSION_ID);
		assertThat(session, equalTo(Optional.empty()));
	}

	private void assertDBSessionExists() {
		final DBSession session = DBSessionCache.getInstance().get(H2_SESSION_ID).get();
		assertThat(session.getID(), equalTo(H2_SESSION_ID));
	}

	private void applyH2ValidSettings(final NodeSettingsWO settings) {
		final DBSessionSettings sessionSettings = new DBSessionSettings();
		sessionSettings.setSessionID(H2_SESSION_ID.getID());
		sessionSettings.setDBTypeName(DBType.H2.getName());
		sessionSettings.setDriverName("H2 driver");
		sessionSettings.setDBUrl("jdbc:h2:mem:test");
		sessionSettings.setAdvancedProperties(KNIMEDBProperties.DEFAULT_PROPERTIES.getProperties());
		sessionSettings.saveSettingsTo(settings);

		applyAuthentication(settings);
	}

	private void applyAuthentication(final NodeSettingsWO settings) {
		final SettingsModelAuthentication authentication = new SettingsModelAuthentication(
				DBConnectorNodeModel.CONFIG_AUTHENTICATION, AuthenticationType.USER_PWD);
		authentication.setValues(SettingsModelAuthentication.AuthenticationType.USER_PWD, null, "user", "password");
		authentication.saveSettingsTo(settings);
	}

}
