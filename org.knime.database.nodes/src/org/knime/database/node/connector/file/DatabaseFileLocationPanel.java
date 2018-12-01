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
 *   May 11, 2018 (viktor): created
 */
package org.knime.database.node.connector.file;

import static org.knime.database.node.connector.ConnectorMessages.DATABASE_PATH_IS_NOT_DEFINED;
import static org.knime.database.node.connector.ConnectorMessages.IN_MEMORY_DATABSE_NAME_IS_NOT_DEFINED;
import static org.knime.database.node.connector.DBConnectorUIHelper.INSETS_FIELD;
import static org.knime.database.node.connector.DBConnectorUIHelper.INSETS_LABEL;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JPanel;
import javax.swing.JRadioButton;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.node.FlowVariableModel;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.util.FilesHistoryPanel;
import org.knime.core.node.util.FilesHistoryPanel.LocationValidation;
import org.knime.core.node.util.StringHistoryPanel;
import org.knime.database.node.connector.DBLocationType;
import org.knime.database.node.connector.server.ServerDBConnectorSettings;
import org.knime.database.node.util.HistoryPanelHelper;

/**
 * A panel for selecting a database file path or an in-memory database. The panel has a {@link GridBagLayout} and uses
 * the protected {@link #getGridBagConstraints()} {@link GridBagConstraints} for laying the panel out. You should re-use
 * the constraints when extending this panel.
 *
 * @param <S> a subclass of {@link ServerDBConnectorSettings}
 * @author Viktor Buria
 */
public class DatabaseFileLocationPanel<S extends FileDBConnectorSettings> extends JPanel {

    private static final long serialVersionUID = 5107567313142629692L;

    private static final String TITLE = " Location ";

    private final JRadioButton m_dbFileButton = new JRadioButton("Path:");

    private FilesHistoryPanel m_dbFile;

    private final JRadioButton m_inMemoryButton = new JRadioButton("In-memory:");

    private final StringHistoryPanel m_inMemoryDatabase;

    private final String m_historyPrefix;

    private final boolean m_enableInMemory;

    private final String[] m_suffixes;

    /**
     * GridBag constraints object used for laying the panel out.
     */
    private final GridBagConstraints m_gbc = new GridBagConstraints();

    /**
     * Creates a database file {@linkplain DatabaseFileLocationPanel location panel}. This constructor enables in memory
     * database selection.
     *
     * @param historyPrefix the prefix for the history record IDs
     */
    public DatabaseFileLocationPanel(final String historyPrefix) {
        this(historyPrefix, true);
    }

    /**
     * Creates a database file {@linkplain DatabaseFileLocationPanel location panel}. This constructor enables in memory
     * database selection.
     *
     * @param historyPrefix the prefix for the history record IDs
     * @param suffixes the set of suffixes for the file chooser
     */
    public DatabaseFileLocationPanel(final String historyPrefix, final String... suffixes) {
        this(historyPrefix, true, suffixes);
    }

    /**
     * Creates a database file {@linkplain DatabaseFileLocationPanel location panel}.
     *
     * @param historyPrefix the prefix for the history record IDs
     * @param enableInMemory enable or disable the in memory database functionalities
     */
    public DatabaseFileLocationPanel(final String historyPrefix, final boolean enableInMemory) {
        this(historyPrefix, enableInMemory, new String[0]);
    }

    /**
     * Creates a database file {@linkplain DatabaseFileLocationPanel location panel}.
     *
     * @param historyPrefix the prefix for the history record IDs
     * @param enableInMemory enable or disable the in memory database functionalities
     * @param suffixes the set of suffixes for the file chooser
     */
    public DatabaseFileLocationPanel(final String historyPrefix, final boolean enableInMemory,
        final String... suffixes) {

        super(new GridBagLayout());
        m_enableInMemory = enableInMemory;
        m_historyPrefix = historyPrefix;
        m_inMemoryDatabase = enableInMemory ? new StringHistoryPanel(historyPrefix + "_inMemoryDatabase") : null;
        m_suffixes = suffixes;
    }

    /**
     * Creates panel components and initializes new panel.
     *
     * @param pathModel the corresponding flow variable model for the database path field.
     */
    public void initialize(final FlowVariableModel pathModel) {
        m_dbFile = new FilesHistoryPanel(pathModel, m_historyPrefix + "_path", LocationValidation.None, m_suffixes);

        setupPanel(TITLE);
        if (m_enableInMemory) {
            registerConnectionTabListeners();
        }
    }

    /**
     * Gets current {@link GridBagLayout} constraints. You should re-use the constraints when extending this panel.
     *
     * @return the panel's {@link GridBagLayout}.
     */
    public GridBagConstraints getGridBagConstraints() {
        return m_gbc;
    }

