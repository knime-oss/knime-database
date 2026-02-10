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
 *   Dec 22, 2025 (Manuel Hotz): created
 */
package org.knime.database.node.manipulation.groupby;

import java.io.FileInputStream;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.sql.JDBCType;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Collections;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.knime.base.node.preproc.groupby.ColumnNamePolicy;
import org.knime.core.data.DataColumnSpecCreator;
import org.knime.core.data.DataType;
import org.knime.core.data.DataTypeRegistry;
import org.knime.core.data.def.BooleanCell;
import org.knime.core.data.def.DoubleCell;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.LongCell;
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
import org.knime.database.node.manipulation.groupby.dialog.column.DBColumnAggregationFunctionRow;
import org.knime.database.node.manipulation.groupby.dialog.pattern.DBPatternAggregationFunctionRow;
import org.knime.database.node.manipulation.groupby.dialog.type.DBDataTypeAggregationFunctionRow;
import org.knime.database.node.testing.framework.helper.DBHelper;
import org.knime.database.node.testing.framework.helper.DataHelper;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.testing.node.dialog.DefaultNodeSettingsSnapshotTest;
import org.knime.testing.node.dialog.SnapshotTestConfiguration;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

@SuppressWarnings("restriction") // webui
class DBGroupByNodeParametersTest extends DefaultNodeSettingsSnapshotTest {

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

    DBGroupByNodeParametersTest() {
        super(getConfig());
    }

    private MockedStatic<DataTypeRegistry> m_mockedStaticRegistry;

    private static final Set<DataType> DATA_TYPES =
        Set.of(StringCell.TYPE, LongCell.TYPE, IntCell.TYPE, DoubleCell.TYPE, BooleanCell.TYPE);

    @BeforeEach
    void setDataTypes() {
        // need to mock the data type registry. Use the real one because
        // it's got some important fields that are hard to mock.
        var realRegistry = DataTypeRegistry.getInstance();

        // let's intercept the call to realRegistry.availableDataTypes...
        var registrySpy = Mockito.spy(realRegistry);

        // ... and return our own set of data types. But it has side effects so call real method first
        Mockito.when(registrySpy.availableDataTypes()).thenAnswer(i -> {
            i.callRealMethod();
            return DATA_TYPES;
        });

        m_mockedStaticRegistry = Mockito.mockStatic(DataTypeRegistry.class, Mockito.CALLS_REAL_METHODS);
        m_mockedStaticRegistry.when(DataTypeRegistry::getInstance).thenReturn(registrySpy);

        // just quickly check that the mocking has worked
        var mockCallResult = DataTypeRegistry.getInstance().availableDataTypes();
        if (mockCallResult.size() != DATA_TYPES.size()) {
            throw new IllegalStateException("Mocking of DataTypeRegistry failed: expected " + DATA_TYPES + " but got "
                + mockCallResult + " (lengths: " + DATA_TYPES.size() + " vs " + mockCallResult.size() + ")");
        }
    }

    @AfterEach
    void resetDataTypes() {
        m_mockedStaticRegistry.close();
    }

    private static SnapshotTestConfiguration getConfig() {
        return SnapshotTestConfiguration.builder() //
            .withInputPortObjectSpecs(new PortObjectSpec[]{TEST_TABLE_SPEC}) //
            .testJsonFormsForModel(DBGroupByNodeParameters.class) //
            .testJsonFormsWithInstance(SettingsType.MODEL, () -> readSettings()) //
            .testNodeSettingsStructure(() -> readSettings()) //
            .build();
    }

    private static DBGroupByNodeParameters readSettings() {
        try {
            var path = getSnapshotPath(DBGroupByNodeParameters.class).getParent().resolve("node_settings")
                .resolve("DBGroupByNodeSettings.xml");
            try (var fis = new FileInputStream(path.toFile())) {
                var nodeSettings = NodeSettings.loadFromXML(fis);
                return NodeParametersUtil.loadSettings(nodeSettings.getNodeSettings(SettingsType.MODEL.getConfigKey()),
                    DBGroupByNodeParameters.class);
            }
        } catch (IOException | InvalidSettingsException e) {
            throw new IllegalStateException(e);
        }
    }

