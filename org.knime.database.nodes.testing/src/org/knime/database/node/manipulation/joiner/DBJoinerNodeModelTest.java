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

package org.knime.database.node.manipulation.joiner;

import static org.hamcrest.Matchers.arrayWithSize;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.Assert.assertThat;
import static org.knime.database.node.TestConstants.EXTERNAL_TO_KNIME_MAPPING_DATA;
import static org.knime.database.node.TestConstants.KNIME_TO_EXTERNAL_MAPPING_DATA;
import static org.knime.database.node.TestConstants.TEST_SESSION_ID_OTHER;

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
import org.knime.core.node.config.Config;
import org.knime.core.node.config.base.ConfigIntEntry;
import org.knime.core.node.config.base.ConfigStringEntry;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.DBDataObject;
import org.knime.database.SQLQuery;
import org.knime.database.agent.joiner.DuplicateHandling;
import org.knime.database.agent.joiner.JoinType;
import org.knime.database.node.testing.framework.DBNodeModelTest;
import org.knime.database.node.testing.framework.helper.DBHelper;
import org.knime.database.node.testing.framework.helper.DataHelper;
import org.knime.database.node.testing.framework.helper.SettingsHelper;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;

/**
 *
 * @author Mor Kalla
 */
@SuppressWarnings("javadoc")
public class DBJoinerNodeModelTest extends DBNodeModelTest<DBJoinNodeModel> {

    @Rule
    public final ExpectedException m_thrown = ExpectedException.none();

    @Override
    protected NodeFactory<DBJoinNodeModel> createNodeFactory() {
        return new DBJoinNodeFactory();
    }

    @Test
    public void throwException_whenConnectWithoutValidSettings() throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();

        m_thrown.expect(InvalidSettingsException.class);
        m_thrown.expectMessage("At least one pair of columns to join on has to be selected");

