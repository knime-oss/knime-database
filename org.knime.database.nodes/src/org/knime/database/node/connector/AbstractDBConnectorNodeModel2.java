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
 *   Mar 19, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.connector;

import static java.util.Arrays.asList;
import static java.util.Collections.emptyList;
import static java.util.Collections.unmodifiableList;
import static org.apache.commons.lang3.StringUtils.isBlank;
import static org.knime.database.connection.DBConnectionManagerAttributes.ATTRIBUTE_RESTORE_CONNECTION;
import static org.knime.database.node.connector.ConnectorMessages.DATABASE_DIALECT_IS_NOT_FOUND;
import static org.knime.database.node.connector.ConnectorMessages.DATABASE_DRIVER_IS_NOT_COMPATIBLE;
import static org.knime.database.node.connector.ConnectorMessages.DATABASE_DRIVER_IS_NOT_FOUND;
import static org.knime.database.node.connector.ConnectorMessages.DATABASE_TYPE_IS_NOT_FOUND;

import java.io.File;
import java.io.IOException;
import java.io.Serializable;
import java.sql.SQLException;
import java.sql.SQLType;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.function.FailableFunction;
import org.knime.core.data.DataType;
import org.knime.core.data.convert.map.ConsumptionPath;
import org.knime.core.data.convert.map.ProductionPath;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.context.ports.PortsConfiguration;
import org.knime.core.node.message.Message;
import org.knime.core.node.message.MessageBuilder;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.workflow.FlowVariable;
import org.knime.core.node.workflow.ICredentials;
import org.knime.core.node.workflow.VariableType;
import org.knime.core.webui.node.dialog.defaultdialog.DefaultNodeSettings;
import org.knime.core.webui.node.impl.WebUINodeConfiguration;
import org.knime.core.webui.node.impl.WebUINodeModel;
import org.knime.database.DBType;
import org.knime.database.DBTypeRegistry;
import org.knime.database.VariableContext;
import org.knime.database.connection.DBConnectionController;
import org.knime.database.datatype.mapping.DBDestination;
import org.knime.database.datatype.mapping.DBSource;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.dialect.DBSQLDialectFactory;
import org.knime.database.dialect.DBSQLDialectRegistry;
import org.knime.database.driver.DBDriverDefinition;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.driver.DeprecatedDriverInfo;
import org.knime.database.node.connector.component.DBConnectorNodeInputMapping;
import org.knime.database.node.connector.component.DBConnectorNodeJDBCParameter;
import org.knime.database.node.connector.component.DBConnectorNodeMappingUtils.FilterType;
import org.knime.database.node.connector.component.DBConnectorNodeOutputMapping;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.session.DBSession;
import org.knime.database.session.DBSessionCache;
import org.knime.database.session.DBSessionID;
import org.knime.database.session.DBSessionInformation;
import org.knime.database.session.impl.DefaultDBSessionInformation;
import org.knime.database.util.DerivableProperties;
import org.knime.database.util.DerivableProperties.ValueType;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.node.datatype.mapping.DataTypeMappingConfigurationData;

/**
 * Abstract class that all database connector node models should implement.
 *
 * @param <S> the node settings class
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 * @since 5.5
 */
@SuppressWarnings("restriction")
public abstract class AbstractDBConnectorNodeModel2<S extends DefaultNodeSettings> extends WebUINodeModel<S> {

    private class NodeModelVariableContext implements VariableContext {

        @Override
        public ICredentials getCredentials(final String id) {
            return getCredentialsProvider().get(id);
        }

        @Override
        public Collection<String> getCredentialsIds() {
            return getCredentialsProvider().listNames();
        }

        @Override
        @Deprecated
        public Map<String, FlowVariable> getInputFlowVariables() {
            return getAvailableInputFlowVariables();
        }

        @Override
        public Map<String, FlowVariable> getInputFlowVariables(final VariableType<?>[] types) {
            return getAvailableFlowVariables(types);
        }

    }

    /**
     * Creates a DerivableProperties from the JDBC parameters.
     *
     * @param parameters
     * @return the DerivableProperties
     */
    protected static DerivableProperties getJDBCProperties(final DBConnectorNodeJDBCParameter[] parameters) {
        final var prop = new DerivableProperties();
        Arrays.stream(parameters)
            .forEach(param -> prop.setDerivableProperty(param.getName(), ValueType.LITERAL, param.getValue()));
        return prop;
    }

