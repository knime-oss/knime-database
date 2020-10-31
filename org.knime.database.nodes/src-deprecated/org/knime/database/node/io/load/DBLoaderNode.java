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

import static java.lang.String.format;
import static java.util.Objects.requireNonNull;
import static org.knime.database.agent.metadata.DBMetaDataHelper.createDBTableSpec;
import static org.knime.datatype.mapping.DataTypeMappingDirection.KNIME_TO_EXTERNAL;

import java.awt.Component;
import java.awt.Dimension;
import java.sql.SQLException;
import java.sql.SQLType;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BiPredicate;

import org.knime.base.filehandling.remote.connectioninformation.port.ConnectionInformationPortObject;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeModel;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.defaultnodesettings.DialogComponent;
import org.knime.core.node.defaultnodesettings.SettingsModel;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.streamable.DataTableRowInput;
import org.knime.core.node.streamable.RowInput;
import org.knime.database.DBTableSpec;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.connection.DBConnectionManagerAttributes;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.model.DBColumn;
import org.knime.database.model.DBTable;
import org.knime.database.node.util.ConfigureExecutionMonitor;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.port.DBPortObject;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.session.DBSession;

/**
 * The base class for database loader node implementations.
 *
 * @param <D> the type of the non-standard dialog component container object. May be {@link Void} if not used.
 * @param <M> the type of the non-standard model settings object. May be {@link Void} if not used.
 * @author Noemi Balassa
 * @deprecated
 */
@Deprecated
public abstract class DBLoaderNode<D, M> {
    /**
     * A delegate of a database loader node dialog.
     *
     * @author Noemi Balassa
     */
    // This type is for exposing non-public general-purpose dialog methods as needed.
    public static class DialogDelegate {
        private final DBLoaderNodeDialog m_dialog;

        /**
         * Constructs a {@link DialogDelegate} object.
         *
         * @param dialog the dialog to wrap and call methods on.
         */
        DialogDelegate(final DBLoaderNodeDialog dialog) {
            m_dialog = requireNonNull(dialog, "dialog");
        }

        /**
         * Gets the wrapped node dialog.
         *
         * @return a {@link NodeDialogPane} object.
         */
        public NodeDialogPane getDialog() {
            return m_dialog;
        }

        /**
         * Gets the current input port object specifications.
         *
         * @return an unmodifiable list of {@link PortObjectSpec} objects.
         */
        public List<PortObjectSpec> getInputPortObjectSpecifications() {
            return m_dialog.getInputPortObjectSpecifications();
        }
    }

    /**
     * A delegate of a database loader node model.
     *
     * @author Noemi Balassa
     */
    // This type is for exposing non-public general-purpose model methods as needed.
    public static class ModelDelegate {
        private final DBLoaderNodeModel m_model;

        /**
         * Constructs a {@link ModelDelegate} object.
         *
         * @param model the model to wrap and call methods on.
         */
        ModelDelegate(final DBLoaderNodeModel model) {
            m_model = requireNonNull(model, "model");
        }

        /**
         * Gets the wrapped node model.
         *
         * @return a {@link NodeModel} object.
         */
        public NodeModel getModel() {
            return m_model;
        }

        /**
         * Sets an optional warning message.
         *
         * @param message the warning message to set. It may be {@code null}.
         */
        public void setWarning(final String message) {
            m_model.setWarning(message);
        }
    }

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
         * Sets the preferred size of the main dialog panel.
         *
         * @param preferredSize the preferred size of the dialog panel, or {@code null} not to have a fixed preferred
         *            size.
         */
        public void setPreferredSize(final Dimension preferredSize) {
            m_dialog.getPanel().setPreferredSize(preferredSize);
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

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBLoaderNode.class);

    private static final String MESSAGE_COLUMN_MISMATCH = "The input and database columns do not match";

