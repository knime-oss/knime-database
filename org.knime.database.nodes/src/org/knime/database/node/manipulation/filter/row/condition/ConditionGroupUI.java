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

import java.util.ArrayList;
import java.util.List;

import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreeNode;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.config.Config;
import org.knime.core.node.config.ConfigRO;
import org.knime.core.node.config.ConfigWO;
import org.knime.database.agent.rowfilter.LogicalOperator;
import org.knime.database.agent.rowfilter.filter.registry.ConditionFilterRegistry;
import org.knime.database.agent.rowfilter.type.validator.TypeValidatorRegistry;

/**
 * Default implementation of {@link ConditionUI} for groups.
 *
 * @author Mor Kalla
 */
public class ConditionGroupUI extends DefaultMutableTreeNode implements ConditionUI {

    private static final long serialVersionUID = -3472870804031143636L;

    private static final String CFG_CONNECTION_OPERATOR = "connectionOperator";

    /**
     * Config key for group option.
     */
    public static final String CFG_GROUP = "group";

    private final String m_name;

    private LogicalOperator m_connectionOperator;

    private final List<ConditionUI> m_defaultConditions;

    /**
     * Constructs a {@link ConditionGroupUI} object with empty conditions and empty filter.
     *
     * @param name the name of the connection
     */
    public ConditionGroupUI(final String name) {
        this(name, null, new ArrayList<>());
    }

    /**
     * Constructs a {@link ConditionGroupUI} object with empty conditions.
     *
     * @param name the name of the connection
     * @param connectionOperator the logical operation for conditions in the group
     */
    public ConditionGroupUI(final String name, final LogicalOperator connectionOperator) {
        this(name, connectionOperator, new ArrayList<>());
    }

    /**
     * Constructs a {@link ConditionGroupUI} object.
     *
     * @param name the name of the connection
     * @param connectionOperator the logical operation for conditions in the group
     * @param defaultConditions the conditions in the group
     */
    public ConditionGroupUI(final String name, final LogicalOperator connectionOperator,
        final List<ConditionUI> defaultConditions) {
        m_name = name;
        m_connectionOperator = connectionOperator;
        m_defaultConditions = defaultConditions;
        defaultConditions.stream().forEach(super::add);
    }

    @Override
    public String getName() {
        return m_name;
    }

    /**
     * Gets the logical connection operator.
     *
     * @return {@link LogicalOperator} object
     */
    public LogicalOperator getConnectionOperator() {
        return m_connectionOperator;
    }

    /**
     * Sets the logical connection operator.
     *
     * @param connectionOperator the connection operator to set
     */
    public void setConnectionOperator(final LogicalOperator connectionOperator) {
        m_connectionOperator = connectionOperator;
    }

    /**
     * Gets all conditions in the group.
     *
     * @return the conditions
     */
    public List<ConditionUI> getConditions() {
        return m_defaultConditions;
    }

    /**
     * Adds a condition to the group.
     *
     * @param condition the {@link ConditionUI} to add
     */
    public void add(final ConditionUI condition) {
        super.add(condition);
        m_defaultConditions.add(condition);
    }

    /**
     * Removes the condition only from the list. In the tree the condition is there in the different place.
     *
     * @param condition the condition to remove from the list
     */
    public void removeCondition(final ConditionUI condition) {
        m_defaultConditions.remove(condition);
    }

    @Override
    public boolean isGroup() {
        return true;
    }

    @Override
    public String toString() {
        return getConnectionOperator().toString();
    }

    @Override
    public TreeNode getParent() {
        return super.getParent();
    }

    @Override
    public void saveSettings(final ConfigWO settings) {
        final Config config = settings.addConfig(m_name);
        config.addString(CFG_CONNECTION_OPERATOR, m_connectionOperator.toString());
        config.addBoolean(CFG_GROUP, isGroup());
        m_defaultConditions.stream().forEach(p -> p.saveSettings(config));
    }

    @Override
    public void validateSettings(final ConfigRO settings, final ConditionFilterRegistry conditionFilterRegistry,
        final TypeValidatorRegistry typeValidatorRegistry) throws InvalidSettingsException {

        LogicalOperator.valueOf(settings.getString(CFG_CONNECTION_OPERATOR));

        if (settings.getChildCount() > 0) {
            for (int i = 2; i < settings.getChildCount(); i++) {
                final NodeSettingsRO child = (NodeSettingsRO)settings.getChildAt(i);
                final ConditionUI element = getCondition(child);
                element.validateSettings(child, conditionFilterRegistry, typeValidatorRegistry);
                add(element);
            }

            if (m_defaultConditions.size() < 2) {
                throw new InvalidSettingsException("Child count is less than 2 for connection.");
            }
        }

    }

    @Override
    public void loadSettings(final ConfigRO settings, final ConditionFilterRegistry conditionFilterRegistry)
        throws InvalidSettingsException {

        m_connectionOperator = LogicalOperator.valueOf(settings.getString(CFG_CONNECTION_OPERATOR));

        if (settings.getChildCount() > 0) {
            for (int i = 2; i < settings.getChildCount(); i++) {
                final NodeSettingsRO child = (NodeSettingsRO)settings.getChildAt(i);
                final ConditionUI element = getCondition(child);
                element.loadSettings(child, conditionFilterRegistry);
                add(element);
            }
        }
    }

    private static ConditionUI getCondition(final NodeSettingsRO child) throws InvalidSettingsException {
        if (child.getBoolean(CFG_GROUP)) {
            return new ConditionGroupUI(child.getKey());
        } else {
            return new ConditionElementUI(child.getKey());
        }
    }

}