    /**
     * Converts the string representation of a consumption path to the actual {@link ConsumptionPath}.
     *
     * @param mappingService
     * @param dataType
     * @param path
     * @return the consumption path
     * @throws InvalidSettingsException if consumption path is not found
     */
    protected static ConsumptionPath getConsumptionPath(
        final DBTypeMappingService<? extends DBSource, ? extends DBDestination> mappingService, final DataType dataType,
        final String path) throws InvalidSettingsException {
        return mappingService.getConsumptionPathsFor(dataType).stream()
            .filter(cpath -> String.format("%s;%s", cpath.getConverterFactory().getIdentifier(),
                cpath.getConsumerFactory().getIdentifier()).equals(path))
            .findFirst()
            .orElseThrow(() -> new InvalidSettingsException(String.format("No consumption path found for %s", path)));
    }

    /**
     * Converts the string representation of a production path to the actual {@link ProductionPath}.
     *
     * @param mappingService
     * @param dataType
     * @param path
     * @return the production path
     * @throws InvalidSettingsException if production path is not found
     */
    protected static ProductionPath getProductionPath(
        final DBTypeMappingService<? extends DBSource, ? extends DBDestination> mappingService, final SQLType dataType,
        final String path) throws InvalidSettingsException {
        return mappingService.getProductionPathsFor(dataType).stream()
            .filter(cpath -> String.format("%s;%s", cpath.getProducerFactory().getIdentifier(),
                cpath.getConverterFactory().getIdentifier()).equals(path))
            .findFirst()
            .orElseThrow(() -> new InvalidSettingsException(String.format("No production path found for %s", path)));
    }

    /**
     * Generate the dataType configuration from the out mapping settings.
     *
     * @param mappingService
     * @param outputMapping
     * @return the type mapping configuration
     * @throws InvalidSettingsException
     */
    protected static DataTypeMappingConfiguration<SQLType> createOutputMapping(
        final DBTypeMappingService<? extends DBSource, ? extends DBDestination> mappingService,
        final DBConnectorNodeOutputMapping outputMapping) throws InvalidSettingsException {
        final var mapping = mappingService.createMappingConfiguration(DataTypeMappingDirection.KNIME_TO_EXTERNAL);
        final var nameSettings = outputMapping.getByNameSettings();
        for (int i = 0; i < nameSettings.length; i++) {
            final var dataType = nameSettings[i].getFromColType();
            mapping.addRule(nameSettings[i].getFromColName(), nameSettings[i].getFilterType() == FilterType.REGEX,
                dataType, getConsumptionPath(mappingService, dataType, nameSettings[i].getToColType()));
        }
        final var typeSettings = outputMapping.getByTypeSettings();
        for (int i = 0; i < typeSettings.length; i++) {
            final var dataType = typeSettings[i].getFromType();
            mapping.addRule(dataType, getConsumptionPath(mappingService, dataType, typeSettings[i].getToType()));
        }

        return mapping;
    }

    /**
     * Generate the dataType configuration from the input mapping settings.
     *
     * @param mappingService
     * @param inputMapping
     * @return the type mapping configuration
     * @throws InvalidSettingsException
     */
    protected static DataTypeMappingConfiguration<SQLType> createInputMapping(
        final DBTypeMappingService<? extends DBSource, ? extends DBDestination> mappingService,
        final DBConnectorNodeInputMapping inputMapping) throws InvalidSettingsException {
        final var mapping = mappingService.createMappingConfiguration(DataTypeMappingDirection.EXTERNAL_TO_KNIME);
        final var nameSettings = inputMapping.getByNameSettings();
        for (int i = 0; i < nameSettings.length; i++) {
            final var dataType = mappingService.convertStringToExternalType(nameSettings[i].getFromColType());
            mapping.addRule(nameSettings[i].getFromColName(), nameSettings[i].getFilterType() == FilterType.REGEX,
                getProductionPath(mappingService, dataType, nameSettings[i].getToColType()));
        }
        final var typeSettings = inputMapping.getByTypeSettings();
        for (int i = 0; i < typeSettings.length; i++) {
            final var dataType = mappingService.convertStringToExternalType(typeSettings[i].getFromType());
            mapping.addRule(getProductionPath(mappingService, dataType, typeSettings[i].getToType()));
        }
        return mapping;
    }

    private static List<PortObject> asUnmodifiableList(final PortObject... portObjects) {
        return portObjects == null || portObjects.length == 0 ? emptyList() : unmodifiableList(asList(portObjects));
    }

