/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by
 * KNIME.com, Zurich, Switzerland
 *
 * You may not modify, publish, transmit, transfer or sell, reproduce,
 * create derivative works from, distribute, perform, display, or in
 * any way exploit any of the content, in whole or in part, except as
 * otherwise expressly permitted in writing by the copyright owner or
 * as specified in the license file distributed with this product.
 *
 * If you have any questions please contact the copyright holder:
 * website: www.knime.com
 * email: contact@knime.com
 * ---------------------------------------------------------------------
 *
 * History
 *   Created on 06.05.2014 by thor
 */
package org.knime.database.connectors.sqlite;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.BorderFactory;
import javax.swing.JPanel;

import org.knime.base.node.io.database.connection.util.DBMiscPanel;
import org.knime.base.node.io.database.connection.util.DBTimezonePanel;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.database.DatabaseConnectionSettings;
import org.knime.core.node.util.FilesHistoryPanel;

/**
 * Dialog for the SQLite Connector node.
 *
 * @author Thorsten Meinl, KNIME.com, Zurich, Switzerland
 * @author Patrick Winter, KNIME.com, Zurich, Switzerland
 */
class SQLiteConnectorNodeDialog extends NodeDialogPane {
    private static class SQLiteConnectionPanel extends JPanel {
        
        private static final long serialVersionUID = 4586223786721589814L;

        final SQLiteConnectorSettings m_settings;
        
        final FilesHistoryPanel m_file = new FilesHistoryPanel(SQLiteConnectorNodeDialog.class.getName() + "_path");

        SQLiteConnectionPanel(final SQLiteConnectorSettings settings) {
            m_settings = settings;
            setLayout(new GridBagLayout());
            GridBagConstraints c = new GridBagConstraints();
            c.gridy = 0;
            c.weightx = 1;
            c.fill = GridBagConstraints.HORIZONTAL;
            c.insets = new Insets(0, 0, 4, 0);
            add(m_file, c);
            setBorder(BorderFactory.createTitledBorder("Path"));
        }

        public void loadSettings(final PortObjectSpec[] specs) throws NotConfigurableException {
            m_file.setSelectedFile(m_settings.getPath());
        }

        public void saveSettings() throws InvalidSettingsException {
            m_settings.setPath(m_file.getSelectedFile());
        }
    }

    private final SQLiteConnectorSettings m_settings = new SQLiteConnectorSettings();

    private final SQLiteConnectionPanel m_connectionPanel = new SQLiteConnectionPanel(m_settings);

    private final DBTimezonePanel<DatabaseConnectionSettings> m_tzPanel =
        new DBTimezonePanel<DatabaseConnectionSettings>(m_settings);

    private final DBMiscPanel<DatabaseConnectionSettings> m_miscPanel = new DBMiscPanel<DatabaseConnectionSettings>(
        m_settings, true);

    SQLiteConnectorNodeDialog() {
        JPanel p = new JPanel(new GridBagLayout());

        GridBagConstraints c = new GridBagConstraints();
        c.gridy = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 0, 4, 0);

        p.add(m_connectionPanel, c);
        c.gridy++;
        p.add(m_tzPanel, c);
        c.gridy++;
        c.insets = new Insets(0, 0, 0, 0);
        p.add(m_miscPanel, c);

        addTab("Connection settings", p);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void loadSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {
        try {
            m_settings.loadValidatedConnection(settings, getCredentialsProvider());
        } catch (InvalidSettingsException ex) {
            // too bad, use default values
        }

        m_connectionPanel.loadSettings(specs);
        m_tzPanel.loadSettings(specs);
        m_miscPanel.loadSettings(specs);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void saveSettingsTo(final NodeSettingsWO settings) throws InvalidSettingsException {
        m_connectionPanel.saveSettings();
        m_settings.setJDBCUrl(SQLiteConnectorNodeModel.createJdbcUrl(m_settings));
        m_tzPanel.saveSettings();
        m_miscPanel.saveSettings(getCredentialsProvider());

        m_settings.saveConnection(settings);
    }
}
