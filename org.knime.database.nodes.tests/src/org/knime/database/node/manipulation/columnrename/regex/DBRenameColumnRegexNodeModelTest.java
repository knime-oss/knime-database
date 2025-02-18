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

package org.knime.database.node.manipulation.columnrename.regex;

import static org.hamcrest.Matchers.arrayWithSize;
import static org.junit.Assert.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.sql.JDBCType;

import org.hamcrest.CoreMatchers;
import org.junit.jupiter.api.Test;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.DBDataObject;
import org.knime.database.node.testing.framework.DBNodeModelTest;
import org.knime.database.node.testing.framework.helper.DBHelper;
import org.knime.database.node.testing.framework.helper.DataHelper;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;

@SuppressWarnings("javadoc")
public class DBRenameColumnRegexNodeModelTest extends DBNodeModelTest<DBRenameColumnRegexNodeModel> {

    @Override
    protected NodeFactory<DBRenameColumnRegexNodeModel> createNodeFactory() {
        return new DBRenameColumnRegexNodeFactory();
    }

    private void connectToInputPort() throws Throwable {
        registerDBSession();
        createNodeWithInputPorts();

        DBHelper.execute("CREATE TABLE USER_TABLE (USER_ID INTEGER, USER_NAME varchar(20))");

        connectToInPorts(new PortObjectSpec[]{getDataPortObjectSpec()});
    }

    @Test
    public void failToConfigureNode_withInvalidGroupIndex() throws Throwable {
        // given
        connectToInputPort();

        final NodeSettings settings = new NodeSettings("node_settings");
        updateDialog(settings, "user_(.+)", "CLIENT$2", true, false);

        // when
        InvalidSettingsException exception = assertThrows(InvalidSettingsException.class,
            () -> closeConfigureDialog(settings, new PortObjectSpec[]{getDataPortObjectSpec()}));

        // then
        assertEquals("Error in replacement string: No group 2", exception.getMessage(),
            "Should have the correct exception message");
    }

    @Test
    public void failToConfigureNode_withEmptySearchString() throws Throwable {
        // given
        connectToInputPort();

        final NodeSettings settings = new NodeSettings("node_settings");
        updateDialog(settings, "", "CLIENT$1", true, false);

        // when
        InvalidSettingsException exception = assertThrows(InvalidSettingsException.class,
            () -> closeConfigureDialog(settings, new PortObjectSpec[]{getDataPortObjectSpec()}));

        // then
        assertEquals(DBRenameColumnRegexConfig.MSG_EMPTY_SEARCH_STRING, exception.getMessage(),
            "Should have the correct exception message");
    }

    @Test
    public void canConfigureNode() throws Throwable {
        // given
        connectToInputPort();

        final NodeSettings settings = new NodeSettings("node_settings");
        updateDialog(settings, "user_(.+)", "CLIENT$1", true, false);

        // when
        final PortObjectSpec[] portObjectSpec =
            closeConfigureDialog(settings, new PortObjectSpec[]{getDataPortObjectSpec()});

        //then
        assertThat(portObjectSpec, arrayWithSize(1));
    }

    @Test
    public void canExecuteNode() throws Throwable {
        // given
        configureNode("user_(.+)", "CLIENT$1", true, false);

        // when
        final PortObject[] portObjects = executeNode(new PortObject[]{createDBDataPortObject(getDBDataObject())});

        // then
        final DataTableSpec outSpec = ((DBDataPortObject)portObjects[0]).getData().getKNIMETableSpec();

        assertThat(portObjects, arrayWithSize(1));

        final String[] columns = outSpec.getColumnNames();
        assertThat(columns.length, CoreMatchers.is(2));
        assertThat(columns[0], CoreMatchers.is("CLIENTID"));
        assertThat(columns[1], CoreMatchers.is("CLIENTNAME"));
    }

    @Test
    public void canExecuteNode_withoutRenaming() throws Throwable {
        // given
        configureNode("user_(.+)", "CLIENT$1", false, false);

        // when
        final PortObject[] portObjects = executeNode(new PortObject[]{createDBDataPortObject(getDBDataObject())});

        // then
        final DataTableSpec outSpec = ((DBDataPortObject)portObjects[0]).getData().getKNIMETableSpec();

        assertThat(portObjects, arrayWithSize(1));

        final String[] columns = outSpec.getColumnNames();
        assertThat(columns.length, CoreMatchers.is(2));
        assertThat(columns[0], CoreMatchers.is("USER_ID"));
        assertThat(columns[1], CoreMatchers.is("USER_NAME"));
    }

    @Test
    public void canExecuteNode_withLiteral() throws Throwable {
        // given
        registerDBSession();

        createNodeWithInputPorts();

        DBHelper.execute("CREATE TABLE USER_TABLE (\"$USERID\" INTEGER, \"$USERNAME\" varchar(20))");

        final DBDataObject dataObject = DataHelper.dbDataObjectBuilder("SELECT * FROM PUBLIC.USER_TABLE")
            .with("$USERID", IntCell.TYPE, JDBCType.INTEGER).with("$USERNAME", StringCell.TYPE, JDBCType.VARCHAR)
            .build();

        final DBDataPortObject portObject = createDBDataPortObject(dataObject);

        final DBDataPortObjectSpec portSpec = portObject.getSpec();

        connectToInPorts(new PortObjectSpec[]{portSpec});

        final NodeSettings settings = new NodeSettings("node_settings");
        updateDialog(settings, "$", "", false, true);

        closeConfigureDialog(settings, new PortObjectSpec[]{portSpec});

        // when
        final PortObject[] portObjects = executeNode(new PortObject[]{portObject});

        // then
        final DataTableSpec outSpec = ((DBDataPortObject)portObjects[0]).getData().getKNIMETableSpec();

        assertThat(portObjects, arrayWithSize(1));

        final String[] columns = outSpec.getColumnNames();
        assertThat(columns.length, CoreMatchers.is(2));
        assertThat(columns[0], CoreMatchers.is("USERID"));
        assertThat(columns[1], CoreMatchers.is("USERNAME"));
    }

    private NodeSettings configureNode(final String search, final String replacement, final boolean caseSensitive,
        final boolean literal) throws Throwable {
        connectToInputPort();

        final NodeSettings settings = new NodeSettings("node_settings");
        updateDialog(settings, search, replacement, caseSensitive, literal);

        closeConfigureDialog(settings, new PortObjectSpec[]{getDataPortObjectSpec()});

        return settings;
    }

    private static void updateDialog(final NodeSettings settings, final String search, final String replacement,
        final boolean caseSensitive, final boolean literal) {

        settings.addString("searchString", search);
        settings.addString("replaceString", replacement);
        settings.addBoolean("isCaseInsensitive", caseSensitive);
        settings.addBoolean("isLiteral", literal);
    }

    private static DBDataPortObjectSpec getDataPortObjectSpec() throws InvalidSettingsException {
        return createDBDataPortObjectSpec(getDBDataObject());
    }

    private static DBDataObject getDBDataObject() {
        return DataHelper.dbDataObjectBuilder("SELECT * FROM PUBLIC.USER_TABLE")
            .with("USER_ID", IntCell.TYPE, JDBCType.INTEGER).with("USER_NAME", StringCell.TYPE, JDBCType.VARCHAR)
            .build();
    }

}
