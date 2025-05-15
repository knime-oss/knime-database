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
 *   May 19, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.connector;

import java.io.Serializable;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.util.Pair;
import org.knime.core.util.proxy.URLConnectionFactory;
import org.knime.core.webui.node.dialog.defaultdialog.DefaultNodeSettings;
import org.knime.core.webui.node.dialog.defaultdialog.setting.fileselection.FileSelection;
import org.knime.database.DBType;
import org.knime.database.DBTypeRegistry;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.Attribute.InvalidValueAction;
import org.knime.database.attribute.EditableAttribute;
import org.knime.database.connection.DBConnectionManagerAttributes;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.connector.component.DBConnectorNodeInputMapping;
import org.knime.database.node.connector.component.DBConnectorNodeInputMapping.ByNameInputMappingSettings;
import org.knime.database.node.connector.component.DBConnectorNodeInputMapping.ByTypeInputMappingSettings;
import org.knime.database.node.connector.component.DBConnectorNodeJDBCParameter;
import org.knime.database.node.connector.component.DBConnectorNodeJDBCParameter.PropertyType;
import org.knime.database.node.connector.component.DBConnectorNodeMappingUtils.FilterType;
import org.knime.database.node.connector.component.DBConnectorNodeOutputMapping;
import org.knime.database.node.connector.component.DBConnectorNodeOutputMapping.ByNameOutputMappingSettings;
import org.knime.database.node.connector.component.DBConnectorNodeOutputMapping.ByTypeOutputMappingSettings;
import org.knime.database.node.datatype.mapping.SettingsModelDatabaseDataTypeMapping;
import org.knime.database.util.DerivableProperties;
import org.knime.database.util.DerivableProperties.Value;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.filehandling.core.connections.FSCategory;
import org.knime.filehandling.core.connections.FSLocation;
import org.knime.workflow.migration.MigrationException;
import org.knime.workflow.migration.MigrationNodeMatchResult;
import org.knime.workflow.migration.NodeMigrationRule;
import org.knime.workflow.migration.model.MigrationNode;
import org.knime.workflow.migration.util.NodeSettingsMigrationVariablesUtilities;

/**
 * Abstract class for migration DB Connector nodes.
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 * @param <T1> The new NodeSettings class
 * @param <T2> The old DB settings class
 * @since 5.5
 */
