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
package org.knime.database.node.io.load;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.hamcrest.Matchers.arrayWithSize;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.is;
import static org.junit.Assert.assertThat;
import static org.knime.database.node.testing.framework.helper.DBHelper.execute;
import static org.knime.database.node.testing.framework.helper.DBHelper.executeQuery;
import static org.knime.database.node.testing.framework.helper.DataHelper.bufferedDataTableBuilder;
import static org.knime.database.node.testing.framework.helper.DataHelper.dataTableSpecBulder;

import org.hamcrest.Matchers;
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
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.extension.h2.H2;
import org.knime.database.node.testing.framework.DBNodeModelTest;

@SuppressWarnings("javadoc")
public class DBLoaderNodeModelTest extends DBNodeModelTest<DBLoaderNodeModel> {

    private static final String MESSAGE_DATABASE_TYPE_CHANGED_TO_H2 =
            "The database type has been changed to H2. Please confirm the new settings in the dialog.";

    private static DataTableSpec createDataTableSpec() {
        return dataTableSpecBulder().with("interger_value", IntCell.TYPE).with("string_value", StringCell.TYPE).build();
    }

    @Rule
    public final ExpectedException m_thrown = ExpectedException.none();

    @Test
    public void throwException_whenSessionDoesNotExist() throws Throwable {
        // given
        createNodeWithInputPorts();
        // expect
        m_thrown.expect(InvalidSettingsException.class);
        m_thrown.expectMessage(is(equalTo("Database session does not exist.")));
        // when
        connectToInPorts(createDataTableSpec(), createDBSessionPortObjectSpec(), null);
    }

    @Test
    public void throwException_whenNewNodeReceivesDatabaseType() throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();
        // expect
        m_thrown.expect(InvalidSettingsException.class);
        m_thrown.expectMessage(is(equalTo(MESSAGE_DATABASE_TYPE_CHANGED_TO_H2)));
        // when
        connectToInPorts(createDataTableSpec(), createDBSessionPortObjectSpec(), null);
    }

    @Test
    public void canConfigureNode() throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();
        try {
            connectToInPorts(createDataTableSpec(), createDBSessionPortObjectSpec(), null);
        } catch (final InvalidSettingsException exception) {
            if (!MESSAGE_DATABASE_TYPE_CHANGED_TO_H2.equals(exception.getMessage())) {
                throw exception;
            }
        }
        final NodeSettings settings = new NodeSettings("");
        openConfigureDialog(settings);
        // when
        settings.addString("dbType", H2.DB_TYPE.getId());
        final NodeSettingsWO tableNameSettings = settings.addNodeSettings("tableName");
        tableNameSettings.addString("schema", "PUBLIC");
        tableNameSettings.addString("table", "loaded_data");
        final NodeSettingsWO fileFormatSettings = settings.addNodeSettings("fileFormat");
        fileFormatSettings.addString("colSeparator", ",");
        fileFormatSettings.addString("missing", "");
        fileFormatSettings.addString("quoteBegin", "\"");
        fileFormatSettings.addString("quoteEnd", "\"");
        fileFormatSettings.addString("quoteMode", "STRINGS");
        fileFormatSettings.addString("quoteReplacement", "");
        fileFormatSettings.addString("sepReplacePattern", "");
        fileFormatSettings.addBoolean("ReplSepInStrings", false);
        fileFormatSettings.addBoolean("writeColHeader", true);
        fileFormatSettings.addBoolean("writeRowHeader", false);
        fileFormatSettings.addChar("decimalSeparator", '.');
        fileFormatSettings.addString("lineEndingMode", "SYST");
        fileFormatSettings.addString("charSet", UTF_8.name());
        fileFormatSettings.addBoolean("scientificExtrema", true);
        final PortObjectSpec[] portObjectSpecs = closeConfigureDialog(settings, createDataTableSpec(), createDBSessionPortObjectSpec(), null);
        // then
        assertThat(portObjectSpecs, is(arrayWithSize(1)));
    }

    @Test
    public void canExecuteNode() throws Throwable {
        // given
        canConfigureNode();
        execute("CREATE TABLE \"loaded_data\" (int_val integer, str_val varchar(20))");
        // when
        final PortObject[] portObjects = executeNode(createBufferedDataTable(), createDBSessionPortObject(), null);
        // then
        assertThat(portObjects, is(arrayWithSize(1)));
        final Object[][] result = executeQuery("SELECT * FROM \"loaded_data\" ORDER BY int_val");
        assertThat(result, is(Matchers.<Object[]>arrayWithSize(5)));
        assertThat(result[0][0], is(equalTo(0)));
        assertThat(result[0][1], is(equalTo("zero")));
        assertThat(result[1][0], is(equalTo(1)));
        assertThat(result[1][1], is(equalTo("one")));
        assertThat(result[2][0], is(equalTo(2)));
        assertThat(result[2][1], is(equalTo("two")));
        assertThat(result[3][0], is(equalTo(3)));
        assertThat(result[3][1], is(equalTo("three")));
        assertThat(result[4][0], is(equalTo(4)));
        assertThat(result[4][1], is(equalTo("four")));
    }

    @Override
    protected NodeFactory<DBLoaderNodeModel> createNodeFactory() {
        return new DBLoaderNodeFactory();
    }

    private BufferedDataTable createBufferedDataTable() {
        return bufferedDataTableBuilder(createDataTableSpec(), getContext())
                .withRow(new IntCell(0), new StringCell("zero"))
                .withRow(new IntCell(1), new StringCell("one"))
                .withRow(new IntCell(2), new StringCell("two"))
                .withRow(new IntCell(3), new StringCell("three"))
                .withRow(new IntCell(4), new StringCell("four"))
                .build();
    }

}