    private DBSessionInformation m_sessionInfo;

    private DBSession registerSession(final ExecutionMonitor monitor) throws CanceledExecutionException, SQLException {
        Objects.requireNonNull(m_sessionInfo, "m_sessionInfo must not be null");
        final DBSession session = DBSessionCache.getInstance().getOrCreate(m_sessionInfo, m_variableContext, monitor);
        session.validate(monitor);
        return session;
    }

    private DBSessionInformation createSessionInfo(final PortObject[] inObjects, final ExecutionMonitor monitor,
        final S modelSettings) throws InvalidSettingsException {
        final DBSessionID sessionID = new DBSessionID();
        final String dbTypeId = StringUtils.stripToEmpty(getDBTypeId(modelSettings));
        final DBType dbType = DBTypeRegistry.getInstance().getRegisteredDBType(dbTypeId)
            .orElseThrow(() -> new InvalidSettingsException(String.format(DATABASE_TYPE_IS_NOT_FOUND, dbTypeId)));

        final String settingsDialect = getDialectId(modelSettings);
        final Optional<DBSQLDialectFactory> dialectFactory =
            DBSQLDialectRegistry.getInstance().getFactory(dbType, settingsDialect);
        final String dialectId;
        if (dialectFactory.isPresent()) {
            dialectId = dialectFactory.get().getId();
        } else {
            throw new InvalidSettingsException(String.format(DATABASE_DIALECT_IS_NOT_FOUND, settingsDialect));
        }

        final DBDriverRegistry driverRegistry = DBDriverRegistry.getInstance();
        final String sessionDriver = getDriverId(dbType, modelSettings);
        final DBDriverWrapper driver = driverRegistry.getDriver(sessionDriver).orElseThrow(
            () -> new InvalidSettingsException(String.format(DATABASE_DRIVER_IS_NOT_FOUND, sessionDriver)));

        final DBConnectionController connectionController =
            createConnectionController(asUnmodifiableList(inObjects), modelSettings, monitor);

        return new DefaultDBSessionInformation(dbType, dialectId, sessionID, driver.getDriverDefinition(),
            connectionController, getAttributeValues(modelSettings));
    }

    private DBConnectionController createConnectionController(final NodeSettingsRO internalSettings)
        throws InvalidSettingsException {
        return createConnectionController(getSettings().orElseThrow());
    }

    private void destroySession() {
        if (m_sessionInfo != null) {
            m_sessionInfo.getConnectionController().cleanup();
            DBSessionCache.getInstance().destroy(m_sessionInfo.getID());
            m_sessionInfo = null;
        }
    }

    private static DBType resolveDbType(final String dbTypeId) throws InvalidSettingsException {
        return DBTypeRegistry.getInstance().getRegisteredDBType(dbTypeId)
            .orElseThrow(() -> new InvalidSettingsException(String.format(DATABASE_TYPE_IS_NOT_FOUND, dbTypeId)));
    }

    private static void validatePrimaryIds(final String dbTypeId, final String dialectId,
        final FailableFunction<DBType, String, InvalidSettingsException> driverIdSupplier)
        throws InvalidSettingsException {
        final var dbType = resolveDbType(dbTypeId);
        if (isBlank(dialectId) || !DBSQLDialectRegistry.getInstance().getFactory(dbType, dialectId).isPresent()) {
            throw new InvalidSettingsException(String.format(DATABASE_DIALECT_IS_NOT_FOUND, dialectId));
        }

        final var driverRegistry = DBDriverRegistry.getInstance();
        final var driverId = driverIdSupplier.apply(dbType);
        if (isBlank(driverId) || !driverRegistry.getDriver(driverId).isPresent()) {
            final Optional<DeprecatedDriverInfo> deprecatedDriverInfo =
                driverRegistry.getMissingDeprecatedDriverInfo(driverId);
            if (deprecatedDriverInfo.isPresent()) {
                final DeprecatedDriverInfo info = deprecatedDriverInfo.get();
                final MessageBuilder builder = Message.builder();
                final Optional<Message> message = builder
                    .withSummary("Deprecated driver with id " + info.id() + " has been moved to the "
                        + info.featureName() + " extension which needs to be installed manually.")
                    .addResolutions("Install the '" + info.featureName() + "' extension. For further details "
                        + "see the KNIME Database Extension Guide.")
                    .build();
                throw message.orElseThrow().toInvalidSettingsException();
            }
            throw new InvalidSettingsException(String.format(DATABASE_DRIVER_IS_NOT_FOUND, driverId));
        }
        final DBDriverWrapper driverWrapper = driverRegistry.getDriver(driverId)
            .orElseThrow(() -> new InvalidSettingsException(String.format(DATABASE_DRIVER_IS_NOT_FOUND, driverId)));
        final DBDriverDefinition driverDefinition = driverWrapper.getDriverDefinition();
        if (!DBType.DEFAULT.equals(dbType) && !dbType.equals(driverDefinition.getDBType())) {
            throw new InvalidSettingsException(
                String.format(DATABASE_DRIVER_IS_NOT_COMPATIBLE, driverId, dbType.getName()));
        }
    }

