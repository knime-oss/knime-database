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
 */

package org.knime.database.node.connector;

import static java.util.Locale.ENGLISH;
import static org.knime.database.node.util.swing.SwingHelper.actionListener;

import java.awt.Dimension;
import java.awt.GridBagLayout;
import java.sql.SQLType;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import javax.swing.JPanel;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.workflow.FlowVariable;
import org.knime.core.node.workflow.ICredentials;
import org.knime.core.node.workflow.VariableType;
import org.knime.database.DBTypeRegistry;
import org.knime.database.VariableContext;
import org.knime.database.agent.DBAgentFactory;
import org.knime.database.agent.DBAgentRegistry;
import org.knime.database.attribute.Attribute;
import org.knime.database.connection.DBConnectionManagerAttributes;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.dialect.DBSQLDialectFactory;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.node.component.attribute.AttributeCollectionBinding;
import org.knime.database.node.component.attribute.AttributeTablePanel;
import org.knime.database.node.component.attribute.DisplayedAttributeRepository;
import org.knime.database.node.connector.domain.DBDialectUI;
import org.knime.database.node.connector.domain.DBDriverUI;
import org.knime.database.node.connector.domain.DBTypeUI;
import org.knime.database.node.datatype.mapping.SettingsModelDatabaseDataTypeMapping;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.node.datatype.mapping.DialogComponentDataTypeMapping;

/**
 * Abstract class for database connector nodes to extend.
 *
 * @param <S> the type of the dialog settings instance the descendant implementation uses.
 * @author Viktor Buria
 */
public abstract class AbstractDBConnectorNodeDialog<S extends DBSessionSettings> extends NodeDialogPane {

    private final class NodeDialogVariableContext implements VariableContext {

        @Override
        public ICredentials getCredentials(final String id) {
            return getCredentialsProvider().get(id);
        }

        @Override
        public Collection<String> getCredentialsIds() {
            return getCredentialsProvider().listNames();
        }

        @Override
        @Deprecated
        public Map<String, FlowVariable> getInputFlowVariables() {
            return getAvailableFlowVariables();
        }

        @Override
        public Map<String, FlowVariable> getInputFlowVariables(final VariableType<?>[] types) {
            return getAvailableFlowVariables(types);
        }

    }

    private static final String TAB_CONNECTION_SETTINGS = "Connection Settings";

    private static final String TAB_JDBC_PARAMETERS = "JDBC Parameters";

    private static final String TAB_ADVANCED = "Advanced";

    private static final String ID_JDBC_PROPERTIES_ATTRIBUTE =
        DBConnectionManagerAttributes.ATTRIBUTE_JDBC_PROPERTIES.getId();

    private static final Predicate<Attribute<?>> PREDICATE_JDBC_PROPERTIES_ATTRIBUTE =
        attribute -> attribute != null && ID_JDBC_PROPERTIES_ATTRIBUTE.equals(attribute.getId());

    private static final Predicate<Attribute<?>> PREDICATE_NOT_JDBC_PROPERTIES_ATTRIBUTE =
        PREDICATE_JDBC_PROPERTIES_ATTRIBUTE.negate();

    private final S m_settings;

    private final ConfigurationPanel<S> m_configurationPanel;

    private final JPanel m_connectionSettingsPanel;

    private final AttributeTablePanel m_jdbcParametersPanel;

    private final AttributeTablePanel m_advancedPanel;

    private final SettingsModelDatabaseDataTypeMapping m_externalToKnimeMappingConfig =
        new SettingsModelDatabaseDataTypeMapping("external_to_knime_mapping",
            DataTypeMappingDirection.EXTERNAL_TO_KNIME);

    private final SettingsModelDatabaseDataTypeMapping m_knimeToExternalMappingConfig =
        new SettingsModelDatabaseDataTypeMapping("knime_to_external_mapping",
            DataTypeMappingDirection.KNIME_TO_EXTERNAL);

    private final DialogComponentDataTypeMapping<SQLType> m_externalToKnimeTypeMappingComponent;

    private final DialogComponentDataTypeMapping<SQLType> m_knimeToExternalTypeMappingComponent;

    private final DisplayedAttributeRepository m_attributeRepository = new DisplayedAttributeRepository();

    private final AttributeCollectionBinding<Map<Class<?>, DBAgentFactory>> m_agentAttributesBinding;

    private final AttributeCollectionBinding<DBSQLDialectFactory> m_dialectAttributesBinding;

    private final AttributeCollectionBinding<DBDriverWrapper> m_driverAttributesBinding;

    private final VariableContext m_variableContext = new NodeDialogVariableContext();

