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

package org.knime.database.node.manipulation.filter.row;

import static org.hamcrest.Matchers.arrayWithSize;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.Assert.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.sql.JDBCType;

import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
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

    @Override
    protected NodeFactory<DBFilterRowNodeModel> createNodeFactory() {
        return new DBFilterRowNodeFactory();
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

        operation1.addStringArray("values", "abc");

        // when
        InvalidSettingsException exception =
            assertThrows(InvalidSettingsException.class, () -> validateConfigureDialog(settings));

        // then
        MatcherAssert.assertThat("Should have the correct exception message", exception.getMessage(),
            containsString("invalid condition"));
    }

    @Test
    public void showWarning_whenConfigureNode_andNoConditions() throws Throwable {
        // when
        createNodeAndConnectToInputPort();

        //then
        assertThat(getWarningMessage(), Matchers.containsString("Filters were not specified"));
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

    private static DBDataPortObjectSpec getDataPortObjectSpec() throws InvalidSettingsException {
        return createDBDataPortObjectSpec(getDBDataObject());
    }

    private static DBDataObject getDBDataObject() {
        return DataHelper.dbDataObjectBuilder("SELECT * FROM PUBLIC.USER_TABLE")
            .with("USER_ID", IntCell.TYPE, JDBCType.INTEGER).with("USER_NAME", StringCell.TYPE, JDBCType.VARCHAR)
            .build();
    }

}
