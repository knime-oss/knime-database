/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME AG, Zurich, Switzerland
 *  Website: http://www.knime.com; Email: contact@knime.com
 *
 *  This program is free software; you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License, Version 3, as
 *  published by the Free Software Foundation.
 *
 *  This program is distributed in the hope that it will be useful, but
 *  WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with this program; if not, see <http://www.gnu.org/licenses>.
 *
 *  Additional permission under GNU GPL version 3 section 7:
 *
 *  KNIME interoperates with ECLIPSE solely via ECLIPSE's plug-in APIs.
 *  Hence, KNIME and ECLIPSE are both independent programs and are not
 *  derived from each other. Should, however, the interpretation of the
 *  GNU GPL Version 3 ("License") under any applicable laws result in
 *  KNIME and ECLIPSE being a combined program, KNIME AG herewith grants
 *  you the additional permission to use and propagate KNIME together with
 *  ECLIPSE with only the license terms in place for ECLIPSE applying to
 *  ECLIPSE and the GNU GPL Version 3 applying for KNIME, provided the
 *  license terms of ECLIPSE themselves allow for the respective use and
 *  propagation of ECLIPSE together with KNIME.
 *
 *  Additional permission relating to nodes for KNIME that extend the Node
 *  Extension (and in particular that are based on subclasses of NodeModel,
 *  NodeDialog, and NodeView) and that only interoperate with KNIME through
 *  standard APIs ("Nodes"):
 *  Nodes are deemed to be separate and independent programs and to not be
 *  covered works.  Notwithstanding anything to the contrary in the
 *  License, the License does not apply to Nodes, you are not required to
 *  license Nodes under the License, and you are granted a license to
 *  prepare and propagate Nodes, in each case even if such Nodes are
 *  propagated with or for interoperation with KNIME.  The owner of a Node
 *  may freely choose the license terms applicable to such Node, including
 *  when such Node is propagated with or for interoperation with KNIME.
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
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.extension.oracle.Oracle;
import org.knime.database.extension.oracle.node.connector.OracleDBConnectorNodeFactory;
import org.knime.database.extension.oracle.node.connector.OracleDBConnectorNodeModel;
import org.knime.database.node.connector.ConnectorMessages;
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

        final String errorMessage;
        if (DBDriverRegistry.getInstance().getDrivers(Oracle.DB_TYPE).isEmpty()) {
            errorMessage = ConnectorMessages.EMPTY_DRIVER_LIST;
        } else {
            errorMessage = ConnectorMessages.DATABASE_HOST_IS_NOT_DEFINED;
        }

        // expect
        m_thrown.expect(InvalidSettingsException.class);
        m_thrown.expectMessage(errorMessage);

        // when
        final PortObjectSpec[] configuredPortObjectsSpec = createNodeWithoutInputPorts();

        // then
        assertThat(configuredPortObjectsSpec, arrayWithSize(1));
        assertThat(configuredPortObjectsSpec[0], nullValue());
    }

}
