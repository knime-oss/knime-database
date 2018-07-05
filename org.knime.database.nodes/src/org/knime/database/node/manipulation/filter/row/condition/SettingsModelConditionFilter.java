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
 *   Jun 19, 2018 (Mor Kalla): created
 */
package org.knime.database.node.manipulation.filter.row.condition;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.config.ConfigRO;
import org.knime.core.node.defaultnodesettings.SettingsModel;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.agent.rowfilter.Condition;
import org.knime.database.agent.rowfilter.DBRowFilter;
import org.knime.database.agent.rowfilter.DefaultConditionElement;
import org.knime.database.agent.rowfilter.DefaultConditionGroup;
import org.knime.database.agent.rowfilter.filter.registry.ConditionFilterRegistry;
import org.knime.database.agent.rowfilter.type.validator.TypeValidator;
import org.knime.database.agent.rowfilter.type.validator.TypeValidatorRegistry;
import org.knime.database.port.DBDataPortObjectSpec;

/**
 * Implementation of {@link SettingsModel} for condition filter.
 *
 * @author Mor Kalla
 */
public class SettingsModelConditionFilter extends SettingsModel {

    private static final String CFG_CONDITION_COUNT = "conditionCount";

    private static final String CFG_CONDITION_GROUP_COUNT = "conditionGroupCount";

    private final String m_configName;

    private int m_conditionCount = 0;

    private int m_conditionGroupCount = 0;

    private ConditionUI m_root;

    private ConditionFilterRegistry m_conditionFilterRegistry;

    private TypeValidatorRegistry m_typeValidatorRegistry;

    private DataTableSpec m_spec;

    private NodeSettingsRO m_loadSettings;

    /**
     * Constructs a {@link SettingsModelConditionFilter} object.
     *
     * @param configName the name for the configuration
     */
    public SettingsModelConditionFilter(final String configName) {
        this(configName, null, null);
    }

    /**
     * Constructs a {@link SettingsModelConditionFilter} object.
     *
     * @param configName the name for the configuration
     * @param conditionFilterRegistry the {@link ConditionFilterRegistry} object
     */
    public SettingsModelConditionFilter(final String configName,
        final ConditionFilterRegistry conditionFilterRegistry) {
        this(configName, conditionFilterRegistry, null);
    }

    /**
     * Constructs a {@link SettingsModelConditionFilter} object.
     *
     * @param configName the name for the configuration
     * @param typeValidatorRegistry the {@link TypeValidatorRegistry} object
     */
    public SettingsModelConditionFilter(final String configName, final TypeValidatorRegistry typeValidatorRegistry) {
        this(configName, null, typeValidatorRegistry);
    }

    /**
     * Constructs a {@link SettingsModelConditionFilter} object.
     *
     * @param configName the name for the configuration
     * @param conditionFilterRegistry the {@link ConditionFilterRegistry} object
     * @param typeValidatorRegistry the {@link TypeValidatorRegistry} object
     */
    public SettingsModelConditionFilter(final String configName, final ConditionFilterRegistry conditionFilterRegistry,
        final TypeValidatorRegistry typeValidatorRegistry) {
        m_configName = configName;
        m_conditionFilterRegistry = conditionFilterRegistry;
        m_typeValidatorRegistry = typeValidatorRegistry;
    }

    /**
     * Gets the condition filter registry.
     *
     * @return the conditionFilterRegistry {@link ConditionFilterRegistry} object
     */
    public ConditionFilterRegistry getConditionFilterRegistry() {
        return m_conditionFilterRegistry;
    }

    /**
     * Increases and gets the condition count.
     *
     * @return the condition count
     */
    public int increaseAndGetConditionCount() {
        return ++m_conditionCount;
    }

    /**
     * Resets the condition count.
     */
    public void resetConditionCount() {
        m_conditionCount = 0;
    }

    /**
     * Increases and gets the condition group count.
     *
     * @return the conditionGroupCount
     */
    public int increaseAndgetConditionGroupCount() {
        return ++m_conditionGroupCount;
    }

    /**
     * Resets the condition group count.
     */
    public void resetConditionGroupCount() {
        m_conditionGroupCount = 0;
    }

    /**
     * Updates the condition filter registry.
     *
     * @param conditionFilterRegistry the {@link ConditionFilterRegistry} object
     * @param typeValidatorRegistry the {@link TypeValidatorRegistry} object
     * @throws InvalidSettingsException if settings are invalid
     */
    public void updateRegistries(final ConditionFilterRegistry conditionFilterRegistry,
        final TypeValidatorRegistry typeValidatorRegistry) throws InvalidSettingsException {
        m_conditionFilterRegistry = conditionFilterRegistry;
        m_typeValidatorRegistry = typeValidatorRegistry;
        if (m_loadSettings != null) {
            loadSettingsForModel(m_loadSettings);
        }
    }

    @SuppressWarnings("unchecked")
    @Override
    protected SettingsModelConditionFilter createClone() {
        return new SettingsModelConditionFilter(m_configName, m_conditionFilterRegistry);
    }

    @Override
    protected String getModelTypeID() {
        return "SMID_conditionFilter";
    }

