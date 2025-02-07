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

package org.knime.database.node.connector.h2;

import static org.hamcrest.Matchers.arrayWithSize;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.Assert.assertThat;
import static org.knime.database.node.testing.framework.helper.SessionHelper.assertSessionIsNotPresent;
import static org.knime.database.node.testing.framework.helper.SessionHelper.assertSessionIsPresent;

import java.nio.file.Paths;
import java.sql.JDBCType;
import java.sql.SQLType;
import java.util.List;

import org.hamcrest.Matchers;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.knime.core.data.convert.map.ConsumerRegistry;
import org.knime.core.data.convert.map.ConsumptionPath;
import org.knime.core.data.convert.map.MappingFramework;
import org.knime.core.data.convert.map.ProducerRegistry;
import org.knime.core.data.convert.map.ProductionPath;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.time.localdatetime.LocalDateTimeCellFactory;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.config.Config;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.datatype.mapping.DBDestination;
import org.knime.database.datatype.mapping.DBSource;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.extension.h2.node.connector.H2DBConnectorNodeFactory;
import org.knime.database.extension.h2.node.connector.H2DBConnectorNodeModel;
import org.knime.database.extension.h2.node.connector.H2DBConnectorSettings;
import org.knime.database.node.connector.DBLocationType;
import org.knime.database.node.testing.framework.NodeModelTest;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.session.DBSessionID;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;

@SuppressWarnings("javadoc")
public class H2DBConnectorNodeModelTest extends NodeModelTest<H2DBConnectorNodeModel> {

    @Rule
    public TemporaryFolder m_nodeInternalsFolder = new TemporaryFolder();

    @Override
    protected NodeFactory<H2DBConnectorNodeModel> createNodeFactory() {
        return new H2DBConnectorNodeFactory();
    }

    @Test
    public void canCreateNode() throws Throwable {
        // when
        final PortObjectSpec[] configuredPortObjectsSpec = createNodeWithoutInputPorts();

        // then
        assertThat(configuredPortObjectsSpec, arrayWithSize(1));
        assertThat(configuredPortObjectsSpec[0], nullValue());
    }

    @Test
    public void canConfigureNode_withoutDialogSettings() throws Throwable {
        // given
        createNodeWithoutInputPorts();
        final NodeSettings settings = new NodeSettings("node_settings");
        openConfigureDialog(settings);

        // By default the H2 Connector must be in the in-memory mode and ready for execution.

        // when & then
        canConfigureNode(settings);
    }

    @Test
    public void canExecuteNode_withoutDialogSettings() throws Throwable {
        // given
        canConfigureNode_withoutDialogSettings();

        // when & then
        canExecuteNode();
    }

    @Test
    public void canConfigureNode_withInMemoryMode() throws Throwable {
        // given
        createNodeWithoutInputPorts();
        final NodeSettings settings = new NodeSettings("node_settings");
        openConfigureDialog(settings);

        final H2DBConnectorSettings connectorSettings = new H2DBConnectorSettings(null);
        connectorSettings.setLocation(DBLocationType.IN_MEMORY);
        connectorSettings.setInMemoryDatabase("my_test");
        connectorSettings.saveSettingsTo(settings);

        // when & then
        canConfigureNode(settings);
    }

    @Test
    public void canExecuteNode_withInMemoryMode() throws Throwable {
        // given
        canConfigureNode_withInMemoryMode();

        // when & then
        canExecuteNode();
    }

    @Test
    public void canConfigureNode_withPathMode() throws Throwable {
        // given
        createNodeWithoutInputPorts();
        final NodeSettings settings = new NodeSettings("node_settings");
        openConfigureDialog(settings);

        final H2DBConnectorSettings connectorSettings = new H2DBConnectorSettings(null);
        connectorSettings.setLocation(DBLocationType.FILE);
        final String path = Paths.get("target", "h2-database").toAbsolutePath().toString();
        connectorSettings.setPath(path);
        connectorSettings.saveSettingsTo(settings);

        // when & then
        canConfigureNode(settings);
    }

    @Test
    public void canExecuteNode_withPathMode() throws Throwable {
        // given
        canConfigureNode_withPathMode();

        // when & then
        canExecuteNode();
    }

