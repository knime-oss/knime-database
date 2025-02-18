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

package org.knime.database.node.io.delete.filter;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.arrayWithSize;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.hamcrest.MatcherAssert;
import org.junit.jupiter.api.Test;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.IntValue;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.BufferedDataTable;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.config.Config;
import org.knime.core.node.config.ConfigWO;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.extension.h2.H2;
import org.knime.database.node.testing.framework.DBNodeModelTest;
import org.knime.database.node.testing.framework.helper.DBHelper;
import org.knime.database.node.util.CommonUsedErrorAndWarnings;
import org.mockito.Mockito;

@SuppressWarnings("javadoc")
public class DBDeleteFilterNodeModelTest extends DBNodeModelTest<DBDeleteFilterNodeModel> {

    @Override
    protected NodeFactory<DBDeleteFilterNodeModel> createNodeFactory() {

        final DBDeleteFilterNodeFactory factory = new DBDeleteFilterNodeFactory();
        final DBDeleteFilterNodeModel model = factory.createNodeModel(factory.createNodeCreationConfig());

        final DBDeleteFilterNodeFactory spyFactory = Mockito.spy(factory);
        Mockito.doReturn(model).when(spyFactory).createNodeModel();

        return spyFactory;
    }

    @Test
    public void throwException_whenConnectWithMissingSecondPort() throws Throwable {
        // given
        createNodeWithInputPorts();

        // when
        InvalidSettingsException exception =
            assertThrows(InvalidSettingsException.class, () -> connectToInPorts(new PortObjectSpec[]{null}));

        // then
        assertEquals(CommonUsedErrorAndWarnings.NULL_MESSAGE, exception.getMessage(),
            "Should have the correct exception message");
    }

    @Test
    public void throwException_whenConnectWithoutValidSession() throws Throwable {
        // given
        createNodeWithInputPorts();

        // when
        InvalidSettingsException exception = assertThrows(InvalidSettingsException.class,
            () -> connectToInPorts(new PortObjectSpec[]{createDBSessionPortObjectSpec()}));

        // then
        assertEquals("Database connection does not exist. Please reset the corresponding connector node.",
            exception.getMessage(), "Should have the correct exception message");
    }

    @Test
    public void thrownException_whenConnectTwoValidInputPorts_withoutTableNameConfig() throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();

        // when
        InvalidSettingsException exception = assertThrows(InvalidSettingsException.class,
            () -> connectToInPorts(new PortObjectSpec[]{createDBSessionPortObjectSpec()}));

