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

import static java.util.Objects.requireNonNull;

import java.awt.Component;
import java.util.List;

import org.knime.base.filehandling.remote.connectioninformation.port.ConnectionInformationPortObject;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.defaultnodesettings.DialogComponent;
import org.knime.core.node.defaultnodesettings.SettingsModel;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.streamable.DataTableRowInput;
import org.knime.core.node.streamable.RowInput;
import org.knime.database.agent.loader.DBLoader;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.model.DBTable;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingDirection;

/**
 * The base class for database loader node implementations.
 *
 * @param <D> the type of the non-standard dialog component container object. May be {@link Void} if not used.
 * @param <M> the type of the non-standard model settings object. May be {@link Void} if not used.
 * @author Noemi Balassa
 */
public abstract class DBLoaderNode<D, M> {
    /**
     * The delegate of a database loader node dialog for building its graphical user interface.
     *
     * @author Noemi Balassa
     */
    protected static class DialogBuilder {
        private final DBLoaderNodeDialog m_dialog;

        /**
         * Constructs a {@link DialogBuilder} object.
         *
         * @param dialog the dialog to build.
         */
        DialogBuilder(final DBLoaderNodeDialog dialog) {
            m_dialog = requireNonNull(dialog, "dialog");
        }

        /**
         * Adds a new tab to the dialog.
         *
         * @param index the non-negative index to add the tab at.
         * @param title the unique name of the tab.
         * @param component the component to be added to the tab.
         * @param wrapInScrollPane the indicator of whether to wrap {@code component} in a scroll pane ({@code true}) or
         *            not, before its addition to the tab.
         * @return the index of the new tab, which may differ from the value of {@code index}.
         */
        public int addTab(final int index, final String title, final Component component,
            final boolean wrapInScrollPane) {
            return m_dialog.addCustomTab(index, title, component, wrapInScrollPane);
        }

        /**
         * Gets the dialog being built.
         *
         * @return a {@link NodeDialogPane} object.
         */
        public NodeDialogPane getDialog() {
            return m_dialog;
        }
    }

    /**
     * Container of the execution-time arguments for methods called from the executing node model.
     *
     * @param <M> the type of the non-standard model settings object. May be {@link Void} if not used.
     * @author Noemi Balassa
     */
    protected static class ExecutionParameters<M> {
        private final ConnectionInformationPortObject m_connectionInformationPortObject;

        private final M m_customSettings;

        private final ExecutionContext m_executionContext;

        private final RowInput m_rowInput;

        private final DBSessionPortObject m_sessionPortObject;

        private final List<SettingsModel> m_settingsModels;

        /**
         * Constructs an {@link ExecutionParameters} object.
         *
         * @param rowInput the streamable data to insert into the database. May be a {@link DataTableRowInput} if the
         *            data source is a complete table.
         * @param sessionPortObject a port object that contains an active database session.
         * @param connectionInformationPortObject optional information about a file connection.
         * @param settingsModels the standard {@link SettingsModel} objects storing the model settings of the node being
         *            executed.
         * @param customSettings the non-standard object storing the model settings of the node being executed.
         * @param executionContext the {@link ExecutionContext} for propagating progress information, detecting
         *            cancellation, and accessing context information.
         */
        ExecutionParameters(final RowInput rowInput, final DBSessionPortObject sessionPortObject,
            final ConnectionInformationPortObject connectionInformationPortObject,
            final List<SettingsModel> settingsModels, final M customSettings, final ExecutionContext executionContext) {
            m_rowInput = rowInput;
            m_sessionPortObject = sessionPortObject;
            m_connectionInformationPortObject = connectionInformationPortObject;
            m_settingsModels = settingsModels;
            m_customSettings = customSettings;
            m_executionContext = executionContext;
        }

        /**
         * Gets the optional information about a file connection.
         *
         * @return a {@link ConnectionInformationPortObject} object or {@code null}.
         */
        public ConnectionInformationPortObject getConnectionInformationPortObject() {
            return m_connectionInformationPortObject;
        }

        /**
         * Gets the optional non-standard object storing the model settings of the node being executed.
         *
         * @return an object of type {@code M}, or {@code null}.
         */
        public M getCustomSettings() {
            return m_customSettings;
        }

        /**
         * Gets the {@link ExecutionContext} for propagating progress information, detecting cancellation, and accessing
         * context information.
         *
         * @return an {@link ExecutionContext} object.
         */
        public ExecutionContext getExecutionContext() {
            return m_executionContext;
        }

        /**
         * Gets the streamable data to insert into the database.
         *
         * @return a {@link RowInput} object. May be a {@link DataTableRowInput} if the data source is a complete table.
         */
        public RowInput getRowInput() {
            return m_rowInput;
        }

        /**
         * Gets the port object that contains an active database session.
         *
         * @return a {@link DBSessionPortObject} instance.
         */
        public DBSessionPortObject getSessionPortObject() {
            return m_sessionPortObject;
        }

        /**
         * Gets the standard {@link SettingsModel} objects storing the model settings of the node being executed.
         *
         * @return an unmodifiable list of {@link SettingsModel} objects.
         */
        public List<SettingsModel> getSettingsModels() {
            return m_settingsModels;
        }
    }