    @Test
    public void canConfigureNode_withExternalFilePath() throws Throwable {
        // given
        createNodeWithoutInputPorts();
        final NodeSettings settings = new NodeSettings("node_settings");
        openConfigureDialog(settings);

        final String path = Paths.get("target", "h2-database").toAbsolutePath().toString();
        final H2DBConnectorSettings connectorSettings = new H2DBConnectorSettings(path);
        connectorSettings.saveSettingsTo(settings);

        // when & then
        canConfigureNode(settings);
    }

    @Test
    public void canExecuteNode_withExternalFilePath() throws Throwable {
        // given
        canConfigureNode_withExternalFilePath();

        // when & then
        canExecuteNode();
    }

    @Test
    public void canExecuteNode_withTypeMapping() throws Throwable {
        // given
        createNodeWithoutInputPorts();
        final NodeSettings settings = new NodeSettings("node_settings");
        openConfigureDialog(settings);

        final String path = Paths.get("target", "h2-database").toAbsolutePath().toString();
        final H2DBConnectorSettings connectorSettings = new H2DBConnectorSettings(path);
        connectorSettings.saveSettingsTo(settings);

        updateExternalToKnimeTypeMappingSettings(settings);
        updateKnimeToExternalTypeMappingSettings(settings);
        canConfigureNode(settings);

        // when
        final PortObject[] actualPorts = executeNode(new PortObject[0]);

        // then
        assertThat(actualPorts, arrayWithSize(1));
        final DBSessionPortObject dbPortObject = (DBSessionPortObject)actualPorts[0];
        final DBSessionID sessionID = dbPortObject.getSessionID();
        assertSessionIsPresent(sessionID);

        final DBTypeMappingService<?, ?> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(dbPortObject.getDBSession().getDBType());
        final DataTypeMappingConfiguration<SQLType> externalToKnime = dbPortObject.getExternalToKnimeTypeMapping()
            .resolve(mappingService, DataTypeMappingDirection.EXTERNAL_TO_KNIME);
        final DataTypeMappingConfiguration<SQLType> knimeToExternal = dbPortObject.getKnimeToExternalTypeMapping()
            .resolve(mappingService, DataTypeMappingDirection.KNIME_TO_EXTERNAL);

        //then external to knime
        assertThat(externalToKnime.getNameRules(), Matchers.hasSize(1));
        assertThat(externalToKnime.getTypeRules(), Matchers.hasSize(1));

        DataTypeMappingConfiguration<SQLType>.Rule nameRule = externalToKnime.getNameRules().get(0);
        assertThat(nameRule.getColumnName(), Matchers.is("column3"));
        assertThat(nameRule.isRegex(), Matchers.is(false));
        assertThat(nameRule.getExternalType(), Matchers.is(JDBCType.VARCHAR));

        final ProducerRegistry<SQLType, DBSource> producerRegistry = MappingFramework.forSourceType(DBSource.class);
        final List<ProductionPath> productionPaths = producerRegistry.getAvailableProductionPaths(JDBCType.VARCHAR);
        final ProductionPath productionPath = productionPaths.stream()
            .filter(p -> p.getConverterFactory().getDestinationType().equals(LocalDateTimeCellFactory.TYPE)).findFirst()
            .get();
        final DataTypeMappingConfiguration<SQLType>.Rule varcharTypeRule = externalToKnime.getTypeRules().stream()
            .filter(r -> r.getExternalType() == JDBCType.VARCHAR).findFirst().get();
        assertThat(varcharTypeRule.getProductionPath(), Matchers.is(productionPath));

        //then knime to external
        assertThat(knimeToExternal.getTypeRules(), Matchers.hasSize(1));
        nameRule = knimeToExternal.getNameRules().get(0);
        assertThat(nameRule.getColumnName(), Matchers.is("column3"));
        assertThat(nameRule.isRegex(), Matchers.is(false));
        assertThat(nameRule.getKnimeType(), Matchers.is(IntCell.TYPE));

        final ConsumerRegistry<SQLType, DBDestination> consumerRegistry =
            MappingFramework.forDestinationType(DBDestination.class);
        final List<ConsumptionPath> consumptionPaths = consumerRegistry.getAvailableConsumptionPaths(IntCell.TYPE);
        final ConsumptionPath consumptionPath = consumptionPaths.stream()
            .filter(p -> p.getConsumerFactory().getDestinationType().equals(JDBCType.NUMERIC)).findFirst().get();
        final DataTypeMappingConfiguration<SQLType>.Rule intTypeRule =
            knimeToExternal.getTypeRules().stream().filter(r -> r.getKnimeType() == IntCell.TYPE).findFirst().get();
        assertThat(intTypeRule.getConsumptionPath(), Matchers.is(consumptionPath));

    }

