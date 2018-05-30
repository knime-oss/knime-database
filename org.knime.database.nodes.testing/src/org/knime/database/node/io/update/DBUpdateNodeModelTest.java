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

package org.knime.database.node.io.update;

import static org.hamcrest.Matchers.arrayWithSize;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.Assert.assertThat;
import static org.knime.database.node.component.typeconverter.SettingsModelTypeConverter.KEY_NAME;
import static org.knime.database.node.component.typeconverter.SettingsModelTypeConverter.KEY_TYPE;
import static org.knime.database.node.component.typeconverter.SettingsModelTypeConverter.KEY_TYPE_CONVERT_ID;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.BufferedDataTable;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.config.Config;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.node.testing.framework.DBNodeModelTest;
import org.knime.database.node.testing.framework.helper.DBHelper;
import org.knime.database.node.testing.framework.helper.DataHelper;
import org.knime.database.node.testing.framework.helper.SettingsHelper;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.port.DBSessionPortObjectSpec;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
@SuppressWarnings({"javadoc"})
public class DBUpdateNodeModelTest extends DBNodeModelTest<DBUpdateNodeModel> {

    @Rule
    public final ExpectedException m_thrown = ExpectedException.none();

    /**
     * {@inheritDoc}
     */
    @Override
    protected NodeFactory<DBUpdateNodeModel> createNodeFactory() {
        return new DBUpdateNodeFactory();
    }

    @Test
    public void throwException_whenConnectWithMissingSecondPort() throws Throwable {
        // given
        createNodeWithInputPorts();

        // expect
        m_thrown.expect(IllegalArgumentException.class);
        m_thrown.expectMessage("Wrong input port specifications");

        // when
        connectToInPorts(new PortObjectSpec[]{getDataTableSpec(), null});
    }

    @Test
    public void throwException_whenConnectWithoutValidSession() throws Throwable {
        // given
        createNodeWithInputPorts();

        // expect
        m_thrown.expect(InvalidSettingsException.class);
        m_thrown.expectMessage("No valid database session provided via second input port");

        // when
        connectToInPorts(new PortObjectSpec[]{getDataTableSpec(), new DBSessionPortObjectSpec(getSessionID())});
    }

    @Test
    public void thrownException_whenConnectTwoValidInputPorts_withoutTableNameConfig() throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();

        // expect
        m_thrown.expect(InvalidSettingsException.class);
        m_thrown.expectMessage("Configure node and enter a valid table name.");

