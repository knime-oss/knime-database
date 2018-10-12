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

package org.knime.database.node.manipulation.sorter;

import static org.hamcrest.Matchers.arrayWithSize;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThat;

import java.sql.JDBCType;
import java.util.stream.IntStream;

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
import org.knime.core.node.config.Config;
import org.knime.core.node.config.base.ConfigBooleanEntry;
import org.knime.core.node.config.base.ConfigIntEntry;
import org.knime.core.node.config.base.ConfigStringEntry;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.DBDataObject;
import org.knime.database.SQLQuery;
import org.knime.database.node.testing.framework.DBNodeModelTest;
import org.knime.database.node.testing.framework.helper.DBHelper;
import org.knime.database.node.testing.framework.helper.DataHelper;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;

/**
 * Testcases for {@link DBSorterNodeModel}.
 *
 * @author Mor Kalla
 */
@SuppressWarnings("javadoc")
public class DBSorterNodeModelTest extends DBNodeModelTest<DBSorterNodeModel> {

    @Rule
    public final ExpectedException m_thrown = ExpectedException.none();

    @Override
    protected NodeFactory<DBSorterNodeModel> createNodeFactory() {
        return new DBSorterNodeFactory();
    }

    @Test
    public void throwException_withoutValidColumns() throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();

        DBHelper.execute("CREATE TABLE USER_TABLE (USER_ID INTEGER, USER_NAME varchar(20))");

        connectToInPorts(new PortObjectSpec[]{getDataPortObjectSpec()});

        final NodeSettings settings = new NodeSettings("node_settings");
        updateDialog(settings, new String[]{"USER_ID1", "USER_NAME1"}, new boolean[]{true, false});

        //expect
        m_thrown.expect(InvalidSettingsException.class);
        m_thrown.expectMessage("Can't filter according to selected column \"USER_ID1\"");

        // when
        closeConfiureDialog(settings, new PortObjectSpec[]{getDataPortObjectSpec()});
    }

    @Test
    public void canConfigureNode() throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();

        DBHelper.execute("CREATE TABLE USER_TABLE (USER_ID INTEGER, USER_NAME varchar(20))");

        connectToInPorts(new PortObjectSpec[]{getDataPortObjectSpec()});

        final NodeSettings settings = new NodeSettings("node_settings");
        updateDialog(settings, new String[]{"USER_ID", "USER_NAME"}, new boolean[]{false, false});

        // when
        final PortObjectSpec[] portObjectSpec =
            closeConfiureDialog(settings, new PortObjectSpec[]{getDataPortObjectSpec()});

        //then
        assertThat(portObjectSpec, arrayWithSize(1));
        assertNotNull(portObjectSpec[0]);

        final DataTableSpec tableSpec = ((DBDataPortObjectSpec)portObjectSpec[0]).getData().getKNIMETableSpec();
        assertThat(tableSpec.getNumColumns(), equalTo(2));
        assertThat(tableSpec.getColumnNames()[0], CoreMatchers.containsString("USER_ID"));
    }

    @Test
    public void canExecuteNode() throws Throwable {
        // given
        canConfigureNode();

        DBHelper.execute("INSERT INTO USER_TABLE VALUES (1, 'John')");
        DBHelper.execute("INSERT INTO USER_TABLE VALUES (2, 'Anna')");
        DBHelper.execute("INSERT INTO USER_TABLE VALUES (3, 'John')");

        // when
        final PortObject[] portObjects =
            executeNode(new PortObject[]{new DBDataPortObject(getSessionID(), getDBDataObject())});

        // then
        final SQLQuery sortedQuery = ((DBDataPortObject)portObjects[0]).getData().getQuery();

        assertThat(portObjects, arrayWithSize(1));

        final Object[][] dbResult = DBHelper.executeQuery(sortedQuery.getQuery());
        assertThat(dbResult, arrayWithSize(3));
        assertThat(dbResult[0][0], equalTo(3));
        assertThat(dbResult[0][1], equalTo("John"));
        assertThat(dbResult[1][1], equalTo("Anna"));
        assertThat(dbResult[2][0], equalTo(1));
    }

    private void updateDialog(final NodeSettings settings, final String[] columns, final boolean[] sortOrders) {
        final Config columnConfig = settings.addConfig("columns");
        columnConfig.addEntry(new ConfigIntEntry("array-size", columns.length));
        IntStream.range(0, columns.length)
            .forEach(i -> columnConfig.addEntry(new ConfigStringEntry(Integer.toString(i), columns[i])));

        final Config orderConfig = settings.addConfig("sortOrders");
        orderConfig.addEntry(new ConfigIntEntry("array-size", sortOrders.length));
        IntStream.range(0, sortOrders.length)
            .forEach(i -> orderConfig.addEntry(new ConfigBooleanEntry(Integer.toString(i), sortOrders[i])));
    }

    private DBDataPortObjectSpec getDataPortObjectSpec() throws InvalidSettingsException {
        return DBDataPortObjectSpec.create(getSessionID(), () -> getDBDataObject());
    }

    private DBDataObject getDBDataObject() {
        return DataHelper.dbDataObjectBuilder("SELECT * FROM PUBLIC.USER_TABLE")
            .with("USER_ID", IntCell.TYPE, JDBCType.INTEGER).with("USER_NAME", StringCell.TYPE, JDBCType.VARCHAR)
            .build();
    }

}
