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
 *   Jun 11, 2018 (Mor Kalla): created
 */
package org.knime.database.node.manipulation.filter.row.condition;

import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreeNode;

import org.knime.core.data.DataType;
import org.knime.core.data.MissingCell;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.config.Config;
import org.knime.core.node.config.ConfigRO;
import org.knime.core.node.config.ConfigWO;
import org.knime.database.agent.rowfilter.filter.factory.ConditionFilterFactory;
import org.knime.database.agent.rowfilter.filter.panel.SavableConditionFilterModel;
import org.knime.database.agent.rowfilter.filter.registry.ConditionFilterRegistry;
import org.knime.database.agent.rowfilter.type.validator.TypeValidator;
import org.knime.database.agent.rowfilter.type.validator.TypeValidatorRegistry;

/**
 * Default implementation of {@link ConditionUI}.
 *
 * @author Mor Kalla
 */
public class ConditionElementUI extends DefaultMutableTreeNode implements ConditionUI {

    private static final long serialVersionUID = -2828459412828714409L;

    private static final String CFG_FIELD_NAME = "fieldName";

    private static final String CFG_CONDITION_FILTER = "conditionFilter";

    private static final String CFG_MODEL = "model";

    private boolean m_selected = false;

    private String m_name;

    private String m_fieldName;

    private DataType m_dataType;

    private ConditionFilterFactory m_conditionFilterFactory;

    private SavableConditionFilterModel m_filterValueModel;

    /**
     * Constructs a {@link ConditionElementUI} object with empty values.
     *
     * @param name the name of the condition
     */
    public ConditionElementUI(final String name) {
        m_name = name;
        m_fieldName = null;
        m_dataType = null;
        m_conditionFilterFactory = null;
        m_filterValueModel = null;
    }

    @Override
    public String getName() {
        return m_name;
    }

    /**
     * Sets the name.
     *
     * @param name the name to set
     */
    public void setName(final String name) {
        m_name = name;
    }

    /**
     * Gets the name of the field.
     *
     * @return the field name
     */
    public String getFieldName() {
        return m_fieldName;
    }

    /**
     * Sets the field name.
     *
     * @param fieldName the field name to set
     */
    public void setFieldName(final String fieldName) {
        m_fieldName = fieldName;
    }

    /**
     * Gets the type of the field.
     *
     * @return the {@link DataType} object
     */
    public DataType getDataType() {
        return m_dataType;
    }

    /**
     * Sets the data type.
     *
     * @param dataType the data type to set
     */
    public void setDataType(final DataType dataType) {
        m_dataType = dataType;
    }

    /**
     * Gets the condition filter.
     *
     * @return the conditionFilter
     */
    public ConditionFilterFactory getConditionFilter() {
        return m_conditionFilterFactory;
    }

    /**
     * Sets the condition filter.
     *
     * @param conditionFilterFactory the conditionFilter to set
     */
    public void setConditionFilter(final ConditionFilterFactory conditionFilterFactory) {
        m_conditionFilterFactory = conditionFilterFactory;
    }

    /**
     * Gets the filter value model.
     *
     * @return the {@link SavableConditionFilterModel} object
     */
    public SavableConditionFilterModel getFilterValueModel() {
        return m_filterValueModel;
    }

    /**
     * Sets the filter value model.
     *
     * @param filterValueModel the {@link SavableConditionFilterModel} to set
     */
    public void setFilterValueModel(final SavableConditionFilterModel filterValueModel) {
        m_filterValueModel = filterValueModel;
    }

    @Override
    public boolean isGroup() {
        return false;
    }

    /**
     * Gets if the element is currently selected or not.
     *
     * @return {@code true} if selected
     */
    public boolean isSelected() {
        return m_selected;
    }

    /**
     * Sets if the element is selected or not.
     *
     * @param selected the selected to set
     */
    public void setSelected(final boolean selected) {
        m_selected = selected;
    }

    @Override
    public String toString() {

        final StringBuilder builder = new StringBuilder(getName());

        if (isSelected()) {
            builder.append(": configuring...");
        } else if (m_fieldName != null && m_conditionFilterFactory != null) {
            builder.append(": \"" + m_fieldName + "\"");
            appendQueryPartWithValues(builder);

        } else {
            builder.append(": not configured");
        }

        return builder.toString();
    }

    private void appendQueryPartWithValues(final StringBuilder builder) {

        String filter = m_conditionFilterFactory.getQueryPart();

        for (String value : m_filterValueModel.getValues()) {
            filter = filter.replaceFirst("\\?", value != null ? value : "");
        }

        builder.append(" " + filter);
    }

    @Override
    public TreeNode getParent() {
        return super.getParent();
    }

    @Override
    public void saveSettings(final ConfigWO settings) {

        final Config config = settings.addConfig(m_name);
        config.addString(CFG_FIELD_NAME, m_fieldName);
        config.addBoolean(ConditionGroupUI.CFG_GROUP, isGroup());
        if (m_dataType != null) {
            m_dataType.save(config);
        } else {
            DataType.getType(MissingCell.class).save(config);
        }

        final boolean validFilterFactory = m_conditionFilterFactory != null;
        config.addString(CFG_CONDITION_FILTER, validFilterFactory ? m_conditionFilterFactory.getName() : null);

        if (validFilterFactory) {
            final Config panelConfig = config.addConfig(CFG_MODEL);
            m_filterValueModel.saveSettings(panelConfig);
        }

    }

    @Override
    public void validateSettings(final ConfigRO settings, final ConditionFilterRegistry conditionFilterRegistry,
        final TypeValidatorRegistry typeValidatorRegistry) throws InvalidSettingsException {

        m_name = settings.getKey();
        m_fieldName = settings.getString(CFG_FIELD_NAME);
        m_dataType = DataType.load(settings);
        final String conditionFilterName = settings.getString(CFG_CONDITION_FILTER);

        if (m_fieldName == null || conditionFilterName == null) {
            throw new InvalidSettingsException("Empty values found in " + m_name);
        }

        if (conditionFilterRegistry != null) {

            m_conditionFilterFactory = conditionFilterRegistry.getConditionFilterFactoryByName(conditionFilterName);
            m_filterValueModel = m_conditionFilterFactory.getFilterValueModel();

            try {
                final Config modelConfig = settings.getConfig(CFG_MODEL);
                m_filterValueModel.loadSettings(modelConfig);

                if (typeValidatorRegistry != null) {
                    final TypeValidator typeValidator = typeValidatorRegistry.getTypeValidatorOrDefault(m_dataType);
                    for (String value : m_filterValueModel.getValues()) {
                        typeValidator.validate(value);
                    }
                }

            } catch (InvalidSettingsException e) {
                throw new InvalidSettingsException("Problem in " + m_name + " : " + e.getMessage());
            }
        }

    }

    @Override
    public void loadSettings(final ConfigRO settings, final ConditionFilterRegistry conditionFilterRegistry)
        throws InvalidSettingsException {
        m_name = settings.getKey();
        m_fieldName = settings.getString(CFG_FIELD_NAME);
        m_dataType = DataType.load(settings);
        final String conditionFilterName = settings.getString(CFG_CONDITION_FILTER);
        m_conditionFilterFactory = conditionFilterRegistry.getConditionFilterFactoryByName(conditionFilterName);
        m_filterValueModel = m_conditionFilterFactory.getFilterValueModel();
        final Config panelConfig = settings.getConfig(CFG_MODEL);
        m_filterValueModel.loadSettings(panelConfig);
    }

}