    private void setupPanel(final String title) {
        setBorder(BorderFactory.createTitledBorder(title));

        if (m_enableInMemory) {
            final ButtonGroup bg = new ButtonGroup();
            bg.add(m_inMemoryButton);
            bg.add(m_dbFileButton);
            m_gbc.anchor = GridBagConstraints.LINE_START;
            // line: Database File
            m_gbc.gridy = 0;
            m_gbc.gridx = 0;
            m_gbc.gridwidth = 1;
            m_gbc.ipadx = 0;
            m_gbc.weightx = 0;
            m_gbc.insets = INSETS_LABEL;
            m_gbc.fill = GridBagConstraints.NONE;
            add(m_dbFileButton, m_gbc);
            m_gbc.gridx = 1;
            m_gbc.gridwidth = 1;
            m_gbc.weightx = 1;
            m_gbc.insets = INSETS_FIELD;
            m_gbc.fill = GridBagConstraints.HORIZONTAL;
            add(m_dbFile, m_gbc);
            // line: In-memory database name
            m_gbc.gridy++;
            m_gbc.gridx = 0;
            m_gbc.gridwidth = 1;
            m_gbc.ipadx = 0;
            m_gbc.weightx = 0;
            m_gbc.insets = INSETS_LABEL;
            m_gbc.fill = GridBagConstraints.NONE;
            add(m_inMemoryButton, m_gbc);
            m_gbc.gridx = 1;
            m_gbc.gridwidth = 1;
            m_gbc.weightx = 1;
            m_gbc.insets =
                new Insets(INSETS_FIELD.top, INSETS_FIELD.left + 5, INSETS_FIELD.bottom, INSETS_FIELD.right + 5);
            m_gbc.fill = GridBagConstraints.HORIZONTAL;
            m_inMemoryDatabase.setPreferredSize(m_dbFile.getPreferredSize());
            add(m_inMemoryDatabase, m_gbc);
        } else {
            m_gbc.gridx = 0;
            m_gbc.gridwidth = 0;
            m_gbc.weightx = 1;
            m_gbc.insets = INSETS_FIELD;
            m_gbc.fill = GridBagConstraints.HORIZONTAL;
            add(m_dbFile, m_gbc);
        }
    }

    //********************** Action Listeners **********************

    private void registerConnectionTabListeners() {
        m_dbFileButton.addActionListener(event -> switchDatabaseLocation(DBLocationType.FILE));

        m_inMemoryButton.addActionListener(event -> switchDatabaseLocation(DBLocationType.IN_MEMORY));
    }

    private void switchDatabaseLocation(final DBLocationType location) {
        final boolean useFile = location == DBLocationType.FILE;

        m_dbFileButton.setSelected(useFile);
        m_dbFile.setEnabled(useFile);
        if (m_enableInMemory) {
            m_inMemoryButton.setSelected(!useFile);
            m_inMemoryDatabase.setEnabled(!useFile);
        }
    }

    //********************** Save / Load Settings **********************

    /**
     * Saves the component values into the settings object.
     *
     * @param settings the file-based database connector {@linkplain FileDBConnectorSettings settings}
     * @throws InvalidSettingsException if settings are invalid
     */
    public void saveSettingsTo(final S settings) throws InvalidSettingsException {

        final String path = StringUtils.trim(m_dbFile.getSelectedFile());

        final String inMemoryDatabase =
            m_enableInMemory ? StringUtils.trim(m_inMemoryDatabase.getSelectedString()) : null;

        final DBLocationType location;
        if (!m_enableInMemory || m_dbFileButton.isSelected()) {

            if (StringUtils.isEmpty(path)) {
                throw new InvalidSettingsException(DATABASE_PATH_IS_NOT_DEFINED);
            }
            location = DBLocationType.FILE;
        } else if (m_enableInMemory && m_inMemoryButton.isSelected()) {

            if (StringUtils.isEmpty(inMemoryDatabase)) {
                throw new InvalidSettingsException(IN_MEMORY_DATABSE_NAME_IS_NOT_DEFINED);
            }
            location = DBLocationType.IN_MEMORY;
        } else {
            location = DBLocationType.FILE;
        }

        settings.setLocation(location);

        settings.setPath(path);
        if (m_enableInMemory) {
            settings.setInMemoryDatabase(inMemoryDatabase);
        }
    }

    /**
     * Loads the settings into the dialog components.
     *
     * @param settings the file-based database connector {@linkplain FileDBConnectorSettings settings}
     * @param specs the incoming port specifications.
     * @throws NotConfigurableException if the dialog should not open because necessary information is missing
     */
    public void loadSettingsFrom(final S settings, final PortObjectSpec[] specs) throws NotConfigurableException {

        switchDatabaseLocation(settings.getLocation());

        HistoryPanelHelper.setFilePathToFilesHistoryPanel(m_dbFile, settings.getPath());
        if (m_enableInMemory) {
            HistoryPanelHelper.setValueToStringHistoryPanel(m_inMemoryDatabase, settings.getInMemoryDatabase());
        }
    }
}
