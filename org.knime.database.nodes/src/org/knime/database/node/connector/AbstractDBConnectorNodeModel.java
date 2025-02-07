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

package org.knime.database.node.connector;

import static java.util.Arrays.asList;
import static java.util.Collections.emptyList;
import static java.util.Collections.unmodifiableList;
import static org.knime.database.connection.DBConnectionManagerAttributes.ATTRIBUTE_RESTORE_CONNECTION;
import static org.knime.database.node.connector.ConnectorMessages.DATABASE_DRIVER_IS_NOT_FOUND;

import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.sql.SQLType;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.database.DBType;
import org.knime.database.DBTypeRegistry;
import org.knime.database.connection.DBConnectionController;
import org.knime.database.datatype.mapping.DBDestination;
import org.knime.database.datatype.mapping.DBSource;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.dialect.DBSQLDialectFactory;
import org.knime.database.dialect.DBSQLDialectRegistry;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.node.DBNodeModel;
import org.knime.database.node.datatype.mapping.SettingsModelDatabaseDataTypeMapping;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.session.DBSession;
import org.knime.database.session.DBSessionCache;
import org.knime.database.session.DBSessionID;
import org.knime.database.session.DBSessionInformation;
import org.knime.database.session.impl.DefaultDBSessionInformation;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.datatype.mapping.DataTypeMappingService;
import org.knime.node.datatype.mapping.DataTypeMappingConfigurationData;

/**
 * Abstract class that all database connector node models should implement.
 *
 * @param <S> the type of a model settings object for the inherited database connector node.
 * @author Tobias Koetter, KNIME.com
 * @author Viktor Buria
 */
public abstract class AbstractDBConnectorNodeModel<S extends DBSessionSettings> extends DBNodeModel {

    private static final PortType[] INPUT_PORT_TYPES = null;

    private static final NodeLogger LOGGER = NodeLogger.getLogger(AbstractDBConnectorNodeModel.class);

    private static final PortType[] OUTPUT_PORT_TYPES = {DBSessionPortObject.TYPE};

    private static List<PortObject> asUnmodifiableList(final PortObject... portObjects) {
        return portObjects == null || portObjects.length == 0 ? emptyList() : unmodifiableList(asList(portObjects));
    }

    private final S m_settings;

    private final SettingsModelDatabaseDataTypeMapping m_externalToKnimeMappingConfig =
        new SettingsModelDatabaseDataTypeMapping("external_to_knime_mapping",
            DataTypeMappingDirection.EXTERNAL_TO_KNIME);

    private final SettingsModelDatabaseDataTypeMapping m_knimeToExternalMappingConfig =
        new SettingsModelDatabaseDataTypeMapping("knime_to_external_mapping",
            DataTypeMappingDirection.KNIME_TO_EXTERNAL);

    private DBSessionInformation m_sessionInfo;

    /**
     * Constructs an {@link AbstractDBConnectorNodeModel}.
     *
     * @param settings the model settings
     */
    protected AbstractDBConnectorNodeModel(final S settings) {
        super(INPUT_PORT_TYPES, OUTPUT_PORT_TYPES);
        m_settings = settings;
    }

    /**
     * Constructs an {@link AbstractDBConnectorNodeModel}.
     *
     * @param settings the model settings
     * @param inPortTypes an array of non-null in-port types.
     */
    protected AbstractDBConnectorNodeModel(final S settings, final PortType[] inPortTypes) {
        super(inPortTypes, OUTPUT_PORT_TYPES);
        m_settings = settings;
    }

    /**
     * Creates a {@linkplain DBConnectionController} from the given arguments.
     * <p>
     * The default implementation of this method calls {@link #createConnectionController(DBSessionSettings)} with the
     * 2nd argument received.
     * </p>
     *
     * @param inObjects the unmodifiable list of the objects received through the in-ports.
     * @param sessionSettings the {@link DBSessionSettings} with data for the connection controller to be created.
     * @param monitor the {@link ExecutionMonitor} for propagating progress information and detecting cancellation.
     * @return a {@link DBConnectionController} object.
     * @throws InvalidSettingsException if the settings are not valid.
     * @see #createConnectionController(DBSessionSettings)
     */
    protected DBConnectionController createConnectionController(final List<PortObject> inObjects,
        final S sessionSettings, final ExecutionMonitor monitor) throws InvalidSettingsException {
        return createConnectionController(sessionSettings);
    }

    /**
     * Creates a {@linkplain DBConnectionController} from the given {@link NodeSettingsRO internal node settings}.
     *
     * @param internalSettings the internal settings with data for the connection controller to create.
     * @return a {@link DBConnectionController} object.
     * @throws InvalidSettingsException if the settings are not valid.
     * @throws NullPointerException if {@code internalSettings} is {@code null}.
     */
    protected abstract DBConnectionController createConnectionController(NodeSettingsRO internalSettings)
        throws InvalidSettingsException;

