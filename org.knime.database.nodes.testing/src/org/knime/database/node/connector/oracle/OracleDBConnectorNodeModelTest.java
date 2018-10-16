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

package org.knime.database.node.connector.oracle;

import static org.hamcrest.Matchers.arrayWithSize;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.Assert.assertThat;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.extension.oracle.node.connector.OracleDBConnectorNodeFactory;
import org.knime.database.extension.oracle.node.connector.OracleDBConnectorNodeModel;
import org.knime.database.node.testing.framework.NodeModelTest;

@SuppressWarnings("javadoc")
public class OracleDBConnectorNodeModelTest extends NodeModelTest<OracleDBConnectorNodeModel> {

    @Rule
    public ExpectedException m_thrown = ExpectedException.none();

    @Override
    protected NodeFactory<OracleDBConnectorNodeModel> createNodeFactory() {
        return new OracleDBConnectorNodeFactory();
    }

    @Test
    public void canCreateNode_andThrowException() throws Throwable {
        // expect
        m_thrown.expect(InvalidSettingsException.class);
        m_thrown.expectMessage(
            "Please register a compatible driver via the KNIME preference page. (For details see log file)");

        // when
        final PortObjectSpec[] configuredPortObjectsSpec = createNodeWithoutInputPorts();

        // then
        assertThat(configuredPortObjectsSpec, arrayWithSize(1));
        assertThat(configuredPortObjectsSpec[0], nullValue());
    }

}
