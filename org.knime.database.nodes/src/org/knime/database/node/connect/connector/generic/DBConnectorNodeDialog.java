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
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.defaultnodesettings.DialogComponentAuthentication;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication.AuthenticationType;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.node.connect.connector.generic.domain.DBDriverUI;
import org.knime.database.node.connect.connector.generic.domain.DBTypeUI;
import org.knime.database.node.connect.connector.generic.model.AdvancedParametersTableModel;
import org.knime.database.node.connect.connector.generic.model.JdbcParametersTableModel;
import org.knime.database.node.connect.connector.generic.model.ParametersTableModel;

/**
 * DBConnector node's dialog class
 *
 * @author Viktor Buria, KNIME
 */
public class DBConnectorNodeDialog extends NodeDialogPane {

    private static final String TAB_CONNECTION_SETTINGS = "Connection Settings";

    private static final String TAB_JDBC_PARAMETERS = "JDBC Parameters";

    private static final String TAB_ADVANCED = "Advanced";

    private static final Insets PANEL_INSET = new Insets(0, 0, 4, 0);

    private static final Insets LABEL_INSET = new Insets(0, 5, 0, 5);

    private static final Insets FIELD_INSET = new Insets(0, 0, 5, 0);

    private final JComboBox<DBTypeUI> m_dbTypeComboBox = new JComboBox<>();

    private final JComboBox<DBDriverUI> m_driverComboBox = new JComboBox<>();

    private final JTextField m_dbUrlField = new JTextField(20);

    private final SettingsModelAuthentication m_modelAuthentication =
        new SettingsModelAuthentication(DBConnectorNodeModel.CONFIG_AUTHENTICATION, AuthenticationType.NONE);

    private DialogComponentAuthentication m_componentAuthentication =
        new DialogComponentAuthentication(m_modelAuthentication, "Authentication", AuthenticationType.NONE,
            AuthenticationType.USER, AuthenticationType.USER_PWD, AuthenticationType.CREDENTIALS);

    private final ParametersTableModel m_jdbcParametersModel = new JdbcParametersTableModel();

    private final JTable m_jdbcParametersTable = new JTable(m_jdbcParametersModel);

    private final JButton m_addButton = new JButton("Add");

    private final JButton m_removeButton = new JButton("Remove");

    private final ParametersTableModel m_advancedParametersModel = new AdvancedParametersTableModel();

    private final JTable m_advancedParametersTable = new JTable(m_advancedParametersModel);

    private final DBSessionSettings m_sessionSettings = new DBSessionSettings();

    /**
     * Default Constructor
     */
    public DBConnectorNodeDialog() {
        m_driverComboBox.setRenderer(new DriverComboBoxToolTipRenderer());

        addTab(TAB_CONNECTION_SETTINGS, createConnectionSettingsTab());
        addTab(TAB_JDBC_PARAMETERS, createJDBCParametersTab());
        addTab(TAB_ADVANCED, createAdvancedTab());

        registerActionListeners();
    }

    //********************** Connection Settings Tab **********************

    private JPanel createConnectionSettingsTab() {
        final JPanel panel = new JPanel(new GridBagLayout());
        final GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = PANEL_INSET;
        panel.add(createConnectionPanel(), gbc);

        gbc.gridy++;
        gbc.anchor = GridBagConstraints.LINE_START;
        gbc.fill = GridBagConstraints.NONE;
        panel.add(m_componentAuthentication.getComponentPanel(), gbc);

        return panel;
    }

    private JPanel createConnectionPanel() {
        final JPanel panel = new JPanel(new GridBagLayout());
        final GridBagConstraints gbc = new GridBagConstraints();
        gbc.anchor = GridBagConstraints.LINE_START;
        // line #1
        final JLabel dbTypeLabel = new JLabel("Database Type:", SwingConstants.LEFT);
        gbc.gridwidth = 1;
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 0;
        gbc.insets = LABEL_INSET;
        panel.add(dbTypeLabel, gbc);
        gbc.gridwidth = 1;
        gbc.gridx++;
        gbc.insets = FIELD_INSET;
        gbc.ipadx = 10;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.NONE;
        panel.add(m_dbTypeComboBox, gbc);
        // line #2
        final JLabel driverNameLabel = new JLabel("Driver Name:", SwingConstants.LEFT);
        gbc.gridwidth = 1;
        gbc.ipadx = 0;
        gbc.gridx = 0;
        gbc.gridy++;
        gbc.weightx = 0;
        gbc.insets = LABEL_INSET;
        panel.add(driverNameLabel, gbc);
        gbc.gridwidth = 1;
        gbc.gridx++;
        gbc.weightx = 1;
        gbc.insets = FIELD_INSET;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        panel.add(m_driverComboBox, gbc);
        // line #3
        final JLabel dbUrlLabel = new JLabel("Database URL:", SwingConstants.LEFT);
        gbc.gridwidth = 1;
        gbc.ipadx = 0;
        gbc.gridx = 0;
        gbc.gridy++;
        gbc.weightx = 0;
        gbc.insets = LABEL_INSET;
        panel.add(dbUrlLabel, gbc);
        gbc.gridwidth = 1;
        gbc.gridx = 1;
        gbc.weightx = 1;
        gbc.insets = FIELD_INSET;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        panel.add(m_dbUrlField, gbc);

        panel.setBorder(BorderFactory.createTitledBorder(BorderFactory.createEtchedBorder(), " " + "Connection" + " "));

        return panel;
    }

    //********************** JDBC Parameters Tab **********************

