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
 *
 * History
 *   19 Mar 2026 (Paul Baernreuther, KNIME GmbH, Germany): created
 */
package org.knime.database.node.manipulation.pivot;

import java.io.FileInputStream;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.sql.JDBCType;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Collections;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.knime.base.node.preproc.pivot.Pivot2NodeModel.ColNameOption;
import org.knime.core.data.DataColumnSpecCreator;
import org.knime.core.data.def.BooleanCell;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.webui.node.dialog.SettingsType;
import org.knime.core.webui.node.dialog.defaultdialog.NodeParametersUtil;
import org.knime.database.DBDataObject;
import org.knime.database.function.aggregation.DBAggregationFunction;
import org.knime.database.node.TestConstants;
import org.knime.database.node.manipulation.ColumnNamePolicy;
import org.knime.database.node.manipulation.groupby.dialog.column.DBColumnAggregationFunctionRow;
import org.knime.database.node.testing.framework.helper.DBHelper;
import org.knime.database.node.testing.framework.helper.DataHelper;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.testing.node.dialog.DefaultNodeSettingsSnapshotTest;
import org.knime.testing.node.dialog.SnapshotTestConfiguration;
import org.mockito.Mockito;

@SuppressWarnings("restriction")
class DBPivotNodeParametersTest extends DefaultNodeSettingsSnapshotTest {

    private static final DBDataObject TEST_DB_OBJECT = //
        DataHelper.dbDataObjectBuilder("") //
            .with("a", IntCell.TYPE, JDBCType.INTEGER) //
            .with("b", StringCell.TYPE, JDBCType.VARCHAR) //
            .with("c", StringCell.TYPE, JDBCType.VARCHAR) //
            .with("d", BooleanCell.TYPE, JDBCType.BOOLEAN) //
            .build();

    private static final DBDataPortObjectSpec TEST_TABLE_SPEC;

    static {
        try {
            DBHelper.registerDefaultDBSession();
            TEST_TABLE_SPEC = DBDataPortObjectSpec.create(null, TestConstants.TEST_SESSION_ID,
                TestConstants.KNIME_TO_EXTERNAL_MAPPING_DATA, TestConstants.EXTERNAL_TO_KNIME_MAPPING_DATA,
                () -> TEST_DB_OBJECT);
        } catch (InvalidSettingsException | CanceledExecutionException | SQLException e) {
            throw new IllegalStateException("Failed to initialize DB spec for testing", e);
        }
    }

    DBPivotNodeParametersTest() {
        super(getConfig());
    }

    private static SnapshotTestConfiguration getConfig() {
        return SnapshotTestConfiguration.builder() //
            .withInputPortObjectSpecs(new PortObjectSpec[]{TEST_TABLE_SPEC}) //
            .testJsonFormsForModel(DBPivotNodeParameters.class) //
            .testJsonFormsWithInstance(SettingsType.MODEL, DBPivotNodeParametersTest::readSettings) //
            .testNodeSettingsStructure(DBPivotNodeParametersTest::readSettings) //
            .build();
    }

    private static DBPivotNodeParameters readSettings() {
        try {
            var path = getSnapshotPath(DBPivotNodeParameters.class).getParent().resolve("node_settings")
                .resolve("DBPivotNodeSettings.xml");
            try (var fis = new FileInputStream(path.toFile())) {
                var nodeSettings = NodeSettings.loadFromXML(fis);
                return NodeParametersUtil.loadSettings(nodeSettings.getNodeSettings(SettingsType.MODEL.getConfigKey()),
                    DBPivotNodeParameters.class);
            }
        } catch (IOException | InvalidSettingsException e) {
            throw new IllegalStateException(e);
        }
    }

