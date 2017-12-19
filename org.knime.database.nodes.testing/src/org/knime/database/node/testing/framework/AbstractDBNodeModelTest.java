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

package org.knime.database.node.testing.framework;

import java.util.Collections;

import org.junit.After;
import org.knime.core.node.NodeModel;
import org.knime.core.util.Version;
import org.knime.database.api.DBType;
import org.knime.database.api.session.DBSession;
import org.knime.database.api.session.DBSessionID;
import org.knime.database.api.session.DBSessionInformation;
import org.knime.database.api.session.KNIMEDBProperties;
import org.knime.database.api.session.connection.DBConnectionProperties;
import org.knime.database.api.session.connection.JdbcProperties;
import org.knime.database.api.session.driver.DriverDefinition;
import org.knime.database.node.testing.framework.helper.DBHelper;
import org.knime.database.session.DBSessionCache;
import org.knime.database.session.DefaultDBSessionInformation;

/**
 *
 * @author Viktor Buria, KNIME AG, Zurich, Switzerland
 * @param <M>
 */
public abstract class AbstractDBNodeModelTest<M extends NodeModel> extends AbstractNodeModelTest<M> {

	/**
	 * Default Session ID for tests
	 */
	public static final DBSessionID SESSION_ID = new DBSessionID("test_h2_session");

	protected DBSession m_dbSession;

	/**
	 * Remove session from the Session Cache and drop all tables in a DB
	 *
	 * @throws Exception
	 */
	@After
	public void tearDownDBSession() throws Exception {
		deregisterDBSession();
		DBHelper.disposeDatabase();
	}

	protected void registerDBSession() throws Exception {
		deregisterDBSession();

		final DriverDefinition driverDefinition = DBHelper.DRIVER.getDriverDefinition();
		final DBConnectionProperties connProperties = new DBConnectionProperties(DBHelper.JDBC_URL, "", "");
		final KNIMEDBProperties knimeProperties = KNIMEDBProperties.DEFAULT_PROPERTIES;
		final JdbcProperties jdbcProperties = new JdbcProperties(Collections.emptyMap());
		final DBSessionInformation sessionInfo = new DefaultDBSessionInformation(DBType.H2, new Version(1, 0, 0), SESSION_ID, driverDefinition, connProperties,
				knimeProperties, jdbcProperties);

		m_dbSession = DBSessionCache.getInstance().getOrCreate(sessionInfo);
	}

	private void deregisterDBSession() throws Exception {
		if (m_dbSession != null) {
			DBSessionCache.getInstance().destroy(m_dbSession.getID());
		}
	}

}
