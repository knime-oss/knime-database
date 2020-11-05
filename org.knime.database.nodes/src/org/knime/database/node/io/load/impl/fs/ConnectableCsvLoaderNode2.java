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
package org.knime.database.node.io.load.impl.fs;

import static java.nio.file.Files.delete;
import static java.nio.file.Files.newInputStream;
import static java.util.Arrays.asList;
import static java.util.Collections.unmodifiableMap;
import static java.util.Objects.requireNonNull;
import static org.apache.commons.lang3.StringUtils.isBlank;
import static org.knime.base.filehandling.NodeUtils.resetGBC;
import static org.knime.core.util.FileUtil.createTempFile;
import static org.knime.database.node.io.load.node.DBLoaderNodeModel2.FILE_SYSTEM_INPUT_LENGTH;
import static org.knime.database.node.util.DBNodeModelHelper.asDBPortObject;
import static org.knime.database.util.CsvFiles.writeCsv;
import static org.knime.database.util.Futures.throwDatabaseExecutionException;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.sql.SQLException;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;

import org.eclipse.core.runtime.URIUtil;
import org.knime.base.node.io.csvwriter.FileWriterSettings;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.defaultnodesettings.DialogComponent;
import org.knime.core.node.defaultnodesettings.SettingsModel;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.DBType;
import org.knime.database.agent.loader.DBLoadTableFromFileParameters;
import org.knime.database.agent.loader.DBLoadTableFromStreamParameters;
import org.knime.database.agent.loader.DBLoader;
import org.knime.database.agent.loader.DBLoaderMode;
import org.knime.database.model.DBTable;
import org.knime.database.node.component.PreferredHeightPanel;
import org.knime.database.node.io.load.ExecutionParameters;
import org.knime.database.node.io.load.component.DialogComponentLoaderMode;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.port.DBPortObject;
import org.knime.database.session.DBSession;
import org.knime.filehandling.core.connections.FSConnection;
import org.knime.filehandling.core.connections.FSFiles;
import org.knime.filehandling.core.connections.FSPath;
import org.knime.filehandling.core.connections.uriexport.DefaultURIExporter;
import org.knime.filehandling.core.connections.uriexport.URIExporter;
import org.knime.filehandling.core.defaultnodesettings.filechooser.writer.DialogComponentWriterFileChooser;
import org.knime.filehandling.core.defaultnodesettings.filechooser.writer.SettingsModelWriterFileChooser;
import org.knime.filehandling.core.defaultnodesettings.filechooser.writer.WritePathAccessor;
import org.knime.filehandling.core.defaultnodesettings.status.NodeModelStatusConsumer;
import org.knime.filehandling.core.defaultnodesettings.status.StatusMessage.MessageType;

/**
 * Abstract implementation of the loader node that loads data into a single table through a CSV file and optionally uses
 * a file connection of any type.
 *
 * @author Noemi Balassa
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 * @since 4.3
 */
