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

package org.knime.database.node.io.looping;

import static org.hamcrest.Matchers.arrayWithSize;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.Assert.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.sql.JDBCType;
import java.util.Iterator;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.IntValue;
import org.knime.core.data.StringValue;
import org.knime.core.data.collection.ListDataValue;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.BufferedDataTable;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.DBDataObject;
import org.knime.database.node.testing.framework.DBNodeModelTest;
import org.knime.database.node.testing.framework.helper.DBHelper;
import org.knime.database.node.testing.framework.helper.DataHelper;
import org.knime.database.node.util.CommonUsedErrorAndWarnings;
import org.knime.database.port.DBDataPortObjectSpec;

@SuppressWarnings("javadoc")
public class DBLoopingNodeModelTest extends DBNodeModelTest<DBLoopingNodeModel> {

    @Override
    protected NodeFactory<DBLoopingNodeModel> createNodeFactory() {
        return new DBLoopingNodeFactory();
    }

    @Test
    public void throwException_whenNoDatabaseSession() throws Throwable {
        // given
        createNodeWithInputPorts();

        // when
        InvalidSettingsException exception = assertThrows(InvalidSettingsException.class,
            () -> connectToInPorts(new PortObjectSpec[]{getInputDataSpec(), null}));

        // then
        assertEquals(CommonUsedErrorAndWarnings.NULL_MESSAGE, exception.getMessage(),
            "Should have the correct exception message");
    }

    @Test
    public void throwException_whenInputDataPort_withoutColumnSpecifications() throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();

        // when
        InvalidSettingsException exception = assertThrows(InvalidSettingsException.class, () -> connectToInPorts(
            new PortObjectSpec[]{DataHelper.dataTableSpecBuilder().build(), getDataPortObjectSpec()}));