    @Test
    void testRoundTripWithDBPivotConfig() throws Exception {
        final var mockFunction = Mockito.mock(DBAggregationFunction.class);
        Mockito.when(mockFunction.getId()).thenReturn("MAX");
        Mockito.when(mockFunction.hasOptionalSettings()).thenReturn(false);

        // configure via the legacy config, mimicking the Swing dialog
        final DBPivotConfig config = new DBPivotConfig();
        config.getGroupByCols().setIncludeList(Arrays.asList("b"));
        config.getPivotCols().setIncludeList(Arrays.asList("c"));
        config.getColumnNamePolicy().setStringValue(ColNameOption.PIV_FIRST_AGG_LAST.toString());
        config.getAggregationNamePolicy().setStringValue(ColumnNamePolicy.AGGREGATION_METHOD_COLUMN_NAME.getLabel());

        final var colSpec = new DataColumnSpecCreator("a", IntCell.TYPE).createSpec();
        final var row = new DBColumnAggregationFunctionRow(colSpec, mockFunction);
        final var manualFunctions = Collections.singletonList(row);

        final var legacySettings = new NodeSettings("legacy");
        config.saveSettingsTo(legacySettings);
        DBColumnAggregationFunctionRow.saveFunctions(legacySettings, DBPivotNodeModel.CFG_AGGREGATION_FUNCTIONS,
            manualFunctions);

        // load into model and save again
        final DBPivotNodeModel model = new DBPivotNodeModel();
        invokeProtectedMethod(model, "loadValidatedSettingsFrom", new Class[]{NodeSettingsRO.class},
            new Object[]{legacySettings});
        final NodeSettings modelSavedSettings = new NodeSettings("modelSaved");
        invokeProtectedMethod(model, "saveSettingsTo", new Class[]{NodeSettingsWO.class},
            new Object[]{modelSavedSettings});

        // load into parameters and save again
        final var params = NodeParametersUtil.loadSettings(legacySettings, DBPivotNodeParameters.class);
        final var newSettings = new NodeSettings("new");
        NodeParametersUtil.saveSettings(DBPivotNodeParameters.class, params, newSettings);

        // new settings should be valid according to model
        invokeProtectedMethod(model, "validateSettings", new Class[]{NodeSettingsRO.class},
            new Object[]{newSettings});

        // verify group-by columns
        Assertions.assertArrayEquals(modelSavedSettings.getStringArray("groupByColumns"),
            newSettings.getStringArray("groupByColumns"), "GroupBy columns should match");

        // verify pivot columns
        Assertions.assertArrayEquals(modelSavedSettings.getStringArray("pivotColumns"),
            newSettings.getStringArray("pivotColumns"), "Pivot columns should match");

        // verify column name policy (ColNameOption)
        Assertions.assertEquals(modelSavedSettings.getString("columnNamePolicy"),
            newSettings.getString("columnNamePolicy"), "Column name policy should match");

        // verify aggregation name policy
        Assertions.assertEquals(modelSavedSettings.getString("aggregationNamePolicy"),
            newSettings.getString("aggregationNamePolicy"), "Aggregation name policy should match");

        // verify manual aggregation functions
        final var modelManual = modelSavedSettings.getNodeSettings(DBPivotNodeModel.CFG_AGGREGATION_FUNCTIONS);
        final var newManual = newSettings.getNodeSettings(DBPivotNodeModel.CFG_AGGREGATION_FUNCTIONS);

        Assertions.assertTrue(newManual.containsKey("f_0"), "New settings should contain aggregation function f_0");

        final var modelF0 = modelManual.getNodeSettings("f_0");
        final var newF0 = newManual.getNodeSettings("f_0");

        Assertions.assertEquals(modelF0.getString("columnName"), newF0.getString("columnName"),
            "Aggregation column name should match");
        Assertions.assertEquals(modelF0.getString("aggregationFunction"), newF0.getString("aggregationFunction"),
            "Aggregation function should match");
    }

    private static void invokeProtectedMethod(final Object instance, final String methodName,
        final Class<?>[] paramTypes, final Object[] args)
        throws NoSuchMethodException, IllegalAccessException, InvocationTargetException {
        var clazz = instance.getClass();
        Method method = null;
        while (clazz != null) {
            try {
                method = clazz.getDeclaredMethod(methodName, paramTypes);
                break;
            } catch (NoSuchMethodException e) {
                clazz = clazz.getSuperclass();
            }
        }
        if (method == null) {
            throw new NoSuchMethodException(
                "Method " + methodName + " not found in hierarchy of " + instance.getClass());
        }
        method.setAccessible(true);
        method.invoke(instance, args);
    }
}