public abstract class ConnectableCsvLoaderNode2
    extends ConnectedLoaderNode2<ConnectableCsvLoaderNodeComponents2, ConnectableCsvLoaderNodeSettings2> {

    private static final String TEMP_FILE_EXTENSION = ".csv";

    private static final String TEMP_FILE_PREFIX = "knime2db";

    private static class StreamWriterThreadFactory implements ThreadFactory {
        private static final ThreadGroup THREAD_GROUP = new ThreadGroup("KNIME Database Stream Writing");

        private final AtomicInteger m_threadNumber = new AtomicInteger(1);

        StreamWriterThreadFactory() {
            // Visibility.
        }

        @Override
        public Thread newThread(final Runnable r) {
            final Thread thread =
                new Thread(THREAD_GROUP, r, "KNIME-Database-Stream-Writer-" + m_threadNumber.getAndIncrement(), 0);
            thread.setDaemon(true);
            thread.setPriority(Thread.NORM_PRIORITY);
            return thread;
        }
    }

    private static final NodeLogger LOGGER = NodeLogger.getLogger(ConnectableCsvLoaderNode2.class);

    private static final ExecutorService STREAM_WRITER_EXECUTOR =
        Executors.newCachedThreadPool(new StreamWriterThreadFactory());

    private static Box createBox(final boolean horizontal) {
        final Box box;
        if (horizontal) {
            box = new Box(BoxLayout.X_AXIS);
            box.add(Box.createVerticalGlue());
        } else {
            box = new Box(BoxLayout.Y_AXIS);
            box.add(Box.createHorizontalGlue());
        }
        return box;
    }

    private static JPanel createPanel() {
        final JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        return panel;
    }

    private final Map<String, DBLoaderMode> m_modeIdToMode;

    private final Set<DBLoaderMode> m_modes;

    /**
     * Constructs a {@link ConnectableCsvLoaderNode2} object.
     *
     * @param modes the ordered set of loader mode options to display.
     * @throws IllegalArgumentException if {@code modes} is empty.
     * @throws NullPointerException if {@code modes}, or any of its elements is {@code null}.
     */
    protected ConnectableCsvLoaderNode2(final Set<DBLoaderMode> modes) {
        if (requireNonNull(modes, "modes").isEmpty()) {
            throw new IllegalArgumentException("modes must not be empty.");
        }
        final Map<String, DBLoaderMode> modeIdToMode = new HashMap<>(modes.size());
        int modeIndex = 0;
        for (final DBLoaderMode mode : modes) {
            if (mode == null) {
                throw new NullPointerException("modes[" + modeIndex + ']');
            }
            modeIdToMode.put(mode.getId(), mode);
            ++modeIndex;
        }
        m_modes = modes;
        m_modeIdToMode = unmodifiableMap(modeIdToMode);
    }

    @Override
    public void buildDialog(final DialogBuilder builder, final List<DialogComponent> dialogComponents,
        final ConnectableCsvLoaderNodeComponents2 customComponents) {
        final JPanel optionsPanel = createPanel();
        final Box optionsBox = createBox(false);
        optionsPanel.add(optionsBox);
        // Table name
        final JPanel tableNamePanel = new PreferredHeightPanel();
        tableNamePanel.setLayout(new BoxLayout(tableNamePanel, BoxLayout.Y_AXIS));
        tableNamePanel.add(customComponents.getTableNameComponent().getComponentPanel());
        final Box tableNameBox = createBox(false);
        tableNameBox.add(tableNamePanel);
        optionsBox.add(tableNameBox);
        // Targer folder
        final JPanel fileChooserPanel = new PreferredHeightPanel(new GridBagLayout());
        final GridBagConstraints constraints = new GridBagConstraints();
        resetGBC(constraints);
        constraints.anchor = GridBagConstraints.WEST;
        constraints.fill = GridBagConstraints.NONE;
        constraints.gridwidth = 1;
        constraints.gridx = 0;
        constraints.gridy = 0;
        constraints.weightx = 0;
        fileChooserPanel.add(new JLabel("Target folder: "), constraints);
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.gridx = 1;
        constraints.weightx = 1;
        final DialogComponentWriterFileChooser targetFolderComponent = customComponents.getTargetFolderComponent();
        fileChooserPanel.add(targetFolderComponent.getComponentPanel(), constraints);
        optionsBox.add(fileChooserPanel);
        // Loader modes
        final JPanel loaderModesPanel = new PreferredHeightPanel(new GridBagLayout());
        resetGBC(constraints);
        constraints.anchor = GridBagConstraints.WEST;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.weightx = 1;
        final DialogComponentLoaderMode loaderModeComponent = customComponents.getLoaderModeComponent();
        loaderModesPanel.add(loaderModeComponent.getComponentPanel(), constraints);
        optionsBox.add(loaderModesPanel);
        builder.addTab(Integer.MAX_VALUE, "Options", optionsPanel, true);
        // Advanced
        final JPanel advancedPanel = createPanel();
        final Box advancedBox = createBox(false);
        advancedPanel.add(advancedBox);
        advancedBox.add(customComponents.getFileFormatComponent().getComponentPanel());
        builder.addTab(Integer.MAX_VALUE, "Advanced", advancedPanel, true);
    }

    @Override
    public DBDataPortObjectSpec configureModel(final PortObjectSpec[] inSpecs,
        final List<SettingsModel> settingsModels, final ConnectableCsvLoaderNodeSettings2 customSettings)
        throws InvalidSettingsException {
        final String modeId = customSettings.getLoaderModeModel().getStringValue();
        final DBLoaderMode mode = getMode(modeId);
        if (mode == null) {
            throw new InvalidSettingsException(
                isBlank(modeId) ? "The loader mode is missing." : "The loader mode is not valid.");
        }
        if (mode.hasConnectedNature() && isBlank(customSettings.getTargetFolderModel().getLocation().getPath())) {
            throw new InvalidSettingsException("The target folder is missing.");
        }
        return null;
    }

    @Override
    public ConnectableCsvLoaderNodeComponents2 createCustomDialogComponents(final DialogDelegate dialogDelegate)
        throws NotConfigurableException {
        return new ConnectableCsvLoaderNodeComponents2(dialogDelegate, getModes());
    }

    @Override
    public ConnectableCsvLoaderNodeSettings2 createCustomModelSettings(final ModelDelegate modelDelegate) {
        return new ConnectableCsvLoaderNodeSettings2(modelDelegate);
    }

    @Override
    public List<DialogComponent> createDialogComponents(
        final ConnectableCsvLoaderNodeComponents2 customComponents) {
        return asList(customComponents.getTargetFolderComponent(), customComponents.getTableNameComponent(),
            customComponents.getLoaderModeComponent(), customComponents.getFileFormatComponent());
    }

    @Override
    public List<SettingsModel> createSettingsModels(final ConnectableCsvLoaderNodeSettings2 customSettings) {
        return asList(customSettings.getTargetFolderModel(), customSettings.getTableNameModel(),
            customSettings.getLoaderModeModel(), customSettings.getFileFormatModel());
    }

    /**
     * Submits a stream writer task in another thread.
     *
     * @param <T> the type of the task's result.
     * @param writer the writer task to execute.
     * @return a {@link Future} object that represents the pending completion of the task.
     */
    protected <T> Future<T> submitStreamWriter(final Callable<T> writer) {
        return STREAM_WRITER_EXECUTOR.submit(writer);
    }

    /**
     * Gets the {@link DBLoaderMode} object known to this implementation that is identified by the given ID.
     *
     * @param modeId the unique identifier of the loader mode.
     * @return a {@link DBLoaderMode} object or {@code null} if not found.
     */
    protected DBLoaderMode getMode(final String modeId) {
        return m_modeIdToMode.get(modeId);
    }

    /**
     * Gets the set of loader mode options to be displayed.
     *
     * @return a set of {@link DBLoaderMode} objects.
     */
    protected Set<DBLoaderMode> getModes() {
        return m_modes;
    }

    @Override
    public DBTable load(final ExecutionParameters<ConnectableCsvLoaderNodeSettings2> parameters)
        throws Exception {
        final ConnectableCsvLoaderNodeSettings2 customSettings = parameters.getCustomSettings();
        final ExecutionContext executionContext = parameters.getExecutionContext();
        final FileWriterSettings fileWriterSettings = customSettings.getFileFormatModel().getFileWriterSettings();
        final String modeId = customSettings.getLoaderModeModel().getStringValue();
        final DBLoaderMode mode = getMode(modeId);
        final DBPortObject sessionPortObject = parameters.getDBPortObject();
        final DBSession session = sessionPortObject.getDBSession();
        final DBTable table = parameters.getCustomSettings().getTableNameModel().toDBTable();
        if (mode.hasNature(DBLoaderMode.Nature.TEMPORARY_FILE)) {
            temporaryFileMode(parameters, mode, session, table);
        } else if (mode.hasNature(DBLoaderMode.Nature.STREAM)) {
            // Create the streams and thread for writing and reading the data
            streamingMode(parameters, executionContext, fileWriterSettings, mode, session, table);
        } else {
            throw new IllegalStateException("Supports only temporary file and streaming mode");
        }
        // Output
        return table;
    }

    private void streamingMode(final ExecutionParameters<ConnectableCsvLoaderNodeSettings2> parameters,
        final ExecutionContext executionContext, final FileWriterSettings fileWriterSettings, final DBLoaderMode mode,
        final DBSession session, final DBTable table)
        throws Exception {
        try (PipedOutputStream outputStream = new PipedOutputStream();
                PipedInputStream inputStream = new PipedInputStream(outputStream)) {
            final Future<Void> streamWriterFuture = submitStreamWriter(() -> {
                writeCsv(parameters.getRowInput(), outputStream, fileWriterSettings, executionContext);
                return null;
            });
            try {
                // Load the data
                session.getAgent(DBLoader.class).load(executionContext,
                    new DBLoadTableFromStreamParameters<>(mode, inputStream, table, fileWriterSettings));
                try {
                    streamWriterFuture.get();
                } catch (final CancellationException cancellationException) {
                    final String message = "The data loader task has been unexpectedly canceled.";
                    LOGGER.error(message, cancellationException);
                    throw new SQLException(message, cancellationException);
                } catch (final ExecutionException executionException) {
                    throwDatabaseExecutionException(executionException);
                }
            } finally {
                if (!streamWriterFuture.isDone()) {
                    streamWriterFuture.cancel(true);
                }
            }
        }
    }

    private static void temporaryFileMode(final ExecutionParameters<ConnectableCsvLoaderNodeSettings2> parameters,
        final DBLoaderMode mode, final DBSession session, final DBTable table) throws Exception {
        final ConnectableCsvLoaderNodeSettings2 customSettings = parameters.getCustomSettings();
        final ExecutionContext executionContext = parameters.getExecutionContext();
        final FileWriterSettings fileWriterSettings = customSettings.getFileFormatModel().getFileWriterSettings();
        // Create and write to the temporary file
        if (mode.hasNature(DBLoaderMode.Nature.REMOTE_FILE)) {
            final SettingsModelWriterFileChooser targetFolderModel = customSettings.getTargetFolderModel();
            final NodeModelStatusConsumer statusConsumer =
                new NodeModelStatusConsumer(EnumSet.of(MessageType.ERROR, MessageType.WARNING));
            statusConsumer.setWarningsIfRequired(customSettings.getModelDelegate()::setWarning);
            try (FSConnection connection = targetFolderModel.getConnection();
                    WritePathAccessor writePathAccessor = targetFolderModel.createWritePathAccessor();) {
                final FSPath targetFile = createTargetFile(targetFolderModel, statusConsumer, writePathAccessor);
                LOGGER.debugWithFormat("Target file URI: \"%s\"", targetFile.toUri());
                try (OutputStream outputStream = createOutputStream(targetFile)) {
                    writeCsv(parameters.getRowInput(), outputStream, fileWriterSettings, executionContext);
                    LOGGER.debug("The content has been copied to the target file.");
                    ////TK_TODO: Use URIExporter AP-14837#
                    final URIExporter uriExporter = connection.getURIExporters().get(DefaultURIExporter.ID);
                    final String targetFileString = URIUtil.toUnencodedString(uriExporter.toUri(targetFile));
                    session.getAgent(DBLoader.class).load(executionContext,
                        new DBLoadTableFromFileParameters<>(mode, targetFileString, table, fileWriterSettings));
                }
            }
        } else {
            final Path temporaryFile = createTempFile(TEMP_FILE_PREFIX, TEMP_FILE_EXTENSION).toPath();
            try (AutoCloseable temporaryFileDeleter = () -> delete(temporaryFile)) {
                writeCsv(parameters.getRowInput(), temporaryFile, fileWriterSettings, executionContext);
                if (mode.hasNature(DBLoaderMode.Nature.STREAM)) {
                    try (InputStream inputStream = newInputStream(temporaryFile)) {
                        // Load the data
                        session.getAgent(DBLoader.class).load(executionContext,
                            new DBLoadTableFromStreamParameters<>(mode, inputStream, table, fileWriterSettings));
                    }
                } else {
                    // Load the data
                    session.getAgent(DBLoader.class).load(executionContext,
                        new DBLoadTableFromFileParameters<>(mode, temporaryFile.toString(), table, fileWriterSettings));
                }
            }
        }
    }

    private static FSPath createTargetFile(final SettingsModelWriterFileChooser targetFolderModel,
        final NodeModelStatusConsumer statusConsumer, final WritePathAccessor writePathAccessor)
        throws InvalidSettingsException, IOException {
        final FSPath outputPath = writePathAccessor.getOutputPath(statusConsumer);
        DBLoadFileWriter.createDirIfRequired(outputPath, targetFolderModel);
        //this file is automatically deleted when file system is closed
        return FSFiles.createTempFile(outputPath, TEMP_FILE_PREFIX, TEMP_FILE_EXTENSION);
    }


    private static OutputStream createOutputStream(final Path outputPath) throws IOException {
        final OutputStream outStream =
                FSFiles.newOutputStream(outputPath, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        return new BufferedOutputStream(outStream);
    }

    @Override
    public void validateInputPortsForDialog(final PortObjectSpec[] specs,
        final List<DialogComponent> dialogComponents, final ConnectableCsvLoaderNodeComponents2 customComponents)
        throws NotConfigurableException {
        // There is no restriction on opening the dialog.
    }

    @Override
    public void validateInputPortsForModel(final PortObjectSpec[] specs, final List<SettingsModel> settingsModels,
        final ConnectableCsvLoaderNodeSettings2 customSettings) throws InvalidSettingsException {
        final DBLoaderMode mode = getMode(customSettings.getLoaderModeModel().getStringValue());
        if (mode != null) {
            final boolean fsConAvailable = specs.length == FILE_SYSTEM_INPUT_LENGTH && specs[2] != null;
            final boolean fileConnectionRequired = mode.hasConnectedNature();
            if (fsConAvailable != fileConnectionRequired) {
                final DBType dbType = asDBPortObject(specs[1]).getDBSession().getDBType();
                final StringBuilder messageBuffer = new StringBuilder(mode.getName()).append(" mode ")
                        .append(fileConnectionRequired ? "requies" : "does not require")
                        .append(" a file connection to load data into the ").append(dbType.getName())
                        .append(" database.");
                if (!fileConnectionRequired) {
                    messageBuffer.append(" Please remove the file connection or change the mode.");
                }
                throw new InvalidSettingsException(messageBuffer.toString());
            }
        }
    }
}
