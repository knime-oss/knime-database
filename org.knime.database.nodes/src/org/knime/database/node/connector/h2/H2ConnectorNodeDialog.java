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
 *   07.05.2018 (viktor): created
 */
package org.knime.database.node.connector.h2;

import static org.knime.database.node.connector.DBConnectorUIHelper.findComboBoxModelItem;
import static org.knime.database.node.connector.DBConnectorUIHelper.getDBDrivers;
import static org.knime.database.node.connector.DBConnectorUIHelper.getDefaultDialect;
import static org.knime.database.node.connector.DBConnectorUIHelper.getNonDefaultDBDialects;
import static org.knime.database.node.connector.DBConnectorUIHelper.selectFirstItem;
import static org.knime.database.node.connector.DBConnectorUIHelper.showMultipleChoiceOrLabel;
import static org.knime.database.node.util.SwingHelper.actionListener;

import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Optional;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.util.FilesHistoryPanel;
import org.knime.database.extension.h2.H2;
import org.knime.database.node.connector.AbstractDBConnectorNodeDialog;
import org.knime.database.node.connector.DBLocationType;
import org.knime.database.node.connector.DriverComboBoxToolTipRenderer;
import org.knime.database.node.connector.domain.DBDialectUI;
import org.knime.database.node.connector.domain.DBDriverUI;
import org.knime.database.node.connector.domain.DBTypeUI;

/**
 * Node Dialog class for H2 Connector node.
 *
 * @author Viktor Buria
 */
class H2ConnectorNodeDialog extends AbstractDBConnectorNodeDialog<H2ConnectorSettings> {

    private static final DBTypeUI DB_TYPE_H2 = new DBTypeUI(H2.DB_TYPE);

    private static final Insets PANEL_INSET = new Insets(0, 0, 4, 0);

    private static final Insets LABEL_INSET = new Insets(0, 5, 0, 5);

    private static final Insets FIELD_INSET = new Insets(0, 0, 5, 0);

    private final JLabel m_singleDialect = new JLabel();

    private final JComboBox<DBDialectUI> m_dialect = new JComboBox<>();

    private final JLabel m_singleDriver = new JLabel();

    private final JComboBox<DBDriverUI> m_driver = new JComboBox<>();

    private final JRadioButton m_dbFileButton = new JRadioButton("File:");

    private final FilesHistoryPanel m_dbFile = new FilesHistoryPanel(H2ConnectorNodeDialog.class.getName() + "_path");

    private final JRadioButton m_inMemoryButton = new JRadioButton("In-memory:");

    private final JTextField m_inMemoryDbName = new JTextField();

    /**
     * Creates a {@link H2ConnectorNodeDialog}.
     */
    H2ConnectorNodeDialog() {
        super(new H2ConnectorSettings());

        m_driver.setRenderer(new DriverComboBoxToolTipRenderer());

        initialize();

        registerConnectionTabListeners();
    }

    @Override
    protected DBTypeUI getDBType() {
        return DB_TYPE_H2;
    }

    @Override
    protected DBDialectUI getDialect() {
        return (DBDialectUI)m_dialect.getSelectedItem();
    }

    @Override
    protected DBDriverUI getDriver() {
        return (DBDriverUI)m_driver.getSelectedItem();
    }

    @Override
    protected JPanel createConnectionSettingsTab() {
        final JPanel panel = new JPanel(new GridBagLayout());
        final GridBagConstraints gbc = new GridBagConstraints();

        gbc.gridy = 0;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = PANEL_INSET;
        panel.add(createConnectionPanel(), gbc);

        gbc.gridy++;
        gbc.anchor = GridBagConstraints.LINE_START;
        //gbc.fill = GridBagConstraints.NONE;
        panel.add(createLocationPanel(), gbc);

        return panel;
    }

    private JPanel createConnectionPanel() {
        final JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder(BorderFactory.createEtchedBorder(), " Connection "));

        final GridBagConstraints gbc = new GridBagConstraints();
        gbc.anchor = GridBagConstraints.LINE_START;
        // line: DB Dialect
        final JLabel dialectLabel = new JLabel("Database Dialect:", SwingConstants.LEFT);
        gbc.gridy = 0;
        gbc.gridx = 0;
        gbc.gridwidth = 1;
        gbc.weightx = 0;
        gbc.insets = LABEL_INSET;
        gbc.fill = GridBagConstraints.NONE;
        panel.add(dialectLabel, gbc);
        gbc.gridwidth = 1;
        gbc.gridx++;
        gbc.insets = FIELD_INSET;
        gbc.ipadx = 10;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.NONE;
        panel.add(m_singleDialect, gbc);
        panel.add(m_dialect, gbc);
        // line: Driver Name
        final JLabel driverLabel = new JLabel("Driver Name:", SwingConstants.LEFT);
        gbc.gridy++;
        gbc.gridx = 0;
        gbc.gridwidth = 1;
        gbc.ipadx = 0;
        gbc.weightx = 0;
        gbc.insets = LABEL_INSET;
        gbc.fill = GridBagConstraints.NONE;
        panel.add(driverLabel, gbc);
        gbc.gridwidth = 1;
        gbc.gridx++;
        gbc.weightx = 1;
        gbc.insets = FIELD_INSET;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        panel.add(m_singleDriver, gbc);
        panel.add(m_driver, gbc);

