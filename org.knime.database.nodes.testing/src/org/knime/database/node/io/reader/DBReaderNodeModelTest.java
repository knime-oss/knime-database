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

package org.knime.database.node.io.reader;

import static org.hamcrest.Matchers.arrayWithSize;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.Assert.assertThat;
import static org.knime.database.node.component.typeconverter.SettingsModelTypeConverter.KEY_NAME;
import static org.knime.database.node.component.typeconverter.SettingsModelTypeConverter.KEY_TYPE;
import static org.knime.database.node.component.typeconverter.SettingsModelTypeConverter.KEY_TYPE_CONVERT_ID;

import java.sql.JDBCType;

import org.hamcrest.Matchers;
import org.junit.Test;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.IntValue;
import org.knime.core.data.StringValue;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.BufferedDataTable;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.config.Config;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.DBDataObject;
import org.knime.database.node.testing.framework.DBNodeModelTest;
import org.knime.database.node.testing.framework.helper.DBHelper;
import org.knime.database.node.testing.framework.helper.DataHelper;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;

@SuppressWarnings("javadoc")
public class DBReaderNodeModelTest extends DBNodeModelTest<DBReaderNodeModel> {

    @Override
    protected NodeFactory<DBReaderNodeModel> createNodeFactory() {
        return new DBReaderNodeFactory();
    }

    @Test
    public void canConnectToInPort() throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();

        // when
        final PortObjectSpec[] portObjectSpec = connectToInPorts(new PortObjectSpec[]{getDataPortObjectSpec()});

        // then
        assertThat(portObjectSpec, Matchers.arrayWithSize(1));
        assertThat(portObjectSpec[0], Matchers.instanceOf(DataTableSpec.class));
    }

    @Test
    public void canConfigureNode() throws Throwable {
        // given
        canConnectToInPort();

        final NodeSettings settings = new NodeSettings("node_settings");
        openConfigureDialog(settings);

        // when
        updateDialogSettings(settings);
        final PortObjectSpec[] portObjectSpec = closeConfiureDialog(settings, new PortObjectSpec[]{getDataPortObjectSpec()});

        // then
        assertThat(portObjectSpec, arrayWithSize(1));
        assertThat(portObjectSpec[0], Matchers.instanceOf(DataTableSpec.class));
    }

    private void updateDialogSettings(final NodeSettings settings) {
        // Type Converter table...
        final Config elements = settings.addConfig("DBReaderRowElements");

        // USERID
        final Config row0 = elements.addConfig("row_0");
        row0.addString(KEY_NAME, "USERID");
        row0.addString(KEY_TYPE, JDBCType.INTEGER.getName());
        row0.addString(KEY_TYPE_CONVERT_ID, "intConverter");

        // USERNAME
        final Config row1 = elements.addConfig("row_1");
        row1.addString(KEY_NAME, "USERNAME");
        row1.addString(KEY_TYPE, JDBCType.VARCHAR.getName());
        row1.addString(KEY_TYPE_CONVERT_ID, "stringConverter");
    }

    @Test
    public void canExecuteNode() throws Throwable {
        // given
        canConfigureNode();

        DBHelper.execute("CREATE TABLE user_table (userid INTEGER, username varchar(20));" + "insert into user_table values (1, 'John');");

        // when
        final PortObject[] portObjects = executeNode(new PortObject[]{new DBDataPortObject(getSessionID(), getDBDataObject())});

        // then
        assertThat(portObjects, arrayWithSize(1));
        final BufferedDataTable dataTable = (BufferedDataTable)portObjects[0];
        assertThat(dataTable.size(), equalTo(1L));

        final DataRow row1 = dataTable.iterator().next();
        assertThat(((IntValue)row1.getCell(0)).getIntValue(), equalTo(1));
        assertThat(((StringValue)row1.getCell(1)).getStringValue(), equalTo("John"));
    }

    private DBDataPortObjectSpec getDataPortObjectSpec() {
        return new DBDataPortObjectSpec(getSessionID(), getDBDataObject());
    }

    private DBDataObject getDBDataObject() {
        return DataHelper.dbDataObjectBuilder("SELECT * FROM PUBLIC.USER_TABLE").with("USERID", IntCell.TYPE, JDBCType.INTEGER)
            .with("USERNAME", StringCell.TYPE, JDBCType.VARCHAR).build();
    }

}
