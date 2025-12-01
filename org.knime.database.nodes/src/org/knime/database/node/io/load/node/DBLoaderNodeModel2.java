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
package org.knime.database.node.io.load.node;

import static java.util.Collections.unmodifiableList;
import static org.knime.core.node.streamable.InputPortRole.NONDISTRIBUTED_NONSTREAMABLE;
import static org.knime.core.node.streamable.InputPortRole.NONDISTRIBUTED_STREAMABLE;

import java.util.EnumSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;

import org.knime.core.node.BufferedDataTable;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.context.NodeCreationConfiguration;
import org.knime.core.node.context.ports.PortsConfiguration;
import org.knime.core.node.defaultnodesettings.SettingsModel;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.core.node.streamable.DataTableRowInput;
import org.knime.core.node.streamable.InputPortRole;
import org.knime.core.node.streamable.PartitionInfo;
import org.knime.core.node.streamable.PortInput;
import org.knime.core.node.streamable.PortObjectInput;
import org.knime.core.node.streamable.PortObjectOutput;
import org.knime.core.node.streamable.PortOutput;
import org.knime.core.node.streamable.RowInput;
import org.knime.core.node.streamable.StreamableOperator;
import org.knime.core.node.util.CheckUtils;
import org.knime.database.DBType;
import org.knime.database.SettingsModelDBType;
import org.knime.database.agent.loader.DBLoader;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.model.DBTable;
import org.knime.database.node.DBNodeModel;
import org.knime.database.node.io.load.DBLoaderNode2;
import org.knime.database.node.io.load.DBLoaderNode2.ModelDelegate;
import org.knime.database.node.io.load.DBLoaderNodeRegistry2;
import org.knime.database.node.io.load.ExecutionParameters;
import org.knime.database.node.io.load.impl.fs.ConnectedCsvLoaderNodeSettings2;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.port.DBPortObject;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.filehandling.core.defaultnodesettings.filechooser.writer.SettingsModelWriterFileChooser;
import org.knime.filehandling.core.defaultnodesettings.status.NodeModelStatusConsumer;
import org.knime.filehandling.core.defaultnodesettings.status.StatusMessage.MessageType;

/**
 * The node model for the <em>database file loader</em> node.
 *
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 */
public class DBLoaderNodeModel2 extends DBNodeModel {

    /** Number of input ports if the file system is connected. */
    public static final int FILE_SYSTEM_INPUT_LENGTH = 3;

    private final InputPortRole[] m_inputPortRoles;

    private DBLoaderNode2<?, ?> m_implementation;

    private Object m_customSettings;

    private final SettingsModelDBType m_dbTypeModel = createDBTypeModel();

    private static SettingsModelDBType createDBTypeModel() {
        return new SettingsModelDBType("dbType");
    }

    private final List<SettingsModel> m_settingsModels = new LinkedList<>();

    private final List<SettingsModel> m_unmodifiableSettingsModels = unmodifiableList(m_settingsModels);

    private final boolean m_returnData;

    private NodeCreationConfiguration m_creationConfig;

    private final NodeModelStatusConsumer m_statusConsumer;

    /**
     * Constructs a {@link DBLoaderNodeModel2} object.
     *
     * @param creationConfig {@link NodeCreationConfiguration}
     */
    public DBLoaderNodeModel2(final NodeCreationConfiguration creationConfig) {
        super(creationConfig.getPortConfig().orElseThrow(IllegalStateException::new).getInputPorts(),
            creationConfig.getPortConfig().orElseThrow(IllegalStateException::new).getOutputPorts());
        m_creationConfig = creationConfig;
        final PortType[] outputPortTypes =
            creationConfig.getPortConfig().orElseThrow(IllegalStateException::new).getOutputPorts();
        m_returnData = (DBDataPortObject.TYPE.equals(outputPortTypes[0]));
        m_statusConsumer = new NodeModelStatusConsumer(EnumSet.of(MessageType.ERROR, MessageType.INFO));
        final PortType[] inputPorts =
            creationConfig.getPortConfig().orElseThrow(IllegalStateException::new).getInputPorts();
        if (inputPorts.length == FILE_SYSTEM_INPUT_LENGTH) {
            m_inputPortRoles = new InputPortRole[]{NONDISTRIBUTED_NONSTREAMABLE, NONDISTRIBUTED_STREAMABLE,
                NONDISTRIBUTED_NONSTREAMABLE};
        } else {
            m_inputPortRoles = new InputPortRole[]{NONDISTRIBUTED_STREAMABLE, NONDISTRIBUTED_NONSTREAMABLE};
        }
    }

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {
        final DBSession session = DBLoaderNode2.getDBSpec(inSpecs).getDBSession();
        final DBType dbType = session.getDBType();
        if (!dbType.equals(m_dbTypeModel.getDbType())) {
            final DBLoaderNode2<?, ?> implementation = DBLoaderNodeRegistry2.getInstance().getImplementation(dbType);
            if (implementation == null) {
                throw new InvalidSettingsException(
                    "Data loading is not supported for the current database type: " + dbType.getName());
            }
            callValidateInputPortsForModel(implementation, inSpecs);
            final StringBuilder messageBuffer = new StringBuilder("The database type has been changed");
            final DBType previousDbType = m_dbTypeModel.getDbType();
            if (previousDbType != null) {
                messageBuffer.append(" from ").append(previousDbType.getName());
            }
            messageBuffer.append(" to ").append(dbType.getName())
                .append(". Please confirm the new settings in the dialog.");
            throw new InvalidSettingsException(messageBuffer.toString());
        }
        final DBLoaderNode2<?, ?> implementation = m_implementation;
        if (implementation == null || !session.hasAgent(DBLoader.class)) {
            throw new InvalidSettingsException(
                "Data loading is not supported for the current database type: " + dbType.getName());
        }
        if (m_customSettings instanceof ConnectedCsvLoaderNodeSettings2) {
            final SettingsModelWriterFileChooser targetFolderModel =
                ((ConnectedCsvLoaderNodeSettings2)m_customSettings).getTargetFolderModel();
            if (targetFolderModel.isEnabled()) {
                targetFolderModel.configureInModel(inSpecs, m_statusConsumer);
                m_statusConsumer.setWarningsIfRequired(this::setWarningMessage);
            }
        }
        callValidateInputPortsForModel(inSpecs);
        return new PortObjectSpec[]{callConfigureModel(inSpecs)};
    }

