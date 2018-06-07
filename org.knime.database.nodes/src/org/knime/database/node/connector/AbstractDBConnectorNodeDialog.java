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
package org.knime.database.node.connector;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import javax.swing.JPanel;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.DBType;
import org.knime.database.agent.DBAgentFactory;
import org.knime.database.agent.DBAgentRegistry;
import org.knime.database.attribute.Attribute;
import org.knime.database.connection.impl.DBConnectionManager;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBSQLDialectFactory;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.node.component.attribute.AttributeCollectionBinding;
import org.knime.database.node.component.attribute.AttributeTablePanel;
import org.knime.database.node.component.attribute.DisplayedAttributeRepository;
import org.knime.database.node.connector.domain.DBDialectUI;
import org.knime.database.node.connector.domain.DBDriverUI;
import org.knime.database.node.connector.domain.DBTypeUI;

/**
 * Abstract class for database connector nodes to extend.
 * <p>
 * <strong>IMPORTANT!</strong><br>
 * You must call the {@linkplain AbstractDBConnectorNodeDialog#initialize() initialize()} method to initialize an
 * inherited database connector dialog.
 * </p>
 *
 * @param <S> the type of a session settings object for the inherited database connector node.
 * @author Viktor Buria
 */
public abstract class AbstractDBConnectorNodeDialog<S extends DBSessionSettings> extends NodeDialogPane {

    private static final String TAB_CONNECTION_SETTINGS = "Connection Settings";

    private static final String TAB_JDBC_PARAMETERS = "JDBC Parameters";

    private static final String TAB_ADVANCED = "Advanced";

    private static final String ID_JDBC_PROPERTIES_ATTRIBUTE = DBConnectionManager.ATTRIBUTE_JDBC_PROPERTIES.getId();

    private static final Predicate<Attribute<?>> PREDICATE_JDBC_PROPERTIES_ATTRIBUTE =
        attribute -> attribute != null && ID_JDBC_PROPERTIES_ATTRIBUTE.equals(attribute.getId());

    private static final Predicate<Attribute<?>> PREDICATE_NOT_JDBC_PROPERTIES_ATTRIBUTE =
        PREDICATE_JDBC_PROPERTIES_ATTRIBUTE.negate();

    private final S m_settings;

    private AttributeTablePanel m_jdbcParametersPanel;

    private AttributeTablePanel m_advancedPanel;

    private final DisplayedAttributeRepository m_attributeRepository = new DisplayedAttributeRepository();

    private AttributeCollectionBinding<Map<Class<?>, DBAgentFactory>> m_agentAttributesBinding;

    private AttributeCollectionBinding<DBSQLDialectFactory> m_dialectAttributesBinding;

    private AttributeCollectionBinding<DBDriverWrapper> m_driverAttributesBinding;

    /**
     * Constructs a {@link AbstractDBConnectorNodeDialog}.
     *
     * @param settings the dialog settings
     */
    protected AbstractDBConnectorNodeDialog(final S settings) {
        m_settings = settings;
    }

    /**
     * Gets the chosen {@linkplain DBType database type}.
     *
     * @return the {@link DBTypeUI} representation of a {@linkplain DBType database type}.
     */
    protected abstract DBTypeUI getDBType();

    /**
     * Gets the chosen {@linkplain DBSQLDialect database dialect}.
     *
     * @return the {@link DBDialectUI} representation of a {@linkplain DBSQLDialect database dialect}.
     */
    protected abstract DBDialectUI getDialect();

    /**
     * Gets the chosen {@linkplain DBDriverWrapper driver}.
     *
     * @return the {@link DBDriverUI} representation of a {@linkplain DBDriverWrapper driver}.
     */
    protected abstract DBDriverUI getDriver();

    /**
     * Creates the panel for the connection settings tab.
     *
     * @return the connection settings panel for a dialog.
     */
    protected abstract JPanel createConnectionSettingsTab();