    @Test
    public void sessionNotRestored() throws Throwable {
        // given
        canConfigureNode_withoutDialogSettings();
        final PortObject[] ports = executeNode(new PortObject[0]);
        final DBSessionID sessionID = ((DBSessionPortObject)ports[0]).getSessionID();
        assertSessionIsPresent(sessionID);

        saveNodeInternals(m_nodeInternalsFolder.getRoot());
        restartKNIME();
        assertSessionIsNotPresent(sessionID);

        // when
        loadNodeInternals(m_nodeInternalsFolder.getRoot());

        // then
        assertSessionIsNotPresent(sessionID);
    }

    @Test
    public void canResetNode() throws Throwable {
        // given
        canConfigureNode_withoutDialogSettings();
        final PortObject[] ports = executeNode(new PortObject[0]);
        final DBSessionID sessionID = ((DBSessionPortObject)ports[0]).getSessionID();
        assertSessionIsPresent(sessionID);

        // when
        resetNode(new PortObjectSpec[0]);

        // then
        assertSessionIsNotPresent(sessionID);
    }

    @Test
    public void canDeleteNode() throws Throwable {
        // given
        canConfigureNode_withoutDialogSettings();
        final PortObject[] ports = executeNode(new PortObject[0]);
        final DBSessionID sessionID = ((DBSessionPortObject)ports[0]).getSessionID();
        assertSessionIsPresent(sessionID);

        // when
        deleteNode();

        // then
        assertSessionIsNotPresent(sessionID);
    }

    private void canConfigureNode(final NodeSettings settings) throws Throwable {
        // when
        final PortObjectSpec[] actualPortSpec = closeConfigureDialog(settings, new PortObjectSpec[0]);

        // then
        assertThat(actualPortSpec, arrayWithSize(1));
        assertThat(actualPortSpec[0], nullValue());
    }

    private void canExecuteNode() throws Throwable {

        // when
        final PortObject[] actualPorts = executeNode(new PortObject[0]);

        // then
        assertThat(actualPorts, arrayWithSize(1));
        final DBSessionPortObject dbPortObject = (DBSessionPortObject)actualPorts[0];
        final DBSessionID sessionID = dbPortObject.getSessionID();
        assertSessionIsPresent(sessionID);

    }

    private static void updateExternalToKnimeTypeMappingSettings(final NodeSettingsWO settings) {

        final Config typeMappingConfig = settings.addConfig("external_to_knime_mapping");
        final Config typeToTypeMappings = typeMappingConfig.addConfig("type_to_type_mapping_rules");

        final Config typeToTypeMapping = typeToTypeMappings.addConfig("type_to_type_mapping_rule_0");
        typeToTypeMapping.addString("external_type", "VARCHAR");
        typeToTypeMapping.addString("intermediate_type", "java.lang.String");
        final Config type = typeToTypeMapping.addConfig("type");
        type.addString("cell_class", "org.knime.core.data.time.localdatetime.LocalDateTimeCell");
        typeToTypeMapping.addString("production_path_converter",
            "org.knime.core.data.time.localdatetime.LocalDateTimeCellFactory.createCell(class java.lang.String)");
        typeToTypeMapping.addString("production_path_converter_src", "java.lang.String");
        typeToTypeMapping.addString("production_path_converter_dst", "Local Date Time");
        typeToTypeMapping.addString("production_path_converter_name", "String (yyyy-MM-dd'T'HH:mm:ss)");
        typeToTypeMapping.addConfig("production_path_converter_config");
        typeToTypeMapping.addString("production_path_producer", "VARCHAR->java.lang.String");
        typeToTypeMapping.addString("production_path_producer_src", "VARCHAR");
        typeToTypeMapping.addString("production_path_producer_dst", "java.lang.String");
        typeToTypeMapping.addString("production_path_producer_name", "java.lang.String");
        typeToTypeMapping.addConfig("production_path_producer_config");

        final Config nameToTypeMappings = typeMappingConfig.addConfig("name_to_type_mapping_rules");
        final Config nameToTypeMapping = nameToTypeMappings.addConfig("name_to_type_mapping_rule_0");
        nameToTypeMapping.addString("name", "column3");
        nameToTypeMapping.addBoolean("regex", false);
        nameToTypeMapping.addString("external_type", "VARCHAR");
        nameToTypeMapping.addString("intermediate_type", "java.lang.String");
        final Config nameType = nameToTypeMapping.addConfig("type");
        nameType.addString("cell_class", "org.knime.core.data.time.localdatetime.LocalDateTimeCell");
        nameToTypeMapping.addString("production_path_converter",
            "org.knime.core.data.time.localdatetime.LocalDateTimeCellFactory.createCell(class java.lang.String)");
        nameToTypeMapping.addString("production_path_converter_src", "java.lang.String");
        nameToTypeMapping.addString("production_path_converter_dst", "Local Date Time");
        nameToTypeMapping.addString("production_path_converter_name", "String (yyyy-MM-dd'T'HH:mm:ss)");
        nameToTypeMapping.addConfig("production_path_converter_config");
        nameToTypeMapping.addString("production_path_producer", "VARCHAR->java.lang.String");
        nameToTypeMapping.addString("production_path_producer_src", "VARCHAR");
        nameToTypeMapping.addString("production_path_producer_dst", "java.lang.String");
        nameToTypeMapping.addString("production_path_producer_name", "java.lang.String");
        nameToTypeMapping.addConfig("production_path_producer_config");
    }