    private static DBPortObject getDBInput(final PortInput[] inputs) {
        return (DBPortObject)((PortObjectInput)inputs[getDBIdx(inputs.length)]).getPortObject();
    }

    private static DBPortObject getDBObject(final PortObject[] inObjects) {
        return (DBPortObject)inObjects[getDBIdx(inObjects.length)];
    }

    /**
     * Returns the database port index for the given input port length.
     *
     * @param length the number of input ports
     * @return the DB port index
     */
    public static int getDBIdx(final int length) {
        return length == 2 ? 1 : 2;
    }

    private static RowInput getRowInput(final PortInput[] inputs) {
        return (RowInput)inputs[getDataIdx(inputs.length)];
    }

    private static BufferedDataTable getDataObject(final PortObject[] inObjects) {
        return (BufferedDataTable)inObjects[getDataIdx(inObjects.length)];
    }

    /**
     * Returns the data table port index for the given input port length.
     *
     * @param length the number of input ports
     * @return the data port index
     */
    public static int getDataIdx(final int length) {
        return length == 2 ? 0 : 1;
    }

    @Override
    public StreamableOperator createStreamableOperator(final PartitionInfo partitionInfo,
        final PortObjectSpec[] inSpecs) throws InvalidSettingsException {
        return new StreamableOperator() {
            @Override
            public void runFinal(final PortInput[] inputs, final PortOutput[] outputs, final ExecutionContext exec)
                throws Exception {
                ((PortObjectOutput)outputs[0]).setPortObject(load(getRowInput(inputs), // Forced line break.
                    getDBInput(inputs), exec));
            }

        };
    }

    @Override
    protected PortObject[] execute(final PortObject[] inObjects, final ExecutionContext exec) throws Exception {
        return new PortObject[]{load(// Forced line break.
            new DataTableRowInput(getDataObject(inObjects)), getDBObject(inObjects), exec)};
    }

    @Override
    public InputPortRole[] getInputPortRoles() {
        return m_inputPortRoles;
    }

