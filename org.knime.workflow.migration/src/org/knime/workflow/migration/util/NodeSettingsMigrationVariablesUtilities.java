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
 *   May 19, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.workflow.migration.util;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.config.Config;
import org.knime.core.node.config.ConfigWO;

/**
 * Static utility methods for working with node settings variables.
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 */
public final class NodeSettingsMigrationVariablesUtilities {

    /**
     * Key for the variables config.
     */
    public static final String VARIABLE_KEY = "variables";

    /**
     * Key for the variable tree config.
     */
    public static final String VARIABLE_TREE_KEY = "tree";

    /**
     * Key for the variable settings version.
     */
    public static final String VARIABLE_VERSION_KEY = "version";

    /**
     * Current variable version value.
     */
    public static final String VARIABLE_VERSION = "V_2019_09_13";

    /**
     * Key for the used variable value.
     */
    public static final String USED_VARIABLE_KEY = "used_variable";

    /**
     * Key for the exposed variable value.
     */
    public static final String EXPOSED_VARIABLE_KEY = "exposed_variable";

    /**
     * Copies an old flow variable to a new settings under the specified key. Flawed value will not be copied.
     *
     * @param newVariableTree settings to add variable to
     * @param key of the variable
     * @param oldVariable to copy from
     * @throws InvalidSettingsException
     */
    public static void copyFlowVariable(final NodeSettingsWO newVariableTree, final String key,
        final Config oldVariable) throws InvalidSettingsException {
        final var config = newVariableTree.addConfig(key);
        config.addString(USED_VARIABLE_KEY, oldVariable.getString(USED_VARIABLE_KEY));
        config.addString(EXPOSED_VARIABLE_KEY, oldVariable.getString(EXPOSED_VARIABLE_KEY));
    }

    /**
     * Creates a new variable settings.
     *
     * @param settings to add variable to
     * @param key to use
     * @param variableName name of the variable
     */
    public static void addFlowVariable(final ConfigWO settings, final String key, final String variableName) {
        final var config = settings.addConfig(key);
        config.addString(USED_VARIABLE_KEY, variableName);
        config.addString(EXPOSED_VARIABLE_KEY, null);
    }

    /**
     * @return A NodeSettings for Variables with version specified.
     */
    public static NodeSettings createVariableSettings() {
        final NodeSettings newVariableSettings = new NodeSettings(VARIABLE_KEY);
        newVariableSettings.addString(VARIABLE_VERSION_KEY, VARIABLE_VERSION);
        return newVariableSettings;
    }

    /**
     * @param settings of the variables
     * @return a new node settings for the tree
     */
    public static NodeSettingsWO createTree(final NodeSettings settings) {
        return settings.addNodeSettings(VARIABLE_TREE_KEY);
    }

    private NodeSettingsMigrationVariablesUtilities() {
        throw new UnsupportedOperationException();
    }
}