    private JPanel createJDBCParametersTab() {
        final JPanel panel = new JPanel(new BorderLayout());

        m_jdbcParametersTable.setPreferredScrollableViewportSize(new Dimension(300, 200));
        m_jdbcParametersTable.setFillsViewportHeight(true);
        final JScrollPane scrollPane = new JScrollPane(m_jdbcParametersTable);
        panel.add(scrollPane, BorderLayout.CENTER);

        final JPanel buttonsPanel = new JPanel(new FlowLayout());
        buttonsPanel.add(m_addButton);
        buttonsPanel.add(m_removeButton);
        panel.add(buttonsPanel, BorderLayout.SOUTH);

        return panel;
    }

    //********************** Advanced Tab **********************

    private JPanel createAdvancedTab() {
        final JPanel panel = new JPanel(new BorderLayout());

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
            m_driverComboBox.setToolTipText(driverUI.getToolTip());
            m_dbUrlField.setText(driverUI.getUrlTemplate());
            refreshJdbcParametersTable(driverUI);
            refreshAdvancedParametersTable(driverUI);
        });
    }

    private void registerJdbcTabListeners() {
        m_addButton.addActionListener(actionEvent -> {
            m_jdbcParametersModel.appendEmptyRow();
            final int lastRowIndex = m_jdbcParametersModel.getLastRowIndex();
            selectRow(lastRowIndex);
            m_jdbcParametersTable.editCellAt(lastRowIndex, 0);
        });

        m_removeButton.addActionListener(actionEvent -> {
            final int[] selectedRows = m_jdbcParametersTable.getSelectedRows();
            if (m_jdbcParametersTable.isEditing()) {
                m_jdbcParametersTable.removeEditor();
            }
            m_jdbcParametersModel.removeRows(selectedRows);

            // Select next existing row at the end of removing selected rows action
            int rowIndex = selectedRows[selectedRows.length - 1] - selectedRows.length + 1;
            selectRow(Math.min(rowIndex, m_jdbcParametersModel.getLastRowIndex()));
        });
    }

    private void selectRow(final int rowIndex) {
        if (rowIndex > -1) {
            m_jdbcParametersTable.requestFocus();
            m_jdbcParametersTable.changeSelection(rowIndex, 0, false, false);
        }
    }

    private void refreshDBTypeComboBox() {
        m_dbTypeComboBox.setModel(new DefaultComboBoxModel<>(DBConnectorUIHelper.getDBTypes()));
    }

    private void refreshDriverComboBox(final DBTypeUI dbTypeUI) {
        m_driverComboBox.setModel(new DefaultComboBoxModel<>(DBConnectorUIHelper.getDBDriversBy(dbTypeUI)));
    }

    private void refreshJdbcParametersTable(final DBDriverUI driverUI) {
        m_jdbcParametersModel.setData(driverUI.getJdbcParameters());
    }

    private void refreshAdvancedParametersTable(final DBDriverUI driverUI) {
        m_advancedParametersModel.setData(driverUI.getAdvancedParameters());
    }

    //********************** Save / Load Settings **********************

    /**
     * {@inheritDoc}
     */
    @Override
    protected void saveSettingsTo(final NodeSettingsWO settings) throws InvalidSettingsException {
        final DBTypeUI dbTypeUI = (DBTypeUI)m_dbTypeComboBox.getSelectedItem();
        m_sessionSettings.setDBTypeName(dbTypeUI != null ? dbTypeUI.getName() : null);
        final DBDriverUI driverUI = (DBDriverUI)m_driverComboBox.getSelectedItem();
        m_sessionSettings.setDriverName(driverUI != null ? driverUI.getName() : null);
        m_sessionSettings.setDBUrl(m_dbUrlField.getText());

        stopTableCellEditing(m_jdbcParametersTable);
        m_sessionSettings.setJdbcProperties(validateTableValues(m_jdbcParametersModel.getData(), TAB_JDBC_PARAMETERS));
        stopTableCellEditing(m_advancedParametersTable);
        m_sessionSettings
            .setAdvancedProperties(validateTableValues(m_advancedParametersModel.getData(), TAB_ADVANCED));

        m_sessionSettings.saveSettingsTo(settings);
        m_componentAuthentication.saveSettingsTo(settings);
    }

    private void stopTableCellEditing(final JTable table) {
        if (table.isEditing()) {
            table.getCellEditor().stopCellEditing();
        }
    }

    private Map<String, String> validateTableValues(final Map<String, String> readData, final String tableName)
        throws InvalidSettingsException {
        for (Map.Entry<String, String> entry : readData.entrySet()) {
            if (StringUtils.isBlank(entry.getKey())) {
                throw new InvalidSettingsException(String.format("%s must not contains blank key(s)", tableName));
            }
            if (StringUtils.isEmpty(entry.getValue())) {
                throw new InvalidSettingsException(String.format("%s must not contains empty value(s)", tableName));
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
                m_jdbcParametersModel.setData(jdbcParameters);
            }

            final Map<String, String> advancedParameters = m_sessionSettings.getAdvancedProperties();
            if (!advancedParameters.isEmpty()) {
                m_advancedParametersModel.setData(advancedParameters);
            }

        } catch (InvalidSettingsException e) {
        }
        m_componentAuthentication.loadSettingsFrom(settings, specs, getCredentialsProvider());
    }

    private static class DriverComboBoxToolTipRenderer extends DefaultListCellRenderer {
        private static final long serialVersionUID = 5699487709314040491L;

        @Override
        public Component getListCellRendererComponent(final JList<?> list, final Object value, final int index,
            final boolean isSelected, final boolean cellHasFocus) {
            final Component comp = super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            if (value != null && index > -1 && isSelected) {
                final DBDriverUI driver = (DBDriverUI)value;
                list.setToolTipText(driver.getToolTip());
            }
            return comp;
        }
    }

}
