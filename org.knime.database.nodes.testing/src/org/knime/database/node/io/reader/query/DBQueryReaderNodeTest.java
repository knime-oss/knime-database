package org.knime.database.node.io.reader.query;

import static org.hamcrest.Matchers.arrayWithSize;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThat;

import java.sql.SQLType;

import org.hamcrest.Matchers;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.core.data.DataRow;
import org.knime.core.data.IntValue;
import org.knime.core.data.StringValue;
import org.knime.core.node.BufferedDataTable;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.datatype.mapping.DataTypeMappingDirection;
import org.knime.database.node.datatype.mapping.SettingsModelDataTypeMapping;
import org.knime.database.node.datatype.mapping.SettingsModelDatabaseDataTypeMapping;
import org.knime.database.node.testing.framework.DBNodeModelTest;
import org.knime.database.node.testing.framework.helper.DBHelper;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.port.DBSessionPortObjectSpec;

@SuppressWarnings("javadoc")
public class DBQueryReaderNodeTest extends DBNodeModelTest<DBQueryReaderNodeModel> {

    @Rule
    public final ExpectedException m_thrown = ExpectedException.none();

    @Override
    protected NodeFactory<DBQueryReaderNodeModel> createNodeFactory() {
        return new DBQueryReaderNodeFactory();
    }

    private void testSetup() throws Throwable {
        registerDBSession();
        createNodeWithInputPorts();
        DBHelper.execute("CREATE TABLE user_table (userid INTEGER, username varchar(20))");
    }

    @Test
    public void canConfigureNode() throws Throwable {
        // given
        testSetup();

        final NodeSettings settings = new NodeSettings("node_settings");
        openConfigureDialog(settings);

        // when
        final SettingsModelDataTypeMapping<SQLType> typeMappingSettingsModel =
            new SettingsModelDatabaseDataTypeMapping("output_type_mapping", DataTypeMappingDirection.EXTERNAL_TO_KNIME);
        assertThat(typeMappingSettingsModel.getDataTypeMappingConfiguration(), notNullValue());
        typeMappingSettingsModel.saveSettingsTo(settings);
        settings.addString(DBQueryReaderNodeModel.CFG_SQL_STATEMENT, "SELECT * FROM PUBLIC.USER_TABLE");
        final PortObjectSpec[] portObjectSpec =
            closeConfiureDialog(settings, new PortObjectSpec[]{new DBSessionPortObjectSpec(getSessionID())});

        // then
        assertThat(portObjectSpec, arrayWithSize(1));
        assertNull(portObjectSpec[0]);
    }

    @Test
    public void throwException_whenNoQueryProvided() throws Throwable {
        // given
        testSetup();

        final NodeSettings settings = new NodeSettings("node_settings");
        openConfigureDialog(settings);
        final SettingsModelDataTypeMapping<SQLType> typeMappingSettingsModel =
            new SettingsModelDatabaseDataTypeMapping("output_type_mapping", DataTypeMappingDirection.EXTERNAL_TO_KNIME);
        assertThat(typeMappingSettingsModel.getDataTypeMappingConfiguration(), notNullValue());
        typeMappingSettingsModel.saveSettingsTo(settings);

        // expect 
        m_thrown.expect(InvalidSettingsException.class);
        m_thrown.expectMessage("Please enter a SQL statement");

        // when
        closeConfiureDialog(settings, new PortObjectSpec[]{new DBSessionPortObjectSpec(getSessionID())});

    }

    @Test
    public void canExecuteNode() throws Throwable {
        // given
        canConfigureNode();
        DBHelper.execute("insert into user_table values (1, 'John');");

        // when
        final PortObject[] portObjects = executeNode(new PortObject[]{new DBSessionPortObject(getSessionID())});

        // then
        assertThat(portObjects, arrayWithSize(1));
        assertThat(portObjects[0], Matchers.instanceOf(BufferedDataTable.class));
        // and
        final BufferedDataTable dataTable = (BufferedDataTable)portObjects[0];
        assertThat(dataTable.size(), equalTo(1L));
        // and
        final DataRow row1 = dataTable.iterator().next();
        assertThat(((IntValue)row1.getCell(0)).getIntValue(), equalTo(1));
        assertThat(((StringValue)row1.getCell(1)).getStringValue(), equalTo("John"));

    }
}