    /**
     * Constructs the initial state of the loader dialog.
     *
     * @param builder the delegate of the dialog whose GUI to build.
     * @param dialogComponents the unmodifiable list of standard dialog components, created by
     *            {@link #createDialogComponents(Object)}.
     * @param customComponents the object for storing non-standard node dialog components, created by
     *            {@link #createCustomDialogComponents()}. It may be {@code null}.
     */
    protected abstract void buildDialog(DialogBuilder builder, List<DialogComponent> dialogComponents,
        D customComponents);

    /**
     * Configures the loader model.
     * <p>
     * The default implementation of this method returns {@code null}, and it is expected that this method in most cases
     * does so.
     * </p>
     *
     * @param inSpecs the input port object specifications.
     * @param settingsModels the unmodifiable list of settings models created by {@link #createSettingsModels(Object)}.
     * @param customSettings the non-standard object for storing node model settings, created by
     *            {@link #createCustomModelSettings()}. It may be {@code null}.
     * @return a {@link DBDataPortObjectSpec} object, or {@code null} if no data is available.
     * @throws InvalidSettingsException if the node cannot be configured.
     */
    protected DBDataPortObjectSpec configureModel(final PortObjectSpec[] inSpecs,
        final List<SettingsModel> settingsModels, final M customSettings) throws InvalidSettingsException {
        return null;
    }

    /**
     * Creates an object for storing non-standard node dialog components. It is recommended to use standard
     * {@link DialogComponent}, instead of overriding this method, when possible, and to at most simplify access to the
     * standard components through the custom object. The custom components are not managed automatically by the default
     * method implementations.
     * <p>
     * The default implementation of this method returns {@code null}.
     * </p>
     *
     * @return a non-standard object of type {@code M} for storing node dialog components.
     */
    protected D createCustomDialogComponents() {
        return null;
    }

    /**
     * Creates a non-standard object for storing node model settings. It is recommended to use standard
     * {@link SettingsModel} objects, instead of overriding this method, when possible, and to at most simplify access
     * to the standard settings through the custom object. The custom settings are not managed automatically by default
     * method implementations.
     * <p>
     * The default implementation of this method returns {@code null}.
     * </p>
     *
     * @return a non-standard object of type {@code M} for storing node model settings.
     */
    protected M createCustomModelSettings() {
        return null;
    }

    /**
     * Creates a list of dialog components. These components are managed automatically by default method
     * implementations.
     *
     * @param customComponents the object for storing the non-standard dialog components of the calling node, created by
     *            {@link #createCustomDialogComponents()}.
     * @return a list of {@link DialogComponent} objects to manage.
     */
    protected abstract List<DialogComponent> createDialogComponents(D customComponents);

    /**
     * Creates a list of settings models. These node model setting holders are managed automatically by default method
     * implementations.
     *
     * @param customSettings the non-standard object for storing the model settings of the calling node, created by
     *            {@link #createCustomModelSettings()}.
     * @return a list of {@link SettingsModel} objects to manage.
     */
    protected abstract List<SettingsModel> createSettingsModels(M customSettings);

    /**
     * Creates a custom object to be passed in to the loader agent's
     * {@link DBLoader#load(ExecutionMonitor, RowInput, Object) load(ExecutionMonitor, RowInput, Object)} as the last
     * argument in the default implementation of the {@link #load(ExecutionParameters)} method.
     * <p>
     * The default implementation of this method returns {@code null}.
     * </p>
     *
     * @param parameters the container of parameter values from the node model being executed.
     * @return a custom object to be passed in to the {@link DBLoader#load(ExecutionMonitor, RowInput, Object)
     *         load(ExecutionMonitor, RowInput, Object)} method called on the agent.
     * @throws Exception if an error occurs.
     */
    protected Object createAgentParameters(final ExecutionParameters<M> parameters) throws Exception {
        return null;
    }

    /**
     * Gets the table to be queried by the output port object.
     *
     * @param parameters the container of parameter values from the node model being executed.
     * @return a {@link DBTable} object.
     */
    protected abstract DBTable getOutputTable(ExecutionParameters<M> parameters);

