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
package org.knime.database.node.connector.server;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.util.StringHistoryPanel;

/**
 * A panel for selecting a hostname, port, and a database. The panel has a {@link GridBagLayout} and uses the protected
 * {@link #getGridBagConstraints()} field for laying the panel out. You should re-use the constraints when extending
 * this panel.
 *
 * @param <S> a subclass of {@link ServerDBConnectorSettings}
 * @author Viktor Buria
 */
public class DatabaseServerLocationPanel<S extends ServerDBConnectorSettings> extends JPanel {
    private static final long serialVersionUID = 5107567313142629692L;

    private static final String MESSAGE_ENTER_DATABSE_HOST = "Please enter a valid database host.";

    private static final String MESSAGE_ENTER_DATABSE_PORT = "Please enter a valid database port.";

    private static final String MESSAGE_ENTER_DATABSE_NAME = "Please enter a valid database name.";

    /**
     * An editable drop-down list for entering the hostname.
     */
    private final StringHistoryPanel m_hostname = new StringHistoryPanel(this.getClass().getName() + "_hostname");

    /**
     * A spinner for the database port. The default value will be taken from the settings.
     */
    private final JSpinner m_port = new JSpinner(new SpinnerNumberModel(1, 1, 65535, 1));

    /**
     * An editable drop-down list for entering the database name.
     */
    private final StringHistoryPanel m_databaseName =
        new StringHistoryPanel(this.getClass().getName() + "_databaseName");

    /**
     * GridBag constraints object used for layouting the panel.
     */
    private final GridBagConstraints m_gbc = new GridBagConstraints();

    /**
     * Creates a server-based database {@linkplain DatabaseServerLocationPanel location panel} with the default title.
     */
    public DatabaseServerLocationPanel() {
        this(" Location ");
    }

    /**
     * Creates a server-based database {@linkplain DatabaseServerLocationPanel location panel}.
     *
     * @param title the title of the database server {@linkplain DatabaseServerLocationPanel location panel}
     */
    public DatabaseServerLocationPanel(final String title) {
        super(new GridBagLayout());

        setupPanel(title);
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

        m_gbc.gridx = 0;
        m_gbc.gridy = 0;
        m_gbc.insets = new Insets(2, 2, 2, 2);
        m_gbc.anchor = GridBagConstraints.WEST;

        add(new JLabel("Hostname   "), m_gbc);
        m_gbc.gridx = 1;
        add(new JLabel("Port   "), m_gbc);

        m_gbc.gridx = 0;
        m_gbc.gridy++;
        m_gbc.fill = GridBagConstraints.HORIZONTAL;
        m_gbc.weightx = 1;
        add(m_hostname, m_gbc);

        m_gbc.weightx = 0;
        m_gbc.fill = GridBagConstraints.NONE;
        m_gbc.gridx = 1;
        add(m_port, m_gbc);

        m_gbc.gridx = 0;
        m_gbc.gridy++;
        add(new JLabel("Database name   "), m_gbc);

        m_gbc.gridy++;
        m_gbc.fill = GridBagConstraints.HORIZONTAL;
        m_gbc.weightx = 1;
        add(m_databaseName, m_gbc);
    }

    //********************** Save / Load Settings **********************

    /**
     * Saves the component values into the settings object.
     *
     * @param settings the server-based database connector {@linkplain ServerDBConnectorSettings settings}
     * @throws InvalidSettingsException if settings are invalid
     */
    public void saveSettingsTo(final S settings) throws InvalidSettingsException {
        // host
        final String host = m_hostname.getSelectedString();
        if (StringUtils.isBlank(host)) {
            throw new InvalidSettingsException(MESSAGE_ENTER_DATABSE_HOST);
        }
        settings.setHost(host);
        m_hostname.commitSelectedToHistory();

        // port
        final int port = (Integer)m_port.getValue();
        if (port < 0 || port > 0xFFFF) {
            throw new InvalidSettingsException(MESSAGE_ENTER_DATABSE_PORT);
        }
        settings.setPort(port);

        // database name
        final String database = m_databaseName.getSelectedString();
        if (StringUtils.isBlank(database)) {
            throw new InvalidSettingsException(MESSAGE_ENTER_DATABSE_NAME);
        }
        settings.setDatabaseName(database);
        m_databaseName.commitSelectedToHistory();
    }

    /**
     * Loads the settings into the dialog components.
     *
     * @param settings the server-based database connector {@linkplain ServerDBConnectorSettings settings}
     * @param specs the incoming port specifications
     * @throws NotConfigurableException if the dialog should not open because necessary information is missing
     */
    public void loadSettingsFrom(final S settings, final PortObjectSpec[] specs) throws NotConfigurableException {
        m_hostname.setSelectedString(settings.getHost());
        m_hostname.commitSelectedToHistory();
        m_hostname.updateHistory();

        final int port = settings.getPort();
        m_port.setValue(port);
        m_databaseName.setSelectedString(settings.getDatabaseName());
        m_databaseName.commitSelectedToHistory();
        m_databaseName.updateHistory();
    }
}
