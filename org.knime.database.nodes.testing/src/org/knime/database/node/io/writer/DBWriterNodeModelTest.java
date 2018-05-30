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

package org.knime.database.node.io.writer;

import static org.hamcrest.Matchers.arrayWithSize;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.Assert.assertThat;
import static org.knime.database.node.component.typeconverter.SettingsModelTypeConverter.KEY_NAME;
import static org.knime.database.node.component.typeconverter.SettingsModelTypeConverter.KEY_TYPE;
import static org.knime.database.node.component.typeconverter.SettingsModelTypeConverter.KEY_TYPE_CONVERT_ID;
import static org.mockito.Mockito.mock;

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
import org.knime.database.DBDataObject;
import org.knime.database.node.testing.framework.DBNodeModelTest;
import org.knime.database.node.testing.framework.helper.DBHelper;
import org.knime.database.node.testing.framework.helper.DataHelper;
import org.knime.database.node.testing.framework.helper.SettingsHelper;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.port.DBSessionPortObjectSpec;
import org.knime.database.session.DBSessionID;

@SuppressWarnings("javadoc")
public class DBWriterNodeModelTest extends DBNodeModelTest<DBWriterNodeModel> {

    @Rule
    public final ExpectedException m_thrown = ExpectedException.none();

    @Override
    protected NodeFactory<DBWriterNodeModel> createNodeFactory() {
        return new DBWriterNodeFactory();
    }

    @Test
    public void throwException_whenConnectToInPort_andWrongInputPortType() throws Throwable {
        // given
        createNodeWithInputPorts();

        // expect
        m_thrown.expect(IllegalArgumentException.class);
        m_thrown.expectMessage("Wrong input port specifications");

        // when
        connectToInPorts(new PortObjectSpec[]{getDataTableSpec(), new DBDataPortObjectSpec(new DBSessionID("Any ID"), mock(DBDataObject.class))});
    }

    @Test
    public void throwException_whenConnectToInPort_andNoDBSession() throws Throwable {
        // given
        createNodeWithInputPorts();

        // expect
        m_thrown.expect(InvalidSettingsException.class);
        m_thrown.expectMessage("No valid database session provided");

        // when
        connectToInPorts(new PortObjectSpec[]{getDataTableSpec(), getDBSessionPortObjectSpec()});
    }

    @Test
    public void throwException_whenConnectToInPort_andTableNameNotProvided() throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();

        // expect
        m_thrown.expect(InvalidSettingsException.class);
        m_thrown.expectMessage("enter a valid table name");

        // when
        connectToInPorts(new PortObjectSpec[]{getDataTableSpec(), getDBSessionPortObjectSpec()});
    }

    @Test
    public void throwException_whenValidateConfigureDialog_andTableNameNotProvided() throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();
        try {
            connectToInPorts(new PortObjectSpec[]{getDataTableSpec(), getDBSessionPortObjectSpec()});
        } catch (final InvalidSettingsException e) {
            // ignore invalid table name
        }

        final NodeSettings settings = new NodeSettings("node_settings");
        openConfigureDialog(settings);

        // expect
        m_thrown.expect(InvalidSettingsException.class);
        m_thrown.expectMessage("enter a valid table name");

        // when
        validateConfigureDialog(settings);
    }

    @Test
    public void canConfigureNode() throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();
        DBHelper.execute("CREATE TABLE USER_TABLE (userid INTEGER, username varchar(20))");
        try {
            connectToInPorts(new PortObjectSpec[]{getDataTableSpec(), getDBSessionPortObjectSpec()});
        } catch (final InvalidSettingsException e) {
            // ignore invalid table name
        }

        final NodeSettings settings = new NodeSettings("node_settings");
        openConfigureDialog(settings);

        // when
        updateDialogSettings(settings);
        final PortObjectSpec[] portObjectSpec = closeConfiureDialog(settings, new PortObjectSpec[]{getDataTableSpec(), getDBSessionPortObjectSpec()});

        // then
        assertThat(portObjectSpec, arrayWithSize(2));
    }

    private void updateDialogSettings(final NodeSettings settings) {
        final Config dbTable = settings.addConfig("dbTable");
        dbTable.addString("schema", "PUBLIC");
        dbTable.addString("table", "USER_TABLE");

        settings.addInt("batchSize", 3);

        settings.addBoolean("failOnError", true);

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

        SettingsHelper.addConfigForColumnSelection(settings, "setColumns", new String[]{"USERNAME", "USERID"}, new String[]{});
    }

    @Test
    @SuppressWarnings("boxing")
    public void canExecuteNode() throws Throwable {
        // given
        canConfigureNode();

        // when
        final PortObject[] portObjects = executeNode(new PortObject[]{getBufferedDataTable(), new DBSessionPortObject(getSessionID())});

        // then
        assertThat(portObjects, arrayWithSize(2));
        final Object[][] dbResult = DBHelper.executeQuery("SELECT USERID, USERNAME FROM PUBLIC.USER_TABLE order by USERID");
        assertThat(dbResult, arrayWithSize(2));
        assertThat(dbResult[0][0], equalTo(1));
        assertThat(dbResult[0][1], equalTo("John"));
        assertThat(dbResult[1][0], equalTo(2));
        assertThat(dbResult[1][1], equalTo("Anna"));
    }

    private DataTableSpec getDataTableSpec() {
        return DataHelper.dataTableSpecBulder().with("USERID", IntCell.TYPE).with("USERNAME", StringCell.TYPE).build();
    }

    private DBSessionPortObjectSpec getDBSessionPortObjectSpec() {
        return new DBSessionPortObjectSpec(getSessionID());
    }

    private BufferedDataTable getBufferedDataTable() {
        return DataHelper.bufferedDataTableBuilder(getDataTableSpec(), getContext()).withRow(new IntCell(1), new StringCell("John"))
            .withRow(new IntCell(2), new StringCell("Anna")).build();
    }

}
