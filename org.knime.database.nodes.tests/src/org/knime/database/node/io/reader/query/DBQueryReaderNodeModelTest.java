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

package org.knime.database.node.io.reader.query;

import static org.hamcrest.Matchers.arrayWithSize;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.sql.SQLType;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.knime.core.data.DataRow;
import org.knime.core.data.IntValue;
import org.knime.core.data.StringValue;
import org.knime.core.node.BufferedDataTable;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.node.datatype.mapping.SettingsModelDatabaseDataTypeMapping;
import org.knime.database.node.testing.framework.DBNodeModelTest;
import org.knime.database.node.testing.framework.helper.DBHelper;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.node.datatype.mapping.SettingsModelDataTypeMapping;

@SuppressWarnings("javadoc")
public class DBQueryReaderNodeModelTest extends DBNodeModelTest<DBQueryReaderNodeModel> {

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
        final SettingsModelDataTypeMapping<SQLType> typeMappingSettingsModel = new SettingsModelDatabaseDataTypeMapping(
            "external_to_knime_mapping", DataTypeMappingDirection.EXTERNAL_TO_KNIME);
        assertThat(typeMappingSettingsModel.getDataTypeMappingConfigurationData(), notNullValue());
        typeMappingSettingsModel.saveSettingsTo(settings);
        settings.addString(DBQueryReaderNodeModel.CFG_SQL_STATEMENT, "SELECT * FROM PUBLIC.USER_TABLE");
        final PortObjectSpec[] portObjectSpec =
            closeConfigureDialog(settings, new PortObjectSpec[]{createDBSessionPortObjectSpec()});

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
        final SettingsModelDataTypeMapping<SQLType> typeMappingSettingsModel = new SettingsModelDatabaseDataTypeMapping(
            "external_to_knime_mapping", DataTypeMappingDirection.EXTERNAL_TO_KNIME);
        assertThat(typeMappingSettingsModel.getDataTypeMappingConfigurationData(), notNullValue());
        typeMappingSettingsModel.saveSettingsTo(settings);

        // when
        InvalidSettingsException exception = assertThrows(InvalidSettingsException.class,
            () -> closeConfigureDialog(settings, new PortObjectSpec[]{createDBSessionPortObjectSpec()}));

        // then
        assertEquals("Please enter a SQL statement", exception.getMessage(),
            "Should have the correct exception message");
    }

    @Test
    public void canExecuteNode() throws Throwable {
        // given
        canConfigureNode();
        DBHelper.execute("insert into user_table values (1, 'John');");

        // when
        final PortObject[] portObjects = executeNode(new PortObject[]{createDBSessionPortObject()});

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