    private final VariableContext m_variableContext = new NodeModelVariableContext();

    /**
     * Constructs a {@link AbstractDBConnectorNodeModel2}.
     *
     * @param configuration
     * @param modelSettingsClass
     */
    protected AbstractDBConnectorNodeModel2(final WebUINodeConfiguration configuration,
        final Class<S> modelSettingsClass) {
        super(configuration, modelSettingsClass);
    }

    /**
     * Constructs a {@link AbstractDBConnectorNodeModel2}.
     *
     * @param configuration
     * @param modelSettingsClass
     */
    protected AbstractDBConnectorNodeModel2(final PortsConfiguration configuration, final Class<S> modelSettingsClass) {
        super(configuration.getInputPorts(), configuration.getOutputPorts(), modelSettingsClass);
    }

    @Override
    protected void saveInternals(final File nodeInternDir, final ExecutionMonitor exec)
        throws IOException, CanceledExecutionException {
        if (m_sessionInfo != null) {
            DBSessionInternalsSerializer.saveToInternals(m_sessionInfo, nodeInternDir);
        }
        super.saveInternals(nodeInternDir, exec);
    }

    @Override
    protected void validateSettings(final S settings) throws InvalidSettingsException {
        super.validateSettings(settings);
        final var dbTypeId = getDBTypeId(settings);
        final var dialect = getDialectId(settings);
        validatePrimaryIds(dbTypeId, dialect, dbType -> getDriverId(dbType, settings));
        validateJDBCParameters(getJDBCParameters(settings));
        getMapping(settings, DataTypeMappingDirection.KNIME_TO_EXTERNAL);
        getMapping(settings, DataTypeMappingDirection.EXTERNAL_TO_KNIME);
        validateSessionInfoSettings(settings);
    }

    /**
     * Validate JDBC parameters.
     *
     * @param jdbcParameters
     * @throws InvalidSettingsException
     */
    private void validateJDBCParameters(final DBConnectorNodeJDBCParameter[] jdbcParameters)
        throws InvalidSettingsException {
        final var keys = new HashSet<String>();
        for (int i = 0; i < jdbcParameters.length; i++) {
            if (StringUtils.isEmpty(jdbcParameters[i].getName())) {
                throw new InvalidSettingsException("JDBC parameters must not contain any empty keys.");
            }
            if (keys.contains(jdbcParameters[i].getName())) {
                throw new InvalidSettingsException(
                    String.format("Multiple values are present for key '%s'.", jdbcParameters[i].getName()));
            }
            keys.add(jdbcParameters[i].getName());
        }
    }

    @Override
    protected void loadInternals(final File nodeInternDir, final ExecutionMonitor exec)
        throws IOException, CanceledExecutionException {
        final var settings = getSettings();
        if (settings.isEmpty()) {
            return;
        }
        final var attributes = getAttributeValues(settings.get());
        final var restore = (boolean)attributes.getOrDefault(ATTRIBUTE_RESTORE_CONNECTION.getId(),
            ATTRIBUTE_RESTORE_CONNECTION.getDefaultValue());
        if (restore) {
            m_sessionInfo =
                DBSessionInternalsSerializer.loadFromInternals(nodeInternDir, this::createConnectionController);
            try {
                registerSession(exec);
            } catch (final Exception exception) {
                throw new IOException(exception.getMessage(), exception);
            }
        } else {
            setWarningMessage(
                "DB Connection no longer available. Go to advanced settings to enable connection restoration.");
        }

        super.loadInternals(nodeInternDir, exec);
    }

    @Override
    protected void reset() {
        destroySession();
        super.reset();
    }

