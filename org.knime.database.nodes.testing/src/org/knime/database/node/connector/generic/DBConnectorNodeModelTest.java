/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME AG, Zurich, Switzerland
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

package org.knime.database.node.connector.generic;

import static org.hamcrest.Matchers.arrayWithSize;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.Assert.assertThat;
import static org.knime.database.node.TestConstants.TEST_DB_TYPE;
import static org.knime.database.node.TestConstants.TEST_DIALECT;
import static org.knime.database.node.TestConstants.TEST_DRIVER;
import static org.knime.database.node.TestConstants.TEST_JDBC_URL;
import static org.knime.database.node.testing.framework.helper.SessionHelper.assertSessionIsNotPresent;
import static org.knime.database.node.testing.framework.helper.SessionHelper.assertSessionIsPresent;

import java.sql.JDBCType;
import java.sql.SQLType;
import java.util.List;

import org.hamcrest.Matchers;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.junit.rules.TemporaryFolder;
import org.knime.core.data.convert.map.ConsumerRegistry;
import org.knime.core.data.convert.map.ConsumptionPath;
import org.knime.core.data.convert.map.MappingFramework;
import org.knime.core.data.convert.map.ProducerRegistry;
import org.knime.core.data.convert.map.ProductionPath;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.time.localdatetime.LocalDateTimeCellFactory;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.config.Config;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.datatype.mapping.DBDestination;
import org.knime.database.datatype.mapping.DBSource;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.TestConstants;
import org.knime.database.node.testing.framework.NodeModelTest;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.session.DBSessionID;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;

@SuppressWarnings("javadoc")
public class DBConnectorNodeModelTest extends NodeModelTest<DBConnectorNodeModel> {

    @Rule
    public TemporaryFolder m_nodeInternalsFolder = new TemporaryFolder();

    @Rule
    public ExpectedException m_thrown = ExpectedException.none();

    @Override
    protected NodeFactory<DBConnectorNodeModel> createNodeFactory() {
        return new DBConnectorNodeFactory();
    }

    @Test
    public void canCreateNode_andThrowException() throws Throwable {
        // expect
        m_thrown.expect(InvalidSettingsException.class);
        m_thrown.expectMessage("Please select a database type.");

        // when
        final PortObjectSpec[] configuredPortObjectsSpec = createNodeWithoutInputPorts();

        // then
        assertThat(configuredPortObjectsSpec, arrayWithSize(1));
        assertThat(configuredPortObjectsSpec[0], nullValue());
    }

    @Test
    public void canConfigureNode() throws Throwable {
        // given
        try {
            createNodeWithoutInputPorts();
        } catch (final InvalidSettingsException e) {
            // ignore: handle exception
        }
        final NodeSettings settings = new NodeSettings("node_settings");
        openConfigureDialog(settings);

        // when
        updateDialogSettings(settings);
        updateExternalToKnimeTypeMappingSettings(settings);
        updateKnimeToExternalTypeMappingSettings(settings);
        final PortObjectSpec[] actualPortSpec = closeConfigureDialog(settings, new PortObjectSpec[0]);

        // then
        assertThat(actualPortSpec, arrayWithSize(1));
        assertThat(actualPortSpec[0], nullValue());
    }

    private static void updateDialogSettings(final NodeSettingsWO settings) {
        final DBConnectorSettings connectorSettings = new DBConnectorSettings();
        connectorSettings.setDBType(TEST_DB_TYPE.getId());
        connectorSettings.setDialect(TEST_DIALECT);
        connectorSettings.setDriver(TEST_DRIVER);
        connectorSettings.setDBUrl(TEST_JDBC_URL);
        connectorSettings.saveSettingsTo(settings);

        final SettingsModelAuthentication authentication = connectorSettings.getAuthenticationModel();
        authentication.setValues(SettingsModelAuthentication.AuthenticationType.USER_PWD, null, "user", "password");
        authentication.saveSettingsTo(settings);
    }

    @Test
    public void canRestoreNode() throws Throwable {
        // given
        canConfigureNode();
        final PortObject[] ports = executeNode(new PortObject[0]);
        final DBSessionID sessionID = ((DBSessionPortObject)ports[0]).getSessionID();
        assertSessionIsPresent(sessionID);

        saveNodeInternals(m_nodeInternalsFolder.getRoot());
        restartKNIME();
        assertSessionIsNotPresent(sessionID);

        // when
        loadNodeInternals(m_nodeInternalsFolder.getRoot());

        // then
        assertSessionIsPresent(sessionID);
    }

    @Test
    public void canResetNode() throws Throwable {
        // given
        canConfigureNode();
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
        canConfigureNode();
        final PortObject[] ports = executeNode(new PortObject[0]);
        final DBSessionID sessionID = ((DBSessionPortObject)ports[0]).getSessionID();
        assertSessionIsPresent(sessionID);

        // when
        deleteNode();

        // then
        assertSessionIsNotPresent(sessionID);
    }

    @Test
    public void canExecuteNode() throws Throwable {
        //given
        canConfigureNode();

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
        assertThat(externalToKnime.getTypeRules(),
            Matchers.hasSize(TestConstants.EXTERNAL_TO_KNIME_MAPPING.getTypeRules().size()));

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
        assertThat(knimeToExternal.getTypeRules(),
            Matchers.hasSize(TestConstants.KNIME_TO_EXTERNAL_MAPPING.getTypeRules().size()));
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
