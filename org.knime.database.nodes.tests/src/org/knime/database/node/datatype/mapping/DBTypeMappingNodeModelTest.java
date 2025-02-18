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

package org.knime.database.node.datatype.mapping;

import static org.hamcrest.Matchers.arrayWithSize;
import static org.junit.Assert.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.knime.database.node.TestConstants.EXTERNAL_TO_KNIME_MAPPING;
import static org.knime.database.node.TestConstants.EXTERNAL_TO_KNIME_MAPPING_DATA;
import static org.knime.database.node.TestConstants.KNIME_TO_EXTERNAL_MAPPING_DATA;
import static org.knime.database.node.TestConstants.TEST_DB_TYPE;
import static org.knime.database.node.TestConstants.TEST_SESSION_ID;

import java.sql.JDBCType;
import java.sql.SQLType;
import java.util.List;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.knime.core.data.convert.map.MappingFramework;
import org.knime.core.data.convert.map.ProducerRegistry;
import org.knime.core.data.convert.map.ProductionPath;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.data.time.localdatetime.LocalDateTimeCellFactory;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.config.Config;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.DBDataObject;
import org.knime.database.datatype.mapping.DBSource;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.testing.framework.DBNodeModelTest;
import org.knime.database.node.testing.framework.helper.DBHelper;
import org.knime.database.node.testing.framework.helper.DataHelper;
import org.knime.database.node.util.CommonUsedErrorAndWarnings;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
@SuppressWarnings("javadoc")
public class DBTypeMappingNodeModelTest extends DBNodeModelTest<DBTypeMappingNodeModel> {
    @Override
    protected NodeFactory<DBTypeMappingNodeModel> createNodeFactory() {
        return new DBTypeMappingNodeFactory();
    }

    @Test
    public void throwException_whenConnectWithMissingSecondPort() throws Throwable {
        // given
        createNodeWithInputPorts();

        // when
        InvalidSettingsException exception = assertThrows(
            InvalidSettingsException.class,
            () -> connectToInPorts(new PortObjectSpec[]{null})
        );

        // then
        assertEquals(CommonUsedErrorAndWarnings.NULL_MESSAGE, exception.getMessage(), "Should have the correct error message");
    }

    @Test
    public void canConnectToInPort() throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();

        DBHelper.execute("CREATE TABLE user_table (userid INTEGER, username varchar(20))");

        // when
        final PortObjectSpec[] portObjectSpec = connectToInPorts(new PortObjectSpec[]{getDataPortObjectSpec()});

