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
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.Assert.assertThat;

import java.sql.JDBCType;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.InvalidSettingsException;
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
public class DBFilterRowNodeModelTest extends DBNodeModelTest<DBFilterRowNodeModel> {

    @Rule
    public final ExpectedException m_thrown = ExpectedException.none();

    @Override
    protected NodeFactory<DBFilterRowNodeModel> createNodeFactory() {
        return new DBFilterRowNodeFactory();
    }

    @Test
    public void throwException_whenValidateDialog_andNoConditions() throws Throwable {
        // given
        createNodeAndConnectToInputPort();

        final NodeSettings settings = new NodeSettings("node_settings");
        openConfigureDialog(settings);

        // expect
        m_thrown.expect(InvalidSettingsException.class);
        m_thrown.expectMessage(containsString("doesn't have conditions"));

        // when
        validateConfigureDialog(settings);
    }

    @Test
    public void throwException_whenValidateDialog_andCannotLoadCondition() throws Throwable {
        // given
        createNodeAndConnectToInputPort();

        final NodeSettings settings = new NodeSettings("node_settings");
        openConfigureDialog(settings);

        settings.addString(DBFilterRowNodeModel.KEY_DB_TYPE, "h2");

        final ConfigWO conditions = settings.addConfig(DBFilterRowNodeModel.CFG_CONDITIONS);

        // Condition
        final ConfigWO condition = conditions.addConfig("condition_1");
        condition.addInt("id", 1);

        // expect
        m_thrown.expect(InvalidSettingsException.class);
        m_thrown.expectMessage(containsString("invalid conditions"));

        // when
        validateConfigureDialog(settings);
    }

    @Test
    public void throwException_whenValidateDialog_andConditionIsInvalid() throws Throwable {
        // given
        createNodeAndConnectToInputPort();

        final NodeSettings settings = new NodeSettings("node_settings");
        openConfigureDialog(settings);

        settings.addString(DBFilterRowNodeModel.KEY_DB_TYPE, "h2");

        final ConfigWO conditions = settings.addConfig(DBFilterRowNodeModel.CFG_CONDITIONS);

        // Condition
        final ConfigWO condition = conditions.addConfig("condition_1");
        condition.addInt("id", 1);

        final ConfigWO columnSpec1 = condition.addConfig("columnSpec");
        columnSpec1.addString("name", "USER_ID");
        columnSpec1.addDataType("dataType", IntCell.TYPE);

        final ConfigWO operation1 = condition.addConfig("operation");

        final ConfigWO operator1 = operation1.addConfig("operator");
        operator1.addString("id", "equal");
        operator1.addString("name", "=");

        operation1.addStringArray("values", new String[]{"abc"});

        // expect
        m_thrown.expect(InvalidSettingsException.class);
        m_thrown.expectMessage(containsString("invalid conditions"));

        // when
        validateConfigureDialog(settings);
    }

    @Test
    public void canConfigureNode() throws Throwable {
        // given
        createNodeAndConnectToInputPort();

        final NodeSettings settings = new NodeSettings("node_settings");
        openConfigureDialog(settings);

        updateDialog(settings);

        // when
        final PortObjectSpec[] portObjectSpec =
            closeConfigureDialog(settings, new PortObjectSpec[]{getDataPortObjectSpec()});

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
        final PortObject[] portObjects = executeNode(new PortObject[]{createDBDataPortObject(getDBDataObject())});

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

    private void createNodeAndConnectToInputPort() throws Throwable {
        registerDBSession();

        createNodeWithInputPorts();

        DBHelper.execute("CREATE TABLE USER_TABLE (USER_ID INTEGER, USER_NAME varchar(20))");

        connectToInPorts(new PortObjectSpec[]{getDataPortObjectSpec()});
    }

    private static void updateDialog(final NodeSettings settings) {

        settings.addString(DBFilterRowNodeModel.KEY_DB_TYPE, "h2");

        final ConfigWO conditions = settings.addConfig(DBFilterRowNodeModel.CFG_CONDITIONS);

        // Group
        final ConfigWO group = conditions.addConfig("group_1");
        group.addInt("id", 1);

        final ConfigWO groupType = group.addConfig("groupType");
        groupType.addString("id", "or");
        groupType.addString("name", "OR");

        // Condition1 
        final ConfigWO condition1 = group.addConfig("condition_1");
        condition1.addInt("id", 1);

        final ConfigWO columnSpec1 = condition1.addConfig("columnSpec");
        columnSpec1.addString("name", "USER_ID");
        columnSpec1.addDataType("dataType", IntCell.TYPE);

        final ConfigWO operation1 = condition1.addConfig("operation");

        final ConfigWO operator1 = operation1.addConfig("operator");
        operator1.addString("id", "equal");
        operator1.addString("name", "=");

        operation1.addStringArray("values", new String[]{"1"});

        // Condition2 
        final ConfigWO condition2 = group.addConfig("condition_2");
        condition2.addInt("id", 2);

        final ConfigWO columnSpec2 = condition2.addConfig("columnSpec");
        columnSpec2.addString("name", "USER_NAME");
        columnSpec2.addDataType("dataType", StringCell.TYPE);

        final ConfigWO operation2 = condition2.addConfig("operation");

        final ConfigWO operator2 = operation2.addConfig("operator");
        operator2.addString("id", "equal");
        operator2.addString("name", "=");

        operation2.addStringArray("values", new String[]{"c"});

    }

    private static DBDataPortObjectSpec getDataPortObjectSpec() throws InvalidSettingsException {
        return createDBDataPortObjectSpec(getDBDataObject());
    }

    private static DBDataObject getDBDataObject() {
        return DataHelper.dbDataObjectBuilder("SELECT * FROM PUBLIC.USER_TABLE")
            .with("USER_ID", IntCell.TYPE, JDBCType.INTEGER).with("USER_NAME", StringCell.TYPE, JDBCType.VARCHAR)
            .build();
    }

}
