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

package org.knime.database.node.io.parameterizedmanipulator;

import static org.hamcrest.Matchers.arrayWithSize;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.Assert.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.knime.database.node.testing.framework.helper.DataHelper.dataTableSpecBuilder;

import java.sql.SQLType;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.BufferedDataTable;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.node.datatype.mapping.SettingsModelDatabaseDataTypeMapping;
import org.knime.database.node.testing.framework.DBNodeModelTest;
import org.knime.database.node.testing.framework.helper.DBHelper;
import org.knime.database.node.testing.framework.helper.DataHelper;
import org.knime.database.node.util.CommonUsedErrorAndWarnings;
import org.knime.database.port.DBSessionPortObjectSpec;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.node.datatype.mapping.SettingsModelDataTypeMapping;

@SuppressWarnings("javadoc")
public class ParameterizedDBManipulatorNodeModelTest extends DBNodeModelTest<ParameterizedDBManipulatorNodeModel> {

    @Override
    protected NodeFactory<ParameterizedDBManipulatorNodeModel> createNodeFactory() {
        return new ParameterizedDBManipulatorNodeFactory();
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
            new PortObjectSpec[]{dataTableSpecBuilder().build(), createDBSessionPortObjectSpec()}));

        // then
        assertEquals("Data table specification does not contain columns.", exception.getMessage(),
            "Should have the correct exception message");
    }

    @Test
    public void canConnectToInPort() throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();

        DBHelper.execute("CREATE TABLE user_table (username VARCHAR(255))");

        // when
        final PortObjectSpec[] portObjectSpec =
            connectToInPorts(new PortObjectSpec[]{getInputDataSpec(), createDBSessionPortObjectSpec()});

        // then
        assertThat(portObjectSpec, Matchers.arrayWithSize(2));
        assertThat(portObjectSpec[0], Matchers.instanceOf(DataTableSpec.class));
        assertThat(portObjectSpec[1], Matchers.instanceOf(DBSessionPortObjectSpec.class));
        assertThat(((DataTableSpec)portObjectSpec[0]).getNumColumns(), equalTo(getInputDataSpec().getNumColumns() + 2));
    }

    @Test
    public void canConfigureNode() throws Throwable {
        // given
        canConnectToInPort();

        final NodeSettings settings = new NodeSettings("node_settings");
        openConfigureDialog(settings);

        updateDialogSettings(settings);

        // when
        final PortObjectSpec[] portObjectSpec =
            closeConfigureDialog(settings, new PortObjectSpec[]{getInputDataSpec(), createDBSessionPortObjectSpec()});

        // then
        assertThat(portObjectSpec, Matchers.arrayWithSize(2));
        assertThat(portObjectSpec[0], Matchers.instanceOf(DataTableSpec.class));
        assertThat(portObjectSpec[1], Matchers.instanceOf(DBSessionPortObjectSpec.class));
        assertThat(((DataTableSpec)portObjectSpec[0]).getNumColumns(), equalTo(getInputDataSpec().getNumColumns() + 2));
    }

    private static void updateDialogSettings(final NodeSettings settings) {
        settings.addInt("batchSize", 1000);
        settings.addBoolean("failOnError", true);
        settings.addBoolean("showStatus", true);
        final SettingsModelDataTypeMapping<SQLType> typeMappingSettingsModel = new SettingsModelDatabaseDataTypeMapping(
            "knime_to_external_mapping", DataTypeMappingDirection.KNIME_TO_EXTERNAL);
        assertThat(typeMappingSettingsModel.getDataTypeMappingConfigurationData(), notNullValue());
        typeMappingSettingsModel.saveSettingsTo(settings);
        settings.addString("sqlStatemt", "INSERT INTO user_table (username) VALUES ($username$)");
    }

    @Test
    public void canExecuteNode() throws Throwable {
        // given
        canConfigureNode();

        // when
        final PortObject[] portObjects =
            executeNode(new PortObject[]{getInputDataTable(), createDBSessionPortObject()});

        // then
        assertThat(portObjects, arrayWithSize(2));

        final Object[][] dbResult = DBHelper.executeQuery("SELECT * FROM user_table");
        assertThat(dbResult, arrayWithSize(2));
        assertThat(dbResult[0][0], equalTo("Anton"));
        assertThat(dbResult[1][0], equalTo("Zack"));
    }

    // Input Data

    private static DataTableSpec getInputDataSpec() {
        return dataTableSpecBuilder().with("username", StringCell.TYPE).build();
    }

    private BufferedDataTable getInputDataTable() {
        return DataHelper.bufferedDataTableBuilder(getInputDataSpec(), getContext()).withRow(new StringCell("Anton"))
            .withRow(new StringCell("Zack")).build();
    }
}
