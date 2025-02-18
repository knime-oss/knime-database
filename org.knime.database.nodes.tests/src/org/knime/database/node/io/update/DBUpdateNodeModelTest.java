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

package org.knime.database.node.io.update;

import static org.hamcrest.Matchers.arrayWithSize;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.Assert.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.sql.SQLType;

import org.junit.jupiter.api.Test;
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
import org.knime.database.node.datatype.mapping.SettingsModelDatabaseDataTypeMapping;
import org.knime.database.node.testing.framework.DBNodeModelTest;
import org.knime.database.node.testing.framework.helper.DBHelper;
import org.knime.database.node.testing.framework.helper.DataHelper;
import org.knime.database.node.testing.framework.helper.SettingsHelper;
import org.knime.database.node.util.CommonUsedErrorAndWarnings;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.node.datatype.mapping.SettingsModelDataTypeMapping;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
@SuppressWarnings({"javadoc"})
public class DBUpdateNodeModelTest extends DBNodeModelTest<DBUpdateNodeModel> {

    @Override
    protected NodeFactory<DBUpdateNodeModel> createNodeFactory() {
        return new DBUpdateNodeFactory();
    }

    @Test
    public void throwException_whenConnectWithMissingSecondPort() throws Throwable {
        // given
        createNodeWithInputPorts();

        // when
        InvalidSettingsException exception = assertThrows(InvalidSettingsException.class,
            () -> connectToInPorts(new PortObjectSpec[]{getDataTableSpec(), null}));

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
            () -> connectToInPorts(new PortObjectSpec[]{getDataTableSpec(), createDBSessionPortObjectSpec()}));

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
            () -> connectToInPorts(new PortObjectSpec[]{getDataTableSpec(), createDBSessionPortObjectSpec()}));

        // then
        assertEquals("Configure node and enter a valid table name.", exception.getMessage(),
            "Should have the correct exception message");
    }

    private static DataTableSpec getDataTableSpec() {
        return DataHelper.dataTableSpecBuilder().with("USERID", IntCell.TYPE).with("USERNAME", StringCell.TYPE).build();
    }

    @Test
    public void thrownException_whenConnectTwoValidInputPorts_withEmptyWhereColumns() throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();
        try {
            connectToInPorts(new PortObjectSpec[]{getDataTableSpec(), createDBSessionPortObjectSpec()});
        } catch (final InvalidSettingsException e) {
            // ignore invalid table name
        }

        DBHelper.execute("CREATE TABLE USER_TABLE (USERID INTEGER, USERNAME varchar(20))");

        final NodeSettings settings = new NodeSettings("node_settings");
        openConfigureDialog(settings);

        setUpBasicData(settings);
        SettingsHelper.addConfigForColumnSelection(settings, "setColumns", new String[]{"USERID"},
            new String[]{"USERNAME"});
        SettingsHelper.addConfigForColumnSelection(settings, "whereColumns", new String[]{},
            new String[]{"USERID", "USERNAME"});

        // when
        InvalidSettingsException exception =
            assertThrows(InvalidSettingsException.class, () -> closeConfigureDialog(settings,
                new PortObjectSpec[]{getDataTableSpec(), createDBSessionPortObjectSpec()}));

        // then
        assertEquals("No WHERE column selected!", exception.getMessage(), "Should have the correct exception message");

    }

    @Test
    public void thrownException_whenConnectTwoValidInputPorts_withEmptySetColumns() throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();
        try {
            connectToInPorts(new PortObjectSpec[]{getDataTableSpec(), createDBSessionPortObjectSpec()});
        } catch (final InvalidSettingsException e) {
            // ignore invalid table name
        }

        DBHelper.execute("CREATE TABLE USER_TABLE (USERID INTEGER, USERNAME varchar(20))");

        final NodeSettings settings = new NodeSettings("node_settings");
        openConfigureDialog(settings);

        setUpBasicData(settings);
        SettingsHelper.addConfigForColumnSelection(settings, "whereColumns", new String[]{"USERID"},
            new String[]{"USERNAME"});
        SettingsHelper.addConfigForColumnSelection(settings, "setColumns", new String[]{},
            new String[]{"USERID", "USERNAME"});

        // when
        InvalidSettingsException exception =
            assertThrows(InvalidSettingsException.class, () -> closeConfigureDialog(settings,
                new PortObjectSpec[]{getDataTableSpec(), createDBSessionPortObjectSpec()}));

        // then
        assertEquals("No SET column selected!", exception.getMessage(), "Should have the correct exception message");
    }

    @Test
    public void thrownException_whenConnectTwoValidInputPorts_withDuplicationsInWhereAndSetColumns() throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();
        try {
            connectToInPorts(new PortObjectSpec[]{getDataTableSpec(), createDBSessionPortObjectSpec()});
        } catch (final InvalidSettingsException e) {
            // ignore invalid table name
        }

        DBHelper.execute("CREATE TABLE USER_TABLE (USERID INTEGER, USERNAME varchar(20))");

        final NodeSettings settings = new NodeSettings("node_settings");
        openConfigureDialog(settings);

        setUpBasicData(settings);
        SettingsHelper.addConfigForColumnSelection(settings, "whereColumns", new String[]{"USERID"},
            new String[]{"USERNAME"});
        SettingsHelper.addConfigForColumnSelection(settings, "setColumns", new String[]{"USERID", "USERNAME"},
            new String[]{});

        // when
        InvalidSettingsException exception =
            assertThrows(InvalidSettingsException.class, () -> closeConfigureDialog(settings,
                new PortObjectSpec[]{getDataTableSpec(), createDBSessionPortObjectSpec()}));

        // then
        assertEquals("SET and WHERE column list contains duplicate columns!", exception.getMessage(),
            "Should have the correct exception message");
    }

    @SuppressWarnings("boxing")
    @Test
    public void canConfigureNode() throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();
        try {
            connectToInPorts(new PortObjectSpec[]{getDataTableSpec(), createDBSessionPortObjectSpec()});
        } catch (final InvalidSettingsException e) {
            // ignore invalid table name
        }

        DBHelper.execute("CREATE TABLE USER_TABLE (USERID INTEGER, USERNAME varchar(20))");

        final NodeSettings settings = new NodeSettings("node_settings");
        openConfigureDialog(settings);

        setUpBasicData(settings);

        SettingsHelper.addConfigForColumnSelection(settings, "whereColumns", new String[]{"USERID"},
            new String[]{"USERNAME"});
        SettingsHelper.addConfigForColumnSelection(settings, "setColumns", new String[]{"USERNAME"},
            new String[]{"USERID"});

        // when
        final PortObjectSpec[] portObjectSpec =
            closeConfigureDialog(settings, new PortObjectSpec[]{getDataTableSpec(), createDBSessionPortObjectSpec()});

        // then
        assertThat(portObjectSpec, arrayWithSize(2));
        assertThat(((DataTableSpec)portObjectSpec[0]).getNumColumns(), equalTo(4));
    }

    private static void setUpBasicData(final NodeSettings settings) {
        final Config dbTable = settings.addConfig("dbTable");
        dbTable.addString("schema", "PUBLIC");
        dbTable.addString("table", "USER_TABLE");

        settings.addInt("batchSize", 3);
        settings.addBoolean("failOnError", true);
        settings.addBoolean("showStatus", true);
        final SettingsModelDataTypeMapping<SQLType> typeMappingSettingsModel = new SettingsModelDatabaseDataTypeMapping(
            "knime_to_external_mapping", DataTypeMappingDirection.KNIME_TO_EXTERNAL);
        assertThat(typeMappingSettingsModel.getDataTypeMappingConfigurationData(), notNullValue());
        typeMappingSettingsModel.saveSettingsTo(settings);
    }

    @Test
    public void canExecuteNode() throws Throwable {
        // given
        canConfigureNode();

        DBHelper.execute("INSERT INTO USER_TABLE VALUES (1, 'John')");
        DBHelper.execute("INSERT INTO USER_TABLE VALUES (2, 'Anna')");

        // when
        final PortObject[] portObjects =
            executeNode(new PortObject[]{getBufferedDataTable(), createDBSessionPortObject()});

        // then
        assertThat(portObjects, arrayWithSize(2));
        final Object[][] dbResult =
            DBHelper.executeQuery("SELECT USERID, USERNAME FROM PUBLIC.USER_TABLE order by USERID");
        assertThat(dbResult, arrayWithSize(2));
        assertThat(dbResult[0][1], equalTo("John1"));
        assertThat(dbResult[1][1], equalTo("Anna1"));
    }

    private BufferedDataTable getBufferedDataTable() {
        return DataHelper.bufferedDataTableBuilder(getDataTableSpec(), getContext())
            .withRow(new IntCell(1), new StringCell("John1")).withRow(new IntCell(2), new StringCell("Anna1")).build();
    }

}
