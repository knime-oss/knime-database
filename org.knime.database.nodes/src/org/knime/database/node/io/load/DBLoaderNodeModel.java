/*
 * ------------------------------------------------------------------------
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
 * ------------------------------------------------------------------------
 */
package org.knime.database.node.io.load;

import static java.util.Collections.unmodifiableList;
import static org.knime.core.node.streamable.InputPortRole.NONDISTRIBUTED_NONSTREAMABLE;
import static org.knime.core.node.streamable.InputPortRole.NONDISTRIBUTED_STREAMABLE;
import static org.knime.database.node.util.DBNodeModelHelper.asDBSessionPortObjectSpec;

import java.util.LinkedList;
import java.util.List;

import org.knime.base.filehandling.remote.connectioninformation.port.ConnectionInformationPortObject;
import org.knime.core.node.BufferedDataTable;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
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
import org.knime.database.DBType;
import org.knime.database.SettingsModelDBType;
import org.knime.database.agent.loader.DBLoader;
import org.knime.database.node.DBNodeModel;
import org.knime.database.node.io.load.DBLoaderNode.ExecutionParameters;
import org.knime.database.node.io.load.DBLoaderNode.ModelDelegate;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.session.DBSession;

/**
 * The node model for the <em>database file loader</em> node.
 *
 * @author Noemi Balassa
 */
