/*
 * ------------------------------------------------------------------------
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
 * ------------------------------------------------------------------------
 */

package org.knime.database.node.io.write;

import static org.hamcrest.Matchers.arrayWithSize;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThat;

import java.sql.SQLException;
import java.sql.SQLType;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.BufferedDataTable;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.config.Config;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.SQLQuery;
import org.knime.database.node.component.dbrowser.SettingsModelDBMetadata;
import org.knime.database.node.datatype.mapping.SettingsModelDatabaseDataTypeMapping;
import org.knime.database.node.testing.framework.DBNodeModelTest;
import org.knime.database.node.testing.framework.helper.DBHelper;
import org.knime.database.node.testing.framework.helper.DataHelper;
import org.knime.database.node.testing.framework.helper.SettingsHelper;
import org.knime.database.port.DBDataPortObject;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.node.datatype.mapping.SettingsModelDataTypeMapping;

@SuppressWarnings("javadoc")
public class DBWriteNodeModelTest extends DBNodeModelTest<DBWriteNodeModel> {

    @Rule
    public final ExpectedException m_thrown = ExpectedException.none();

    @Override
    protected NodeFactory<DBWriteNodeModel> createNodeFactory() {
        return new DBWriteNodeFactory();
    }

    @Test
    public void throwException_whenConnectToInPort_andNoDBSession() throws Throwable {
        // given
        createNodeWithInputPorts();

        // expect
        m_thrown.expect(InvalidSettingsException.class);
        m_thrown.expectMessage("Database connection does not exist. Please reset the corresponding connector node.");

        // when
        connectToInPorts(new PortObjectSpec[]{getDataTableSpec(), createDBSessionPortObjectSpec()});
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
        connectToInPorts(new PortObjectSpec[]{getDataTableSpec(), createDBSessionPortObjectSpec()});
    }

    @Test
    public void throwException_whenValidateConfigureDialog_andTableNameNotProvided() throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();
        try {
            connectToInPorts(new PortObjectSpec[]{getDataTableSpec(), createDBSessionPortObjectSpec()});
        } catch (final InvalidSettingsException e) {
            // ignore invalid table name
        }

        final NodeSettings settings = new NodeSettings("node_settings");
        openConfigureDialog(settings);

        // expect
        m_thrown.expect(InvalidSettingsException.class);
        m_thrown.expectMessage(SettingsModelDBMetadata.MSG_NO_TABLE_NAME);

