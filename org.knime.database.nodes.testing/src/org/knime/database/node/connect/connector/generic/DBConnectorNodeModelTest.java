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
import static org.hamcrest.Matchers.nullValue;
import static org.junit.Assert.assertThat;

import org.junit.Test;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.node.AbstractNodeModelTest;

@SuppressWarnings("javadoc")
public class DBConnectorNodeModelTest extends AbstractNodeModelTest<DBConnectorNodeModel> {

	@Override
	protected DBConnectorNodeModel createNodeModel() {
		final DBConnectorNodeFactory factory = new DBConnectorNodeFactory();
		return factory.createNodeModel();
	}

	@Test
	public void canConfigureAfterCreation() throws Throwable {
		// when
		final PortObjectSpec[] actual = m_nodeModelInvoker.configureModel(new PortObjectSpec[0]);

		// then
		assertThat(actual, arrayWithSize(1));
		assertThat(actual[0], nullValue());
	}

}