    /**
     * Creates a {@linkplain DBConnectionController} from the given {@link DBSessionSettings}.
     * <p>
     * The default implementation of this method throws {@link UnsupportedOperationException}. Either this method or
     * {@link #createConnectionController(List, DBSessionSettings, ExecutionMonitor)} has to be overridden for the
     * default {@link #execute(PortObject[], ExecutionContext)} implementation to work.
     * </p>
     *
     * @param sessionSettings the {@link DBSessionSettings} with data for the connection controller to be created.
     * @return a {@link DBConnectionController} object.
     * @throws InvalidSettingsException if the settings are not valid.
     * @see #createConnectionController(List, DBSessionSettings, ExecutionMonitor)
     */
    protected DBConnectionController createConnectionController(final S sessionSettings)
        throws InvalidSettingsException {
        throw new UnsupportedOperationException();
    }

    /**
     * Gets the model settings.
     *
     * @return a subclass of the {@link DBSessionSettings}
     */
    protected S getSettings() {
        return m_settings;
    }

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {
        // Call first to initialize the input/output type mappings even if an exception is thrown later.
        initializeTypeMapping();
        final var settings = getSettings();
        settings.validate(getVariableContext());
        final var driverId = settings.getDriver();
        final DBDriverWrapper driverWrapper = DBDriverRegistry.getInstance().getDriver(driverId)
            .orElseThrow(() -> new InvalidSettingsException(String.format(DATABASE_DRIVER_IS_NOT_FOUND, driverId)));
        if (driverWrapper.isDeprecated()) {
            setWarning(driverWrapper.getDeprecatedMessage().get());
        }
        return new PortObjectSpec[]{null};
    }

    @Override
    protected PortObject[] execute(final PortObject[] inObjects, final ExecutionContext exec) throws Exception {
        if (m_sessionInfo == null) {
            m_sessionInfo = createSessionInfo(inObjects, exec);
        }
        final DBSession session = registerSession(exec);
        final DBType dbType = session.getDBType();
        final DBTypeMappingService<? extends DBSource, ? extends DBDestination> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(dbType);
        final DataTypeMappingConfiguration<SQLType> knimeToExternal =
            m_knimeToExternalMappingConfig.getDataTypeMappingConfiguration(mappingService);
        final DataTypeMappingConfiguration<SQLType> externalToKnime =
            m_externalToKnimeMappingConfig.getDataTypeMappingConfiguration(mappingService);

        return new PortObject[]{
            new DBSessionPortObject(session.getSessionInformation(),
                DataTypeMappingConfigurationData.from(knimeToExternal),
                DataTypeMappingConfigurationData.from(externalToKnime))};
    }

    @Override
    protected final void resetInternal() {
        destroySession();
    }

    @Override
    protected void saveSettingsToInternal(final NodeSettingsWO settings) {
        m_settings.saveSettingsTo(settings);
        m_externalToKnimeMappingConfig.saveSettingsTo(settings);
        m_knimeToExternalMappingConfig.saveSettingsTo(settings);
    }

    /**
     * This method ensures that the default type mapping of the given {@link DataTypeMappingService} is copied into the
     * node model's {@link DataTypeMappingConfiguration} if they are empty which is the case when a new node is created.
     * The node dialog itself prevents the user from removing all type mappings so they can only be empty during
     * initialization.
     *
     * @throws InvalidSettingsException if the type mapping settings are not valid.
     */
    protected void initializeTypeMapping() throws InvalidSettingsException {
        final DBType dbType =
            DBTypeRegistry.getInstance().getRegisteredDBType(m_settings.getDBType()).orElse(DBType.DEFAULT);
        final DBTypeMappingService<? extends DBSource, ? extends DBDestination> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(dbType);
        final DataTypeMappingConfiguration<SQLType> externalToKnimeConfiguration =
            m_externalToKnimeMappingConfig.getDataTypeMappingConfiguration(mappingService);
        if (externalToKnimeConfiguration.getTypeRules().isEmpty()
            && externalToKnimeConfiguration.getNameRules().isEmpty()) {
            m_externalToKnimeMappingConfig
                .setDataTypeMappingConfiguration(mappingService.newDefaultExternalToKnimeMappingConfiguration());
        }
        final DataTypeMappingConfiguration<SQLType> knimeToExternalConfiguration =
            m_knimeToExternalMappingConfig.getDataTypeMappingConfiguration(mappingService);
        if (knimeToExternalConfiguration.getTypeRules().isEmpty()
            && knimeToExternalConfiguration.getNameRules().isEmpty()) {
            m_knimeToExternalMappingConfig
                .setDataTypeMappingConfiguration(mappingService.newDefaultKnimeToExternalMappingConfiguration());
        }
        if (!externalToKnimeConfiguration.isValid()) {
            throw new InvalidSettingsException("The input data type mapping configuration is not valid.");
        }
        if (!knimeToExternalConfiguration.isValid()) {
            throw new InvalidSettingsException("The output data type mapping configuration is not valid.");
        }
    }

