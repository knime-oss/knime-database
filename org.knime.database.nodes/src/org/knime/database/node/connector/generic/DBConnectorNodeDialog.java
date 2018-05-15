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
 *   Dec 31, 2017 (viktor): created
 */
package org.knime.database.node.connector.generic;

import static org.knime.database.node.connector.DBConnectorUIHelper.findComboBoxModelItem;
import static org.knime.database.node.connector.DBConnectorUIHelper.getDBDialects;
import static org.knime.database.node.connector.DBConnectorUIHelper.getDBDrivers;
import static org.knime.database.node.connector.DBConnectorUIHelper.getDBTypes;
import static org.knime.database.node.connector.DBConnectorUIHelper.getDefaultDialect;
import static org.knime.database.node.connector.DBConnectorUIHelper.selectFirstItem;
import static org.knime.database.node.util.SwingHelper.actionListener;

import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;
import java.util.ListIterator;
import java.util.Optional;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.defaultnodesettings.DialogComponentAuthentication;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication.AuthenticationType;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.util.StringHistory;
import org.knime.database.DBType;
import org.knime.database.node.connector.AbstractDBConnectorNodeDialog;
import org.knime.database.node.connector.DBSessionSettings;
import org.knime.database.node.connector.DriverComboBoxToolTipRenderer;
import org.knime.database.node.connector.domain.DBDialectUI;
import org.knime.database.node.connector.domain.DBDriverUI;
import org.knime.database.node.connector.domain.DBTypeUI;

/**
 * A dialog for the {@code DBConnector} node.
 *
 * @author Viktor Buria
 */
class DBConnectorNodeDialog extends AbstractDBConnectorNodeDialog<DBSessionSettings> {

    private static final Insets PANEL_INSET = new Insets(0, 0, 4, 0);

    private static final Insets LABEL_INSET = new Insets(0, 5, 0, 5);

    private static final Insets FIELD_INSET = new Insets(0, 0, 5, 0);

    /** Keeps the history of all database URLs. */
    private static final StringHistory DATABASE_URLS = StringHistory.getInstance("db_connector_urls");

    private final SettingsModelAuthentication m_modelAuthentication =
        new SettingsModelAuthentication(DBConnectorNodeModel.CONFIG_AUTHENTICATION, AuthenticationType.NONE);

    private final DialogComponentAuthentication m_componentAuthentication =
        new DialogComponentAuthentication(m_modelAuthentication, "Authentication", AuthenticationType.NONE,
            AuthenticationType.USER, AuthenticationType.USER_PWD, AuthenticationType.CREDENTIALS);

    private final JComboBox<DBTypeUI> m_dbType = new JComboBox<>();

    private final JComboBox<DBDialectUI> m_dialect = new JComboBox<>();

    private final JComboBox<DBDriverUI> m_driver = new JComboBox<>();

    private final JComboBox<String> m_dbUrl = new JComboBox<>();

    /**
     * Creates a {@link DBConnectorNodeDialog} object.
     */
    DBConnectorNodeDialog() {
        super(new DBSessionSettings());

        m_driver.setRenderer(new DriverComboBoxToolTipRenderer());

        initialize();

        registerConnectionTabListeners();
    }

    @Override
    protected DBTypeUI getDBType() {
        return (DBTypeUI)m_dbType.getSelectedItem();
    }

    @Override
    protected DBDialectUI getDialect() {
        return (DBDialectUI)m_dialect.getSelectedItem();
    }

    @Override
    protected DBDriverUI getDriver() {
        return (DBDriverUI)m_driver.getSelectedItem();
    }

    //********************** Connection Settings Tab **********************

    @Override
    protected JPanel createConnectionSettingsTab() {
        final JPanel panel = new JPanel(new GridBagLayout());
        final GridBagConstraints gbc = new GridBagConstraints();
        // first line
        gbc.gridy = 0;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = PANEL_INSET;
        panel.add(createConnectionPanel(), gbc);
        // second line
        gbc.gridy++;
        gbc.anchor = GridBagConstraints.LINE_START;
        gbc.fill = GridBagConstraints.NONE;
        panel.add(m_componentAuthentication.getComponentPanel(), gbc);

        return panel;
    }

    private JPanel createConnectionPanel() {
        final JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder(BorderFactory.createEtchedBorder(), " Connection "));