    /**
     * Gets the session settings of this database connector node.
     *
     * @return a subclass of the {@link DBSessionSettings}.
     */
    protected S getSettings() {
        return m_settings;
    }

    /**
     * Initializes a connector dialog node.
     *
     * This method must be called explicitly by any database connector dialog.
     */
    protected void initialize() {

        m_agentAttributesBinding = m_attributeRepository.bind(this::getAgentFactories,
            factories -> factories == null ? null
                : factories.entrySet().stream().map(entry -> entry.getValue().getAttributes(entry.getKey()))
                    .collect(Collectors.toCollection(() -> new ArrayList<>(factories.size()))));

        m_dialectAttributesBinding = m_attributeRepository.bind(this::getSelectedDialect,
            factory -> factory == null ? null : Collections.singleton(factory.getAttributes()));

        m_driverAttributesBinding = m_attributeRepository.bind(this::getSelectedDriver,
            driver -> driver == null ? null : Collections.singleton(driver.getAttributes()));

        addTab(TAB_CONNECTION_SETTINGS, createConnectionSettingsTab());

        m_jdbcParametersPanel = createJdbcParametersPanel();
        addTab(TAB_JDBC_PARAMETERS, m_jdbcParametersPanel);

        m_advancedPanel = createAdvancedPanel();
        addTab(TAB_ADVANCED, m_advancedPanel);
    }

    private Map<Class<?>, DBAgentFactory> getAgentFactories() {
        final DBTypeUI dbTypeUI = getDBType();
        return dbTypeUI == null ? null : DBAgentRegistry.getInstance().getFactories(dbTypeUI.getDbType());
    }

    private DBSQLDialectFactory getSelectedDialect() {
        final DBDialectUI dialectUI = getDialect();
        return dialectUI == null ? null : dialectUI.getDialectFactory();
    }

    private DBDriverWrapper getSelectedDriver() {
        final DBDriverUI driverUI = getDriver();
        return driverUI == null ? null : driverUI.getDriver();
    }

    /**
     * Updates the agent attributes binding.
     */
    protected void updateAgentAttributesBinding() {
        m_agentAttributesBinding.update();
    }

    /**
     * Updates the dialect attributes binding.
     */
    protected void updateDialectAttributesBinding() {
        m_dialectAttributesBinding.update();
    }

    /**
     * Updates the driver attributes binding.
     */
    protected void updateDriverAttributesBinding() {
        m_driverAttributesBinding.update();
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

    //********************** Save / Load Settings **********************

    @Override
    protected void saveSettingsTo(final NodeSettingsWO settings) throws InvalidSettingsException {

        final DBTypeUI dbTypeUI = getDBType();
        m_settings.setDBType(dbTypeUI != null ? dbTypeUI.getId() : null);

        final DBDialectUI dialectUI = getDialect();
        m_settings.setDialect(dialectUI != null ? dialectUI.getName() : null);

        final DBDriverUI driverUI = getDriver();
        m_settings.setDriver(driverUI != null ? driverUI.getName() : null);

        // Non-short-circuiting.
        if (!m_jdbcParametersPanel.stopTableCellEditing() | !m_advancedPanel.stopTableCellEditing()) {
            // The panels may throw a more specific exception.
            m_jdbcParametersPanel.validateValues();
            m_advancedPanel.validateValues();
            throw new InvalidSettingsException("Not all attribute values are valid.");
        }
        m_settings.transferAttributeValuesIn(m_attributeRepository.getAllAttributes());

        m_settings.saveSettingsTo(settings);
    }

    @Override
    protected void loadSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {
        try {
            m_settings.loadValidatedSettingsFrom(settings);

            // Attributes
            m_attributeRepository.refreshBindings();
            final Collection<Attribute<?>> attributes = m_attributeRepository.getAllAttributes();
            if (!attributes.isEmpty()) {
                m_settings.transferAttributeValuesOut(attributes);
            }
        } catch (InvalidSettingsException e) {
            throw new NotConfigurableException("Can't load settings", e);
        }
    }

}
