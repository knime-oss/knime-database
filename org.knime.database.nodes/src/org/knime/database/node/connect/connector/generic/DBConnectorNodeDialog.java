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

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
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
import org.knime.database.node.connect.connector.generic.model.AdvancedParametersTableModel;
import org.knime.database.node.connect.connector.generic.model.JdbcParametersTableModel;
import org.knime.database.node.connect.connector.generic.model.ParametersTableModel;

/**
 *
 * @author Viktor Buria, KNIME
 */
public class DBConnectorNodeDialog extends NodeDialogPane {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBConnectorNodeDialog.class);

    private static final String DIALOG_TAB_CONNECTION_SETTINGS = "Connection Settings";

    private static final String DIALOG_TAB_JDBC_PARAMETERS = "JDBC Parameters";

    private static final String DIALOG_TAB_ADVANCED = "Advanced";

    private static final Insets NEUTRAL_INSET = new Insets(0, 0, 0, 0);

    private static final Insets LEFT_INSET = new Insets(0, 23, 0, 5);

    private final JComboBox<DBTypeUI> m_dbTypeComboBox = new JComboBox<>();

    //private final JComboBox<String> m_dbVersionField = new JComboBox<>();

    private final JComboBox<DBDriverUI> m_driverComboBox = new JComboBox<>();

    private final JTextField m_dbUrlField = new JTextField(20);

    private final SettingsModelAuthentication m_modelAuthentication =
        new SettingsModelAuthentication(DBConnectorNodeModel.CONFIG_AUTHENTICATION, AuthenticationType.USER_PWD);

    private DialogComponentAuthentication m_componentAuthentication = new DialogComponentAuthentication(
        m_modelAuthentication, "Authentication", AuthenticationType.USER_PWD, AuthenticationType.CREDENTIALS);

    private final ParametersTableModel m_jdbcParametersModel = new JdbcParametersTableModel();

    private final JTable m_jdbcParametersTable = new JTable(m_jdbcParametersModel);

    private final JButton m_addButton = new JButton("Add");

    private final JButton m_removeButton = new JButton("Remove");

    private final ParametersTableModel m_advancedParametersModel = new AdvancedParametersTableModel();

    private final JTable m_advancedParametersTable = new JTable(m_advancedParametersModel);

    private final DBSessionSettings m_sessionSettings = new DBSessionSettings();

    /**
     * Constructor
     */
    public DBConnectorNodeDialog() {
        addTab(DIALOG_TAB_CONNECTION_SETTINGS, createConnectionSettingsTab());
        addTab(DIALOG_TAB_JDBC_PARAMETERS, createJDBCParametersTab());
        addTab(DIALOG_TAB_ADVANCED, createAdvancedTab());

        registerActionListeners();
    }

    //********************** Connection Settings Tab **********************

    private JPanel createConnectionSettingsTab() {
        final JPanel panel = new JPanel(new GridBagLayout());
        final GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.anchor = GridBagConstraints.NORTHWEST;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 0;
        gbc.gridx = 0;
        gbc.gridy = 0;
        panel.add(createConnectionPanel(), gbc);
        gbc.gridy++;
        panel.add(createAuthenticationPanel(), gbc);
        return panel;
    }

    private JPanel createAuthenticationPanel() {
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

    private JPanel createConnectionPanel() {
        final JPanel connectionBox = createConnectionBox();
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

    private JPanel createConnectionBox() {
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

    //********************** JDBC Parameters Tab **********************

    private JPanel createJDBCParametersTab() {
        final JPanel panel = new JPanel(new BorderLayout());
        panel.add(getJdbcParametersPanel(), BorderLayout.CENTER);

        final JPanel buttonsPanel = new JPanel(new FlowLayout());
        buttonsPanel.add(m_addButton);
        buttonsPanel.add(m_removeButton);
        panel.add(buttonsPanel, BorderLayout.SOUTH);

        return panel;
    }

    /**
     * @return
     */
    private Component getJdbcParametersPanel() {
        final JPanel panel = new JPanel(new GridBagLayout());
        final GridBagConstraints gbc = new GridBagConstraints();
        gbc.anchor = GridBagConstraints.LINE_START;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 1;
        gbc.weighty = 1;
        gbc.insets = NEUTRAL_INSET;

        m_jdbcParametersTable.setPreferredScrollableViewportSize(new Dimension(300, 200));
        m_jdbcParametersTable.setFillsViewportHeight(true);

        final JScrollPane scrollPane = new JScrollPane(m_jdbcParametersTable);
        panel.add(scrollPane);
        return panel;
    }

    //********************** Advanced Tab **********************

    private JPanel createAdvancedTab() {
        final JPanel panel = new JPanel(new GridBagLayout());
        final GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.anchor = GridBagConstraints.NORTHWEST;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 0;
        gbc.gridx = 0;
        gbc.gridy = 0;
        panel.add(getAdvancedParametersPanel(), gbc);
        return panel;
    }

    private JPanel getAdvancedParametersPanel() {
        final JPanel panel = new JPanel(new GridBagLayout());
        final GridBagConstraints gbc = new GridBagConstraints();
        gbc.anchor = GridBagConstraints.LINE_START;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 1;
        gbc.weighty = 1;
        gbc.insets = NEUTRAL_INSET;

        m_advancedParametersTable.setPreferredScrollableViewportSize(new Dimension(300, 200));
        m_advancedParametersTable.setFillsViewportHeight(true);

        final JScrollPane scrollPane = new JScrollPane(m_advancedParametersTable);
        panel.add(scrollPane);
        return panel;
    }

    //********************** Action Listeners **********************

    private void registerActionListeners() {
        registerConnectionTabListeners();
        registerJdbcTabListeners();
    }

    private void registerConnectionTabListeners() {
        m_dbTypeComboBox.addActionListener(event -> {
            final DBTypeUI dbTypeUI = (DBTypeUI)m_dbTypeComboBox.getSelectedItem();
            refreshDriverComboBox(dbTypeUI);
            m_driverComboBox.setSelectedIndex(0);
        });

        m_driverComboBox.addActionListener(event -> {
            final DBDriverUI driverUI = (DBDriverUI)m_driverComboBox.getSelectedItem();
            m_dbUrlField.setText(driverUI.getUrlTemplate());
            refreshJdbcParametersTable(driverUI);
            refreshAdvancedParametersTable(driverUI);
        });
    }

    private void registerJdbcTabListeners() {
        m_addButton.addActionListener(actionEvent -> {
            m_jdbcParametersModel.appendEmptyRow();
            final int lastRowIndex = m_jdbcParametersTable.getModel().getRowCount() - 1;
            m_jdbcParametersTable.requestFocus();
            m_jdbcParametersTable.changeSelection(lastRowIndex, 0, false, false);
            m_jdbcParametersTable.editCellAt(lastRowIndex, 0);
        });

        m_removeButton.addActionListener(actionEvent -> {
            final int[] selectedRows = m_jdbcParametersTable.getSelectedRows();
            if (m_jdbcParametersTable.isEditing()) {
                m_jdbcParametersTable.removeEditor();
            }
            m_jdbcParametersModel.removeRows(selectedRows);
        });
    }

    private void refreshDBTypeComboBox() {
        m_dbTypeComboBox.setModel(new DefaultComboBoxModel<>(DBConnectorUIHelper.getDBTypes()));
    }

    private void refreshDriverComboBox(final DBTypeUI dbTypeUI) {
        m_driverComboBox.setModel(new DefaultComboBoxModel<>(DBConnectorUIHelper.getDBDriversBy(dbTypeUI)));
    }

    private void refreshJdbcParametersTable(final DBDriverUI driverUI) {
        m_jdbcParametersModel.loadData(driverUI.getJdbcParameters());
    }

    private void refreshAdvancedParametersTable(final DBDriverUI driverUI) {
        m_advancedParametersModel.loadData(driverUI.getAdvancedParameters());
    }

    //********************** Save / Load Settings **********************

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

        m_sessionSettings
            .setJdbcProperties(validateParameters(m_jdbcParametersModel.readData(), DIALOG_TAB_JDBC_PARAMETERS));
        m_sessionSettings
            .setAdvancedProperties(validateParameters(m_advancedParametersModel.readData(), DIALOG_TAB_ADVANCED));

        m_sessionSettings.saveSettingsTo(settings);
        m_componentAuthentication.saveSettingsTo(settings);
    }

    private Map<String, String> validateParameters(final Map<String, String> readData, final String componentName)
        throws InvalidSettingsException {
        for (Map.Entry<String, String> entry : readData.entrySet()) {
            if (StringUtils.isBlank(entry.getKey())) {
                throw new InvalidSettingsException(String.format("%s must not contains blank key(s)", componentName));
            }
            if (StringUtils.isEmpty(entry.getValue())) {
                throw new InvalidSettingsException(String.format("%s must not contains empty value(s)", componentName));
            }
        }
        return readData;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void loadSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {
        try {
            m_sessionSettings.loadSettingsFrom(settings);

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

            final Map<String, String> jdbcParameters = m_sessionSettings.getJdbcProperties();
            if (!jdbcParameters.isEmpty()) {
                m_jdbcParametersModel.loadData(jdbcParameters);
            }

            final Map<String, String> advancedParameters = m_sessionSettings.getAdvancedProperties();
            if (!advancedParameters.isEmpty()) {
                m_advancedParametersModel.loadData(advancedParameters);
            }

        } catch (InvalidSettingsException e) {
        }

        //m_componentAuthentication.loadSettingsFrom(settings, specs, getCredentialsProvider());
        m_componentAuthentication.loadSettingsFrom(settings, specs);
    }

}
