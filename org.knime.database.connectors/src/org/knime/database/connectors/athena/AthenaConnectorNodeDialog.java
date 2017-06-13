/*
 * ------------------------------------------------------------------------
 *  Copyright by KNIME GmbH, Konstanz, Germany
 *  Website: http://www.knime.org; Email: contact@knime.org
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
 *  KNIME and ECLIPSE being a combined program, KNIME GMBH herewith grants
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
 *   Jun 6, 2017 (oole): created
 */
package org.knime.database.connectors.athena;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.JLabel;
import javax.swing.JPanel;

import org.knime.base.node.io.database.connection.util.DBAuthenticationPanel;
import org.knime.base.node.io.database.connection.util.DBConnectionPanel;
import org.knime.base.node.io.database.connection.util.DBMiscPanel;
import org.knime.base.node.io.database.connection.util.DBTimezonePanel;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.database.DatabaseConnectionSettings;
import org.knime.core.node.util.StringHistoryPanel;

/**
 * The dialog for the Amazon Athena Connector node.
 *
 * @author Ole Ostergaard, KNIME.com
 */
class AthenaConnectorNodeDialog extends NodeDialogPane {

    private class AthenaConnectionPanel extends DBConnectionPanel<AthenaConnectorSettings> {
        private static final long serialVersionUID = -9046969360927954522L;


        AthenaConnectionPanel(final AthenaConnectorSettings settings) {
            super(settings, AthenaConnectorNodeDialog.class.getName());

            remove(this.getComponentCount()-1);
            remove(this.getComponentCount()-1);
            m_c.gridx = 0;
            m_c.gridy++;
            add(new JLabel("S3 Staging dir "), m_c);
            m_c.gridy++;
            m_c.fill = GridBagConstraints.HORIZONTAL;
            m_c.weightx = 1;
            add(m_stagingDir, m_c);
            m_c.gridy++;
            add(new JLabel("Parameter "), m_c);

            m_c.gridy++;
            m_c.fill = GridBagConstraints.HORIZONTAL;
            m_c.weightx = 1;
            add(m_parameter, m_c);
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public void loadSettings(final PortObjectSpec[] specs) throws NotConfigurableException {
            super.loadSettings(specs);
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public void saveSettings() throws InvalidSettingsException {
            super.saveSettings();
        }

        /**
         * {@inheritDoc}
         */
        @Override
        protected String getJDBCURL(final String host, final int port, final String dbName) {
            return AthenaConnectorNodeModel.createJdbcUrl(m_settings);
        }
    }

    private final AthenaConnectorSettings m_settings = new AthenaConnectorSettings();

    private final StringHistoryPanel m_stagingDir = new StringHistoryPanel(getClass().getName() + "_stagingDir    ");

    private final StringHistoryPanel m_parameter = new StringHistoryPanel(getClass().getName() + "_parameter    ");


    private final AthenaConnectionPanel m_connectionPanel =
        new AthenaConnectionPanel(m_settings);

    private final DBAuthenticationPanel<DatabaseConnectionSettings> m_authPanel =
        new DBAuthenticationPanel<DatabaseConnectionSettings>(m_settings);

    private final DBTimezonePanel<DatabaseConnectionSettings> m_tzPanel =
        new DBTimezonePanel<DatabaseConnectionSettings>(m_settings);

    private final DBMiscPanel<DatabaseConnectionSettings> m_miscPanel = new DBMiscPanel<DatabaseConnectionSettings>(
        m_settings, false);

    AthenaConnectorNodeDialog() {
        JPanel p = new JPanel(new GridBagLayout());

        GridBagConstraints c = new GridBagConstraints();
        c.gridy = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 0, 4, 0);

        p.add(m_connectionPanel, c);
        c.gridy++;
        p.add(m_authPanel, c);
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
        m_authPanel.loadSettings(specs, getCredentialsProvider());
        m_tzPanel.loadSettings(specs);
        m_miscPanel.loadSettings(specs);

        m_stagingDir.setSelectedString(m_settings.getStagingDir());
        m_stagingDir.commitSelectedToHistory();
        m_stagingDir.updateHistory();

        m_parameter.setSelectedString(m_settings.getParameter());
        m_parameter.commitSelectedToHistory();
        m_parameter.updateHistory();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void saveSettingsTo(final NodeSettingsWO settings) throws InvalidSettingsException {
        m_connectionPanel.saveSettings();
        m_settings.setJDBCUrl(AthenaConnectorNodeModel.createJdbcUrl(m_settings));
        m_authPanel.saveSettings();
        m_tzPanel.saveSettings();
        m_miscPanel.saveSettings(getCredentialsProvider());

        m_settings.setStagingDir(m_stagingDir.getSelectedString());
        m_settings.saveConnection(settings);

        m_settings.setParameter(m_parameter.getSelectedString());
        m_settings.saveConnection(settings);
    }
}