public class DBLoaderNodeModel extends DBNodeModel {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBLoaderNodeModel.class);

    private static final InputPortRole[] INPUT_PORT_ROLES =
        {NONDISTRIBUTED_STREAMABLE, NONDISTRIBUTED_NONSTREAMABLE, NONDISTRIBUTED_NONSTREAMABLE};

    private static final PortType[] INPUT_PORT_TYPES =
        {BufferedDataTable.TYPE, DBSessionPortObject.TYPE, ConnectionInformationPortObject.TYPE_OPTIONAL};

    private static final PortType[] OUTPUT_PORT_TYPES = {DBDataPortObject.TYPE};

    private DBLoaderNode<?, ?> m_implementation;

    private Object m_customSettings;

    private final SettingsModelDBType m_dbTypeModel = new SettingsModelDBType("dbType");

    private final List<SettingsModel> m_settingsModels = new LinkedList<>();

    private final List<SettingsModel> m_unmodifiableSettingsModels = unmodifiableList(m_settingsModels);

    /**
     * Constructs a {@link DBLoaderNodeModel} object.
     */
    public DBLoaderNodeModel() {
        super(INPUT_PORT_TYPES, OUTPUT_PORT_TYPES);
    }

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {
        final DBSession session = asDBSessionPortObjectSpec(inSpecs[1]).getDBSession();
        final DBType dbType = session.getDBType();
        if (!dbType.equals(m_dbTypeModel.getDbType())) {
            final DBLoaderNode<?, ?> implementation = DBLoaderNodeRegistry.getInstance().getImplementation(dbType);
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
        final DBLoaderNode<?, ?> implementation = m_implementation;
        if (implementation == null || !session.hasAgent(DBLoader.class)) {
            throw new InvalidSettingsException(
                "Data loading is not supported for the current database type: " + dbType.getName());
        }
        callValidateInputPortsForModel(inSpecs);
        return new PortObjectSpec[]{callConfigureModel(inSpecs)};
    }

    @Override
    public StreamableOperator createStreamableOperator(final PartitionInfo partitionInfo,
        final PortObjectSpec[] inSpecs) throws InvalidSettingsException {
        return new StreamableOperator() {
            @Override
            public void runFinal(final PortInput[] inputs, final PortOutput[] outputs, final ExecutionContext exec)
                throws Exception {
                final PortObjectInput connectionInformationPortObjectInput = (PortObjectInput)inputs[2];
                final ConnectionInformationPortObject connectionInformationPortObject =
                    connectionInformationPortObjectInput == null ? null
                        : (ConnectionInformationPortObject)connectionInformationPortObjectInput.getPortObject();
                ((PortObjectOutput)outputs[0]).setPortObject(load(// Forced line break.
                    (RowInput)inputs[0], // Forced line break.
                    (DBSessionPortObject)((PortObjectInput)inputs[1]).getPortObject(), // Forced line break.
                    connectionInformationPortObject, // Forced line break.
                    exec));
            }
        };
    }

    @Override
    protected PortObject[] execute(final PortObject[] inObjects, final ExecutionContext exec) throws Exception {
        return new PortObject[]{load(// Forced line break.
            new DataTableRowInput((BufferedDataTable)inObjects[0]), // Forced line break.
            (DBSessionPortObject)inObjects[1], // Forced line break.
            (ConnectionInformationPortObject)inObjects[2], // Forced line break.
            exec)};
    }

    @Override
    public InputPortRole[] getInputPortRoles() {
        return INPUT_PORT_ROLES;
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
        final SettingsModelDBType dbTypeModel = m_dbTypeModel;
        final DBType dbType = dbTypeModel.getDbType();
        dbTypeModel.loadSettingsForModel(settings);
        final DBType currentDbType = dbTypeModel.getDbType();
        assert currentDbType != null;
        if (!currentDbType.equals(dbType)) {
            final DBLoaderNode<?, ?> implementation =
                DBLoaderNodeRegistry.getInstance().getImplementation(currentDbType);
            if (implementation == null) {
                throw new InvalidSettingsException(
                    "Data loading is not supported for the current database type: " + currentDbType.getName());
            }
            updateImplementation(implementation);
        }
        callValidateSettings(settings);
    }

    /**
     * Sets an optional warning message.
     *
     * @param message the warning message to set. It may be {@code null}.
     */
    void setWarning(final String message) {
        super.setWarningMessage(message);
    }

    @SuppressWarnings("unchecked")
    private <T> DBDataPortObjectSpec callConfigureModel(final PortObjectSpec[] inSpecs)
        throws InvalidSettingsException {
        final DBLoaderNode<?, T> implementation = (DBLoaderNode<?, T>)m_implementation;
        return implementation.configureModel(inSpecs, m_unmodifiableSettingsModels, (T)m_customSettings);
    }

    @SuppressWarnings("unchecked")
    private <T> void callLoadValidatedSettingsFrom(final NodeSettingsRO settings) throws InvalidSettingsException {
        final DBLoaderNode<?, T> implementation = (DBLoaderNode<?, T>)m_implementation;
        if (implementation != null) {
            implementation.loadValidatedModelSettingsFrom(settings, m_unmodifiableSettingsModels, (T)m_customSettings);
        }
    }

    @SuppressWarnings("unchecked")
    private <T> void callSaveSettingsTo(final NodeSettingsWO settings) {
        final DBLoaderNode<?, T> implementation = (DBLoaderNode<?, T>)m_implementation;
        if (implementation != null) {
            implementation.saveModelSettingsTo(settings, m_unmodifiableSettingsModels, (T)m_customSettings);
        }
    }

    private <T> void callValidateInputPortsForModel(final DBLoaderNode<?, T> implementation,
        final PortObjectSpec[] specs) throws InvalidSettingsException {
        final T customSettings = implementation.createCustomModelSettings(new ModelDelegate(this));
        final List<SettingsModel> settingsModels = implementation.createSettingsModels(customSettings);
        implementation.validateInputPortsForModel(specs, settingsModels, customSettings);
    }

    @SuppressWarnings("unchecked")
    private <T> void callValidateInputPortsForModel(final PortObjectSpec[] specs) throws InvalidSettingsException {
        final DBLoaderNode<?, T> implementation = (DBLoaderNode<?, T>)m_implementation;
        implementation.validateInputPortsForModel(specs, m_unmodifiableSettingsModels, (T)m_customSettings);
    }

    @SuppressWarnings("unchecked")
    private <T> void callValidateSettings(final NodeSettingsRO settings) throws InvalidSettingsException {
        final DBLoaderNode<?, T> implementation = (DBLoaderNode<?, T>)m_implementation;
        if (implementation != null) {
            implementation.validateModelSettings(settings, m_unmodifiableSettingsModels, (T)m_customSettings);
        }
    }

    @SuppressWarnings("unchecked")
    private <T> DBDataPortObject load(final RowInput rowInput, final DBSessionPortObject sessionPortObject,
        final ConnectionInformationPortObject connectionInformationPortObject, final ExecutionContext exec)
        throws Exception {
        return ((DBLoaderNode<?, T>)m_implementation).load(new ExecutionParameters<>(// Forced line break.
            rowInput, // Forced line break.
            sessionPortObject, // Forced line break.
            connectionInformationPortObject, // Forced line break.
            m_unmodifiableSettingsModels, // Forced line break.
            (T)m_customSettings, // Forced line break.
            exec));
    }

    private <T> void updateImplementation(final DBLoaderNode<?, T> implementation) {
        m_implementation = implementation;
        final T customSettings = implementation.createCustomModelSettings(new ModelDelegate(this));
        m_customSettings = customSettings;
        final List<SettingsModel> settingsModels = m_settingsModels;
        settingsModels.clear();
        final List<SettingsModel> newSettingsModels = implementation.createSettingsModels(customSettings);
        if (newSettingsModels != null) {
            settingsModels.addAll(newSettingsModels);
        }
    }
}
