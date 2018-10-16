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

package org.knime.database.node.manipulation.columnrename;

import static org.hamcrest.Matchers.arrayWithSize;
import static org.junit.Assert.assertThat;

import java.sql.JDBCType;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.hamcrest.CoreMatchers;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.config.ConfigWO;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.DBDataObject;
import org.knime.database.node.testing.framework.DBNodeModelTest;
import org.knime.database.node.testing.framework.helper.DBHelper;
import org.knime.database.node.testing.framework.helper.DataHelper;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;

@SuppressWarnings("javadoc")
public class DBRenameColumnNodeModelTest extends DBNodeModelTest<DBRenameColumnNodeModel> {

    @Rule
    public final ExpectedException m_thrown = ExpectedException.none();

    @Override
    protected NodeFactory<DBRenameColumnNodeModel> createNodeFactory() {
        return new DBRenameColumnNodeFactory();
    }

    private void connectToInputPort() throws Throwable {
        registerDBSession();
        createNodeWithInputPorts();

        DBHelper.execute("CREATE TABLE USER_TABLE (USER_ID INTEGER, USER_NAME varchar(20))");

        connectToInPorts(new PortObjectSpec[]{getDataPortObjectSpec()});
    }

    @Test
    public void canConfigureNode_withEmptyValues() throws Throwable {
        // given
        connectToInputPort();

        final NodeSettings settings = new NodeSettings("node_settings");
        updateDialog(settings, Collections.emptyMap());

        // when
        final PortObjectSpec[] portObjectSpec =
            closeConfiureDialog(settings, new PortObjectSpec[]{getDataPortObjectSpec()});

        //then
        assertThat(portObjectSpec, arrayWithSize(1));
    }

    @Test
    public void canExecuteNode_withEmptyValues() throws Throwable {
        // given
        canConfigureNode_withEmptyValues();

        // when
        final PortObject[] portObjects =
            executeNode(new PortObject[]{new DBDataPortObject(getSessionID(), getDBDataObject())});

        // then
        final DataTableSpec outSpec = ((DBDataPortObject)portObjects[0]).getData().getKNIMETableSpec();

        assertThat(portObjects, arrayWithSize(1));

        final String[] columns = outSpec.getColumnNames();
        assertThat(columns.length, CoreMatchers.is(2));
        assertThat(columns[0], CoreMatchers.is("USER_ID"));
        assertThat(columns[1], CoreMatchers.is("USER_NAME"));
    }

    @Test
    public void canConfigureNode_withOneEmptyColumn() throws Throwable {
        // given
        connectToInputPort();

        final NodeSettings settings = new NodeSettings("node_settings");
        final Map<String, String> columnRenames = new HashMap<>();
        columnRenames.put("USER_ID", "USER_ID1");
        columnRenames.put("USER_NAME", null);
        updateDialog(settings, columnRenames);

        // when
        final PortObjectSpec[] portObjectSpec =
            closeConfiureDialog(settings, new PortObjectSpec[]{getDataPortObjectSpec()});

        //then
        assertThat(portObjectSpec, arrayWithSize(1));
    }

    @Test
    public void canExecuteNode_withOneEmptyColumn() throws Throwable {
        // given
        canConfigureNode_withOneEmptyColumn();

        // when
        final PortObject[] portObjects =
            executeNode(new PortObject[]{new DBDataPortObject(getSessionID(), getDBDataObject())});

        // then
        final DataTableSpec outSpec = ((DBDataPortObject)portObjects[0]).getData().getKNIMETableSpec();

        assertThat(portObjects, arrayWithSize(1));

        final String[] columns = outSpec.getColumnNames();
        assertThat(columns.length, CoreMatchers.is(2));
        assertThat(columns[0], CoreMatchers.is("USER_ID1"));
        assertThat(columns[1], CoreMatchers.is("USER_NAME"));
    }

    @Test
    public void canConfigureNode() throws Throwable {
        // given
        connectToInputPort();

        final NodeSettings settings = new NodeSettings("node_settings");
        final Map<String, String> columnRenames = new HashMap<>();
        columnRenames.put("USER_ID", "USER_ID1");
        columnRenames.put("USER_NAME", "USER_NAME");
        updateDialog(settings, columnRenames);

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

        // when
        final PortObject[] portObjects =
            executeNode(new PortObject[]{new DBDataPortObject(getSessionID(), getDBDataObject())});

        // then
        final DataTableSpec outSpec = ((DBDataPortObject)portObjects[0]).getData().getKNIMETableSpec();

        assertThat(portObjects, arrayWithSize(1));

        final String[] columns = outSpec.getColumnNames();
        assertThat(columns.length, CoreMatchers.is(2));
        assertThat(columns[0], CoreMatchers.is("USER_ID1"));
        assertThat(columns[1], CoreMatchers.is("USER_NAME"));
    }

    private static void updateDialog(final NodeSettings settings, final Map<String, String> columnRenames) {

        final ConfigWO allColumns = settings.addConfig("all_columns");

        Integer i = 0;
        for (final Map.Entry<String, String> entry : columnRenames.entrySet()) {
            final ConfigWO columnConfig = allColumns.addConfig(i.toString());
            columnConfig.addString("old_column_name", entry.getKey());
            columnConfig.addString("new_column_name", entry.getValue());
            columnConfig.addInt("new_column_type", 0);
            i++;
        }
    }

    private static DBDataPortObjectSpec getDataPortObjectSpec() throws InvalidSettingsException {
        return DBDataPortObjectSpec.create(getSessionID(), () -> getDBDataObject());
    }

    private static DBDataObject getDBDataObject() {
        return DataHelper.dbDataObjectBuilder("SELECT * FROM PUBLIC.USER_TABLE")
            .with("USER_ID", IntCell.TYPE, JDBCType.INTEGER).with("USER_NAME", StringCell.TYPE, JDBCType.VARCHAR)
            .build();
    }

}