@SuppressWarnings("restriction")
public abstract class AbstractDBConnectorNodeMigrationRule<T1 extends DefaultNodeSettings, T2 extends DBSessionSettings>
    extends NodeMigrationRule {

    /**
     * Key for external to knime mapping.
     */
    protected static final String EXTERNAL_MAPPING_KEY = "external_to_knime_mapping";

    /**
     * Key for knime to external mapping.
     */
    protected static final String KNIME_MAPPING_KEY = "knime_to_external_mapping";

    /**
     * Key for the session info.
     */
    protected static final String SESSION_INFO_KEY = "session_info";

    /**
     * Key for the old dialect value.
     */
    protected static final String DB_DIALECT_OLD_KEY = "db_dialect";

    /**
     * Key for the new dialect value.
     */
    protected static final String DB_DIALECT_NEW_KEY = "dbDialect";

    /**
     * Key for the old driver value.
     */
    protected static final String DB_DRIVER_OLD_KEY = "db_driver";

    /**
     * Key for the new driver value.
     */
    protected static final String DB_DRIVER_NEW_KEY = "dbDriver";

    /**
     * Key for the old latest driver value.
     */
    protected static final String DB_DRIVER_LATEST_OLD_KEY = "db_driver_latest";

    /**
     * Key for the new latest driver value.
     */
    protected static final String DB_DRIVER_LATEST_NEW_KEY = "useLatestDriver";

    private static final String ID_JDBC_PROPERTIES_ATTRIBUTE =
        DBConnectionManagerAttributes.ATTRIBUTE_JDBC_PROPERTIES.getId();

    private static final Predicate<Entry<String, ? extends Serializable>> PREDICATE_JDBC_PROPERTIES_ATTRIBUTE =
        attribute -> attribute != null && ID_JDBC_PROPERTIES_ATTRIBUTE.equals(attribute.getKey());

    @Override
    protected void migrate(final MigrationNode migrationNode, final MigrationNodeMatchResult matchResult)
        throws MigrationException {
        // Ports
        associateEveryOriginalPortWithNew(migrationNode);
        // Settings
        final var pair = performMigration(migrationNode);
        final var newModelSettings = getNewNodeModelSettings(migrationNode);
        DefaultNodeSettings.saveSettings(pair.getFirst().getClass(), pair.getFirst(), newModelSettings);
        pair.getSecond().copyTo(getNewNodeVariableSettings(migrationNode));
    }

    /**
     * @return an instance of the new settings.
     */
    protected abstract T1 createNewSettings();

    /**
     * @return an instance of the old settings.
     */
    protected abstract T2 createOldSettings();

    Pair<T1, NodeSettingsRO> performMigration(final MigrationNode migrationNode) throws MigrationException {
        final NodeSettingsRO origVariableSettings = migrationNode.getOriginalNodeVariableSettings();
        final NodeSettingsRO origModelSettings = migrationNode.getOriginalNodeModelSettings();
        final var newSettings = createNewSettings();
        final NodeSettings newVariableSettings = NodeSettingsMigrationVariablesUtilities.createVariableSettings();
        final NodeSettingsWO variablesTree = NodeSettingsMigrationVariablesUtilities.createTree(newVariableSettings);
        try {
            final var settings = createOldSettings();
            settings.loadSettingsFrom(origModelSettings);

            if (containsMappingOverride(origVariableSettings)) {
                throw new MigrationException(
                    "Cannot migrate settings since it has flow variables set for type mapping.");
            }
            migrateConnectionInfo(newSettings, settings);

            migrateAuthentication(newSettings, settings, variablesTree);

            final var attributes = settings.getAttributeValues();

            migrateJDBCParameters(newSettings, settings, variablesTree, attributes);

            final var dbType = DBTypeRegistry.getInstance().getRegisteredDBType(settings.getDBType());
            if (dbType.isEmpty()) {
                throw new MigrationException(
                    String.format("Cannot migrate since the database type %s is unknown", dbType));
            }

            migrateAdditionalSettings(newSettings, settings, dbType.get(), attributes);

            final var mappingService = DBTypeMappingRegistry.getInstance().getDBTypeMappingService(dbType.get());

            migrateInputMapping(newSettings, origModelSettings, mappingService);

            migrateOutputMapping(newSettings, origModelSettings, mappingService);

            migrateFlowVariables(origVariableSettings, variablesTree);

        } catch (IllegalArgumentException ex) {
            throw new MigrationException("Cannot migrate settings", ex);
        } catch (InvalidSettingsException | MalformedURLException ex) {
            throw new MigrationException("Cannot migrate settings since loading settings failed", ex);
        }
        return new Pair<>(newSettings, newVariableSettings);
    }

    /**
     * @param newSettings
     * @param settings
     * @throws InvalidSettingsException
     */
    protected abstract void migrateConnectionInfo(T1 newSettings, T2 settings) throws InvalidSettingsException;

    /**
     * @param newSettings
     * @param settings
     * @param variablesTree
     * @throws InvalidSettingsException
     * @throws MigrationException
     */
    protected abstract void migrateAuthentication(T1 newSettings, T2 settings, NodeSettingsWO variablesTree)
        throws InvalidSettingsException, MigrationException;

    /**
     * @param newSettings
     * @param settings
     * @param variablesTree
     * @param attributes
     * @throws MalformedURLException
     * @throws MigrationException
     */
    protected abstract void migrateJDBCParameters(T1 newSettings, T2 settings, NodeSettingsWO variablesTree,
        Map<String, ? extends Serializable> attributes) throws MalformedURLException, MigrationException;

    /**
     * @param newSettings
     * @param settings
     * @param dbType
     * @param attributes
     */
    protected abstract void migrateAdditionalSettings(T1 newSettings, T2 settings, DBType dbType,
        Map<String, ? extends Serializable> attributes);

    /**
     * @param origVariableSettings
     * @param variablesTree
     * @throws InvalidSettingsException
     */
    protected abstract void migrateFlowVariables(NodeSettingsRO origVariableSettings, NodeSettingsWO variablesTree)
        throws InvalidSettingsException;

    /**
     * @param newSettings
     * @param origModelSettings
     * @param mappingService
     * @throws InvalidSettingsException
     */
    protected abstract void migrateOutputMapping(T1 newSettings, NodeSettingsRO origModelSettings,
        DBTypeMappingService<?, ?> mappingService) throws InvalidSettingsException;

    /**
     * @param newSettings
     * @param origModelSettings
     * @param mappingService
     * @throws InvalidSettingsException
     */
    protected abstract void migrateInputMapping(T1 newSettings, NodeSettingsRO origModelSettings,
        DBTypeMappingService<?, ?> mappingService) throws InvalidSettingsException;

    private static boolean containsMappingOverride(final NodeSettingsRO variableSettings)
        throws InvalidSettingsException {
        if (variableSettings.containsKey(NodeSettingsMigrationVariablesUtilities.VARIABLE_TREE_KEY)) {
            final var tree =
                variableSettings.getNodeSettings(NodeSettingsMigrationVariablesUtilities.VARIABLE_TREE_KEY);
            return tree.containsKey(EXTERNAL_MAPPING_KEY) || tree.containsKey(KNIME_MAPPING_KEY);
        }
        return false;
    }

    /**
     * @param attributes
     * @param attributeValues
     * @return the attributes collection
     */
    @SuppressWarnings("unchecked")
    protected Collection<Attribute<?>> getAttributes(final List<Attribute<? extends Serializable>> attributes,
        final Map<String, ? extends Serializable> attributeValues) {
        attributes.stream().forEach(att -> {
            if (att.isEditable() && attributeValues.containsKey(att.getId())) {
                ((EditableAttribute<Serializable>)att).setValue(attributeValues.get(att.getId()),
                    InvalidValueAction.THROW_EXCEPTION);
            }
        });
        return attributes.stream()
            .filter(attribute -> attribute != null
                && !DBConnectorNodeSettingsUtils.ID_JDBC_PROPERTIES_ATTRIBUTE.equals(attribute.getId()))
            .collect(Collectors.toList());
    }

    /**
     * @param variablesTree
     * @param attributes
     * @return the migrated JDBC parameters
     * @throws MalformedURLException
     * @throws MigrationException
     */
    protected DBConnectorNodeJDBCParameter[] getJDBCParameters(final NodeSettingsWO variablesTree,
        final Map<String, ? extends Serializable> attributes) throws MalformedURLException, MigrationException {
        return getJDBCParameters(variablesTree, attributes, null);
    }

    /**
     * @param variablesTree
     * @param attributes
     * @param defaultValue to use when no JDBC param is set
     * @return the migrated JDBC parameters
     * @throws MalformedURLException
     * @throws MigrationException
     */
    protected DBConnectorNodeJDBCParameter[] getJDBCParameters(final NodeSettingsWO variablesTree,
        final Map<String, ? extends Serializable> attributes, final DerivableProperties defaultValue)
        throws MalformedURLException, MigrationException {
        Optional<DerivableProperties> jdbcParam =
            attributes.entrySet().stream().filter(PREDICATE_JDBC_PROPERTIES_ATTRIBUTE)
                .map(entry -> (DerivableProperties)entry.getValue()).findFirst();
        if (jdbcParam.isEmpty() && defaultValue != null) {
            jdbcParam = Optional.of(defaultValue);
        }
        if (jdbcParam.isPresent()) {
            final NodeSettingsWO jdbcParams = variablesTree.addNodeSettings("jdbcParameters");
            final var set = jdbcParam.get().entrySet();
            final var params = new ArrayList<DBConnectorNodeJDBCParameter>(set.size());
            for (var entry : set) {
                switch (entry.getValue().getType()) {
                    case LITERAL -> params
                        .add(new DBConnectorNodeJDBCParameter(entry.getKey(), entry.getValue().getValue()));
                    case LOCAL_URL -> params.add(new DBConnectorNodeJDBCParameter(entry.getKey(),
                        new FileSelection(getLocation(entry.getValue())), PropertyType.FILE_PATH));
                    case LOCAL_URL_AS_URL -> params.add(new DBConnectorNodeJDBCParameter(entry.getKey(),
                        new FileSelection(getLocation(entry.getValue())), PropertyType.FILE_URL));
                    case FLOW_VARIABLE -> {
                        params.add(new DBConnectorNodeJDBCParameter(entry.getKey(), ""));
                        addJDCBFlowVariable(jdbcParams, params.size() - 1, "value", entry.getValue().getValue());
                    }
                    case FSPATH -> {
                        params.add(new DBConnectorNodeJDBCParameter(entry.getKey(), new FileSelection(),
                            PropertyType.FILE_PATH));
                        addJDCBPathFlowVariable(jdbcParams, params.size() - 1, entry.getValue().getValue());
                    }
                    case FSPATH_AS_URL -> {
                        params.add(new DBConnectorNodeJDBCParameter(entry.getKey(), new FileSelection(),
                            PropertyType.FILE_URL));
                        addJDCBPathFlowVariable(jdbcParams, params.size() - 1, entry.getValue().getValue());
                    }
                    case CREDENTIALS_LOGIN -> {
                        params.add(new DBConnectorNodeJDBCParameter(entry.getKey(), "", PropertyType.USERNAME));
                        addJDCBFlowVariable(jdbcParams, params.size() - 1, "username", entry.getValue().getValue());
                    }
                    case CREDENTIALS_PASSWORD -> {
                        params.add(new DBConnectorNodeJDBCParameter(entry.getKey(), "", PropertyType.PASSWORD));
                        addJDCBFlowVariable(jdbcParams, params.size() - 1, "password", entry.getValue().getValue());
                    }
                    default -> throw new MigrationException(
                        String.format("Cannot migrate since JDBC param type %s is not supported anymore",
                            entry.getValue().getType()));
                }
            }
            return params.toArray(DBConnectorNodeJDBCParameter[]::new);
        }
        return new DBConnectorNodeJDBCParameter[0];
    }

    private static FSLocation getLocation(final Value value) throws MalformedURLException {
        String rawValue = value.getValue();
        if (StringUtils.startsWith(rawValue, "file")) {
            return new FSLocation(FSCategory.LOCAL, new URL(rawValue).getPath());
        }
        return new FSLocation(FSCategory.CUSTOM_URL,
            String.valueOf(URLConnectionFactory.DEFAULT_URL_GENERIC_TIMEOUT_MS), rawValue);
    }

    /**
     * @param origModelSettings
     * @param mappingService
     * @return the migrated input mapping
     * @throws InvalidSettingsException
     */
    protected static DBConnectorNodeInputMapping getInputMapping(final NodeSettingsRO origModelSettings,
        final DBTypeMappingService<?, ?> mappingService) throws InvalidSettingsException {
        final var inputMapping =
            new SettingsModelDatabaseDataTypeMapping(EXTERNAL_MAPPING_KEY, DataTypeMappingDirection.EXTERNAL_TO_KNIME);
        inputMapping.loadSettingsFrom(origModelSettings);
        final var inputMappingConfig = inputMapping.getDataTypeMappingConfiguration(mappingService);
        final var inputNameRules = inputMappingConfig
            .getNameRules().stream().map(rule -> new ByNameInputMappingSettings( //
                rule.isRegex() ? FilterType.REGEX : FilterType.MANUAL, rule.getColumnName(), //
                mappingService.convertExternalTypeToString(rule.getExternalType()), //
                String.format("%s;%s", rule.getProductionPath().getProducerFactory().getIdentifier(),
                    rule.getProductionPath().getConverterFactory().getIdentifier())))
            .toArray(ByNameInputMappingSettings[]::new);
        final var inputTypeRules = inputMappingConfig.getTypeRules().stream()
            .map(rule -> new ByTypeInputMappingSettings(
                mappingService.convertExternalTypeToString(rule.getExternalType()),
                String.format("%s;%s", rule.getProductionPath().getProducerFactory().getIdentifier(),
                    rule.getProductionPath().getConverterFactory().getIdentifier())))
            .toArray(ByTypeInputMappingSettings[]::new);
        return new DBConnectorNodeInputMapping(inputNameRules, inputTypeRules);
    }

    /**
     * @param origModelSettings
     * @param mappingService
     * @return the migrated output mapping
     * @throws InvalidSettingsException
     */
    protected static DBConnectorNodeOutputMapping getOutputMapping(final NodeSettingsRO origModelSettings,
        final DBTypeMappingService<?, ?> mappingService) throws InvalidSettingsException {
        final var outputMapping =
            new SettingsModelDatabaseDataTypeMapping(KNIME_MAPPING_KEY, DataTypeMappingDirection.KNIME_TO_EXTERNAL);
        outputMapping.loadSettingsFrom(origModelSettings);

        final var outputMappingConfig = outputMapping.getDataTypeMappingConfiguration(mappingService);
        final var outputNameRules = outputMappingConfig.getNameRules().stream()
            .map(rule -> new ByNameOutputMappingSettings(rule.isRegex() ? FilterType.REGEX : FilterType.MANUAL, //
                rule.getColumnName(), //
                rule.getKnimeType(),
                String.format("%s;%s", rule.getConsumptionPath().getConverterFactory().getIdentifier(),
                    rule.getConsumptionPath().getConsumerFactory().getIdentifier())))
            .toArray(ByNameOutputMappingSettings[]::new);
        final var outputTypeRules = outputMappingConfig.getTypeRules().stream()
            .map(rule -> new ByTypeOutputMappingSettings(rule.getKnimeType(),
                String.format("%s;%s", rule.getConsumptionPath().getConverterFactory().getIdentifier(),
                    rule.getConsumptionPath().getConsumerFactory().getIdentifier())))
            .toArray(ByTypeOutputMappingSettings[]::new);
        return new DBConnectorNodeOutputMapping(outputNameRules, outputTypeRules);
    }

    /**
     * Creates a JDBC flow variable for the specific index.
     *
     * @param settings
     * @param index of the parameter
     * @param key
     * @param variableName
     */
    protected static void addJDCBFlowVariable(final NodeSettingsWO settings, final int index, final String key,
        final String variableName) {
        NodeSettingsMigrationVariablesUtilities.addFlowVariable(settings.addConfig(Integer.toString(index)), key,
            variableName);
    }

    /**
     * Creates a JDBC path flow variable for the specific index.
     *
     * @param settings
     * @param index of the parameter
     * @param variableName
     */
    protected static void addJDCBPathFlowVariable(final NodeSettingsWO settings, final int index,
        final String variableName) {
        NodeSettingsMigrationVariablesUtilities
            .addFlowVariable(settings.addConfig(Integer.toString(index)).addConfig("file"), "path", variableName);
    }

}