        // then
        assertEquals("Please enter a valid table name.", exception.getMessage(),
            "Should have the correct exception message");
    }

    @Test
    public void throwException_whenValidateDialog_andCannotLoadCondition() throws Throwable {
        // given
        createNodeAndConnectToInputPort();

        final NodeSettings settings = new NodeSettings("node_settings");

        openConfigureDialog(settings);
        addTableSettingsTo(settings);

        final ConfigWO conditions = settings.addConfig(DBDeleteFilterNodeModel.CFG_CONDITIONS);

        // Condition
        final ConfigWO condition = conditions.addConfig("condition_1");
        condition.addInt("id", 1);

        // when
        InvalidSettingsException exception =
            assertThrows(InvalidSettingsException.class, () -> validateConfigureDialog(settings));

        // then
        MatcherAssert.assertThat("Should have the correct exception message", exception.getMessage(),
            containsString("invalid condition"));
    }

    @Test
    public void throwException_whenValidateDialog_andConditionIsInvalid() throws Throwable {
        // given
        createNodeAndConnectToInputPort();

        final NodeSettings settings = new NodeSettings("node_settings");

        openConfigureDialog(settings);
        addTableSettingsTo(settings);

        final ConfigWO conditions = settings.addConfig(DBDeleteFilterNodeModel.CFG_CONDITIONS);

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

        operation1.addStringArray("values", "abc");

        // when
        InvalidSettingsException exception =
            assertThrows(InvalidSettingsException.class, () -> validateConfigureDialog(settings));

        // then
        MatcherAssert.assertThat("Should have the correct exception message", exception.getMessage(),
            containsString("invalid condition"));
    }

    @Test
    public void canConfigureNode() throws Throwable {
        // given
        createNodeAndConnectToInputPort();

        final NodeSettings settings = new NodeSettings("node_settings");

        openConfigureDialog(settings);
        updateDialog(settings);

        //when
        final PortObjectSpec[] portObjectSpec =
            closeConfigureDialog(settings, new PortObjectSpec[]{createDBSessionPortObjectSpec()});

        // then
        assertThat(portObjectSpec, arrayWithSize(2));
        assertThat(((DataTableSpec)portObjectSpec[0]).getNumColumns(), equalTo(2));
    }

    @Test
    public void canConfigureNode_withoutFilterConditions() throws Throwable {
        // given
        createNodeAndConnectToInputPort();

        final NodeSettings settings = new NodeSettings("node_settings");

        openConfigureDialog(settings);
        addTableSettingsTo(settings);

        //when
        final PortObjectSpec[] portObjectSpec =
            closeConfigureDialog(settings, new PortObjectSpec[]{createDBSessionPortObjectSpec()});

        // then
        assertThat(portObjectSpec, arrayWithSize(2));
        assertThat(((DataTableSpec)portObjectSpec[0]).getNumColumns(), equalTo(2));
        assertEquals(getWarningMessage(), "No filters specified. Deleting all rows from the selected database table!");
    }

    @Test
    public void canExecuteNode_withoutFilterConditions() throws Throwable {
        // given
        canConfigureNode_withoutFilterConditions();

        DBHelper.execute("INSERT INTO USER_TABLE VALUES(1 , 'a')");
        DBHelper.execute("INSERT INTO USER_TABLE VALUES(2 , 'b')");
        DBHelper.execute("INSERT INTO USER_TABLE VALUES(3 , 'c')");

        // when
        final PortObject[] portObjects = executeNode(new PortObject[]{createDBSessionPortObject()});

        // then
        assertThat(portObjects, arrayWithSize(2));

        final BufferedDataTable dataTable = (BufferedDataTable)portObjects[0];
        assertThat(dataTable.size(), equalTo(1L));

        final DataRow row1 = dataTable.iterator().next();
        assertThat(((IntValue)row1.getCell(0)).getIntValue(), equalTo(3));
    }

    @Test
    public void canExecuteNode() throws Throwable {
        // given
        canConfigureNode();

        DBHelper.execute("INSERT INTO USER_TABLE VALUES(1 , 'a')");
        DBHelper.execute("INSERT INTO USER_TABLE VALUES(2 , 'b')");
        DBHelper.execute("INSERT INTO USER_TABLE VALUES(3 , 'c')");

        // when
        final PortObject[] portObjects = executeNode(new PortObject[]{createDBSessionPortObject()});

        // then
        assertThat(portObjects, arrayWithSize(2));

        final BufferedDataTable dataTable = (BufferedDataTable)portObjects[0];
        assertThat(dataTable.size(), equalTo(1L));

        final Object[][] dbResult = DBHelper.executeQuery("SELECT USER_ID, USER_NAME FROM PUBLIC.USER_TABLE");
        assertThat(dbResult, arrayWithSize(1));
        assertThat(dbResult[0][0], equalTo(2));
        assertThat(dbResult[0][1], equalTo("b"));
    }

    private static void addTableSettingsTo(final NodeSettings settings) {

        settings.addString("dbType", H2.DB_TYPE.getId());
        final Config dbTable = settings.addConfig("dbTable");
        dbTable.addString("schema", "PUBLIC");
        dbTable.addString("table", "USER_TABLE");
    }

    private static void updateDialog(final NodeSettings settings) {

        addTableSettingsTo(settings);
        final ConfigWO conditions = settings.addConfig(DBDeleteFilterNodeModel.CFG_CONDITIONS);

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

        operation1.addStringArray("values", "1");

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

        operation2.addStringArray("values", "c");
    }

    private void createNodeAndConnectToInputPort() throws Throwable {
        registerDBSession();
        createNodeWithInputPorts();

        DBHelper.execute("CREATE TABLE USER_TABLE (USER_ID INTEGER, USER_NAME varchar(20))");

        try {
            connectToInPorts(new PortObjectSpec[]{createDBSessionPortObjectSpec()});
        } catch (final InvalidSettingsException e) {
            // rethrow exception if not invalid table name
            if (!e.getMessage().equals("Please enter a valid table name.")) {
                throw e;
            }
        }
    }
}