    @Override
    protected String getConfigName() {
        return m_configName;
    }

    @Override
    public void loadSettingsForDialog(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {

        final DBDataPortObjectSpec dataPortObject = (DBDataPortObjectSpec)specs[0];
        final DataTableSpec tableSpec = dataPortObject != null ? dataPortObject.getData().getKNIMETableSpec() : null;

        if (dataPortObject != null) {
            final DBRowFilter rowFilterAgent = dataPortObject.getDBSession().getAgent(DBRowFilter.class);
            m_conditionFilterRegistry = rowFilterAgent.getConditionFilterRegistry();
            m_typeValidatorRegistry = rowFilterAgent.getTypeValidatorRegistry();
        }

        try {
            m_spec = tableSpec;
            loadSettingsForModel(settings);
        } catch (InvalidSettingsException e) {
            throw new NotConfigurableException("Invalid settings", e);
        }
    }

    /**
     * Gets the data specification.
     *
     * @return the {@link DataTableSpec} object
     */
    DataTableSpec getSpec() {
        return m_spec;
    }

    /**
     * Gets the root element.
     *
     * @return the root
     */
    ConditionUI getRootUI() {
        return m_root;
    }

    /**
     * Gets the root element.
     *
     * @return the {@link Condition} object
     */
    public Optional<Condition> getElementTree() {

        if (m_root != null) {
            if (m_root.isGroup()) {
                return Optional.of(getConditionElementGroup((ConditionGroupUI)m_root));
            } else {
                return Optional.of(getConditionElement((ConditionElementUI)m_root));
            }
        } else {
            return Optional.empty();
        }

    }

    private DefaultConditionGroup getConditionElementGroup(final ConditionGroupUI group) {

        final List<Condition> conditions = new ArrayList<>();

        for (ConditionUI conditionUI : group.getConditions()) {
            if (conditionUI.isGroup()) {
                conditions.add(getConditionElementGroup((ConditionGroupUI)conditionUI));
            } else {
                conditions.add(getConditionElement((ConditionElementUI)conditionUI));
            }
        }

        return new DefaultConditionGroup(group.getConnectionOperator(), conditions);

    }

    private DefaultConditionElement getConditionElement(final ConditionElementUI element) {

        final DataType type = element.getDataType();
        final TypeValidator typeValidator = m_typeValidatorRegistry.getTypeValidatorOrDefault(type);

        final Object[] values =
            Arrays.stream(element.getFilterValueModel().getValues()).map(typeValidator::getValidatedValue).toArray();

        return new DefaultConditionElement(element.getFieldName(), type, element.getConditionFilter().getQueryPart(),
            values);
    }

    /**
     * Sets the root node.
     *
     * @param root the {@link ConditionUI} to set
     */
    void setRoot(final ConditionUI root) {
        m_root = root;
    }

    @Override
    protected void saveSettingsForDialog(final NodeSettingsWO settings) throws InvalidSettingsException {
        saveSettingsForModel(settings);
    }

    @Override
    protected void validateSettingsForModel(final NodeSettingsRO settings) throws InvalidSettingsException {

        if (m_conditionFilterRegistry != null && m_typeValidatorRegistry != null) {
            final ConfigRO subSettings = settings.getConfig(m_configName);

            if (subSettings.getChildCount() > 2) {
                final NodeSettingsRO child = (NodeSettingsRO)subSettings.getChildAt(2);
                final ConditionUI element = getConditionElement(child);
                element.validateSettings(child, m_conditionFilterRegistry, m_typeValidatorRegistry);
            }
        }
    }

    @Override
    protected void loadSettingsForModel(final NodeSettingsRO settings) throws InvalidSettingsException {
        final ConfigRO subSettings = settings.getConfig(m_configName);

        if (m_conditionFilterRegistry == null) {
            m_loadSettings = settings;
        } else {
            m_loadSettings = null;
            if (subSettings != null) {
                m_conditionGroupCount = subSettings.getInt(CFG_CONDITION_GROUP_COUNT);
                m_conditionCount = subSettings.getInt(CFG_CONDITION_COUNT);
                if (subSettings.getChildCount() > 2) {
                    final NodeSettingsRO child = (NodeSettingsRO)subSettings.getChildAt(2);
                    m_root = getConditionElement(child);
                    m_root.loadSettings(child, m_conditionFilterRegistry);
                } else {
                    m_root = null;
                }
            }
        }
    }

    @Override
    protected void saveSettingsForModel(final NodeSettingsWO settings) {
        final NodeSettingsWO subSettings = settings.addNodeSettings(m_configName);

        subSettings.addInt(CFG_CONDITION_GROUP_COUNT, m_conditionGroupCount);
        subSettings.addInt(CFG_CONDITION_COUNT, m_conditionCount);

        if (m_root != null) {
            m_root.saveSettings(subSettings);
        }
    }

    private static ConditionUI getConditionElement(final NodeSettingsRO child) throws InvalidSettingsException {
        if (child.getBoolean(ConditionGroupUI.CFG_GROUP)) {
            return new ConditionGroupUI(child.getKey());
        } else {
            return new ConditionElementUI(child.getKey());
        }
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + " - " + m_configName;
    }

}
