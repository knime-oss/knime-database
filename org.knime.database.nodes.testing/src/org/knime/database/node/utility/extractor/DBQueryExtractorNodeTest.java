package org.knime.database.node.utility.extractor;

import static org.hamcrest.Matchers.arrayWithSize;
import static org.junit.Assert.assertThat;

import java.sql.JDBCType;

import org.hamcrest.Matchers;
import org.junit.Test;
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
import org.knime.database.port.DBDataPortObject;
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
            closeConfiureDialog(settings, new PortObjectSpec[]{getDataPortObjectSpec()});

        // then
        assertThat(portObjectSpec, arrayWithSize(2));
        assertThat(portObjectSpec[0], Matchers.instanceOf(FlowVariablePortObjectSpec.class));
        assertThat(portObjectSpec[1], Matchers.instanceOf(DataTableSpec.class));

        DataTableSpec dataTableSpec = (DataTableSpec)portObjectSpec[1];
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
            executeNode(new PortObject[]{new DBDataPortObject(getSessionID(), getDBDataObject())});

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

    private DBDataPortObjectSpec getDataPortObjectSpec() throws InvalidSettingsException {
        return DBDataPortObjectSpec.create(getSessionID(), () -> getDBDataObject());
    }

    private DBDataObject getDBDataObject() {
        return DataHelper.dbDataObjectBuilder("SELECT * FROM PUBLIC.USER_TABLE")
            .with("USERID", IntCell.TYPE, JDBCType.INTEGER).with("USERNAME", StringCell.TYPE, JDBCType.VARCHAR).build();
    }

    /**
     * @param settings
     */
    private void updateDialogSettings(final NodeSettings settings) {
        settings.addString("flowVarName", VAR_NAME);
    }

}