    @Override
    protected void onDispose() {
        destroySession();
    }

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs, final S modelSettings)
        throws InvalidSettingsException {
        final var dbType = resolveDbType(getDBTypeId(modelSettings));
        final var driverId = getDriverId(dbType, modelSettings);
        final DBDriverWrapper driverWrapper = DBDriverRegistry.getInstance().getDriver(driverId)
            .orElseThrow(() -> new InvalidSettingsException(String.format(DATABASE_DRIVER_IS_NOT_FOUND, driverId)));
        if (driverWrapper.isDeprecated()) {
            setWarning(driverWrapper.getDeprecatedMessage().get());
        }
        return new PortObjectSpec[]{null};
    }

    @Override
    protected PortObject[] execute(final PortObject[] inObjects, final ExecutionContext exec, final S modelSettings)
        throws Exception {
        m_sessionInfo = createSessionInfo(inObjects, exec, modelSettings);
        final DBSession session = registerSession(exec);
        final DataTypeMappingConfiguration<SQLType> knimeToExternal =
            getMapping(modelSettings, DataTypeMappingDirection.KNIME_TO_EXTERNAL);
        final DataTypeMappingConfiguration<SQLType> externalToKnime =
            getMapping(modelSettings, DataTypeMappingDirection.EXTERNAL_TO_KNIME);

        return new PortObject[]{new DBSessionPortObject(session.getSessionInformation(),
            DataTypeMappingConfigurationData.from(knimeToExternal),
            DataTypeMappingConfigurationData.from(externalToKnime))};
    }

    /**
     * Gets a variable context for this node model.
     *
     * @return a {@link VariableContext} object.
     */
    protected VariableContext getVariableContext() {
        return m_variableContext;
    }

    /**
     * Returns a map of the Attribute parameter for the Session.
     *
     * @param modelSettings
     * @return a map of the attribute values
     */
    protected abstract Map<String, Serializable> getAttributeValues(S modelSettings);

    /**
     * Creates a {@linkplain DBConnectionController} from the given {@link NodeSettingsRO internal node settings}.
     *
     * @param modelSettings the settings of the node.
     * @return a {@link DBConnectionController} object.
     * @throws InvalidSettingsException if the settings are not valid.
     * @throws NullPointerException if {@code internalSettings} is {@code null}.
     */
    protected abstract DBConnectionController createConnectionController(S modelSettings)
        throws InvalidSettingsException;

    /**
     * Creates a {@linkplain DBConnectionController} from the given arguments.
     * <p>
     * The default implementation of this method calls {@link #createConnectionController(DefaultNodeSettings)} with the
     * 2nd argument received.
     * </p>
     *
     * @param inObjects the unmodifiable list of the objects received through the in-ports.
     * @param sessionSettings the {@link DefaultNodeSettings} with data for the connection controller to be created.
     * @param monitor the {@link ExecutionMonitor} for propagating progress information and detecting cancellation.
     * @return a {@link DBConnectionController} object.
     * @throws InvalidSettingsException if the settings are not valid.
     * @see #createConnectionController(DefaultNodeSettings)
     */
    protected DBConnectionController createConnectionController(final List<PortObject> inObjects,
        final S sessionSettings, final ExecutionMonitor monitor) throws InvalidSettingsException {
        return createConnectionController(sessionSettings);
    }

    /**
     * @param modelSettings
     * @param direction of the mapping
     * @return the datatype mapping
     * @throws InvalidSettingsException if the mapping is invalid
     */
    protected abstract DataTypeMappingConfiguration<SQLType> getMapping(S modelSettings,
        DataTypeMappingDirection direction) throws InvalidSettingsException;

    /**
     * @param modelSettings
     * @return the id of the DBType
     */
    protected abstract String getDBTypeId(S modelSettings);

    /**
     * @param dbType the already resolved DBType
     * @param modelSettings
     * @return the id of the Driver
     * @throws InvalidSettingsException if no valid driver can be determined from the settings
     */
    protected abstract String getDriverId(DBType dbType, S modelSettings) throws InvalidSettingsException;

    /**
     * @param modelSettings
     * @return the id of the Dialect
     */
    protected abstract String getDialectId(S modelSettings);

    /**
     * Validate the settings.
     *
     * @param modelSettings to validate
     * @throws InvalidSettingsException validation error
     */
    protected abstract void validateSessionInfoSettings(S modelSettings) throws InvalidSettingsException;

    /**
     * @param modelSettings
     * @return the JDBC parameters
     */
    protected abstract DBConnectorNodeJDBCParameter[] getJDBCParameters(S modelSettings);
}