    @Override
    protected void loadValidatedSettingsFromInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        callLoadValidatedSettingsFrom(settings);
    }

    @Override
    protected void saveSettingsToInternal(final NodeSettingsWO settings) {
        m_dbTypeModel.saveSettingsForModel(settings);
        callSaveSettingsTo(settings);
    }

    @Override
    protected void validateSettingsInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        final var dbType = m_dbTypeModel.getDbType();
        final var currentDbType = getDBTypeFromSettings(settings);
        if (!currentDbType.equals(dbType)) {
            final DBLoaderNode2<?, ?> implementation =
                DBLoaderNodeRegistry2.getInstance().getImplementation(currentDbType);
            if (implementation == null) {
                throw new InvalidSettingsException(
                    "Data loading is not supported for the current database type: " + currentDbType.getName());
            }
            validateAndUpdateImplementation(implementation, settings);
            m_dbTypeModel.setDbType(currentDbType);
        } else if (m_implementation != null) {
            callValidateSettings(settings, m_implementation, m_unmodifiableSettingsModels, m_customSettings);
        }
    }

    private static DBType getDBTypeFromSettings(final NodeSettingsRO settings) throws InvalidSettingsException {
        final var dbTypeModelCopy = createDBTypeModel();
        dbTypeModelCopy.loadSettingsForModel(settings);
        final var dbType = dbTypeModelCopy.getDbType();
        assert dbType != null;
        return dbType;
    }

    /**
     * Sets an optional warning message.
     *
     * @param message the warning message to set. It may be {@code null}.
     */
    public void setWarning(final String message) {
        super.setWarningMessage(message);
    }

    @SuppressWarnings("unchecked")
    private <T> DBDataPortObjectSpec callConfigureModel(final PortObjectSpec[] inSpecs)
        throws InvalidSettingsException {
        final DBLoaderNode2<?, T> implementation = (DBLoaderNode2<?, T>)m_implementation;
        return implementation.doConfigureModel(inSpecs, m_unmodifiableSettingsModels, (T)m_customSettings);
    }

    @SuppressWarnings("unchecked")
    private <T> void callLoadValidatedSettingsFrom(final NodeSettingsRO settings) throws InvalidSettingsException {
        final DBLoaderNode2<?, T> implementation = (DBLoaderNode2<?, T>)m_implementation;
        if (implementation != null) {
            implementation.loadValidatedModelSettingsFrom(settings, m_unmodifiableSettingsModels, (T)m_customSettings);
        }
    }

    @SuppressWarnings("unchecked")
    private <T> void callSaveSettingsTo(final NodeSettingsWO settings) {
        final DBLoaderNode2<?, T> implementation = (DBLoaderNode2<?, T>)m_implementation;
        if (implementation != null) {
            implementation.saveModelSettingsTo(settings, m_unmodifiableSettingsModels, (T)m_customSettings);
        }
    }

    private <T> void callValidateInputPortsForModel(final DBLoaderNode2<?, T> implementation,
        final PortObjectSpec[] specs) throws InvalidSettingsException {
        final T customSettings = implementation.createCustomModelSettings(new ModelDelegate(this));
        final List<SettingsModel> settingsModels = implementation.createSettingsModels(customSettings);
        implementation.validateInputPortsForModel(specs, settingsModels, customSettings);
    }

    @SuppressWarnings("unchecked")
    private <T> void callValidateInputPortsForModel(final PortObjectSpec[] specs) throws InvalidSettingsException {
        final DBLoaderNode2<?, T> implementation = (DBLoaderNode2<?, T>)m_implementation;
        implementation.validateInputPortsForModel(specs, m_unmodifiableSettingsModels, (T)m_customSettings);
    }

    private static <T> void callValidateSettings(final NodeSettingsRO settings,
        final DBLoaderNode2<?, T> implementation, final List<SettingsModel> settingsModels, final Object customSettings)
        throws InvalidSettingsException {
        CheckUtils.checkNotNull(implementation, "Implementation must not be null here.");
        ((DBLoaderNode2<?, T>)implementation).validateModelSettings(settings, settingsModels, (T)customSettings);
    }

    @SuppressWarnings("unchecked")
    private <T> PortObject load(final RowInput rowInput, final DBPortObject dbPortObject, final ExecutionContext exec)
        throws Exception {
        final DBTable table = ((DBLoaderNode2<?, T>)m_implementation).load(new ExecutionParameters<>( //
            rowInput, //
            dbPortObject, //
            m_unmodifiableSettingsModels, //
            (T)m_customSettings, //
            exec //
        ));

        //Output
        final DBSession session = dbPortObject.getDBSession();
        return m_returnData ? new DBDataPortObject(dbPortObject,
            session.getAgent(DBMetadataReader.class).getDBDataObject(exec, table,
                dbPortObject.getExternalToKnimeTypeMapping().resolve(
                    DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType()),
                    DataTypeMappingDirection.EXTERNAL_TO_KNIME)))
            : new DBSessionPortObject(dbPortObject);
    }

    private <T> void validateAndUpdateImplementation(final DBLoaderNode2<?, T> implementation,
        final NodeSettingsRO settings) throws InvalidSettingsException {
        final T customSettings = implementation.createCustomModelSettings(new ModelDelegate(this));
        final List<SettingsModel> settingsModels = implementation.createSettingsModels(customSettings);
        callValidateSettings(settings, implementation, settingsModels, customSettings);
        updateImplementation(implementation, customSettings, settingsModels);
    }

    private <T> void updateImplementation(final DBLoaderNode2<?, T> implementation, final T customSettings,
        final List<SettingsModel> newSettingsModels) {
        m_implementation = implementation;
        m_customSettings = customSettings;
        final List<SettingsModel> existingSettingsModels = m_settingsModels;
        existingSettingsModels.clear();
        if (newSettingsModels != null) {
            existingSettingsModels.addAll(newSettingsModels);
        }
    }

    /**
     * Gets the nodes {@link PortsConfiguration}.
     *
     * @return the PortsConfiguration
     */
    public Optional<? extends PortsConfiguration> getPortsConfiguration() {
        return m_creationConfig.getPortConfig();
    }
}