    /**
     * Validates that the column names and types, in order, of a KNIME table match those of a database table.
     *
     * @param ignoreCase the indicator of whether to compare the column names in a case-insensitive or case-sensitive
     *            manner.
     * @param executionMonitor the {@link ExecutionMonitor} for detecting cancellation.
     * @param tableSpecification the specification of the input table.
     * @param portObject the current database port object (specification).
     * @param table the database table.
     * @throws InvalidSettingsException if the two tables' columns don't match or {@code tableSpecification} is
     *             {@code null}.
     * @throws NullPointerException if {@code executionMonitor}, {@code portObject}, or {@code table} is {@code null}.
     */
    protected static void validateColumns(final boolean ignoreCase, final ExecutionMonitor executionMonitor,
        final DataTableSpec tableSpecification, final DBPortObject portObject, final DBTable table)
        throws InvalidSettingsException {
        requireNonNull(executionMonitor, "executionMonitor");
        requireNonNull(portObject, "portObject");
        requireNonNull(table, "table");
        if (tableSpecification == null) {
            throw new InvalidSettingsException("There is no input table.");
        }
        final DBSession session = portObject.getDBSession();
        final DBColumn[] columns = createDBTableSpec(tableSpecification,
            portObject.getKnimeToExternalTypeMapping()
                .resolve(DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType()),
                    KNIME_TO_EXTERNAL).getConsumptionPathsFor(tableSpecification));
        try {
            final DBTableSpec databaseTableSpecification = getDBTableSpecification(executionMonitor, table, session);
            validateColumns(ignoreCase, columns, databaseTableSpecification);
        } catch (final CanceledExecutionException canceledException) {
            final String message = canceledException.getMessage();
            LOGGER.warn(message);
            LOGGER.debug(message, canceledException);
            return;
        }
    }

    /**
     * Returns the {@link DBTableSpec} of the given {@link DBTable}.
     *
     * @param executionMonitor the {@link ExecutionMonitor} for detecting cancellation.
     * @param table the database table.
     * @param session the current database session.
     * @return {@link DBTableSpec} for the given database table
     *
     * @throws InvalidSettingsException if the {@code tableSpecification} is {@code null}.
     * @throws CanceledExecutionException if the user has canceled the operation
     */
    protected static DBTableSpec getDBTableSpecification(final ExecutionMonitor executionMonitor, final DBTable table,
        final DBSession session) throws InvalidSettingsException, CanceledExecutionException {
        final DBMetadataReader metadataReader = session.getAgent(DBMetadataReader.class);
        final DBTableSpec databaseTableSpecification;
        try {
            try {
                databaseTableSpecification = metadataReader.getDBTableSpec(executionMonitor, table);
            } catch (final SQLException sqlException) {
                final boolean existingTable;
                try {
                    existingTable = metadataReader.isExistingTable(executionMonitor, table);
                } catch (final SQLException secondarySqlException) {
                    sqlException.addSuppressed(secondarySqlException);
                    throw sqlException;
                }
                if (!existingTable) {
                    throw new InvalidSettingsException("The database table does not exist.");
                }
                throw sqlException;
            }
        } catch (final SQLException sqlException) {
            LOGGER.error(sqlException.getMessage(), sqlException);
            throw new InvalidSettingsException("The database table specification could not be acquired for validation.",
                sqlException);
        }
        return databaseTableSpecification;
    }

    /**
     * Validates that the specified columns match those of a database table. The columns' names and types, in the same
     * order, are required to match.
     *
     * @param ignoreCase the indicator of whether to compare the column names in a case-insensitive or case-sensitive
     *            manner.
     * @param columns the array of columns to check
     * @param databaseTableSpecification the specification of the database table
     * @throws InvalidSettingsException if the specified columns columns don't match those of the database table.
     * @throws NullPointerException if {@code columns} or {@code databaseTableSpecification} is {@code null}.
     */
    protected static void validateColumns(final boolean ignoreCase, final DBColumn[] columns,
        final DBTableSpec databaseTableSpecification) throws InvalidSettingsException {
        requireNonNull(columns, "columns");
        requireNonNull(databaseTableSpecification, "databaseTableSpecification");
        final DBColumn[] databaseColumns = databaseTableSpecification.getColumns();
        final int expectedColumnCount = columns.length;
        if (expectedColumnCount != databaseColumns.length) {
            throw new InvalidSettingsException(
                format("%s. The input column count is %d, the database column count is %d.", MESSAGE_COLUMN_MISMATCH,
                    expectedColumnCount, databaseColumns.length));
        }
        final BiPredicate<String, String> predicate = ignoreCase // Forced line break.
            ? (inputName, databaseName) -> inputName == null // Forced line break.
                ? databaseName == null : inputName.equalsIgnoreCase(databaseName)
            : Objects::equals;
        final List<String> messages = new ArrayList<>();
        for (int i = 0; i < expectedColumnCount; ++i) {
            final DBColumn column = columns[i];
            final DBColumn databaseColumn = databaseColumns[i];
            final String columnName = column.getName();
            final String databaseColumnName = databaseColumn.getName();
            final boolean nameDifferent = !predicate.test(columnName, databaseColumnName);
            final SQLType columnType = column.getColumnType();
            final SQLType databaseColumnType = databaseColumn.getColumnType();
            final boolean typeDifferent = !Objects.equals(columnType, databaseColumnType);
            String message = null;
            if (nameDifferent) {
                if (typeDifferent) {
                    message = format(
                        "The input column name and type at index %d are \"%s\" and \"%s\","
                            + " those of the database column are \"%s\" and \"%s\".",
                        i + 1, columnName, columnType, databaseColumnName, databaseColumnType);
                } else {
                    message = format("The input column name at index %d is \"%s\", the database column name is \"%s\".",
                        i + 1, columnName, databaseColumnName);
                }
            } else if (typeDifferent) {
                message = format("The input column type at index %d is \"%s\", the database column type is \"%s\".",
                    i + 1, columnType, databaseColumnType);
            }
            if (message != null) {
                messages.add(message);
            }
        }
        final int messageCount = messages.size();
        if (messageCount > 0) {
            if (messageCount == 1) {
                throw new InvalidSettingsException(format("%s: %s", MESSAGE_COLUMN_MISMATCH, messages.get(0)));
            } else {
                LOGGER.errorWithFormat("%s. %d columns are different:", MESSAGE_COLUMN_MISMATCH, messageCount);
                messages.forEach(LOGGER::error);
                throw new InvalidSettingsException(
                    format("%s. Please see the %d differences in the log.", MESSAGE_COLUMN_MISMATCH, messageCount));
            }
        }
    }

    private boolean m_configuringModel;

    private ConfigureExecutionMonitor m_modelConfigurationExecutionMonitor;

    /**
     * Constructs the initial state of the loader dialog.
     *
     * @param builder the delegate of the dialog whose GUI to build.
     * @param dialogComponents the unmodifiable list of standard dialog components, created by
     *            {@link #createDialogComponents(Object)}.
     * @param customComponents the object for storing non-standard node dialog components, created by
     *            {@link #createCustomDialogComponents(DialogDelegate)}. It may be {@code null}.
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
     *            {@link #createCustomModelSettings(ModelDelegate)}. It may be {@code null}.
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
     * @param dialogDelegate the delegate of the node dialog requesting the component creation. If needed, the reference
     *            to the delegate, or to the wrapped node dialog, can be stored in the result.
     * @return a non-standard object of type {@code M} for storing node dialog components.
     * @throws NotConfigurableException if the dialog component configuration is unsuccessful and the window cannot be
     *             opened.
     */
    protected D createCustomDialogComponents(final DialogDelegate dialogDelegate) throws NotConfigurableException {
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
     * @param modelDelegate the delegate of the node model requesting the settings creation. If needed, the reference to
     *            the delegate, or to the wrapped node model, can be stored in the result.
     * @return a non-standard object of type {@code M} for storing node model settings.
     */
    protected M createCustomModelSettings(final ModelDelegate modelDelegate) {
        return null;
    }

    /**
     * Creates a list of dialog components. These components are managed automatically by default method
     * implementations.
     *
     * @param customComponents the object for storing the non-standard dialog components of the calling node, created by
     *            {@link #createCustomDialogComponents(DialogDelegate)}.
     * @return a list of {@link DialogComponent} objects to manage.
     */
    protected abstract List<DialogComponent> createDialogComponents(D customComponents);

    /**
     * Creates an execution monitor that gets canceled automatically when the configured
     * {@link DBConnectionManagerAttributes#ATTRIBUTE_METADATA_IN_CONFIGURE_TIMEOUT} interval passes.
     * <p>
     * The execution monitor created by this method should only be used if the implemented model configuration process
     * may unintentionally exceed the user-specified amount of seconds, e.g. if it may hang without a recovery option or
     * its own timeout mechanism.
     * </p>
     *
     * @param session the current database session.
     * @return an {@link ExecutionMonitor} object.
     * @throws NullPointerException if {@code session} is {@code null}.
     * @throws UnsupportedOperationException if not called in the
     *             {@link #configureModel(PortObjectSpec[], List, Object)} method.
     * @throws IllegalStateException if this method has already been called in the same
     *             {@link #configureModel(PortObjectSpec[], List, Object)} method.
     */
    protected ExecutionMonitor createModelConfigurationExecutionMonitor(final DBSession session) {
        if (!m_configuringModel) {
            throw new UnsupportedOperationException(
                "Creation of a model configuration execution monitor is only permitted in the configureModel method.");
        }
        if (m_modelConfigurationExecutionMonitor != null) {
            throw new IllegalStateException("A model configuration execution monitor already exists.");
        }
        final ConfigureExecutionMonitor executionMonitor = new ConfigureExecutionMonitor(session);
        m_modelConfigurationExecutionMonitor = executionMonitor;
        return executionMonitor;
    }

    /**
     * Creates a list of settings models. These node model setting holders are managed automatically by default method
     * implementations.
     *
     * @param customSettings the non-standard object for storing the model settings of the calling node, created by
     *            {@link #createCustomModelSettings(ModelDelegate)}.
     * @return a list of {@link SettingsModel} objects to manage.
     */
    protected abstract List<SettingsModel> createSettingsModels(M customSettings);

    /**
     * Loads data into the database and produces a query for the output port.
     *
     * @param parameters the container of parameter values from the node model being executed.
     * @return a port object with the active database session and a table or SQL query, for the output port.
     * @throws Exception if an error occurs.
     */
    protected abstract DBDataPortObject load(ExecutionParameters<M> parameters) throws Exception;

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
     *            {@link #createCustomDialogComponents(DialogDelegate)}. It may be {@code null}.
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
     *            {@link #createCustomModelSettings(ModelDelegate)}. It may be {@code null}.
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
     *            {@link #createCustomDialogComponents(DialogDelegate)}. It may be {@code null}.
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
     *            {@link #createCustomModelSettings(ModelDelegate)}. It may be {@code null}.
     */
    protected void saveModelSettingsTo(final NodeSettingsWO settings, final List<SettingsModel> settingsModels,
        final M customSettings) {
        for (final SettingsModel settingsModel : settingsModels) {
            settingsModel.saveSettingsTo(settings);
        }
    }

    /**
     * Validates the connections of the node's input ports before the configuration of the dialog.
     *
     * @param specs the input port object specifications to validate.
     * @param dialogComponents the unmodifiable list of standard dialog components, created by
     *            {@link #createDialogComponents(Object)}.
     * @param customComponents the object for storing non-standard node dialog components, created by
     *            {@link #createCustomDialogComponents(DialogDelegate)}. It may be {@code null}.
     * @throws NotConfigurableException if any of the input connections, or the lack of a any of them, prevents the
     *             dialog from opening.
     */
    protected abstract void validateInputPortsForDialog(PortObjectSpec[] specs, List<DialogComponent> dialogComponents,
        D customComponents) throws NotConfigurableException;

    /**
     * Validates the connections of the node's input ports before the configuration of the model.
     *
     * @param specs the input port object specifications to validate.
     * @param settingsModels the unmodifiable list of settings models created by {@link #createSettingsModels(Object)}.
     * @param customSettings the non-standard object for storing node model settings, created by
     *            {@link #createCustomModelSettings(ModelDelegate)}. It may be {@code null}.
     * @throws InvalidSettingsException if any of the input connections of the node is not valid.
     */
    protected abstract void validateInputPortsForModel(PortObjectSpec[] specs, List<SettingsModel> settingsModels,
        M customSettings) throws InvalidSettingsException;

    /**
     * Validates the node model settings.
     *
     * @param settings the settings to validate.
     * @param settingsModels the unmodifiable list of settings models created by {@link #createSettingsModels(Object)}.
     * @param customSettings the non-standard object for storing node model settings, created by
     *            {@link #createCustomModelSettings(ModelDelegate)}. It may be {@code null}.
     * @throws InvalidSettingsException if any of the settings is not valid.
     */
    protected void validateModelSettings(final NodeSettingsRO settings, final List<SettingsModel> settingsModels,
        final M customSettings) throws InvalidSettingsException {
        for (final SettingsModel settingsModel : settingsModels) {
            settingsModel.validateSettings(settings);
        }
    }

    /**
     * Configures the loader model, allowing the creation of a model configuration execution monitor.
     *
     * @param inSpecs the input port object specifications.
     * @param settingsModels the unmodifiable list of settings models created by {@link #createSettingsModels(Object)}.
     * @param customSettings the non-standard object for storing node model settings, created by
     *            {@link #createCustomModelSettings(ModelDelegate)}. It may be {@code null}.
     * @return a {@link DBDataPortObjectSpec} object, or {@code null} if no data is available.
     * @throws InvalidSettingsException if the node cannot be configured.
     */
    final DBDataPortObjectSpec doConfigureModel(final PortObjectSpec[] inSpecs,
        final List<SettingsModel> settingsModels, final M customSettings) throws InvalidSettingsException {
        if (m_configuringModel) {
            throw new IllegalStateException("The model is already being configured.");
        }
        m_configuringModel = true;
        try {
            return configureModel(inSpecs, settingsModels, customSettings);
        } finally {
            final ConfigureExecutionMonitor modelConfigurationExecutionMonitor = m_modelConfigurationExecutionMonitor;
            if (modelConfigurationExecutionMonitor != null) {
                modelConfigurationExecutionMonitor.taskDone();
                m_modelConfigurationExecutionMonitor = null;
            }
            m_configuringModel = false;
        }
    }
}