        // when
        connectToInPorts(new PortObjectSpec[]{getDataTableSpec(), new DBSessionPortObjectSpec(getSessionID())});
    }

    private DataTableSpec getDataTableSpec() {
        return DataHelper.dataTableSpecBulder().with("USERID", IntCell.TYPE).with("USERNAME", StringCell.TYPE).build();
    }

    @Test
    public void thrownException_whenConnectTwoValidInputPorts_withEmptyWhereColumns() throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();
        try {
            connectToInPorts(new PortObjectSpec[]{getDataTableSpec(), new DBSessionPortObjectSpec(getSessionID())});
        } catch (final InvalidSettingsException e) {
            // ignore invalid table name
        }

        DBHelper.execute("CREATE TABLE USER_TABLE (USERID INTEGER, USERNAME varchar(20))");

        final NodeSettings settings = new NodeSettings("node_settings");
        openConfigureDialog(settings);

        setUpBasicData(settings);
        SettingsHelper.addConfigForColumnSelection(settings, "setColumns", new String[]{"USERID"}, new String[]{"USERNAME"});
        SettingsHelper.addConfigForColumnSelection(settings, "whereColumns", new String[]{}, new String[]{"USERID", "USERNAME"});

        // expect
        m_thrown.expect(InvalidSettingsException.class);
        m_thrown.expectMessage("No WHERE column selected!");

        // when
        closeConfiureDialog(settings, new PortObjectSpec[]{getDataTableSpec(), new DBSessionPortObjectSpec(getSessionID())});
    }

    @Test
    public void thrownException_whenConnectTwoValidInputPorts_withEmptySetColumns() throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();
        try {
            connectToInPorts(new PortObjectSpec[]{getDataTableSpec(), new DBSessionPortObjectSpec(getSessionID())});
        } catch (final InvalidSettingsException e) {
            // ignore invalid table name
        }

        DBHelper.execute("CREATE TABLE USER_TABLE (USERID INTEGER, USERNAME varchar(20))");

        final NodeSettings settings = new NodeSettings("node_settings");
        openConfigureDialog(settings);

        setUpBasicData(settings);
        SettingsHelper.addConfigForColumnSelection(settings, "whereColumns", new String[]{"USERID"}, new String[]{"USERNAME"});
        SettingsHelper.addConfigForColumnSelection(settings, "setColumns", new String[]{}, new String[]{"USERID", "USERNAME"});

        // expect
        m_thrown.expect(InvalidSettingsException.class);
        m_thrown.expectMessage("No SET column selected!");

        // when
        closeConfiureDialog(settings, new PortObjectSpec[]{getDataTableSpec(), new DBSessionPortObjectSpec(getSessionID())});
    }

    @Test
    public void thrownException_whenConnectTwoValidInputPorts_withDuplicationsInWhereAndSetColumns() throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();
        try {
            connectToInPorts(new PortObjectSpec[]{getDataTableSpec(), new DBSessionPortObjectSpec(getSessionID())});
        } catch (final InvalidSettingsException e) {
            // ignore invalid table name
        }

        DBHelper.execute("CREATE TABLE USER_TABLE (USERID INTEGER, USERNAME varchar(20))");

        final NodeSettings settings = new NodeSettings("node_settings");
        openConfigureDialog(settings);

        setUpBasicData(settings);
        SettingsHelper.addConfigForColumnSelection(settings, "whereColumns", new String[]{"USERID"}, new String[]{"USERNAME"});
        SettingsHelper.addConfigForColumnSelection(settings, "setColumns", new String[]{"USERID", "USERNAME"}, new String[]{});

        // expect
        m_thrown.expect(InvalidSettingsException.class);
        m_thrown.expectMessage("SET and WHERE column list contains duplicate columns!");

        // when
        closeConfiureDialog(settings, new PortObjectSpec[]{getDataTableSpec(), new DBSessionPortObjectSpec(getSessionID())});
    }

    @SuppressWarnings("boxing")
    @Test
    public void canConfigureNode() throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();
        try {
            connectToInPorts(new PortObjectSpec[]{getDataTableSpec(), new DBSessionPortObjectSpec(getSessionID())});
        } catch (final InvalidSettingsException e) {
            // ignore invalid table name
        }

        DBHelper.execute("CREATE TABLE USER_TABLE (USERID INTEGER, USERNAME varchar(20))");

        final NodeSettings settings = new NodeSettings("node_settings");
        openConfigureDialog(settings);

        setUpBasicData(settings);

        // Type Converter table...
        final Config elements = settings.addConfig("converterElements");

        // USERID
        final Config row0 = elements.addConfig("row_0");
        row0.addString(KEY_NAME, "USERID");
        IntCell.TYPE.save(row0.addConfig(KEY_TYPE));
        row0.addString(KEY_TYPE_CONVERT_ID, "intConverter");

        // USERNAME
        final Config row1 = elements.addConfig("row_1");
        row1.addString(KEY_NAME, "USERNAME");
        StringCell.TYPE.save(row1.addConfig(KEY_TYPE));
        row1.addString(KEY_TYPE_CONVERT_ID, "stringConverter");

        SettingsHelper.addConfigForColumnSelection(settings, "whereColumns", new String[]{"USERID"}, new String[]{"USERNAME"});
        SettingsHelper.addConfigForColumnSelection(settings, "setColumns", new String[]{"USERNAME"}, new String[]{"USERID"});

        // when
        final PortObjectSpec[] portObjectSpec =
            closeConfiureDialog(settings, new PortObjectSpec[]{getDataTableSpec(), new DBSessionPortObjectSpec(getSessionID())});

        // then
        assertThat(portObjectSpec, arrayWithSize(2));
        assertThat(((DataTableSpec)portObjectSpec[0]).getNumColumns(), equalTo(4));
    }

    private void setUpBasicData(final NodeSettings settings) {
        final Config dbTable = settings.addConfig("dbTable");
        dbTable.addString("schema", "PUBLIC");
        dbTable.addString("table", "USER_TABLE");

        settings.addInt("batchSize", 3);
        settings.addBoolean("failOnError", true);
        settings.addBoolean("showStatus", true);
    }

    @Test
    public void canExecuteNode() throws Throwable {
        // given
        canConfigureNode();

        DBHelper.execute("INSERT INTO USER_TABLE VALUES (1, 'John')");
        DBHelper.execute("INSERT INTO USER_TABLE VALUES (2, 'Anna')");

        // when
        final PortObject[] portObjects = executeNode(new PortObject[]{getBufferedDataTable(), new DBSessionPortObject(getSessionID())});

        // then
        assertThat(portObjects, arrayWithSize(2));
        final Object[][] dbResult = DBHelper.executeQuery("SELECT USERID, USERNAME FROM PUBLIC.USER_TABLE order by USERID");
        assertThat(dbResult, arrayWithSize(2));
        assertThat(dbResult[0][1], equalTo("John1"));
        assertThat(dbResult[1][1], equalTo("Anna1"));
    }

    private BufferedDataTable getBufferedDataTable() {
        return DataHelper.bufferedDataTableBuilder(getDataTableSpec(), getContext()).withRow(new IntCell(1), new StringCell("John1"))
            .withRow(new IntCell(2), new StringCell("Anna1")).build();
    }

}