        return panel;
    }

    private JPanel createLocationPanel() {
        final JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder(" Location "));

        final ButtonGroup bg = new ButtonGroup();
        bg.add(m_inMemoryButton);
        bg.add(m_dbFileButton);

        final GridBagConstraints gbc = new GridBagConstraints();
        gbc.anchor = GridBagConstraints.LINE_START;
        // line: Database File
        gbc.gridy = 0;
        gbc.gridx = 0;
        gbc.gridwidth = 1;
        gbc.ipadx = 0;
        gbc.weightx = 0;
        gbc.insets = LABEL_INSET;
        gbc.fill = GridBagConstraints.NONE;
        panel.add(m_dbFileButton, gbc);
        gbc.gridx = 1;
        gbc.gridwidth = 1;
        gbc.weightx = 1;
        gbc.insets = FIELD_INSET;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        panel.add(m_dbFile, gbc);
        // line: In-memory database name
        gbc.gridy++;
        gbc.gridx = 0;
        gbc.gridwidth = 1;
        gbc.ipadx = 0;
        gbc.weightx = 0;
        gbc.insets = LABEL_INSET;
        gbc.fill = GridBagConstraints.NONE;
        panel.add(m_inMemoryButton, gbc);
        gbc.gridx = 1;
        gbc.gridwidth = 1;
        gbc.weightx = 1;
        gbc.insets = FIELD_INSET;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        m_inMemoryDbName.setPreferredSize(new Dimension(200, m_inMemoryDbName.getPreferredSize().height));
        m_inMemoryDbName.setEditable(true);
        panel.add(m_inMemoryDbName, gbc);

        return panel;
    }

    //********************** Action Listeners **********************

    private void registerConnectionTabListeners() {

        m_dialect.addActionListener(actionListener(this::updateDialectAttributesBinding));

        m_driver.addActionListener(event -> {
            final DBDriverUI driverUI = (DBDriverUI)m_driver.getSelectedItem();
            m_driver.setToolTipText(driverUI.getToolTip());
            updateDriverAttributesBinding();
        });

        m_dbFileButton.addActionListener(event -> switchDatabaseLocation(DBLocationType.file));

        m_inMemoryButton.addActionListener(event -> switchDatabaseLocation(DBLocationType.in_memory));
    }

    private void refreshDialects(final DBTypeUI dbTypeUI) {
        final DBDialectUI[] dialects = getNonDefaultDBDialects(dbTypeUI);
        m_dialect.setModel(new DefaultComboBoxModel<>(dialects));
        m_dialect.setSelectedItem(getDefaultDialect(dbTypeUI));

        showMultipleChoiceOrLabel(m_dialect, m_singleDialect);
    }

    private void refreshDrivers(final DBTypeUI dbTypeUI) {
        final DBDriverUI[] drivers = getDBDrivers(dbTypeUI);
        m_driver.setModel(new DefaultComboBoxModel<>(drivers));
        selectFirstItem(m_driver);

        showMultipleChoiceOrLabel(m_driver, m_singleDriver);
    }

    private void switchDatabaseLocation(final DBLocationType location) {
        boolean useFile = (location == DBLocationType.file);

        m_dbFileButton.setSelected(useFile);
        m_dbFile.setEnabled(useFile);

        m_inMemoryButton.setSelected(!useFile);
        m_inMemoryDbName.setEnabled(!useFile);
    }

    //********************** Save / Load Settings **********************

    @Override
    protected void saveSettingsTo(final NodeSettingsWO settings) throws InvalidSettingsException {

        getSettings().setLocation(m_dbFileButton.isSelected() ? DBLocationType.file : DBLocationType.in_memory);

        getSettings().setPath(m_dbFile.getSelectedFile());
        m_dbFile.addToHistory();

        getSettings().setInMemoryDatabaseName(m_inMemoryDbName.getText());

        super.saveSettingsTo(settings);
    }

    @Override
    protected void loadSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {

        refreshDialects(getDBType());
        refreshDrivers(getDBType());

        super.loadSettingsFrom(settings, specs);

        // SQL Dialects
        final String dialectName = getSettings().getDialect();
        final Optional<DBDialectUI> dialect =
            findComboBoxModelItem(m_dialect.getModel(), item -> item.getName().equals(dialectName));
        if (dialect.isPresent()) {
            m_dialect.setSelectedItem(dialect.get());
        } else {
            selectFirstItem(m_dialect);
        }

        // Drivers
        final String driverName = getSettings().getDriver();
        final Optional<DBDriverUI> driver =
            findComboBoxModelItem(m_driver.getModel(), item -> item.getName().equals(driverName));
        if (driver.isPresent()) {
            m_driver.setSelectedItem(driver.get());
        } else {
            selectFirstItem(m_driver);
        }

        // DB Location switcher
        switchDatabaseLocation(getSettings().getLocation());

        // DB File
        m_dbFile.setSelectedFile(getSettings().getPath());

        // In-memory DB name
        m_inMemoryDbName.setText(getSettings().getInMemoryDatabaseName());
    }

}
