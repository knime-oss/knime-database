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

package org.knime.database.node.manipulation.filter.row;

import static org.hamcrest.Matchers.arrayWithSize;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.Assert.assertThat;

import java.sql.JDBCType;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.config.ConfigWO;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.DBDataObject;
import org.knime.database.SQLQuery;
import org.knime.database.node.testing.framework.DBNodeModelTest;
import org.knime.database.node.testing.framework.helper.DBHelper;
import org.knime.database.node.testing.framework.helper.DataHelper;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;

/**
 *
 * @author Mor Kalla
 */
@SuppressWarnings("javadoc")
public class DBRowFilterNodeModelTest extends DBNodeModelTest<DBRowFilterNodeModel> {

    @Rule
    public final ExpectedException m_thrown = ExpectedException.none();

    @Override
    protected NodeFactory<DBRowFilterNodeModel> createNodeFactory() {
        return new DBRowFilterNodeFactory();
    }

    private void connectToInputPort() throws Throwable {
        registerDBSession();
        createNodeWithInputPorts();

        DBHelper.execute("CREATE TABLE USER_TABLE (USER_ID INTEGER, USER_NAME varchar(20))");

        connectToInPorts(new PortObjectSpec[]{getDataPortObjectSpec()});
    }

    @Test
    public void canConfigureNode() throws Throwable {
        // given
        connectToInputPort();

        final NodeSettings settings = new NodeSettings("node_settings");
        updateDialog(settings);

        // when
        final PortObjectSpec[] portObjectSpec =
            closeConfiureDialog(settings, new PortObjectSpec[]{getDataPortObjectSpec()});

        //then
        assertThat(portObjectSpec, arrayWithSize(1));
    }

    @Test
    public void canExecuteNode() throws Throwable {
        // given
        canConfigureNode();

        DBHelper.execute("INSERT INTO USER_TABLE VALUES(1 , 'a')");
        DBHelper.execute("INSERT INTO USER_TABLE VALUES(2 , 'b')");
        DBHelper.execute("INSERT INTO USER_TABLE VALUES(3 , 'c')");

        // when
        final PortObject[] portObjects =
            executeNode(new PortObject[]{new DBDataPortObject(getSessionID(), getDBDataObject())});

        // then
        final SQLQuery filteredQuery = ((DBDataPortObject)portObjects[0]).getData().getQuery();

        assertThat(portObjects, arrayWithSize(1));

        final Object[][] dbResult = DBHelper.executeQuery(filteredQuery.getQuery());
        assertThat(dbResult, arrayWithSize(2));
        assertThat(dbResult[0][0], equalTo(1));
        assertThat(dbResult[0][1], equalTo("a"));
        assertThat(dbResult[1][0], equalTo(3));
        assertThat(dbResult[1][1], equalTo("c"));
    }

    private static void updateDialog(final NodeSettings settings) {

        final ConfigWO conditions = settings.addConfig("conditions");
        conditions.addInt("conditionGroupCount", 1);
        conditions.addInt("conditionCount", 2);

        final ConfigWO connection1 = conditions.addConfig("condition1");
        connection1.addString("connectionOperator", "OR");
        connection1.addBoolean("group", true);

        final ConfigWO condition1 = connection1.addConfig("condition1");
        condition1.addString("fieldName", "USER_ID");
        condition1.addBoolean("group", false);
        condition1.addString("cell_class", "org.knime.core.data.def.IntCell");
        condition1.addString("conditionFilter", "defaultEqual");
        final ConfigWO condition1Model = condition1.addConfig("model");
        condition1Model.addString("value", "1");

        final ConfigWO condition2 = connection1.addConfig("condition2");
        condition2.addString("fieldName", "USER_NAME");
        condition2.addBoolean("group", false);
        condition2.addString("cell_class", "org.knime.core.data.def.StringCell");
        condition2.addString("conditionFilter", "defaultEqual");
        final ConfigWO condition2Model = condition2.addConfig("model");
        condition2Model.addString("value", "c");
    }

    private static DBDataPortObjectSpec getDataPortObjectSpec() {
        return new DBDataPortObjectSpec(getSessionID(), getDBDataObject());
    }

    private static DBDataObject getDBDataObject() {
        return DataHelper.dbDataObjectBuilder("SELECT * FROM PUBLIC.USER_TABLE")
            .with("USER_ID", IntCell.TYPE, JDBCType.INTEGER).with("USER_NAME", StringCell.TYPE, JDBCType.VARCHAR)
            .build();
    }

}
