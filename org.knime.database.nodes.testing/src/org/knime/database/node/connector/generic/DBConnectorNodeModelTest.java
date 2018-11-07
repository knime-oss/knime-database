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
import org.knime.core.data.convert.map.MappingFramework;
import org.knime.core.data.convert.map.ProducerRegistry;
import org.knime.core.data.convert.map.ProductionPath;
import org.knime.core.data.time.localdatetime.LocalDateTimeCellFactory;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.config.Config;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.datatype.mapping.DBSource;
import org.knime.database.node.TestConstants;
import org.knime.database.node.testing.framework.NodeModelTest;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.session.DBSessionID;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;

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
        updateTypeMappingSettings(settings);
        final PortObjectSpec[] actualPortSpec = closeConfigureDialog(settings, new PortObjectSpec[0]);

        // then
        assertThat(actualPortSpec, arrayWithSize(1));
        assertThat(actualPortSpec[0], nullValue());
    }

    private void updateDialogSettings(final NodeSettingsWO settings) {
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

        final DataTypeMappingConfiguration<SQLType> typeMapping = dbPortObject.getExternalToKnimeTypeMapping();

        assertThat(typeMapping.getNameRules(), Matchers.hasSize(1));
        assertThat(typeMapping.getTypeRules(),
            Matchers.hasSize(TestConstants.EXTERNAL_TO_KNIME_MAPPING.getTypeRules().size()));

        final DataTypeMappingConfiguration<SQLType>.Rule nameRule = typeMapping.getNameRules().get(0);
        assertThat(nameRule.getColumnName(), Matchers.is("column3"));
        assertThat(nameRule.isRegex(), Matchers.is(false));

        final ProducerRegistry<SQLType, DBSource> producerRegistry = MappingFramework.forSourceType(DBSource.class);
        final List<ProductionPath> productionPaths = producerRegistry.getAvailableProductionPaths(JDBCType.VARCHAR);
        final ProductionPath productionPath = productionPaths.stream()
            .filter(p -> p.getConverterFactory().getDestinationType().equals(LocalDateTimeCellFactory.TYPE)).findFirst()
            .get();
        final DataTypeMappingConfiguration<SQLType>.Rule varcharTypeRule =
            typeMapping.getTypeRules().stream().filter(r -> r.getExternalType() == JDBCType.VARCHAR).findFirst().get();
        assertThat(varcharTypeRule.getProductionPath(), Matchers.is(productionPath));

    }

    private static void updateTypeMappingSettings(final NodeSettingsWO settings) {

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
        nameToTypeMapping.addString("intermediate_type", "java.time.Duration");
        final Config nameType = nameToTypeMapping.addConfig("type");
        nameType.addString("cell_class", "org.knime.core.data.time.duration.DurationCell");
        nameToTypeMapping.addString("mapping_path_end",
            "org.knime.core.data.time.duration.DurationCellFactory.create(class java.time.Duration)");
        nameToTypeMapping.addString("mapping_path_end_src", "java.time.Duration");
        nameToTypeMapping.addString("mapping_path_end_dst", "Duration");
        nameToTypeMapping.addString("mapping_path_end_name", "Duration");
        nameToTypeMapping.addConfig("mapping_path_end_config");
    }

}