        // when
        connectToInPorts(new PortObjectSpec[]{getDataPortObjectSpec(), getDataPortObjectSpec()});
    }

    private void connectToInputPort() throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();

        DBHelper.execute("CREATE TABLE USER_TABLE (USER_ID INTEGER, USER_NAME varchar(20))");

        try {
            connectToInPorts(new PortObjectSpec[]{getDataPortObjectSpec(), getDataPortObjectSpec()});
        } catch (final InvalidSettingsException e) {
            if (!"At least one pair of columns to join on has to be selected".equals(e.getMessage())) {
                throw e;
            }
        }
    }

    @Test
    public void throwException_withValidSettings_withDifferentDatabases() throws Throwable {
        // given
        connectToInputPort();
        DBHelper.registerNonDefaultDBSession();

        m_thrown.expect(InvalidSettingsException.class);
        m_thrown.expectMessage("Different database connections not supported");

        final NodeSettings settings = new NodeSettings("node_settings");
        addJoinOnColumns(settings, "leftJoinOnColumns", new String[]{"USER_ID"});
        addJoinOnColumns(settings, "rightJoinOnColumns", new String[]{"USER_ID"});
        setSettings(settings, false, true, true, "(*)", DuplicateHandling.APPEND_SUFFIX_AUTOMATIC.toString(),
            JoinType.INNER_JOIN.toString());
        SettingsHelper.addConfigForColumnSelection(settings, "leftColumns", new String[]{"USER_ID"},
            new String[]{"USER_NAME"});
        SettingsHelper.addConfigForColumnSelection(settings, "rightColumns", new String[]{"USER_ID"},
            new String[]{"USER_NAME"});

        // when
        closeConfigureDialog(settings,
            new PortObjectSpec[]{getDataPortObjectSpec(), DBDataPortObjectSpec.create(null, TEST_SESSION_ID_OTHER, 
                KNIME_TO_EXTERNAL_MAPPING_DATA, EXTERNAL_TO_KNIME_MAPPING_DATA, () -> getDBDataObject())});
    }

    @Test
    public void throwException_withDuplicateColumns_withDontExecute() throws Throwable {
        // given
        connectToInputPort();

        m_thrown.expect(InvalidSettingsException.class);
        m_thrown.expectMessage(
            "Duplicate columns found, the node will not execute. Fix it on the \"Columns Selection\" tab");

        final NodeSettings settings = new NodeSettings("node_settings");
        addJoinOnColumns(settings, "leftJoinOnColumns", new String[]{"USER_ID", "USER_NAME"});
        addJoinOnColumns(settings, "rightJoinOnColumns", new String[]{"USER_ID", "USER_NAME"});
        setSettings(settings, false, false, false, "(*)", DuplicateHandling.DO_NOT_EXECUTE.toString(),
            JoinType.INNER_JOIN.toString());
        SettingsHelper.addConfigForColumnSelection(settings, "leftColumns", new String[]{"USER_ID", "USER_NAME"},
            new String[]{});
        SettingsHelper.addConfigForColumnSelection(settings, "rightColumns", new String[]{"USER_ID"},
            new String[]{"USER_NAME"});

        // when
        closeConfigureDialog(settings, new PortObjectSpec[]{getDataPortObjectSpec(), getDataPortObjectSpec()});
    }

    @Test
    public void throwException_withoutColumns() throws Throwable {
        // given
        connectToInputPort();

        m_thrown.expect(InvalidSettingsException.class);
        m_thrown.expectMessage("No column selected");

        final NodeSettings settings = new NodeSettings("node_settings");
        addJoinOnColumns(settings, "leftJoinOnColumns", new String[]{"USER_ID", "USER_NAME"});
        addJoinOnColumns(settings, "rightJoinOnColumns", new String[]{"USER_ID", "USER_NAME"});
        setSettings(settings, false, false, false, "(*)", DuplicateHandling.DO_NOT_EXECUTE.toString(),
            JoinType.INNER_JOIN.toString());
        SettingsHelper.addConfigForColumnSelection(settings, "leftColumns", new String[]{},
            new String[]{"USER_ID", "USER_NAME"});
        SettingsHelper.addConfigForColumnSelection(settings, "rightColumns", new String[]{},
            new String[]{"USER_ID", "USER_NAME"});

        // when
        closeConfigureDialog(settings, new PortObjectSpec[]{getDataPortObjectSpec(), getDataPortObjectSpec()});
    }

    @Test
    public void throwException_withoutValidColumns() throws Throwable {
        // given
        connectToInputPort();

        m_thrown.expect(InvalidSettingsException.class);
        m_thrown.expectMessage("No column selected");

        final NodeSettings settings = new NodeSettings("node_settings");
        addJoinOnColumns(settings, "leftJoinOnColumns", new String[]{"USER_ID", "USER_NAME"});
        addJoinOnColumns(settings, "rightJoinOnColumns", new String[]{"USER_ID", "USER_NAME"});
        setSettings(settings, true, true, false, "(*)", DuplicateHandling.DO_NOT_EXECUTE.toString(),
            JoinType.INNER_JOIN.toString());
        SettingsHelper.addConfigForColumnSelection(settings, "leftColumns", new String[]{"USER_ID", "USER_NAME"},
            new String[]{});
        SettingsHelper.addConfigForColumnSelection(settings, "rightColumns", new String[]{"USER_ID", "USER_NAME"},
            new String[]{});

        // when
        closeConfigureDialog(settings, new PortObjectSpec[]{getDataPortObjectSpec(), getDataPortObjectSpec()});
    }

    @Test
    public void canConfigureNode() throws Throwable {
        // given
        connectToInputPort();

        final NodeSettings settings = new NodeSettings("node_settings");
        updateDialog(settings);

        // when
        final PortObjectSpec[] portObjectSpec =
            closeConfigureDialog(settings, new PortObjectSpec[]{getDataPortObjectSpec(), getDataPortObjectSpec()});

        assertThat(portObjectSpec, arrayWithSize(1));

        final DataTableSpec tableSpec = ((DBDataPortObjectSpec)portObjectSpec[0]).getData().getKNIMETableSpec();
        assertThat(tableSpec.getNumColumns(), equalTo(3));
        assertThat(tableSpec.getColumnNames()[2], CoreMatchers.containsString("USER_ID(*)"));
    }

    @Test
    public void canExecuteNode() throws Throwable {
        // given
        canConfigureNode();

        DBHelper.execute("INSERT INTO USER_TABLE VALUES (1, 'John')");
        DBHelper.execute("INSERT INTO USER_TABLE VALUES (2, 'Anna')");
        DBHelper.execute("INSERT INTO USER_TABLE VALUES (3, 'John')");

        // when
        final PortObject[] portObjects = executeNode(
            new PortObject[]{createDBDataPortObject(getDBDataObject()), createDBDataPortObject(getDBDataObject())});

        // then
        final SQLQuery joinQuery = ((DBDataPortObject)portObjects[0]).getData().getQuery();

        assertThat(portObjects, arrayWithSize(1));

        final Object[][] dbResult = DBHelper.executeQuery(joinQuery.getQuery());
        assertThat(dbResult, arrayWithSize(5));
        assertThat(dbResult[0][0], equalTo(1));
        assertThat(dbResult[0][1], equalTo("John"));
        assertThat(dbResult[0][2], equalTo(1));
        assertThat(dbResult[2][2], equalTo(2));
        assertThat(dbResult[2][1], equalTo("Anna"));
        assertThat(dbResult[3][2], equalTo(1));
    }

    private static void updateDialog(final NodeSettings settings) {
        addJoinOnColumns(settings, "leftJoinOnColumns", new String[]{"USER_ID", "USER_NAME"});
        addJoinOnColumns(settings, "rightJoinOnColumns", new String[]{"USER_ID", "USER_NAME"});
        setSettings(settings, false, false, false, "(*)", DuplicateHandling.APPEND_SUFFIX.toString(),
            JoinType.INNER_JOIN.toString());
        SettingsHelper.addConfigForColumnSelection(settings, "leftColumns", new String[]{"USER_ID", "USER_NAME"},
            new String[]{});
        SettingsHelper.addConfigForColumnSelection(settings, "rightColumns", new String[]{"USER_ID"},
            new String[]{"USER_NAME"});
    }

    private static void setSettings(final NodeSettings settings, final boolean filterLeft, final boolean filterRight,
        final boolean andComposition, final String customSuffix, final String duplicateHandling,
        final String joinMode) {
        settings.addBoolean("filterLeftJoinOnColumns", filterLeft);
        settings.addBoolean("filterRightJoinOnColumns", filterRight);
        settings.addBoolean("andComposition", andComposition);
        settings.addString("customSuffix", customSuffix);
        settings.addString("duplicateHandling", duplicateHandling);
        settings.addString("joinMode", joinMode);
    }

    private static void addJoinOnColumns(final NodeSettings settings, final String configId, final String[] columns) {
        final Config config = settings.addConfig(configId);
        config.addEntry(new ConfigIntEntry("array-size", columns.length));
        for (int i = 0; i < columns.length; i++) {
            config.addEntry(new ConfigStringEntry(String.valueOf(i), columns[i]));
        }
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