    /**
     * Loads data into the database and produces a query for the output port.
     *
     * @param parameters the container of parameter values from the node model being executed.
     * @return a port object with the active database session and a table or SQL query, for the output port.
     * @throws Exception if an error occurs.
     */
    protected DBDataPortObject load(final ExecutionParameters<M> parameters) throws Exception {
        final DBSessionPortObject sessionPortObject = parameters.m_sessionPortObject;
        final DBSession session = sessionPortObject.getDBSession();
        final ExecutionContext executionContext = parameters.getExecutionContext();
        session.getAgent(DBLoader.class).load(executionContext, parameters.getRowInput(),
            createAgentParameters(parameters));
        final DBTypeMappingService<?, ?> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());
        final DBTable table = getOutputTable(parameters);
        return new DBDataPortObject(sessionPortObject,
            session.getAgent(DBMetadataReader.class).getDBDataObject(executionContext, table.getSchemaName(),
                table.getName(), sessionPortObject.getExternalToKnimeTypeMapping().resolve(mappingService,
                    DataTypeMappingDirection.EXTERNAL_TO_KNIME)));
    }

    /**
     * Loads the dialog settings before the window would be opened.
     * <p>
     * The default implementation of this method loads the settings of the standard dialog components.
     * </p>
     *
     * @param settings the settings to load.
     * @param specs the input the object specifications from the input ports, describing their current connections.
     * @param dialogComponents the unmodifiable list of standard dialog components, created by
     *            {@link #createDialogComponents(Object)}.
     * @param customComponents the object for storing non-standard node dialog components, created by
     *            {@link #createCustomDialogComponents()}. It may be {@code null}.
     * @throws NotConfigurableException if the dialog configuration is unsuccessful and the window cannot be opened.
     */
    protected void loadDialogSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] specs,
        final List<DialogComponent> dialogComponents, final D customComponents) throws NotConfigurableException {
        for (final DialogComponent dialogComponent : dialogComponents) {
            dialogComponent.loadSettingsFrom(settings, specs);
        }
    }

    /**
     * Loads the node model settings that have already been validated by
     * {@link #validateModelSettings(NodeSettingsRO, List, Object)}.
     *
     * @param settings the settings to load.
     * @param settingsModels the unmodifiable list of settings models created by {@link #createSettingsModels(Object)}.
     * @param customSettings the non-standard object for storing node model settings, created by
     *            {@link #createCustomModelSettings()}. It may be {@code null}.
     * @throws InvalidSettingsException if any of the settings is not valid.
     */
    protected void loadValidatedModelSettingsFrom(final NodeSettingsRO settings,
        final List<SettingsModel> settingsModels, final M customSettings) throws InvalidSettingsException {
        for (final SettingsModel settingsModel : settingsModels) {
            settingsModel.loadSettingsFrom(settings);
        }
    }

    /**
     * Saves the dialog settings before the window would be closed.
     * <p>
     * The default implementation of this method saves the settings of the standard dialog components.
     * </p>
     *
     * @param settings the object to save the settings into.
     * @param dialogComponents the unmodifiable list of standard dialog components, created by
     *            {@link #createDialogComponents(Object)}.
     * @param customComponents the object for storing non-standard node dialog components, created by
     *            {@link #createCustomDialogComponents()}. It may be {@code null}.
     * @throws InvalidSettingsException if any of the settings to be saved is invalid and the window cannot be closed.
     */
    protected void saveDialogSettingsTo(final NodeSettingsWO settings, final List<DialogComponent> dialogComponents,
        final D customComponents) throws InvalidSettingsException {
        for (final DialogComponent dialogComponent : dialogComponents) {
            dialogComponent.saveSettingsTo(settings);
        }
    }

    /**
     * Saves the node model settings.
     *
     * @param settings the object to save the settings into.
     * @param settingsModels the unmodifiable list of settings models created by {@link #createSettingsModels(Object)}.
     * @param customSettings the non-standard object for storing node model settings, created by
     *            {@link #createCustomModelSettings()}. It may be {@code null}.
     */
    protected void saveModelSettingsTo(final NodeSettingsWO settings, final List<SettingsModel> settingsModels,
        final M customSettings) {
        for (final SettingsModel settingsModel : settingsModels) {
            settingsModel.saveSettingsTo(settings);
        }
    }

    /**
     * Validates the connections of the node's input ports before the configuration of the dialog.
     * <p>
     * The default implementation of this method calls {@link #validateInputPortsForModel(PortObjectSpec[])} and wraps
     * any {@link InvalidSettingsException} throws in a {@link NotConfigurableException}.
     * </p>
     *
     * @param specs the input port object specifications to validate.
     * @throws NotConfigurableException if any of the input connections, or the lack of a any of them, prevents the
     *             dialog from opening.
     */
    protected void validateInputPortsForDialog(final PortObjectSpec[] specs) throws NotConfigurableException {
        try {
            validateInputPortsForModel(specs);
        } catch (final InvalidSettingsException exception) {
            throw new NotConfigurableException(exception.getMessage(), exception);
        }
    }

    /**
     * Validates the connections of the node's input ports before the configuration of the model.
     *
     * @param specs the input port object specifications to validate.
     * @throws InvalidSettingsException if any of the input connections of the node is not valid.
     */
    protected abstract void validateInputPortsForModel(PortObjectSpec[] specs) throws InvalidSettingsException;

    /**
     * Validates the node model settings.
     *
     * @param settings the settings to validate.
     * @param settingsModels the unmodifiable list of settings models created by {@link #createSettingsModels(Object)}.
     * @param customSettings the non-standard object for storing node model settings, created by
     *            {@link #createCustomModelSettings()}. It may be {@code null}.
     * @throws InvalidSettingsException if any of the settings is not valid.
     */
    protected void validateModelSettings(final NodeSettingsRO settings, final List<SettingsModel> settingsModels,
        final M customSettings) throws InvalidSettingsException {
        for (final SettingsModel settingsModel : settingsModels) {
            settingsModel.validateSettings(settings);
        }
    }
}
