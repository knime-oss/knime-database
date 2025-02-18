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

package org.knime.database.node.utility.extractor;

import static org.hamcrest.Matchers.arrayWithSize;
import static org.junit.Assert.assertThat;

import java.sql.JDBCType;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.BufferedDataTable;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.flowvariable.FlowVariablePortObject;
import org.knime.core.node.port.flowvariable.FlowVariablePortObjectSpec;
import org.knime.core.node.workflow.FlowVariable;
import org.knime.database.DBDataObject;
import org.knime.database.node.testing.framework.DBNodeModelTest;
import org.knime.database.node.testing.framework.helper.DataHelper;
import org.knime.database.port.DBDataPortObjectSpec;

@SuppressWarnings("javadoc")
public class DBQueryExtractorNodeTest extends DBNodeModelTest<DBQueryExtractorNodeModel> {

    private static final String VAR_NAME = "test_var_name";

    @Override
    protected NodeFactory<DBQueryExtractorNodeModel> createNodeFactory() {
        return new DBQueryExtractorNodeFactory();
    }

    @Test
    public void canConnectToInPort() throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();

        // when
        final PortObjectSpec[] portObjectSpec = connectToInPorts(new PortObjectSpec[]{getDataPortObjectSpec()});

        // then
        assertThat(portObjectSpec, Matchers.arrayWithSize(2));
        assertThat(portObjectSpec[0], Matchers.instanceOf(FlowVariablePortObjectSpec.class));
        assertThat(portObjectSpec[1], Matchers.instanceOf(DataTableSpec.class));
    }

    @Test
    public void canConfigureNode() throws Throwable {
        // given
        canConnectToInPort();

        final NodeSettings settings = new NodeSettings("node_settings");
        openConfigureDialog(settings);

        // when
        updateDialogSettings(settings);
        final PortObjectSpec[] portObjectSpec =
            closeConfigureDialog(settings, new PortObjectSpec[]{getDataPortObjectSpec()});

        // then
        assertThat(portObjectSpec, arrayWithSize(2));
        assertThat(portObjectSpec[0], Matchers.instanceOf(FlowVariablePortObjectSpec.class));
        assertThat(portObjectSpec[1], Matchers.instanceOf(DataTableSpec.class));

        final DataTableSpec dataTableSpec = (DataTableSpec)portObjectSpec[1];
        final String[] columnNames = dataTableSpec.getColumnNames();
        assertThat(columnNames, arrayWithSize(1));
        assertThat(columnNames[0], Matchers.equalTo(VAR_NAME));
    }

    @Test
    public void canExecuteNode() throws Throwable {
        // given
        canConfigureNode();

        // when
        final PortObject[] portObjects =
            executeNode(new PortObject[]{createDBDataPortObject(getDBDataObject())});

        // then
        assertThat(portObjects, arrayWithSize(2));
        assertThat(portObjects[0], Matchers.instanceOf(FlowVariablePortObject.class));
        assertThat(portObjects[1], Matchers.instanceOf(BufferedDataTable.class));

        final BufferedDataTable dataTable = (BufferedDataTable)portObjects[1];
        final String[] columnNames = dataTable.getDataTableSpec().getColumnNames();
        assertThat(columnNames, arrayWithSize(1));
        assertThat(dataTable.size(), Matchers.equalTo(1L));

        final DataRow dataRow = dataTable.iterator().next();
        final StringCell cell = (StringCell)dataRow.getCell(0);
        assertThat(cell.getStringValue(), Matchers.equalTo("SELECT * FROM PUBLIC.USER_TABLE"));

        final FlowVariable flowVariable = getAvailableFlowVariables().get(VAR_NAME);
        assertThat(flowVariable.getStringValue(), Matchers.equalTo("SELECT * FROM PUBLIC.USER_TABLE"));
    }

    private static DBDataPortObjectSpec getDataPortObjectSpec() throws InvalidSettingsException {
        return createDBDataPortObjectSpec(getDBDataObject());
    }

    private static DBDataObject getDBDataObject() {
        return DataHelper.dbDataObjectBuilder("SELECT * FROM PUBLIC.USER_TABLE")
            .with("USERID", IntCell.TYPE, JDBCType.INTEGER).with("USERNAME", StringCell.TYPE, JDBCType.VARCHAR).build();
    }

    /**
     * @param settings
     */
    private static void updateDialogSettings(final NodeSettings settings) {
        settings.addString("flowVarName", VAR_NAME);
    }

}