        final GridBagConstraints gbc = new GridBagConstraints();
        gbc.anchor = GridBagConstraints.LINE_START;
        // line: DB Type
        final JLabel dbTypeLabel = new JLabel("Database Type:", SwingConstants.LEFT);
        gbc.gridy = 0;
        gbc.gridx = 0;
        gbc.gridwidth = 1;
        gbc.weightx = 0;
        gbc.insets = LABEL_INSET;
        panel.add(dbTypeLabel, gbc);
        gbc.gridx++;
        gbc.gridwidth = 1;
        gbc.insets = FIELD_INSET;
        gbc.ipadx = 10;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.NONE;
        panel.add(m_dbType, gbc);
        // line: DB Dialect
        final JLabel dbDialectLabel = new JLabel("Database Dialect:", SwingConstants.LEFT);
        gbc.gridy++;
        gbc.gridx = 0;
        gbc.gridwidth = 1;
        gbc.weightx = 0;
        gbc.insets = LABEL_INSET;
        panel.add(dbDialectLabel, gbc);
        gbc.gridwidth = 1;
        gbc.gridx++;
        gbc.insets = FIELD_INSET;
        gbc.ipadx = 10;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.NONE;
        panel.add(m_dialect, gbc);
        // line: Driver Name
        final JLabel driverNameLabel = new JLabel("Driver Name:", SwingConstants.LEFT);
        gbc.gridy++;
        gbc.gridx = 0;
        gbc.gridwidth = 1;
        gbc.ipadx = 0;
        gbc.weightx = 0;
        gbc.insets = LABEL_INSET;
        panel.add(driverNameLabel, gbc);
        gbc.gridwidth = 1;
        gbc.gridx++;
        gbc.weightx = 1;
        gbc.insets = FIELD_INSET;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        panel.add(m_driver, gbc);
        // line: Database URL
        final JLabel dbUrlLabel = new JLabel("Database URL:", SwingConstants.LEFT);
        gbc.gridy++;
        gbc.gridx = 0;
        gbc.gridwidth = 1;
        gbc.ipadx = 0;
        gbc.weightx = 0;
        gbc.insets = LABEL_INSET;
        panel.add(dbUrlLabel, gbc);
        gbc.gridwidth = 1;
        gbc.gridx = 1;
        gbc.weightx = 1;
        gbc.insets = FIELD_INSET;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        m_dbUrl.setPreferredSize(new Dimension(200, m_dbUrl.getPreferredSize().height));
        m_dbUrl.setEditable(true);
        panel.add(m_dbUrl, gbc);

        return panel;
    }

    //********************** Action Listeners **********************

    private void registerConnectionTabListeners() {

        m_dbType.addActionListener(event -> {
            final DBTypeUI dbTypeUI = getDBType();
            refreshDialects(dbTypeUI);
            refreshDrivers(dbTypeUI);
            updateAgentAttributesBinding();
        });

        m_dialect.addActionListener(actionListener(this::updateDialectAttributesBinding));

        m_driver.addActionListener(event -> {
            final DBDriverUI driverUI = (DBDriverUI)m_driver.getSelectedItem();
            m_driver.setToolTipText(driverUI.getToolTip());
            refreshDBUrls(driverUI);
            updateDriverAttributesBinding();
        });
    }

    private void refreshDBTypes() {
        m_dbType.setModel(new DefaultComboBoxModel<>(getDBTypes()));
    }

    private void refreshDialects(final DBTypeUI dbTypeUI) {
        m_dialect.setModel(new DefaultComboBoxModel<>(getDBDialects(dbTypeUI)));
        m_dialect.setSelectedItem(getDefaultDialect(dbTypeUI));
    }

    private void refreshDrivers(final DBTypeUI dbTypeUI) {
        m_driver.setModel(new DefaultComboBoxModel<>(getDBDrivers(dbTypeUI)));
        selectFirstItem(m_driver);
    }

    private void refreshDBUrls(final DBDriverUI driverUI) {
        final List<String> urlTemplates = driverUI.getUrlTemplates();
        // Add URL templates in a reverse order to the URL history
        for (ListIterator<String> iterator = urlTemplates.listIterator(urlTemplates.size()); iterator.hasPrevious();) {
            DATABASE_URLS.add(iterator.previous());
        }
        m_dbUrl.setModel(new DefaultComboBoxModel<>(DATABASE_URLS.getHistory()));
        selectFirstItem(m_dbUrl);
    }

    //********************** Save / Load Settings **********************

    @Override
    protected void saveSettingsTo(final NodeSettingsWO settings) throws InvalidSettingsException {
        final String url = (String)m_dbUrl.getEditor().getItem();
        getSettings().setDBUrl(url);
        DATABASE_URLS.add(url);

        m_componentAuthentication.saveSettingsTo(settings);

        super.saveSettingsTo(settings);
    }

    @Override
    protected void loadSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {

        refreshDBTypes();

        super.loadSettingsFrom(settings, specs);

        // DB Types
        final String dbTypeId = getSettings().getDBType();
        final Optional<DBTypeUI> dbType =
            findComboBoxModelItem(m_dbType.getModel(), item -> item.getId().equals(dbTypeId));
        if (dbType.isPresent()) {
            m_dbType.setSelectedItem(dbType.get());
        } else {
            m_dbType.setSelectedItem(new DBTypeUI(DBType.DEFAULT));
        }

        // SQL Dialects
        final String dialectName = getSettings().getDialect();
        final Optional<DBDialectUI> dialect =
            findComboBoxModelItem(m_dialect.getModel(), item -> item.getName().equals(dialectName));
        if (dialect.isPresent()) {
            m_dialect.setSelectedItem(dialect.get());
        } else {
            final DBTypeUI currentDbType = getDBType();
            final DBDialectUI defaultDialect = getDefaultDialect(currentDbType);
            m_dialect.setSelectedItem(defaultDialect);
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

        // DB URLs
        final String url = getSettings().getDBUrl();
        if (StringUtils.isNotBlank(url)) {
            DATABASE_URLS.add(url);
            m_dbUrl.setModel(new DefaultComboBoxModel<>(DATABASE_URLS.getHistory()));
            m_dbUrl.setSelectedItem(url);
        }

        m_componentAuthentication.loadSettingsFrom(settings, specs, getCredentialsProvider());
    }

}