        // then
        assertEquals("Data table specification does not contain columns.", exception.getMessage(),
            "Should have the correct exception message");
    }

    @Test
    public void canConfigureNode() throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();

        DBHelper.execute("CREATE TABLE user_table (userid INTEGER, name varchar(20), lastname varchar(20))");

        final NodeSettings settings = new NodeSettings("node_settings");
        openConfigureDialog(settings);

        updateDialogSettings(settings);

        // when
        final PortObjectSpec[] portObjectSpec =
            closeConfigureDialog(settings, new PortObjectSpec[]{getInputDataSpec(), getDataPortObjectSpec()});

        // then
        assertThat(portObjectSpec, arrayWithSize(2));
        assertThat(portObjectSpec[0], Matchers.instanceOf(DataTableSpec.class));
        assertThat(portObjectSpec[1], Matchers.instanceOf(DataTableSpec.class));
    }

    @Test
    public void canExecuteNode() throws Throwable {
        // given
        canConfigureNode();

        DBHelper.execute("insert into user_table values (1, 'Rob', 'John');");
        DBHelper.execute("insert into user_table values (2, 'John', 'Doe');");
        DBHelper.execute("insert into user_table values (3, 'Bob', 'Fly');");

        // when
        final PortObject[] portObjects =
            executeNode(new PortObject[]{getInputDataTable(), createDBDataPortObject(getDBDataObject())});

        // then
        assertThat(portObjects, arrayWithSize(2));

        final BufferedDataTable dataTable = (BufferedDataTable)portObjects[0];
        assertThat(dataTable.size(), equalTo(2L));

        final Iterator<DataRow> iterator = dataTable.iterator();
        final DataRow row1 = iterator.next();

        assertThat(((StringValue)((ListDataValue)row1.getCell(0)).get(0)).getStringValue(), equalTo("John"));
        assertThat(((IntValue)row1.getCell(1)).getIntValue(), equalTo(1));
        assertThat(((StringValue)row1.getCell(2)).getStringValue(), equalTo("Rob"));
        assertThat(((StringValue)row1.getCell(3)).getStringValue(), equalTo("John"));

        final DataRow row2 = iterator.next();

        assertThat(((StringValue)((ListDataValue)row2.getCell(0)).get(0)).getStringValue(), equalTo("John"));
        assertThat(((IntValue)row2.getCell(1)).getIntValue(), equalTo(2));
        assertThat(((StringValue)row2.getCell(2)).getStringValue(), equalTo("John"));
        assertThat(((StringValue)row2.getCell(3)).getStringValue(), equalTo("Doe"));

        final BufferedDataTable errorTable = (BufferedDataTable)portObjects[1];
        assertThat(errorTable.size(), equalTo(0L));
    }

    @Test
    public void canConfigureNode_withNumberOfValuesPerQuery() throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();

        DBHelper.execute("CREATE TABLE user_table (userid INTEGER, name varchar(20), lastname varchar(20))");

        final NodeSettings settings = new NodeSettings("node_settings");
        openConfigureDialog(settings);

        updateDialogSettings(settings);
        settings.addBoolean("read_all", false);
        settings.addInt("values_per_query", 1);

        // when
        final PortObjectSpec[] portObjectSpec =
            closeConfigureDialog(settings, new PortObjectSpec[]{getInputDataSpec(), getDataPortObjectSpec()});

        // then
        assertThat(portObjectSpec, arrayWithSize(2));
        assertThat(portObjectSpec[0], Matchers.instanceOf(DataTableSpec.class));
        assertThat(portObjectSpec[1], Matchers.instanceOf(DataTableSpec.class));
    }

    @Test
    public void canExecuteNode_withNumberOfValuesPerQuery() throws Throwable {
        // given
        canConfigureNode_withNumberOfValuesPerQuery();

        DBHelper.execute("insert into user_table values (1, 'Rob', 'John');");
        DBHelper.execute("insert into user_table values (2, 'John', 'Doe');");
        DBHelper.execute("insert into user_table values (3, 'Bob', 'Fly');");

        // when
        final PortObject[] portObjects =
            executeNode(new PortObject[]{getInputDataTable(), createDBDataPortObject(getDBDataObject())});

        // then
        assertThat(portObjects, arrayWithSize(2));

        final BufferedDataTable dataTable = (BufferedDataTable)portObjects[0];
        assertThat(dataTable.size(), equalTo(2L));

        final Iterator<DataRow> iterator = dataTable.iterator();
        final DataRow row1 = iterator.next();

        assertThat(((StringValue)((ListDataValue)row1.getCell(0)).get(0)).getStringValue(), equalTo("John"));
        assertThat(((IntValue)row1.getCell(1)).getIntValue(), equalTo(1));
        assertThat(((StringValue)row1.getCell(2)).getStringValue(), equalTo("Rob"));
        assertThat(((StringValue)row1.getCell(3)).getStringValue(), equalTo("John"));

        final DataRow row2 = iterator.next();

        assertThat(((StringValue)((ListDataValue)row2.getCell(0)).get(0)).getStringValue(), equalTo("John"));
        assertThat(((IntValue)row2.getCell(1)).getIntValue(), equalTo(2));
        assertThat(((StringValue)row2.getCell(2)).getStringValue(), equalTo("John"));
        assertThat(((StringValue)row2.getCell(3)).getStringValue(), equalTo("Doe"));

        final BufferedDataTable errorTable = (BufferedDataTable)portObjects[1];
        assertThat(errorTable.size(), equalTo(0L));
    }

    private static void updateDialogSettings(final NodeSettings settings) {

        settings.addBoolean("append_input_columns", true);
        settings.addBoolean("include_empty_results", false);
        settings.addBoolean("fail_if_exception", false);
        settings.addBoolean("retain_all_columns", false);
        settings.addBoolean("read_all", true);
        settings.addBoolean("aggregate_by_row", false);

        settings.addString("sql_statement",
            "SELECT * FROM #table# " + "WHERE NAME IN ($username$) " + "OR LASTNAME IN ($username$)");
    }

    // Input Data
    private static DataTableSpec getInputDataSpec() {
        return DataHelper.dataTableSpecBuilder().with("username", StringCell.TYPE).with("age", IntCell.TYPE).build();
    }

    private BufferedDataTable getInputDataTable() {
        return DataHelper.bufferedDataTableBuilder(getInputDataSpec(), getContext())
            .withRow(new StringCell("John"), new IntCell(22)).build();
    }

    // DataPortObject
    private static DBDataPortObjectSpec getDataPortObjectSpec() throws InvalidSettingsException {
        return createDBDataPortObjectSpec(getDBDataObject());
    }

    private static DBDataObject getDBDataObject() {
        return DataHelper.dbDataObjectBuilder("SELECT * FROM PUBLIC.USER_TABLE")
            .with("USERID", IntCell.TYPE, JDBCType.INTEGER).with("NAME", StringCell.TYPE, JDBCType.VARCHAR)
            .with("LASTNAME", StringCell.TYPE, JDBCType.VARCHAR).build();
    }
}
