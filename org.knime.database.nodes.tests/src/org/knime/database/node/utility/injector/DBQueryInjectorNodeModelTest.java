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

package org.knime.database.node.utility.injector;

import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.Assert.assertThat;
import static org.junit.Assert.assertTrue;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.flowvariable.FlowVariablePortObject;
import org.knime.core.node.port.flowvariable.FlowVariablePortObjectSpec;
import org.knime.core.node.workflow.FlowVariable;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.node.testing.framework.DBNodeModelTest;
import org.knime.database.node.testing.framework.helper.DBHelper;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.port.DBSessionPortObjectSpec;
import org.knime.database.session.DBSession;

@SuppressWarnings("javadoc")
public class DBQueryInjectorNodeModelTest extends DBNodeModelTest<DBQueryInjectorNodeModel> {

    private static final String SELECT_FROM_TESTTABLE = "SELECT * FROM ";

    @Override
    protected NodeFactory<DBQueryInjectorNodeModel> createNodeFactory() {
        return new DBQueryInjectorNodeFactory();
    }

    @Test
    public void canConnectToInPort() throws Throwable {
        // given
        registerDBSession();

        final DBSessionPortObjectSpec sessionPortObjectSpec = createDBSessionPortObjectSpec();
        final DBSQLDialect dialect = sessionPortObjectSpec.getDBSession().getDialect();

        createNodeWithInputPorts(new FlowVariable("sql", createQuery(dialect)));

        // when
        final PortObjectSpec[] portObjectSpec =
            connectToInPorts(new PortObjectSpec[]{sessionPortObjectSpec, FlowVariablePortObjectSpec.INSTANCE});

        // then
        assertThat(portObjectSpec, Matchers.arrayWithSize(1));
        assertThat(portObjectSpec[0], nullValue());
    }

    @Test
    public void canConfigureNode() throws Throwable {
        // given
        canConnectToInPort();
        final DBSessionPortObjectSpec sessionPortObjectSpec = createDBSessionPortObjectSpec();
        final NodeSettings settings = new NodeSettings("node_settings");
        openConfigureDialog(settings);

        // when
        updateDialogSettings(settings);
        final PortObjectSpec[] portObjectSpec = closeConfigureDialog(settings,
            new PortObjectSpec[]{sessionPortObjectSpec, FlowVariablePortObjectSpec.INSTANCE});

        // then
        assertThat(portObjectSpec, Matchers.arrayWithSize(1));
        assertThat(portObjectSpec[0], nullValue());
    }

    @Test
    public void canExecuteNode() throws Throwable {
        // given
        canConfigureNode();
        final DBSessionPortObject sessionPortObject = createDBSessionPortObject();
        final DBSession session = sessionPortObject.getDBSession();

        DBHelper.execute(String.format("CREATE TABLE %s (userid INTEGER, username varchar(20))",
            session.getDialect().createFullName("", "user_table")));
        assertTrue(DBHelper.hasDbTable("user_table"));

        // when
        final PortObject[] portObjects =
            executeNode(new PortObject[]{sessionPortObject, FlowVariablePortObject.INSTANCE});

        // then
        assertThat(portObjects, Matchers.arrayWithSize(1));
        assertThat(portObjects[0], Matchers.instanceOf(DBDataPortObject.class));

        final DBDataPortObject dbPortObject = (DBDataPortObject)portObjects[0];
        assertThat(dbPortObject.getData().getQuery().getQuery(), is(createQuery(session.getDialect())));

    }

    private static void updateDialogSettings(final NodeSettings settings) {
        settings.addString(DBQueryInjectorNodeModel.CFG_FLOW_VAR, "sql");
    }

    private static String createQuery(final DBSQLDialect dialect) {
        return SELECT_FROM_TESTTABLE + dialect.createFullName("", "user_table");
    }
}