    /**
     * Constructs a {@link AbstractDBConnectorNodeDialog}.
     *
     * @param settings the dialog settings
     * @param configurationPanel the UI panel for performing the essential configuration of the database connection.
     */
    protected AbstractDBConnectorNodeDialog(final S settings, final ConfigurationPanel<S> configurationPanel) {
        m_settings = settings;
        m_configurationPanel = configurationPanel;

        // Create attribute bindings.
        m_agentAttributesBinding = m_attributeRepository.bind(this::getAgentFactories,
            factories -> factories == null ? null
                : factories.entrySet().stream().map(entry -> entry.getValue().getAttributes(entry.getKey()))
                    .collect(Collectors.toCollection(() -> new ArrayList<>(factories.size()))));

        m_dialectAttributesBinding = m_attributeRepository.bind(this::getSelectedDialect,
            factory -> factory == null ? null : Collections.singleton(factory.getAttributes()));

        m_driverAttributesBinding = m_attributeRepository.bind(this::getSelectedDriver,
            driver -> driver == null ? null : Collections.singleton(driver.getAttributes()));

        // Add action listeners to the configuration panel.
        m_configurationPanel.addDBTypeActionListener(actionListener(m_agentAttributesBinding::update));
        m_configurationPanel.addDialectActionListener(actionListener(m_dialectAttributesBinding::update));
        m_configurationPanel.addDriverActionListener(actionListener(m_driverAttributesBinding::update));

        // Add dialog tabs.
        m_connectionSettingsPanel = new JPanel(new GridBagLayout());
        addTab(TAB_CONNECTION_SETTINGS, m_connectionSettingsPanel);

        m_jdbcParametersPanel = createJdbcParametersPanel();
        final Dimension preferredSize = new Dimension(600, 300);
        m_jdbcParametersPanel.setPreferredSize(preferredSize);
        addTab(TAB_JDBC_PARAMETERS, m_jdbcParametersPanel, false);

        m_advancedPanel = createAdvancedPanel();
        m_advancedPanel.setPreferredSize(preferredSize);
        addTab(TAB_ADVANCED, m_advancedPanel, false);

        m_externalToKnimeTypeMappingComponent = createExternalToKnimeTypeMappingPanel();
        addTab(DialogComponentDataTypeMapping.TAB_EXTERNAL_TO_KNIME,
            m_externalToKnimeTypeMappingComponent.getComponentPanel());

        m_knimeToExternalTypeMappingComponent = createKnimeToExternalTypeMappingPanel();
        addTab(DialogComponentDataTypeMapping.TAB_KNIME_TO_EXTERNAL,
            m_knimeToExternalTypeMappingComponent.getComponentPanel());
    }

    /**
     * Gets the session settings of this database connector node.
     *
     * @return a subclass of the {@link DBSessionSettings}.
     */
    protected S getSettings() {
        return m_settings;
    }

    /**
     * Gets a variable context for this node dialog.
     *
     * @return a {@link VariableContext} object.
     */
    protected VariableContext getVariableContext() {
        return m_variableContext;
    }

    /**
     * Gets the KNIME to external data type mapping component.
     *
     * @return a {@link DialogComponentDataTypeMapping} object.
     */
    protected DialogComponentDataTypeMapping<SQLType> getKnimeToExternalComponent() {
        return m_knimeToExternalTypeMappingComponent;
    }

    /**
     * Gets the external to KNIME data type mapping component.
     *
     * @return a {@link DialogComponentDataTypeMapping} object.
     */
    protected DialogComponentDataTypeMapping<SQLType> getExternalToKnimeComponent() {
        return m_externalToKnimeTypeMappingComponent;
    }

    //********************** Attribute Bindings **********************

    private Map<Class<?>, DBAgentFactory> getAgentFactories() {
        final DBTypeUI dbTypeUI = m_configurationPanel.getDBType();
        return dbTypeUI == null ? null : DBAgentRegistry.getInstance().getFactories(dbTypeUI.getDbType());
    }

    private DBSQLDialectFactory getSelectedDialect() {
        final DBDialectUI dialectUI = m_configurationPanel.getDialect();
        return dialectUI == null ? null : dialectUI.getDialectFactory();
    }

    private DBDriverWrapper getSelectedDriver() {
        final DBDriverUI driverUI = m_configurationPanel.getDriver();
        return driverUI == null ? null : driverUI.getDriver();
    }

    //********************** Attribute Validation **********************

    /**
     * Gets an error message iff the second argument, a key from an associative value of an attribute identified by the
     * first argument, is erroneous.
     *
     * @param attributeId the ID of the attribute that contains the key.
     * @param key the key to be tested.
     * @return an error message iff {@code key} in the attribute identified by {@code attributeId} is erroneous, e.g.
     *         reserved.
     */
    protected String getAttributeEntryKeyErrorMessage(final String attributeId, final String key) {
        final DBDriverWrapper driver = getSelectedDriver();
        if (driver == null) {
            return null;
        }
        final Set<String> lowerCaseReservedKeys = DBDriverRegistry.getInstance()
            .getLowerCaseReservedDriverAttributeEntryKeys(driver.getDriverDefinition().getId()).get(attributeId);
        return lowerCaseReservedKeys == null
            || !lowerCaseReservedKeys.contains(key == null ? null : key.toLowerCase(ENGLISH)) ? null
                : "<html>Reserved key.<p>This key value has been reserved"
                    + " in the KNIME database preferences file.</p></html>";
    }

    //********************** Connection Settings Tab **********************

