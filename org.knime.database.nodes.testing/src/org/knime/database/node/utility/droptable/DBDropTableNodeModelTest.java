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

package org.knime.database.node.utility.droptable;

import static org.hamcrest.Matchers.arrayWithSize;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThat;
import static org.junit.Assert.assertTrue;

import org.hamcrest.Matchers;
import org.junit.Test;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.config.Config;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.node.testing.framework.DBNodeModelTest;
import org.knime.database.node.testing.framework.helper.DBHelper;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.port.DBSessionPortObjectSpec;

@SuppressWarnings("javadoc")
public class DBDropTableNodeModelTest extends DBNodeModelTest<DBDropTableNodeModel> {

    @Override
    protected NodeFactory<DBDropTableNodeModel> createNodeFactory() {
        return new DBDropTableNodeFactory();
    }

    @Test
    public void canConnectToInPort() throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();

        // when
        final PortObjectSpec[] portObjectSpec = connectToInPorts(new PortObjectSpec[]{getSessionPortObjectSpec()});

        // then
        assertThat(portObjectSpec, Matchers.arrayWithSize(1));
        assertThat(portObjectSpec[0], Matchers.instanceOf(DBSessionPortObjectSpec.class));
    }

    private DBSessionPortObjectSpec getSessionPortObjectSpec() {
        return new DBSessionPortObjectSpec(getSessionID());
    }

    @Test
    public void canConfigureNode() throws Throwable {
        // given
        canConnectToInPort();

        final NodeSettings settings = new NodeSettings("node_settings");
        openConfigureDialog(settings);

        // when
        updateDialogSettings(settings);
        final PortObjectSpec[] portObjectSpec =
            closeConfiureDialog(settings, new PortObjectSpec[]{getSessionPortObjectSpec()});

        // then
        assertThat(portObjectSpec, arrayWithSize(1));
        assertThat(portObjectSpec[0], Matchers.instanceOf(DBSessionPortObjectSpec.class));
    }

    private void updateDialogSettings(final NodeSettings settings) {
        final Config tableName = settings.addConfig("tableName");
        tableName.addString("schema", "PUBLIC");
        tableName.addString("table", "USER_TABLE");

        settings.addBoolean("cascade", false);
        settings.addBoolean("failIfNotExists", false);
    }

    @Test
    @SuppressWarnings("boxing")
    public void canExecuteNode_andDropTable() throws Throwable {
        // given
        DBHelper.execute("CREATE TABLE user_table (userid INTEGER, username varchar(20))");
        assertTrue(DBHelper.hasDbTable("user_table"));

        canConfigureNode();

        // when
        final PortObject[] portObjects = executeNode(new PortObject[]{new DBSessionPortObject(getSessionID())});

        // then
        assertThat(portObjects, arrayWithSize(1));
        assertThat(portObjects[0], Matchers.instanceOf(DBSessionPortObject.class));
        final DBSessionPortObject outPortObject = (DBSessionPortObject)portObjects[0];
        assertThat(outPortObject.getSessionID(), equalTo(getSessionID()));
        assertFalse(DBHelper.hasDbTable("user_table"));
    }

}
