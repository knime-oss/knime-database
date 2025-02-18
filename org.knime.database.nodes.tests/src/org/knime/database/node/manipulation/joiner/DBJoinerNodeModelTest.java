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

package org.knime.database.node.manipulation.joiner;

import static org.hamcrest.Matchers.arrayWithSize;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.Assert.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.knime.database.node.TestConstants.EXTERNAL_TO_KNIME_MAPPING_DATA;
import static org.knime.database.node.TestConstants.KNIME_TO_EXTERNAL_MAPPING_DATA;
import static org.knime.database.node.TestConstants.TEST_SESSION_ID_OTHER;

import java.sql.JDBCType;

import org.hamcrest.CoreMatchers;
import org.junit.jupiter.api.Test;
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

    @Override
    protected NodeFactory<DBJoinNodeModel> createNodeFactory() {
        return new DBJoinNodeFactory();
    }

    @Test
    public void throwException_whenConnectWithoutValidSettings() throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();
        final var settings = new NodeSettings("node_settings");
        addJoinOnColumns(settings, "leftJoinOnColumns", new String[]{}); //Clear joins to create error
        setSettings(settings, false, true, true, "(*)", DuplicateHandling.APPEND_SUFFIX_AUTOMATIC.toString(),
            JoinType.INNER_JOIN.toString());
        SettingsHelper.addConfigForColumnSelection(settings, "leftColumns", new String[]{"USER_ID", "USER_NAME"},
            new String[]{});
        SettingsHelper.addConfigForColumnSelection(settings, "rightColumns", new String[]{"USER_ID"},
            new String[]{"USER_NAME"});

        // when
        InvalidSettingsException exception =
            assertThrows(InvalidSettingsException.class, () -> closeConfigureDialog(settings,
                new PortObjectSpec[]{getDataPortObjectSpec(), getDataPortObjectSpec()}));

        // then
        assertEquals("At least one pair of columns to join on has to be selected", exception.getMessage(),
            "Should have the correct exception message");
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
        InvalidSettingsException exception = assertThrows(InvalidSettingsException.class,
            () -> closeConfigureDialog(settings,
                new PortObjectSpec[]{getDataPortObjectSpec(), DBDataPortObjectSpec.create(null, TEST_SESSION_ID_OTHER,
                    KNIME_TO_EXTERNAL_MAPPING_DATA, EXTERNAL_TO_KNIME_MAPPING_DATA, () -> getDBDataObject())}));

        // then
        assertEquals("Different database connections not supported", exception.getMessage(),
            "Should have the correct exception message");
    }

    @Test
    public void throwException_withDuplicateColumns_withDontExecute() throws Throwable {
        // given
        connectToInputPort();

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
        InvalidSettingsException exception =
            assertThrows(InvalidSettingsException.class, () -> closeConfigureDialog(settings,
                new PortObjectSpec[]{getDataPortObjectSpec(), getDataPortObjectSpec()}));

        // then
        assertEquals("Duplicate columns found, the node will not execute. Fix the selected columns.",
            exception.getMessage(), "Should have the correct exception message");
    }

    @Test
    public void throwException_withoutColumns() throws Throwable {
        // given
        connectToInputPort();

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
        InvalidSettingsException exception =
            assertThrows(InvalidSettingsException.class, () -> closeConfigureDialog(settings,
                new PortObjectSpec[]{getDataPortObjectSpec(), getDataPortObjectSpec()}));

        // then
        assertEquals("No column selected", exception.getMessage(), "Should have the correct exception message");
    }

    @Test
    public void throwException_withoutValidColumns() throws Throwable {
        // given
        connectToInputPort();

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
        InvalidSettingsException exception =
            assertThrows(InvalidSettingsException.class, () -> closeConfigureDialog(settings,
                new PortObjectSpec[]{getDataPortObjectSpec(), getDataPortObjectSpec()}));

        // then
        assertEquals("No column selected", exception.getMessage(), "Should have the correct exception message");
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
