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

import static org.knime.database.node.util.SwingHelper.actionListener;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import javax.swing.BorderFactory;
import javax.swing.ComboBoxModel;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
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
import org.knime.core.node.util.StringHistory;
import org.knime.database.DBType;
import org.knime.database.agent.DBAgentFactory;
import org.knime.database.agent.DBAgentRegistry;
import org.knime.database.attribute.Attribute;
import org.knime.database.connection.impl.DBConnectionManager;
import org.knime.database.dialect.DBSQLDialectFactory;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.node.component.attribute.AttributeCollectionBinding;
import org.knime.database.node.component.attribute.AttributeTablePanel;
import org.knime.database.node.component.attribute.DisplayedAttributeRepository;
import org.knime.database.node.connector.generic.domain.DBDialectUI;
import org.knime.database.node.connector.generic.domain.DBDriverUI;
import org.knime.database.node.connector.generic.domain.DBTypeUI;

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

    private static final String ID_JDBC_PROPERTIES_ATTRIBUTE = DBConnectionManager.ATTRIBUTE_JDBC_PROPERTIES.getId();

    private static final Predicate<Attribute<?>> PREDICATE_JDBC_PROPERTIES_ATTRIBUTE =
        attribute -> attribute != null && ID_JDBC_PROPERTIES_ATTRIBUTE.equals(attribute.getId());

    private static final Predicate<Attribute<?>> PREDICATE_NOT_JDBC_PROPERTIES_ATTRIBUTE =
        PREDICATE_JDBC_PROPERTIES_ATTRIBUTE.negate();

    /** Keeps the history of all database URLs. */
    private static final StringHistory DATABASE_URLS = StringHistory.getInstance("db_connector_urls");

    private final JComboBox<DBTypeUI> m_dbType = new JComboBox<>();

    private final JComboBox<DBDialectUI> m_dialect = new JComboBox<>();

    private final JComboBox<DBDriverUI> m_driver = new JComboBox<>();

    private final JComboBox<String> m_dbUrl = new JComboBox<>();

    private final SettingsModelAuthentication m_modelAuthentication =
        new SettingsModelAuthentication(DBConnectorNodeModel.CONFIG_AUTHENTICATION, AuthenticationType.NONE);

    private DialogComponentAuthentication m_componentAuthentication =
        new DialogComponentAuthentication(m_modelAuthentication, "Authentication", AuthenticationType.NONE,
            AuthenticationType.USER, AuthenticationType.USER_PWD, AuthenticationType.CREDENTIALS);

    private final AttributeTablePanel m_jdbcParametersPanel;

    private final AttributeTablePanel m_advancedPanel;

    private final DBSessionSettings m_sessionSettings = new DBSessionSettings();

    private final DisplayedAttributeRepository m_attributeRepository = new DisplayedAttributeRepository();

    private final AttributeCollectionBinding<Map<Class<?>, DBAgentFactory>> m_agentAttributesBinding;

    private final AttributeCollectionBinding<DBSQLDialectFactory> m_dialectAttributesBinding;

    private final AttributeCollectionBinding<DBDriverWrapper> m_driverAttributesBinding;

    /**
     * Default Constructor
     */
    public DBConnectorNodeDialog() {
        m_driver.setRenderer(new DriverComboBoxToolTipRenderer());

        addTab(TAB_CONNECTION_SETTINGS, createConnectionSettingsTab());
        m_agentAttributesBinding = m_attributeRepository.bind(this::getAgentFactories,
            factories -> factories == null ? null
                : factories.entrySet().stream().map(entry -> entry.getValue().getAttributes(entry.getKey()))
                    .collect(Collectors.toCollection(() -> new ArrayList<>(factories.size()))));
        m_dialectAttributesBinding = m_attributeRepository.bind(this::getSelectedDialect,
            factory -> factory == null ? null : Collections.singleton(factory.getAttributes()));
        m_driverAttributesBinding = m_attributeRepository.bind(this::getSelectedDriver,
            driver -> driver == null ? null : Collections.singleton(driver.getAttributes()));
        m_jdbcParametersPanel = createJdbcParametersPanel();
        addTab(TAB_JDBC_PARAMETERS, m_jdbcParametersPanel);
        m_advancedPanel = createAdvancedPanel();
        addTab(TAB_ADVANCED, m_advancedPanel);
        registerConnectionTabListeners();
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

        panel.setBorder(BorderFactory.createTitledBorder(BorderFactory.createEtchedBorder(), " Connection "));

        return panel;
    }

    //********************** JDBC Parameters Tab **********************

    private AttributeTablePanel createJdbcParametersPanel() {
        return new AttributeTablePanel(PREDICATE_JDBC_PROPERTIES_ATTRIBUTE, m_driverAttributesBinding);
    }

    //********************** Advanced Tab **********************

    private AttributeTablePanel createAdvancedPanel() {
        return new AttributeTablePanel(PREDICATE_NOT_JDBC_PROPERTIES_ATTRIBUTE, m_agentAttributesBinding,
            m_dialectAttributesBinding, m_driverAttributesBinding);
    }

    private Map<Class<?>, DBAgentFactory> getAgentFactories() {
        final DBTypeUI dbTypeUI = (DBTypeUI)m_dbType.getSelectedItem();
        return dbTypeUI == null ? null : DBAgentRegistry.getInstance().getFactories(dbTypeUI.getDbType());
    }

    private DBDriverWrapper getSelectedDriver() {
        final DBDriverUI driverUI = (DBDriverUI)m_driver.getSelectedItem();
        return driverUI == null ? null : driverUI.getDriver();
    }

    private DBSQLDialectFactory getSelectedDialect() {
        final DBDialectUI dialectUI = (DBDialectUI)m_dialect.getSelectedItem();
        return dialectUI == null ? null : dialectUI.getDialectFactory();
    }

    //********************** Action Listeners **********************

    private void registerConnectionTabListeners() {
        m_dbType.addActionListener(event -> {
            final DBTypeUI dbTypeUI = (DBTypeUI)m_dbType.getSelectedItem();
            refreshDBDialects(dbTypeUI);
            refreshDriverNames(dbTypeUI);
            m_agentAttributesBinding.update();
        });

        m_dialect.addActionListener(actionListener(m_dialectAttributesBinding::update));

        m_driver.addActionListener(event -> {
            final DBDriverUI driverUI = (DBDriverUI)m_driver.getSelectedItem();
            m_driver.setToolTipText(driverUI.getToolTip());
            refreshDBUrls(driverUI);
            m_driverAttributesBinding.update();
        });
    }

    private void refreshDBTypes() {
        m_dbType.setModel(new DefaultComboBoxModel<>(DBConnectorUIHelper.getDBTypes()));
    }

    private void refreshDBDialects(final DBTypeUI dbTypeUI) {
        m_dialect.setModel(new DefaultComboBoxModel<>(DBConnectorUIHelper.getDBDialects(dbTypeUI)));
        m_dialect.setSelectedItem(DBConnectorUIHelper.getDefaultDialect(dbTypeUI));
    }

    private void refreshDriverNames(final DBTypeUI dbTypeUI) {
        m_driver.setModel(new DefaultComboBoxModel<>(DBConnectorUIHelper.getDBDrivers(dbTypeUI)));
        selectFirstItem(m_driver);
    }

    private <T> void selectFirstItem(final JComboBox<T> comboBox) {
        if (comboBox.getModel().getSize() > 0) {
            comboBox.setSelectedIndex(0);
        }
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

    /**
     * {@inheritDoc}
     */
    @Override
    protected void saveSettingsTo(final NodeSettingsWO settings) throws InvalidSettingsException {
        final DBTypeUI dbTypeUI = (DBTypeUI)m_dbType.getSelectedItem();
        m_sessionSettings.setDBType(dbTypeUI != null ? dbTypeUI.getName() : null);

        final DBDialectUI dbDialectUI = (DBDialectUI)m_dialect.getSelectedItem();
        m_sessionSettings.setDialect(dbDialectUI != null ? dbDialectUI.getName() : null);

        final DBDriverUI driverUI = (DBDriverUI)m_driver.getSelectedItem();
        m_sessionSettings.setDriver(driverUI != null ? driverUI.getName() : null);

        final String dbUrl = (String)m_dbUrl.getEditor().getItem();
        m_sessionSettings.setDBUrl(dbUrl);
        DATABASE_URLS.add(dbUrl);

        // Non-short-circuiting.
        if (!m_jdbcParametersPanel.stopTableCellEditing() | !m_advancedPanel.stopTableCellEditing()) {
            // The panels may throw a more specific exception.
            m_jdbcParametersPanel.validateValues();
            m_advancedPanel.validateValues();
            throw new InvalidSettingsException("Not all attribute values are valid.");
        }
        m_sessionSettings.transferAttributeValuesIn(m_attributeRepository.getAllAttributes());

        m_sessionSettings.saveSettingsTo(settings);
        m_componentAuthentication.saveSettingsTo(settings);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void loadSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {
        try {
            m_sessionSettings.loadSettingsFrom(settings);

            refreshDBTypes();

            // DB Types
            final String dbTypeName = m_sessionSettings.getDBType();
            final Optional<DBTypeUI> dbType =
                findComboBoxModelItem(m_dbType.getModel(), item -> item.getName().equals(dbTypeName));
            if (dbType.isPresent()) {
                m_dbType.setSelectedItem(dbType.get());
            } else {
                m_dbType.setSelectedItem(new DBTypeUI(DBType.H2));
            }

            // SQL Dialects
            final String dialectName = m_sessionSettings.getDialect();
            final Optional<DBDialectUI> dialect =
                findComboBoxModelItem(m_dialect.getModel(), item -> item.getName().equals(dialectName));
            if (dialect.isPresent()) {
                m_dialect.setSelectedItem(dialect.get());
            } else {
                final DBTypeUI currentDbType = (DBTypeUI)m_dbType.getSelectedItem();
                final DBDialectUI defaultDialect = DBConnectorUIHelper.getDefaultDialect(currentDbType);
                m_dialect.setSelectedItem(defaultDialect);
            }

            // Drivers
            final String driverName = m_sessionSettings.getDriver();
            final Optional<DBDriverUI> driver =
                findComboBoxModelItem(m_driver.getModel(), item -> item.getName().equals(driverName));
            if (driver.isPresent()) {
                m_driver.setSelectedItem(driver.get());
            } else {
                selectFirstItem(m_driver);
            }

            // DB URLs
            final String dbUrl = m_sessionSettings.getDBUrl();
            if (StringUtils.isNotBlank(dbUrl)) {
                DATABASE_URLS.add(dbUrl);
                m_dbUrl.setModel(new DefaultComboBoxModel<>(DATABASE_URLS.getHistory()));
                m_dbUrl.setSelectedItem(dbUrl);
            }

            // Attributes
            m_attributeRepository.refreshBindings();
            final Collection<Attribute<?>> attributes = m_attributeRepository.getAllAttributes();
            if (!attributes.isEmpty()) {
                m_sessionSettings.transferAttributeValuesOut(attributes);
            }
        } catch (InvalidSettingsException e) {
            throw new NotConfigurableException("Can't load settings", e);
        }
        m_componentAuthentication.loadSettingsFrom(settings, specs, getCredentialsProvider());
    }

    private <T> Optional<T> findComboBoxModelItem(final ComboBoxModel<T> model, final Predicate<T> predicate) {
        for (int size = model.getSize(), i = 0; i < size; i++) {
            T item = model.getElementAt(i);
            if (predicate.test(item)) {
                return Optional.of(item);
            }
        }
        return Optional.empty();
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
