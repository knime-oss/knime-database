/*
 * ------------------------------------------------------------------------
 *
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
 *   31 окт. 2017 г. (viktor): created
 */
package org.knime.database.node.connect.connector.generic;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.defaultnodesettings.DialogComponentAuthentication;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication.AuthenticationType;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.node.connect.connector.generic.domain.DBDriverUI;
import org.knime.database.node.connect.connector.generic.domain.DBSessionSettings;
import org.knime.database.node.connect.connector.generic.domain.DBTypeUI;

/**
 *
 * @author Viktor Buria, KNIME
 */
public class DBConnectorNodeDialog extends NodeDialogPane {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBConnectorNodeDialog.class);

    private static final Insets NEUTRAL_INSET = new Insets(0, 0, 0, 0);

    private static final Insets LEFT_INSET = new Insets(0, 23, 0, 5);

    private final JComboBox<DBTypeUI> m_dbTypeComboBox = new JComboBox<>();

    //private final JComboBox<String> m_dbVersionField = new JComboBox<>();

    private final JComboBox<DBDriverUI> m_driverComboBox = new JComboBox<>();

    private final JTextField m_dbUrlField = new JTextField(20);

    private final SettingsModelAuthentication m_modelAuthentication =
        new SettingsModelAuthentication("authentication", AuthenticationType.USER_PWD);

    private DialogComponentAuthentication m_componentAuthentication = new DialogComponentAuthentication(
        m_modelAuthentication, "Authentication", AuthenticationType.USER_PWD, AuthenticationType.CREDENTIALS);

    private final DBSessionSettings m_sessionSettings = new DBSessionSettings();

    /**
     * Constructor
     */
    public DBConnectorNodeDialog() {
        addTab("Connection Settings", createConnectionSettingsTab());
        addTab("JDBC Parameters", createJDBCParametersTab());
        addTab("Advanced", createAdvancedTab());

        registerActionListeners();
    }

    private JPanel createConnectionSettingsTab() {
        final JPanel panel = new JPanel(new GridBagLayout());
        final GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.anchor = GridBagConstraints.NORTHWEST;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 0;
        gbc.gridx = 0;
        gbc.gridy = 0;
        panel.add(getConnectionPanel(), gbc);
        gbc.gridy++;
        panel.add(getAuthenticationPanel(), gbc);
        return panel;
    }

    private JPanel getAuthenticationPanel() {
        final JPanel auth = new JPanel(new GridBagLayout());
        final GridBagConstraints gbc = new GridBagConstraints();
        gbc.anchor = GridBagConstraints.NORTHWEST;
        //gbc.weighty = 0;
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.fill = GridBagConstraints.BOTH;
        auth.add(m_componentAuthentication.getComponentPanel());
        return auth;
    }

    private JPanel getConnectionPanel() {
        final JPanel connectionBox = getConnectionBox();
        final JPanel panel = new JPanel(new GridBagLayout());
        final GridBagConstraints gbc = new GridBagConstraints();
        //gbc.insets = new Insets(5, 5, 5, 5);
        gbc.anchor = GridBagConstraints.LINE_START;
        final JLabel dbTypeLabel = new JLabel("DB Type:", SwingConstants.LEFT);
        //final JLabel dbVersionLabel = new JLabel("DB Version:", SwingConstants.LEFT);
        final JLabel driverNameLabel = new JLabel("Driver Name:", SwingConstants.LEFT);
        final JLabel dbUrlLabel = new JLabel("DB URL:", SwingConstants.LEFT);
        // line #1
        gbc.gridwidth = 1;
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 0;
        gbc.insets = LEFT_INSET;
        panel.add(dbTypeLabel, gbc);
        gbc.gridwidth = 1;
        gbc.gridx++;
        gbc.insets = NEUTRAL_INSET;
        gbc.ipadx = 10;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.NONE;
        panel.add(m_dbTypeComboBox, gbc);
        //        gbc.gridwidth = 1;
        //        gbc.gridx++;
        //        gbc.weightx = 0;
        //        gbc.insets = LEFT_INSET;
        //        panel.add(dbVersionLabel, gbc);
        //        gbc.gridwidth = GridBagConstraints.REMAINDER;
        //        gbc.gridx++;
        //        gbc.insets = NEUTRAL_INSET;
        //        gbc.ipadx = 10;
        //        gbc.weightx = 1;
        //        panel.add(m_dbVersionField, gbc);
        // line #2
        gbc.gridwidth = 1;
        gbc.ipadx = 0;
        gbc.gridx = 0;
        gbc.gridy++;
        gbc.weightx = 0;
        gbc.insets = LEFT_INSET;
        panel.add(driverNameLabel, gbc);
        gbc.gridwidth = 1;
        gbc.gridx++;
        gbc.weightx = 1;
        gbc.insets = NEUTRAL_INSET;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        panel.add(m_driverComboBox, gbc);
        // line #3
        gbc.gridwidth = 1;
        gbc.ipadx = 0;
        gbc.gridx = 0;
        gbc.gridy++;
        gbc.weightx = 0;
        gbc.insets = LEFT_INSET;
        panel.add(dbUrlLabel, gbc);
        gbc.gridwidth = 1;
        gbc.gridx = 1;
        gbc.weightx = 1;
        gbc.insets = NEUTRAL_INSET;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        panel.add(m_dbUrlField, gbc);

        connectionBox.add(panel);
        return connectionBox;
    }

    private JPanel getConnectionBox() {
        final JPanel connectionBox = new JPanel(new GridBagLayout());
        final GridBagConstraints gbc = new GridBagConstraints();
        gbc.anchor = GridBagConstraints.LINE_START;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 1;
        gbc.weighty = 1;
        gbc.insets = NEUTRAL_INSET;
        connectionBox
            .setBorder(BorderFactory.createTitledBorder(BorderFactory.createEtchedBorder(), " " + "Connection" + " "));
        return connectionBox;
    }

    private JPanel createJDBCParametersTab() {
        final JPanel panel = new JPanel(new GridBagLayout());
        final GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.anchor = GridBagConstraints.NORTHWEST;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 0;
        gbc.gridx = 0;
        gbc.gridy = 0;
        return panel;
    }

    private JPanel createAdvancedTab() {
        final JPanel panel = new JPanel(new GridBagLayout());
        final GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.anchor = GridBagConstraints.NORTHWEST;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 0;
        gbc.gridx = 0;
        gbc.gridy = 0;
        return panel;
    }

    private void registerActionListeners() {
        m_dbTypeComboBox.addActionListener(event -> {
            final DBTypeUI dbTypeUI = (DBTypeUI)m_dbTypeComboBox.getSelectedItem();
            refreshDriverComboBox(dbTypeUI);
            m_driverComboBox.setSelectedIndex(0);
        });

        m_driverComboBox.addActionListener(event -> {
            final DBDriverUI driverUI = (DBDriverUI)m_driverComboBox.getSelectedItem();
            m_dbUrlField.setText(driverUI.getUrlTemplate());
        });
    }

    private void refreshDBTypeComboBox() {
        m_dbTypeComboBox.setModel(new DefaultComboBoxModel<>(DBConnectorUIHelper.getDBTypes()));
    }

    private void refreshDriverComboBox(final DBTypeUI dbTypeUI) {
        m_driverComboBox.setModel(new DefaultComboBoxModel<>(DBConnectorUIHelper.getDBDriversBy(dbTypeUI)));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void saveSettingsTo(final NodeSettingsWO settings) throws InvalidSettingsException {
        final DBTypeUI dbTypeUI = (DBTypeUI)m_dbTypeComboBox.getSelectedItem();
        m_sessionSettings.setDbTypeName(dbTypeUI != null ? dbTypeUI.getName() : null);
        final DBDriverUI driverUI = (DBDriverUI)m_driverComboBox.getSelectedItem();
        m_sessionSettings.setDriverName(driverUI != null ? driverUI.getName() : null);
        m_sessionSettings.setDBUrl(m_dbUrlField.getText());

        m_sessionSettings.saveTo(settings);
        m_componentAuthentication.saveSettingsTo(settings);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void loadSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {
        try {
            m_sessionSettings.loadFrom(settings);

            refreshDBTypeComboBox();

            final String dbTypeName = m_sessionSettings.getDBTypeName();
            if (StringUtils.isNotBlank(dbTypeName)) {
                final DBTypeUI dbType = DBConnectorUIHelper.getDBTypeBy(dbTypeName);
                m_dbTypeComboBox.setSelectedItem(dbType);
            } else {
                m_dbTypeComboBox.setSelectedIndex(0);
            }

            final String driverName = m_sessionSettings.getDriverName();
            if (StringUtils.isNotBlank(driverName)) {
                DBConnectorUIHelper.getDBTypeBy(dbTypeName);
                m_driverComboBox.setSelectedItem(driverName);
            }

            final String dbUrl = m_sessionSettings.getDBUrl();
            if (StringUtils.isNotBlank(dbUrl)) {
                m_dbUrlField.setText(dbUrl);
            }

        } catch (InvalidSettingsException e) {
        }

        //m_componentAuthentication.loadSettingsFrom(settings, specs, getCredentialsProvider());
        m_componentAuthentication.loadSettingsFrom(settings, specs);
    }

}