    private static void updateKnimeToExternalTypeMappingSettings(final NodeSettingsWO settings) {

        final Config typeMappingConfig = settings.addConfig("knime_to_external_mapping");
        final Config typeToTypeMappings = typeMappingConfig.addConfig("type_to_type_mapping_rules");

        final Config typeToTypeMapping = typeToTypeMappings.addConfig("type_to_type_mapping_rule_0");
        typeToTypeMapping.addString("intermediate_type", "java.lang.Double");
        typeToTypeMapping.addString("external_type", "NUMERIC");
        final Config type = typeToTypeMapping.addConfig("type");
        type.addString("cell_class", "org.knime.core.data.def.IntCell");
        typeToTypeMapping.addString("consumption_path_converter",
            "org.knime.core.data.convert.java.SimpleDataCellToJavaConverterFactory(DoubleValue,class java.lang.Double,Double)");
        typeToTypeMapping.addString("consumption_path_converter_src", "org.knime.core.data.DoubleValue");
        typeToTypeMapping.addString("consumption_path_converter_dst", "java.lang.Double");
        typeToTypeMapping.addString("consumption_path_converter_name", "Double");
        typeToTypeMapping.addConfig("consumption_path_converter_config");
        typeToTypeMapping.addString("consumption_path_consumer", "java.lang.Double->NUMERIC");
        typeToTypeMapping.addString("consumption_path_consumer_src", "java.lang.Double");
        typeToTypeMapping.addString("consumption_path_consumer_dst", "NUMERIC");
        typeToTypeMapping.addString("consumption_path_consumer_name", "NUMERIC");
        typeToTypeMapping.addConfig("consumption_path_consumer_config");

        final Config nameToTypeMappings = typeMappingConfig.addConfig("name_to_type_mapping_rules");
        final Config nameToTypeMapping = nameToTypeMappings.addConfig("name_to_type_mapping_rule_0");
        nameToTypeMapping.addString("name", "column3");
        nameToTypeMapping.addBoolean("regex", false);
        nameToTypeMapping.addString("intermediate_type", "java.lang.Double");
        nameToTypeMapping.addString("external_type", "NUMERIC");
        final Config nameType = nameToTypeMapping.addConfig("type");
        nameType.addString("cell_class", "org.knime.core.data.def.IntCell");
        nameToTypeMapping.addString("consumption_path_converter",
            "org.knime.core.data.convert.java.SimpleDataCellToJavaConverterFactory(DoubleValue,class java.lang.Double,Double)");
        nameToTypeMapping.addString("consumption_path_converter_src", "org.knime.core.data.DoubleValue");
        nameToTypeMapping.addString("consumption_path_converter_dst", "java.lang.Double");
        nameToTypeMapping.addString("consumption_path_converter_name", "Double");
        nameToTypeMapping.addConfig("consumption_path_converter_config");
        nameToTypeMapping.addString("consumption_path_consumer", "java.lang.Double->NUMERIC");
        nameToTypeMapping.addString("consumption_path_consumer_src", "java.lang.Double");
        nameToTypeMapping.addString("consumption_path_consumer_dst", "NUMERIC");
        nameToTypeMapping.addString("consumption_path_consumer_name", "NUMERIC");
        nameToTypeMapping.addConfig("consumption_path_consumer_config");
    }

}
