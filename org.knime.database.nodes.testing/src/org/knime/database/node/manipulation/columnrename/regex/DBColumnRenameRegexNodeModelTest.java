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

package org.knime.database.node.manipulation.columnrename.regex;

import static org.hamcrest.Matchers.arrayWithSize;
import static org.junit.Assert.assertThat;

import java.sql.JDBCType;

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
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.DBDataObject;
import org.knime.database.node.testing.framework.DBNodeModelTest;
import org.knime.database.node.testing.framework.helper.DBHelper;
import org.knime.database.node.testing.framework.helper.DataHelper;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;

@SuppressWarnings("javadoc")
public class DBColumnRenameRegexNodeModelTest extends DBNodeModelTest<DBColumnRenameRegexNodeModel> {

    @Rule
    public final ExpectedException m_thrown = ExpectedException.none();

    @Override
    protected NodeFactory<DBColumnRenameRegexNodeModel> createNodeFactory() {
        return new DBColumnRenameRegexNodeFactory();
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

        //expect
        m_thrown.expect(InvalidSettingsException.class);
        m_thrown.expectMessage("Error in replacement string: No group 2");

        // when
        closeConfiureDialog(settings, new PortObjectSpec[]{getDataPortObjectSpec()});
    }

    @Test
    public void canConfigureNode() throws Throwable {
        // given
        connectToInputPort();

        final NodeSettings settings = new NodeSettings("node_settings");
        updateDialog(settings, "user_(.+)", "CLIENT$1", true, false);

        // when
        final PortObjectSpec[] portObjectSpec =
            closeConfiureDialog(settings, new PortObjectSpec[]{getDataPortObjectSpec()});

        //then
        assertThat(portObjectSpec, arrayWithSize(1));
    }

    @Test
    public void canExecuteNode() throws Throwable {
        // given
        configureNode("user_(.+)", "CLIENT$1", true, false);

        // when
        final PortObject[] portObjects =
            executeNode(new PortObject[]{new DBDataPortObject(getSessionID(), getDBDataObject())});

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
    public void canExecuteNode_withLiteral() throws Throwable {
        // given
        registerDBSession();

        createNodeWithInputPorts();

        DBHelper.execute("CREATE TABLE USER_TABLE (\"$USERID\" INTEGER, \"$USERNAME\" varchar(20))");

        final DBDataObject dataObject = DataHelper.dbDataObjectBuilder("SELECT * FROM PUBLIC.USER_TABLE")
            .with("$USERID", IntCell.TYPE, JDBCType.INTEGER).with("$USERNAME", StringCell.TYPE, JDBCType.VARCHAR)
            .build();

        final DBDataPortObject portObject = new DBDataPortObject(getSessionID(), dataObject);

        final DBDataPortObjectSpec portSpec = portObject.getSpec();

        connectToInPorts(new PortObjectSpec[]{portSpec});

        final NodeSettings settings = new NodeSettings("node_settings");
        updateDialog(settings, "$", "", false, true);

        closeConfiureDialog(settings, new PortObjectSpec[]{portSpec});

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

        closeConfiureDialog(settings, new PortObjectSpec[]{getDataPortObjectSpec()});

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
        return DBDataPortObjectSpec.create(getSessionID(), () -> getDBDataObject());
    }

    private static DBDataObject getDBDataObject() {
        return DataHelper.dbDataObjectBuilder("SELECT * FROM PUBLIC.USER_TABLE")
            .with("USER_ID", IntCell.TYPE, JDBCType.INTEGER).with("USER_NAME", StringCell.TYPE, JDBCType.VARCHAR)
            .build();
    }

}