        // when
        validateConfigureDialog(settings);
    }

    @Test
    public void canConfigureNode() throws Throwable {
        configureNode(false, false);
    }

    private PortObjectSpec[] configureNode(final boolean dropExisting, final boolean allCols)
            throws CanceledExecutionException, SQLException, Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();
        try {
            connectToInPorts(new PortObjectSpec[]{getDataTableSpec(), createDBSessionPortObjectSpec()});
        } catch (final InvalidSettingsException e) {
            // ignore invalid table name
        }

        final NodeSettings settings = new NodeSettings("node_settings");
        openConfigureDialog(settings);

        // when
        updateDialogSettings(settings, dropExisting, allCols);
        final PortObjectSpec[] portObjectSpec =
            closeConfigureDialog(settings, new PortObjectSpec[]{getDataTableSpec(), createDBSessionPortObjectSpec()});

        // then
        assertThat(portObjectSpec, arrayWithSize(2));
        return portObjectSpec;
    }

    private static void updateDialogSettings(final NodeSettings settings, final boolean dropExisting,
        final boolean allCols) {
        final Config dbTable = settings.addConfig("dbTable");
        dbTable.addString("schema", "PUBLIC");
        dbTable.addString("table", "USER_TABLE");

        settings.addInt("batchSize", 3);

        settings.addBoolean("failOnError", true);

        settings.addBoolean("dropExisting", dropExisting);

        if (allCols) {
          //keep both columns
            SettingsHelper.addConfigForColumnSelection(settings, "setColumns", new String[]{"USERID", "USERNAME"},
                new String[]{});
        } else {
            //keep only the USERNAME column to check that the column list is used by the node
            SettingsHelper.addConfigForColumnSelection(settings, "setColumns", new String[]{"USERNAME"},
                new String[]{"USERID"});
        }

        final SettingsModelDataTypeMapping<SQLType> typeMappingSettingsModel = new SettingsModelDatabaseDataTypeMapping(
            "knime_to_external_mapping", DataTypeMappingDirection.KNIME_TO_EXTERNAL);
        assertThat(typeMappingSettingsModel.getDataTypeMappingConfigurationData(), notNullValue());
        typeMappingSettingsModel.saveSettingsTo(settings);
    }

    @Test
    public void canExecuteNode() throws Throwable {
        //ensure that the table does not exist
        assertFalse(DBHelper.hasDbTable("PUBLIC.USER_TABLE"));

        // given
        configureNode(false, false);

        // execute -> create table and insert
        PortObject[] portObjects =
            executeNode(new PortObject[]{getBufferedDataTable(), createDBSessionPortObject()});

        // then
        assertThat(portObjects, arrayWithSize(2));
        Object[][] dbResult =
            DBHelper.executeQuery("SELECT * FROM PUBLIC.USER_TABLE order by USERNAME ASC");
        assertThat(dbResult, arrayWithSize(2));
        //check that only one column was created
        assertThat(dbResult[0], arrayWithSize(1));
        assertThat(dbResult[0][0], equalTo("Anna"));
        assertThat(dbResult[1][0], equalTo("John"));


        // execute without dropping existing table
        configureNode(false, false);

        // execute -> create table and insert
        portObjects =
            executeNode(new PortObject[]{getBufferedDataTable(), createDBSessionPortObject()});
     // then
        assertThat(portObjects, arrayWithSize(2));
        dbResult =
            DBHelper.executeQuery("SELECT * FROM PUBLIC.USER_TABLE order by USERNAME ASC");
        assertThat(dbResult, arrayWithSize(4));
        assertThat(dbResult[0][0], equalTo("Anna"));
        assertThat(dbResult[1][0], equalTo("Anna"));
        assertThat(dbResult[2][0], equalTo("John"));
        assertThat(dbResult[3][0], equalTo("John"));

        // execute and drop existing table
        PortObjectSpec[] configureNode = configureNode(true, false);
      //the db data object should be null
        assertNull(configureNode[1]);

        // execute -> create table and insert
        portObjects =
            executeNode(new PortObject[]{getBufferedDataTable(), createDBSessionPortObject()});
     // then
        assertThat(portObjects, arrayWithSize(2));
        dbResult =
            DBHelper.executeQuery("SELECT * FROM PUBLIC.USER_TABLE order by USERNAME ASC");
        assertThat(dbResult, arrayWithSize(2));
        assertThat(dbResult[0][0], equalTo("Anna"));
        assertThat(dbResult[1][0], equalTo("John"));


        // execute and drop existing table and include all columns
        configureNode = configureNode(true, true);
        //the db data object should be null
        assertNull(configureNode[1]);

        // execute -> create table and insert
        portObjects =
            executeNode(new PortObject[]{getBufferedDataTable(), createDBSessionPortObject()});
     // then
        assertThat(portObjects, arrayWithSize(2));
        final SQLQuery query = ((DBDataPortObject)portObjects[1]).getData().getQuery();
        dbResult =
            DBHelper.executeQuery(query.getQuery() +  " order by USERNAME ASC");
        assertThat(dbResult, arrayWithSize(2));
        assertThat(dbResult[0][0], equalTo(2));
        assertThat(dbResult[0][1], equalTo("Anna"));
        assertThat(dbResult[1][0], equalTo(1));
        assertThat(dbResult[1][1], equalTo("John"));
    }

    private static DataTableSpec getDataTableSpec() {
        return DataHelper.dataTableSpecBuilder().with("USERID", IntCell.TYPE).with("USERNAME", StringCell.TYPE).build();
    }

    private BufferedDataTable getBufferedDataTable() {
        return DataHelper.bufferedDataTableBuilder(getDataTableSpec(), getContext())
            .withRow(new IntCell(1), new StringCell("John")).withRow(new IntCell(2), new StringCell("Anna")).build();
    }

}