    /**
     * Gets the database configuration panel.
     *
     * @return the current {@link ConfigurationPanel}
     */
    protected ConfigurationPanel<S> getConfigurationPanel() {
        return m_configurationPanel;
    }

    /**
     * Gets the panel of the <em>Connection Settings</em> tab.
     *
     * @return the connection settings {@linkplain JPanel panel} for a dialog.
     */
    protected JPanel getConnectionSettingsPanel() {
        return m_connectionSettingsPanel;
    }

    //********************** JDBC Parameters Tab **********************

    private AttributeTablePanel createJdbcParametersPanel() {
        return new AttributeTablePanel(PREDICATE_JDBC_PROPERTIES_ATTRIBUTE, this::getAttributeEntryKeyErrorMessage,
            m_variableContext, m_driverAttributesBinding);
    }

    //********************** Advanced Tab **********************

    private AttributeTablePanel createAdvancedPanel() {
        return new AttributeTablePanel(PREDICATE_NOT_JDBC_PROPERTIES_ATTRIBUTE, this::getAttributeEntryKeyErrorMessage,
            m_variableContext, m_agentAttributesBinding, m_dialectAttributesBinding, m_driverAttributesBinding);
    }

    //********************** External to KNIME type mapping Tab **********************

    private DialogComponentDataTypeMapping<SQLType> createExternalToKnimeTypeMappingPanel() {
        return new DialogComponentDataTypeMapping<>(m_externalToKnimeMappingConfig, true);
    }

    //********************** KNIME to external type mapping Tab **********************

    private DialogComponentDataTypeMapping<SQLType> createKnimeToExternalTypeMappingPanel() {
        return new DialogComponentDataTypeMapping<>(m_knimeToExternalMappingConfig, true);
    }

    //********************** Save / Load Settings **********************

    @Override
    protected void loadSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {
        try {
            m_settings.loadSettingsFrom(settings);
            updateComponents(m_settings, specs);

            final DBTypeMappingService<?, ?> mappingService =
                DBTypeMappingRegistry.getInstance().getDBTypeMappingService(
                    DBTypeRegistry.getInstance().getRegisteredDBType(getSettings().getDBType()).orElse(null));
            m_externalToKnimeTypeMappingComponent.setMappingService(mappingService);
            m_externalToKnimeTypeMappingComponent.setInputDataTypeMappingConfiguration(
                mappingService.createMappingConfiguration(DataTypeMappingDirection.EXTERNAL_TO_KNIME));
            m_externalToKnimeTypeMappingComponent.loadSettingsFrom(settings, specs);

            m_knimeToExternalTypeMappingComponent.setMappingService(mappingService);
            m_knimeToExternalTypeMappingComponent.setInputDataTypeMappingConfiguration(
                mappingService.createMappingConfiguration(DataTypeMappingDirection.KNIME_TO_EXTERNAL));
            m_knimeToExternalTypeMappingComponent.loadSettingsFrom(settings, specs);
        } catch (InvalidSettingsException e) {
            throw new NotConfigurableException("Can't load settings", e);
        }
    }

    @Override
    protected void saveSettingsTo(final NodeSettingsWO settings) throws InvalidSettingsException {
        updateSettings(m_settings);
        m_settings.validate(m_variableContext);
        m_settings.saveSettingsTo(settings);

        m_externalToKnimeTypeMappingComponent.saveSettingsTo(settings);
        m_externalToKnimeMappingConfig.saveSettingsTo(settings);

        m_knimeToExternalTypeMappingComponent.saveSettingsTo(settings);
        m_knimeToExternalMappingConfig.saveSettingsTo(settings);
    }

    /**
     * Updates this dialog's components based on the settings and port specifications.
     *
     * @param settings the connector's session settings.
     * @param specs the specifications of the input ports.
     * @throws NotConfigurableException if the dialog cannot be opened because the components could not be sufficiently
     *             updated.
     */
    protected void updateComponents(final S settings, final PortObjectSpec[] specs) throws NotConfigurableException {
        m_configurationPanel.updateComponent(m_settings, specs);

        // Attributes
        m_attributeRepository.refreshBindings();
        final Collection<Attribute<?>> attributes = m_attributeRepository.getAllAttributes();
        if (!attributes.isEmpty()) {
            m_settings.transferAttributeValuesOut(attributes);
        }
    }

    /**
     * Updates the settings with the values from this dialog's components.
     *
     * @param settings the connector's session settings to update.
     * @throws InvalidSettingsException if the settings from the components are not valid.
     */
    protected void updateSettings(final S settings) throws InvalidSettingsException {
        m_configurationPanel.updateSettings(settings);

        // Non-short-circuiting.
        if (!m_jdbcParametersPanel.stopTableCellEditing() | !m_advancedPanel.stopTableCellEditing()) {
            // The panels may throw a more specific exception.
            m_jdbcParametersPanel.validateValues();
            m_advancedPanel.validateValues();
            throw new InvalidSettingsException("Not all attribute values are valid.");
        }
        settings.transferAttributeValuesIn(m_attributeRepository.getAllAttributes());
    }

}