    @Override
    protected void validateSettingsInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_settings.validateSettings(settings);
        m_externalToKnimeMappingConfig.validateSettings(settings);
        m_knimeToExternalMappingConfig.validateSettings(settings);
    }

    @Override
    protected void loadValidatedSettingsFromInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_settings.loadValidatedSettingsFrom(settings);
        m_externalToKnimeMappingConfig.loadSettingsFrom(settings);
        m_knimeToExternalMappingConfig.loadSettingsFrom(settings);
    }

    @Override
    protected void saveAdditionalInternals(final File nodeInternDir, final ExecutionMonitor exec)
        throws IOException, CanceledExecutionException {
        DBSessionInternalsSerializer.saveToInternals(m_sessionInfo, nodeInternDir);
    }

    @Override
    protected void loadAdditionalInternals(final File nodeInternDir, final ExecutionMonitor exec)
        throws IOException, CanceledExecutionException {
        @SuppressWarnings("unchecked")
        final boolean restore = ((Map<String, Boolean>)m_settings.getAttributeValues())
            .getOrDefault(ATTRIBUTE_RESTORE_CONNECTION.getId(), ATTRIBUTE_RESTORE_CONNECTION.getDefaultValue());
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
    }

    @Override
    protected final void onDispose() {
        destroySession();
    }

    /**
     * Creates the description of the session to be created and registered.
     *
     * @param inObjects the objects received through the in-ports.
     * @param monitor the {@link ExecutionMonitor} for propagating progress information and detecting cancellation.
     * @return the {@link DBSessionInformation} describing the session to be created and registered.
     * @throws InvalidSettingsException if {@link DBSessionInformation} creation is not possible because of invalid
     *             settings.
     */
    private DBSessionInformation createSessionInfo(final PortObject[] inObjects, final ExecutionMonitor monitor)
        throws InvalidSettingsException {
        m_settings.validate(getVariableContext());

        final DBSessionID sessionID = new DBSessionID();
        final String dbTypeId = StringUtils.stripToEmpty(m_settings.getDBType());
        final Optional<DBType> optionalDBType = DBTypeRegistry.getInstance().getRegisteredDBType(dbTypeId);
        if (!optionalDBType.isPresent()) {
            LOGGER.warnWithFormat("The database type \"%s\" is invalid or not registered. Default is used instead.",
                dbTypeId);
        }
        final DBType dbType = optionalDBType.orElse(DBType.DEFAULT);

        final String settingsDialect = m_settings.getDialect();
        final Optional<DBSQLDialectFactory> dialectFactory =
            DBSQLDialectRegistry.getInstance().getFactory(dbType, settingsDialect);
        final String dialectId;
        if (dialectFactory.isPresent()) {
            dialectId = dialectFactory.get().getId();
        } else {
            dialectId = DBSQLDialectRegistry.getInstance().getDefaultFactoryFor(dbType).getId();
            if (StringUtils.isNotEmpty(settingsDialect)) {
                setWarningMessage("The selected SQL dialect could not be found and the default is used instead.");
                LOGGER.warnWithFormat(
                    "The selected SQL dialect [%s] could not be found and the default [%s] is used instead.",
                    settingsDialect, dialectId);
            }
        }

        final String sessionDriver = m_settings.getDriver();
        final DBDriverRegistry driverRegistry = DBDriverRegistry.getInstance();
        final DBDriverWrapper driver = driverRegistry.getDriver(sessionDriver).orElseGet(() -> {
            final DBDriverWrapper substitute = driverRegistry.getLatestDriver(dbType);
            if (StringUtils.isNotEmpty(sessionDriver)) {
                setWarningMessage("The selected driver could not be found and the latest "
                    + "for the chosen database type is used instead.");
                // TODO: There seems to be a logic error here. Is it not possible to have no driver at all, anymore?
                LOGGER.warnWithFormat(
                    "The selected driver [%s] could not be found and the latest [%s] is used instead.", sessionDriver,
                    substitute.getDriverDefinition().getId());
            }
            return substitute;
        });

        final DBConnectionController connectionController =
            createConnectionController(asUnmodifiableList(inObjects), m_settings, monitor);

        return new DefaultDBSessionInformation(dbType, dialectId, sessionID, driver.getDriverDefinition(),
            connectionController, m_settings.getAttributeValues());
    }

    private DBSession registerSession(final ExecutionMonitor monitor) throws CanceledExecutionException, SQLException {
        Objects.requireNonNull(m_sessionInfo, "m_sessionInfo must not be null");
        final DBSession session =
            DBSessionCache.getInstance().getOrCreate(m_sessionInfo, getVariableContext(), monitor);
        session.validate(monitor);
        return session;
    }

    private void destroySession() {
        if (m_sessionInfo != null) {
            m_sessionInfo.getConnectionController().cleanup();
            DBSessionCache.getInstance().destroy(m_sessionInfo.getID());
            m_sessionInfo = null;
        }
    }

}