        // then
        assertThat(portObjectSpec, Matchers.arrayWithSize(1));
        assertThat(portObjectSpec[0], Matchers.instanceOf(DBDataPortObjectSpec.class));
    }

    @Test
    public void canConfigureNode() throws Throwable {
        // given
        canConnectToInPort();

        final NodeSettings settings = new NodeSettings("node_settings");
        openConfigureDialog(settings);

        // when
        updateDialogSettings(settings);

        final PortObjectSpec[] portObjectSpec =
            closeConfigureDialog(settings, new PortObjectSpec[]{getDataPortObjectSpec()});

        // then
        assertThat(portObjectSpec, arrayWithSize(1));
        assertThat(portObjectSpec[0], Matchers.instanceOf(DBDataPortObjectSpec.class));
        final DBDataPortObjectSpec dataPortSpec = DBDataPortObjectSpec.class.cast(portObjectSpec[0]);

        final DBTypeMappingService<?, ?> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(TEST_DB_TYPE);
        final DataTypeMappingConfiguration<SQLType> typeMapping = dataPortSpec.getExternalToKnimeTypeMapping()
            .resolve(mappingService, DataTypeMappingDirection.EXTERNAL_TO_KNIME);

        assertThat(typeMapping.getNameRules(), Matchers.hasSize(1));
        assertThat(typeMapping.getTypeRules(), Matchers.hasSize(EXTERNAL_TO_KNIME_MAPPING.getTypeRules().size()));

        final DataTypeMappingConfiguration<SQLType>.Rule nameRule = typeMapping.getNameRules().get(0);
        assertThat(nameRule.getColumnName(), Matchers.is("column3"));
        assertThat(nameRule.isRegex(), Matchers.is(true));
        assertThat(nameRule.getExternalType(), Matchers.is(JDBCType.VARCHAR));

        final ProducerRegistry<SQLType, DBSource> producerRegistry = MappingFramework.forSourceType(DBSource.class);
        final List<ProductionPath> productionPaths = producerRegistry.getAvailableProductionPaths(JDBCType.VARCHAR);
        final ProductionPath path = productionPaths.stream()
            .filter(p -> p.getConverterFactory().getDestinationType().equals(LocalDateTimeCellFactory.TYPE)).findFirst()
            .get();
        final DataTypeMappingConfiguration<SQLType>.Rule varcharTypeRule =
            typeMapping.getTypeRules().stream().filter(r -> r.getExternalType() == JDBCType.VARCHAR).findFirst().get();
        assertThat(varcharTypeRule.getProductionPath(), Matchers.is(path));
    }

    @Test
    public void canExecuteNode() throws Throwable {
        // given
        canConfigureNode();

        // when
        final PortObject[] portObjects = executeNode(new PortObject[]{createDBDataPortObject(getDBDataObject())});

        // then

        assertThat(portObjects, arrayWithSize(1));
        assertThat(portObjects[0], Matchers.instanceOf(DBDataPortObject.class));

        final DBDataPortObject dataPortObject = DBDataPortObject.class.cast(portObjects[0]);
        final DBTypeMappingService<?, ?> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(TEST_DB_TYPE);
        final DataTypeMappingConfiguration<SQLType> typeMapping = dataPortObject.getExternalToKnimeTypeMapping()
            .resolve(mappingService, DataTypeMappingDirection.EXTERNAL_TO_KNIME);

        assertThat(typeMapping.getNameRules(), Matchers.hasSize(1));
        assertThat(typeMapping.getTypeRules(), Matchers.hasSize(EXTERNAL_TO_KNIME_MAPPING.getTypeRules().size()));

        final DataTypeMappingConfiguration<SQLType>.Rule nameRule = typeMapping.getNameRules().get(0);
        assertThat(nameRule.getColumnName(), Matchers.is("column3"));
        assertThat(nameRule.isRegex(), Matchers.is(true));

        final ProducerRegistry<SQLType, DBSource> producerRegistry = MappingFramework.forSourceType(DBSource.class);
        final List<ProductionPath> productionPaths = producerRegistry.getAvailableProductionPaths(JDBCType.VARCHAR);
        final ProductionPath path = productionPaths.stream()
            .filter(p -> p.getConverterFactory().getDestinationType().equals(LocalDateTimeCellFactory.TYPE)).findFirst()
            .get();
        final DataTypeMappingConfiguration<SQLType>.Rule varcharTypeRule =
            typeMapping.getTypeRules().stream().filter(r -> r.getExternalType() == JDBCType.VARCHAR).findFirst().get();
        assertThat(varcharTypeRule.getProductionPath(), Matchers.is(path));

    }

    private static void updateDialogSettings(final NodeSettings settings) {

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
        nameToTypeMapping.addBoolean("regex", true);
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

    private static DBDataPortObjectSpec getDataPortObjectSpec() throws InvalidSettingsException {
        return DBDataPortObjectSpec.create(null, TEST_SESSION_ID,
            KNIME_TO_EXTERNAL_MAPPING_DATA, EXTERNAL_TO_KNIME_MAPPING_DATA, () -> getDBDataObject());
    }

    private static DBDataObject getDBDataObject() {
        return DataHelper.dbDataObjectBuilder("SELECT * FROM PUBLIC.USER_TABLE")
            .with("USER_ID", IntCell.TYPE, JDBCType.INTEGER).with("USER_NAME", StringCell.TYPE, JDBCType.VARCHAR)
            .build();
    }

}
