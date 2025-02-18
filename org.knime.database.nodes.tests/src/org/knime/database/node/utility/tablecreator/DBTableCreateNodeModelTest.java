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

package org.knime.database.node.utility.tablecreator;

import static org.hamcrest.Matchers.arrayWithSize;
import static org.junit.Assert.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.apache.commons.lang3.tuple.Pair;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.node.testing.framework.DBNodeModelTest;
import org.knime.database.node.utility.tablecreator.util.DBTableCreatorConfiguration;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.port.DBSessionPortObjectSpec;

@SuppressWarnings("javadoc")
public class DBTableCreateNodeModelTest extends DBNodeModelTest<DBTableCreateNodeModel> {

    @Override
    protected NodeFactory<DBTableCreateNodeModel> createNodeFactory() {
        return new DBTableCreateNodeFactory();
    }

    @Test
    public void canConnectToInPort() throws Throwable {
        connectToInputPort();
    }

    private PortObjectSpec[] connectToInputPort() throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();
        final DBSessionPortObjectSpec sessionPortObjectSpec = createDBSessionPortObjectSpec();

        // when
        try {
            return connectToInPorts(new PortObjectSpec[]{sessionPortObjectSpec, null});
        } catch (InvalidSettingsException e) {
            if (!DBTableCreateNodeModel.MSG_EMPTY_TABLE.equals(e.getMessage())) {
                throw e;
            }
        }
        return null;
    }

    @Test
    public void failToConfigureNode_withEmtpyTableName() throws Throwable {
        // given
        connectToInputPort();
        final DBSessionPortObjectSpec sessionPortObjectSpec = createDBSessionPortObjectSpec();
        final NodeSettings settings = new NodeSettings("node_settings");
        openConfigureDialog(settings);

        // when
        updateDialogSettings(settings, "", false, Pair.of("col1", "varchar"));

        InvalidSettingsException exception = assertThrows(InvalidSettingsException.class,
            () -> closeConfigureDialog(settings, new PortObjectSpec[]{sessionPortObjectSpec, null}));

        // then
        assertEquals(DBTableCreateNodeModel.MSG_EMPTY_TABLE, exception.getMessage(),
            "Should have the correct exception message");
    }

    @Test
    public void failToConfigureNode_withNoColumnSpecs() throws Throwable {
        // given
        connectToInputPort();
        final DBSessionPortObjectSpec sessionPortObjectSpec = createDBSessionPortObjectSpec();
        final NodeSettings settings = new NodeSettings("node_settings");
        openConfigureDialog(settings);

        // when
        updateDialogSettings(settings, "myTable", false);

        InvalidSettingsException exception = assertThrows(InvalidSettingsException.class,
            () -> closeConfigureDialog(settings, new PortObjectSpec[]{sessionPortObjectSpec, null}));

        // then
        assertEquals(DBTableCreateNodeModel.MSG_NO_COLUMN, exception.getMessage(),
            "Should have the correct exception message");
    }

    @Test
    public void canConfigureNode() throws Throwable {
        // given
        connectToInputPort();
        final DBSessionPortObjectSpec sessionPortObjectSpec = createDBSessionPortObjectSpec();
        final NodeSettings settings = new NodeSettings("node_settings");
        openConfigureDialog(settings);

        // when
        updateDialogSettings(settings, "mytable", false, Pair.of("col1", "varchar"));

        final PortObjectSpec[] portObjectSpec =
            closeConfigureDialog(settings, new PortObjectSpec[]{sessionPortObjectSpec, null});

        // then
        assertThat(portObjectSpec, Matchers.arrayWithSize(1));
        assertEquals(portObjectSpec[0], sessionPortObjectSpec);
    }

    @SuppressWarnings("unchecked")
    @Test
    public void canExecuteNode() throws Throwable {
        // given
        configureNode("tableName", false, Pair.of("col1", "varchar"));

        // when
        final DBSessionPortObject inDbSession = createDBSessionPortObject();
        final PortObject[] portObjects = executeNode(new PortObject[]{inDbSession, null});

        // then
        assertThat(portObjects, arrayWithSize(1));
        final DBSessionPortObject outSpec = ((DBSessionPortObject)portObjects[0]);
        assertEquals(outSpec, inDbSession);

    }

    @SuppressWarnings("unchecked")
    private NodeSettings configureNode(final String tableName, final boolean dynamic,
        final Pair<String, String>... cols) throws Throwable {
        connectToInputPort();

        final NodeSettings settings = new NodeSettings("node_settings");
        updateDialogSettings(settings, tableName, dynamic, cols);

        closeConfigureDialog(settings, new PortObjectSpec[]{createDBSessionPortObjectSpec(), null});

        return settings;
    }

    @SafeVarargs
    private static void updateDialogSettings(final NodeSettings settings, final String tableName, final boolean dynamic,
        final Pair<String, String>... cols) {
        final DBTableCreatorConfiguration conf = new DBTableCreatorConfiguration();
        conf.setTableName(tableName);
        conf.getUseDynamicSettingsModel().setBooleanValue(dynamic);
        conf.saveSettingsForModel(settings);
        if (cols != null && cols.length > 0) {
            final NodeSettingsWO root = settings.addNodeSettings(DBTableCreatorConfiguration.CFG_COLUMNS_SETTINGS);
            int i = 0;
            for (Pair<String, String> col : cols) {
                final NodeSettingsWO colSetting = root.addNodeSettings("Column" + i++);
                colSetting.addString("columnName", col.getLeft());
                colSetting.addString("sqlTypeString", col.getRight());
                colSetting.addBoolean("notNull", false);
            }
        }
    }

}
