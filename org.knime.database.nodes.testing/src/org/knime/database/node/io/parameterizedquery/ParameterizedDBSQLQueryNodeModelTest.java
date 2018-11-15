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

package org.knime.database.node.io.parameterizedquery;

import static org.hamcrest.Matchers.arrayWithSize;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.Assert.assertThat;

import java.sql.JDBCType;

import org.hamcrest.Matchers;
import org.junit.Ignore;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.IntValue;
import org.knime.core.data.StringValue;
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
import org.knime.database.port.DBDataPortObjectSpec;

@SuppressWarnings("javadoc")
public class ParameterizedDBSQLQueryNodeModelTest extends DBNodeModelTest<ParameterizedDBSQLQueryNodeModel> {

    @Rule
    public final ExpectedException m_thrown = ExpectedException.none();

    @Override
    protected NodeFactory<ParameterizedDBSQLQueryNodeModel> createNodeFactory() {
        return new ParameterizedDBSQLQueryNodeFactory();
    }

    @Test
    public void throwException_whenNoDatabaseSession() throws Throwable {
        // given
        createNodeWithInputPorts();

        // expect
        m_thrown.expect(InvalidSettingsException.class);
        m_thrown.expectMessage("Database connection is not available.");

        // when
        connectToInPorts(new PortObjectSpec[]{getInputDataSpec(), null});
    }

    @Test
    public void throwException_whenInputDataPort_withoutColumnSpecifications() throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();

        // expect
        m_thrown.expect(InvalidSettingsException.class);
        m_thrown.expectMessage("Data table specification does not contain columns.");

        // when
        connectToInPorts(new PortObjectSpec[]{DataHelper.dataTableSpecBulder().build(), getDataPortObjectSpec()});
    }

    @Ignore("TODO AP-10501: Enable again after the node uses the incoming type mapping.")
    @Test
    public void canConnectToInPort() throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();

        DBHelper.execute("CREATE TABLE user_table (userid INTEGER, username varchar(20))");

        // when
        final PortObjectSpec[] portObjectSpec =
            connectToInPorts(new PortObjectSpec[]{getInputDataSpec(), getDataPortObjectSpec()});

        // then
        assertThat(portObjectSpec, Matchers.arrayWithSize(2));
        assertThat(portObjectSpec[0], Matchers.instanceOf(DataTableSpec.class));
        assertThat(portObjectSpec[1], Matchers.instanceOf(DataTableSpec.class));
    }

    @Ignore("TODO AP-10501: Enable again after the node uses the incoming type mapping.")
    @Test
    public void canConfigureNode() throws Throwable {
        // given
        canConnectToInPort();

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

    private void updateDialogSettings(final NodeSettings settings) {

        settings.addBoolean("append_input_columns", true);
        settings.addBoolean("include_empty_results", false);
        settings.addBoolean("fail_if_exception", false);
        settings.addBoolean("retain_all_columns", true);
        settings.addString("sql_statement", "SELECT * FROM #table# where USERNAME = $name$");
    }

    @Ignore("TODO AP-10501: Enable again after the node uses the incoming type mapping.")
    @Test
    public void canExecuteNode() throws Throwable {
        // given
        canConfigureNode();

        DBHelper.execute("insert into user_table values (1, 'Ann');");
        DBHelper.execute("insert into user_table values (2, 'John');");

        // when
        final PortObject[] portObjects =
            executeNode(new PortObject[]{getInputDataTable(), createDBDataPortObject(getDBDataObject())});

        // then
        assertThat(portObjects, arrayWithSize(2));

        final BufferedDataTable dataTable = (BufferedDataTable)portObjects[0];
        assertThat(dataTable.size(), equalTo(1L));

        final DataRow row1 = dataTable.iterator().next();
        assertThat(((StringValue)row1.getCell(0)).getStringValue(), equalTo("John"));
        assertThat(((IntValue)row1.getCell(1)).getIntValue(), equalTo(2));
        assertThat(((StringValue)row1.getCell(2)).getStringValue(), equalTo("John"));

        final BufferedDataTable errorTable = (BufferedDataTable)portObjects[1];
        assertThat(errorTable.size(), equalTo(0L));
    }

    // Input Data

    private DataTableSpec getInputDataSpec() {
        return DataHelper.dataTableSpecBulder().with("name", StringCell.TYPE).build();
    }

    private BufferedDataTable getInputDataTable() {
        return DataHelper.bufferedDataTableBuilder(getInputDataSpec(), getContext()).withRow(new StringCell("John"))
            .build();
    }

    // DataPortObject

    private DBDataPortObjectSpec getDataPortObjectSpec() throws InvalidSettingsException {
        return createDBDataPortObjectSpec(getDBDataObject());
    }

    private DBDataObject getDBDataObject() {
        return DataHelper.dbDataObjectBuilder("SELECT * FROM PUBLIC.USER_TABLE")
            .with("USERID", IntCell.TYPE, JDBCType.INTEGER).with("USERNAME", StringCell.TYPE, JDBCType.VARCHAR).build();
    }

}