    @Test
    void testRoundTripWithDBGroupByConfig() throws Exception {
        // mock function to avoid using a real provider
        final var mockFunction = Mockito.mock(DBAggregationFunction.class);
        final var functionId = "MAX";
        Mockito.when(mockFunction.getId()).thenReturn(functionId);
        Mockito.when(mockFunction.hasOptionalSettings()).thenReturn(false);

        // configure similar to DBGroupByNodeDialog
        final DBGroupByConfig config = new DBGroupByConfig();
        config.getGroupByCols().setIncludeList(Arrays.asList("b"));
        config.getColumnNamePolicy().setStringValue(ColumnNamePolicy.AGGREGATION_METHOD_COLUMN_NAME.getLabel());
        config.getAddCountStar().setBooleanValue(true);
        config.getCountStarColName().setStringValue("MY_COUNT");

        final var colSpec = new DataColumnSpecCreator("a", IntCell.TYPE).createSpec();
        final var row = new DBColumnAggregationFunctionRow(colSpec, mockFunction);
        final var manualFunctions = Collections.singletonList(row);
        final var legacySettings = new NodeSettings("legacy");
        config.saveSettingsTo(legacySettings);
        DBColumnAggregationFunctionRow.saveFunctions(legacySettings, DBGroupByConfig.CFG_AGGREGATION_FUNCTIONS,
            manualFunctions);
        DBPatternAggregationFunctionRow.saveFunctions(legacySettings, DBGroupByConfig.CFG_PATTERN_AGGREGATION_FUNCTIONS,
            Collections.emptyList());
        DBDataTypeAggregationFunctionRow.saveFunctions(legacySettings, DBGroupByConfig.CFG_TYPE_AGGREGATION_FUNCTIONS,
            Collections.emptyList());

        // load into model and save again
        final DBGroupByNodeModel model = new DBGroupByNodeModel();
        invokeProtectedMethod(model, "loadValidatedSettingsFrom", new Class[]{NodeSettingsRO.class},
            new Object[]{legacySettings});
        final NodeSettings modelSavedSettings = new NodeSettings("modelSaved");
        invokeProtectedMethod(model, "saveSettingsTo", new Class[]{NodeSettingsWO.class},
            new Object[]{modelSavedSettings});

        // load into parameters and save again
        final var params = NodeParametersUtil.loadSettings(legacySettings, DBGroupByNodeParameters.class);
        final var newSettings = new NodeSettings("new");
        NodeParametersUtil.saveSettings(DBGroupByNodeParameters.class, params, newSettings);

        // new settings should be valid according to model
        invokeProtectedMethod(model, "validateSettings", new Class[]{NodeSettingsRO.class}, new Object[]{newSettings});

        // assert expected settings contents
        Assertions.assertArrayEquals(modelSavedSettings.getStringArray(DBGroupByConfig.CFG_GROUP_BY_COLUMNS),
            newSettings.getStringArray(DBGroupByConfig.CFG_GROUP_BY_COLUMNS),
            "Expected GroupBy columns to be the same");
        Assertions.assertEquals(modelSavedSettings.getString(DBGroupByConfig.CFG_COLUMN_NAME_POLICY),
            newSettings.getString(DBGroupByConfig.CFG_COLUMN_NAME_POLICY),
            "Expected column name policy to be the same");
        Assertions.assertEquals(modelSavedSettings.getString("countStarColName"),
            newSettings.getString("countStarColName"), "Expected COUNT-* column name to be the same");

        final var modelManual = modelSavedSettings.getNodeSettings(DBGroupByConfig.CFG_AGGREGATION_FUNCTIONS);
        final var newManual = newSettings.getNodeSettings(DBGroupByConfig.CFG_AGGREGATION_FUNCTIONS);

        Assertions.assertTrue(modelManual.containsKey("f_0"),
            "Expected model settings to contain indexed function keys");
        Assertions.assertTrue(newManual.containsKey("f_0"), "Expected new settings to contain indexed function keys");

        final var modelF0 = modelManual.getNodeSettings("f_0");
        final var newF0 = newManual.getNodeSettings("f_0");

        Assertions.assertEquals(modelF0.getString("columnName"), newF0.getString("columnName"),
            "Expected model and new settings to have the same column name for the first function");
        Assertions.assertEquals(modelF0.getString("aggregationFunction"), newF0.getString("aggregationFunction"),
            "Expected model and new settings to have the same aggregation function for the first function");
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
