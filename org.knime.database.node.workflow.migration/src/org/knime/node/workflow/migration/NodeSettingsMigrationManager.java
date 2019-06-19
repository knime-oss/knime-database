/*
 * ------------------------------------------------------------------------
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
 * ------------------------------------------------------------------------
 */

package org.knime.node.workflow.migration;

import static java.util.Objects.requireNonNull;
import static org.apache.commons.lang3.StringUtils.isBlank;
import static org.knime.node.workflow.migration.NodeSettingsMigrationManager.DestinationSelectorMode.MANDATORY_MISCELLANEOUS;
import static org.knime.node.workflow.migration.NodeSettingsMigrationManager.DestinationSelectorMode.MANDATORY_MODEL;
import static org.knime.node.workflow.migration.NodeSettingsMigrationManager.DestinationSelectorMode.MANDATORY_VARIABLE;
import static org.knime.node.workflow.migration.NodeSettingsMigrationManager.DestinationSelectorMode.VARIABLE;
import static org.knime.node.workflow.migration.model.MigrationNode.CONFIGURATION_KEY_VARIABLE_EXPOSED;
import static org.knime.node.workflow.migration.model.MigrationNode.CONFIGURATION_KEY_VARIABLE_USED;
import static org.knime.node.workflow.migration.util.NodeSettingsMigrationUtilities.createNodeSettings;
import static org.knime.node.workflow.migration.util.NodeSettingsMigrationUtilities.getNodeSettingsEntry;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.config.base.AbstractConfigEntry;
import org.knime.core.node.config.base.ConfigEntries;
import org.knime.node.workflow.migration.model.MigrationNode;
import org.knime.node.workflow.migration.util.ThrowingFunction;

/**
 * Wrapper around an original and a new node with methods for migrating the settings between them. The original and new
 * nodes may belong to a single, or a pair of separate migration nodes.
 *
 * @author Noemi Balassa
 */
public class NodeSettingsMigrationManager {
    /**
     * Interface with methods for specifying the destination of node settings to be copied.
     *
     * @author Noemi Balassa
     */
    public class DestinationSelector {
        private final ArrayList<String> m_destinationKeys = new ArrayList<>();

        private ThrowingFunction<String, String, MigrationException> m_mapper;

        private final Collection<DestinationSelectorMode> m_modes = EnumSet.noneOf(DestinationSelectorMode.class);

        private boolean m_recursive;

        private final ArrayList<String> m_sourceKeys = new ArrayList<>();

        /**
         * Specifies a function to be applied to the setting's string value during the copy operation.
         *
         * @param mapper a function to apply to the source's string value before the typed destination setting is
         *            created.
         * @return this destination selector.
         * @throws NullPointerException if {@code mapper} is {@code null}.
         */
        public DestinationSelector map(final ThrowingFunction<String, String, MigrationException> mapper) {
            requireNonNull(mapper, "mapper");
            if (m_recursive) {
                throw new UnsupportedOperationException(
                    "The application of a mapping function is not supported when settings are copied recursively.");
            }
            final Collection<DestinationSelectorMode> modes = m_modes;
            if (modes.contains(MANDATORY_VARIABLE) || modes.contains(VARIABLE)) {
                throw new UnsupportedOperationException(
                    "The application of a mapping function is not supported when variable settings are copied.");
            }
            if (m_mapper != null) {
                throw new IllegalArgumentException("Only one mapping function may be applied to each copy operation.");
            }
            m_mapper = mapper;
            return this;
        }

        /**
         * Selects the destination of the node settings and finishes the copy operation.
         *
         * @param key the first key that identifies the destination of the node settings.
         * @param keys subsequent optional keys required to identify the destination of the node settings.
         * @return the {@link NodeSettingsMigrationManager} managing the copy operation.
         * @throws MigrationException if an error occurs during the operation.
         */
        public NodeSettingsMigrationManager to(final String key, final String... keys) throws MigrationException {
            addNonNullKeys(m_destinationKeys, key, keys);
            copySettings();
            return NodeSettingsMigrationManager.this;
        }

        /**
         * Selects the destination identified by the same keys as the source's.
         *
         * @return the {@link NodeSettingsMigrationManager} managing the copy operation.
         * @throws MigrationException if an error occurs during the operation.
         */
        public NodeSettingsMigrationManager toIdentical() throws MigrationException {
            m_destinationKeys.addAll(m_sourceKeys);
            copySettings();
            return NodeSettingsMigrationManager.this;
        }

        private void copySettings() throws MigrationException {
            for (final DestinationSelectorMode mode : m_modes) {
                copySettings(mode);
            }
        }

        private void copySettings(final DestinationSelectorMode mode) throws MigrationException {
            if (mode == null) {
                throw new IllegalStateException("Mode has not been set.");
            }
            final NodeSettings destinationSettings;
            final NodeSettings sourceSettings;
            final boolean variable;
            switch (mode) {
                case MANDATORY_MISCELLANEOUS:
                case MISCELLANEOUS:
                    destinationSettings = m_destinationMiscellaneousSettings;
                    sourceSettings = m_sourceMiscellaneousSettings;
                    variable = false;
                    break;
                case MANDATORY_MODEL:
                case MODEL:
                    destinationSettings = m_destinationModelSettings;
                    sourceSettings = m_sourceModelSettings;
                    variable = false;
                    break;
                case MANDATORY_VARIABLE:
                case VARIABLE:
                    destinationSettings = m_destinationVariableSettings;
                    sourceSettings = m_sourceVariableSettings;
                    variable = true;
                    break;
                default:
                    throw new IllegalStateException("Unhandled mode: " + mode);
            }
            final Optional<AbstractConfigEntry> sourceEntry = getNodeSettingsEntry(sourceSettings, m_sourceKeys);
            if (!sourceEntry.isPresent()) {
                if (mode.isMandatory()) {
                    throw new MigrationException("Source node setting not found: "
                        + m_sourceKeys.stream().collect(Collectors.joining(".", "\"", "\"")));
                }
                return;
            }
            final boolean recursive = m_recursive;
            if (recursive && sourceEntry.get().getType() != ConfigEntries.config) {
                throw new MigrationException("The source node setting cannot be recursively copied: "
                    + m_sourceKeys.stream().collect(Collectors.joining(".", "\"", "\"")));
            }
            final List<String> destinationKeys = m_destinationKeys;
            final int destinationKeyCount = destinationKeys.size();
            final boolean lastEntryParent = variable | recursive;
            final int parentCount = destinationKeyCount - (lastEntryParent ? 0 : 1);
            final NodeSettings parentSettings =
                parentCount > 0
                    ? createNodeSettings(destinationSettings,
                        lastEntryParent ? destinationKeys : destinationKeys.subList(0, parentCount))
                    : destinationSettings;
            if (recursive) {
                ((NodeSettings)sourceEntry.get()).copyTo(parentSettings);
            } else if (variable) {
                final NodeSettings sourceVariableSettings = (NodeSettings)sourceEntry.get();
                try {
                    if (sourceVariableSettings.containsKey(CONFIGURATION_KEY_VARIABLE_EXPOSED)) {
                        parentSettings.addString(CONFIGURATION_KEY_VARIABLE_EXPOSED,
                            sourceVariableSettings.getString(CONFIGURATION_KEY_VARIABLE_EXPOSED));
                    }
                    if (sourceVariableSettings.containsKey(CONFIGURATION_KEY_VARIABLE_USED)) {
                        parentSettings.addString(CONFIGURATION_KEY_VARIABLE_USED,
                            sourceVariableSettings.getString(CONFIGURATION_KEY_VARIABLE_USED));
                    }
                } catch (final InvalidSettingsException settingsException) {
                    throw new MigrationException(settingsException);
                }
            } else {
                final ThrowingFunction<String, String, MigrationException> mapper = m_mapper;
                DEFAULT_SETTINGS_ENTRY_MIGRATION_HANDLER.handle(sourceEntry.get(),
                    mapper == null ? IDENTITY_MAPPER : mapper, parentSettings,
                    destinationKeys.get(destinationKeyCount - 1));
            }
        }

        private void reset() {
            m_destinationKeys.clear();
            m_mapper = null;
            m_modes.clear();
            m_recursive = false;
            m_sourceKeys.clear();
        }
    }

    /**
     * The available destination selector modes.
     *
     * @author Noemi Balassa
     */
    enum DestinationSelectorMode {
            /**
             * Required miscellaneous setting.
             */
            MANDATORY_MISCELLANEOUS(true),
            /**
             * Required model setting.
             */
            MANDATORY_MODEL(true),
            /**
             * Required variable setting.
             */
            MANDATORY_VARIABLE(true),
            /**
             * Optional miscellaneous setting.
             */
            MISCELLANEOUS,
            /**
             * Optional model setting.
             */
            MODEL,
            /**
             * Optional variable setting.
             */
            VARIABLE;

        private final boolean m_mandatory;

        /**
         * Constructs a {@link DestinationSelectorMode}.
         */
        DestinationSelectorMode() {
            this(false);
        }

        /**
         * Constructs a {@link DestinationSelectorMode}.
         *
         * @param mandatory the indicator of whether the source is required to contain a value of the specified setting.
         */
        DestinationSelectorMode(final boolean mandatory) {
            m_mandatory = mandatory;
        }

        /**
         * Gets whether the source is required to contain a value of the specified setting.
         *
         * @return {@code true} iff the source is required to contain a value of the specified setting.
         */
        public boolean isMandatory() {
            return m_mandatory;
        }
    }

    /**
     * Represents a function that handles the migration of a node setting entry to a new parent.
     *
     * @author Noemi Balassa
     */
    @FunctionalInterface
    private interface SettingsEntryMigrationHandler {
        /**
         * Handles the migration (copying) of a node settings entry to a new parent.
         *
         * @param sourceEntry the entry to migrate.
         * @param mapper a function to apply to the source's string value before the typed destination setting is
         *            created. Never {@code null}.
         * @param destinationParent the parent to add the migrated entry to.
         * @param destinationKey the key for the migrated entry to be identified by.
         * @throws MigrationException if an error occurs during the operation.
         */
        void handle(AbstractConfigEntry sourceEntry, ThrowingFunction<String, String, MigrationException> mapper,
            NodeSettings destinationParent, String destinationKey) throws MigrationException;
    }

    private static final SettingsEntryMigrationHandler DEFAULT_SETTINGS_ENTRY_MIGRATION_HANDLER =
        (sourceEntry, mapper, destinationParent, destinationKey) -> {
            final AbstractConfigEntry destinationEntry;
            try {
                destinationEntry =
                    sourceEntry.getType().createEntry(destinationKey, mapper.apply(sourceEntry.toStringValue()));
            } catch (final UnsupportedOperationException exception) {
                throw new MigrationException("Unsupported node setting entry type: " + sourceEntry.getType(),
                    exception);
            }
            destinationParent.addEntry(destinationEntry);
        };

    private static final ThrowingFunction<String, String, MigrationException> IDENTITY_MAPPER = value -> value;

    private static void addNonNullKeys(final ArrayList<String> list, final String key, final String... keys) {
        if (isBlank(requireNonNull(key, "key"))) {
            throw new IllegalArgumentException("key must not be empty or whitespace only.");
        }
        final int keyCount = requireNonNull(keys, "keys").length;
        list.ensureCapacity(keyCount + 1);
        list.add(key);
        addNonNullKeys(list, keys);
    }

    private static void addNonNullKeys(final ArrayList<String> list, final String... keys) {
        final int keyCount = requireNonNull(keys, "keys").length;
        list.ensureCapacity(keyCount);
        for (int i = 0; i < keyCount; ++i) {
            final int index = i;
            final String key = keys[index];
            if (isBlank(requireNonNull(key, () -> "keys[" + index + ']'))) {
                throw new IllegalArgumentException("keys[" + index + "] must not be empty or whitespace only.");
            }
            list.add(key);
        }
    }

    private final NodeSettings m_destinationMiscellaneousSettings;

    private final NodeSettings m_destinationModelSettings;

    private final MigrationNode m_destinationNode;

    private final NodeSettings m_destinationVariableSettings;

    private final DestinationSelector m_destinationSelector = new DestinationSelector();

    private final NodeSettings m_sourceMiscellaneousSettings;

    private final NodeSettings m_sourceModelSettings;

    private final MigrationNode m_sourceNode;

    private final NodeSettings m_sourceVariableSettings;

    /**
     * Constructs a {@link NodeSettingsMigrationManager}.
     *
     * @param sourceNode the node to migrate settings from.
     * @param destinationNode the node to migrate settings to.
     * @param rule the migration rule to handle the new node settings with.
     * @throws MigrationException if an error occurs during the operation.
     * @throws NullPointerException if {@code sourceNode}, {@code destinationNode}, or {@code rule} is {@code null}.
     */
    NodeSettingsMigrationManager(final MigrationNode sourceNode, final MigrationNode destinationNode,
        final NodeMigrationRule rule) throws MigrationException {
        m_sourceNode = requireNonNull(sourceNode, "sourceNode");
        m_destinationNode = requireNonNull(destinationNode, "destinationNode");
        m_destinationMiscellaneousSettings =
            (NodeSettings)requireNonNull(rule, "rule").getNewNodeMiscellaneousSettings(destinationNode);
        m_destinationModelSettings = (NodeSettings)rule.getNewNodeModelSettings(destinationNode);
        m_destinationVariableSettings = (NodeSettings)rule.getNewNodeVariableSettings(destinationNode);
        m_sourceMiscellaneousSettings = (NodeSettings)destinationNode.getOriginalNodeMiscellaneousSettings();
        m_sourceModelSettings = (NodeSettings)destinationNode.getOriginalNodeModelSettings();
        m_sourceVariableSettings = (NodeSettings)destinationNode.getOriginalNodeVariableSettings();
    }

    /**
     * Begins copying a miscellaneous node setting identified by the keys and all of its sub-settings. If the
     * miscellaneous setting is not found, the finishing method will throws an exception.
     *
     * @param keys optional keys that identify the node setting to copy. If there are no keys, all the miscellaneous
     *            settings will be copied.
     * @return a {@link DestinationSelector} capable of finishing the copy operation when the destination is selected.
     */
    public DestinationSelector copyAllMiscellaneousSettings(final String... keys) {
        final DestinationSelector destinationSelector = m_destinationSelector;
        destinationSelector.reset();
        addNonNullKeys(destinationSelector.m_sourceKeys, keys);
        destinationSelector.m_modes.add(MANDATORY_MISCELLANEOUS);
        destinationSelector.m_recursive = true;
        return destinationSelector;
    }

    /**
     * Begins copying a node model setting identified by the keys and all of its sub-settings. If the model setting is
     * not found, the finishing method will throws an exception.
     *
     * @param keys optional keys that to identify the node setting to copy. If there are no keys, all the model settings
     *            will be copied.
     * @return a {@link DestinationSelector} capable of finishing the copy operation when the destination is selected.
     */
    public DestinationSelector copyAllModelSettings(final String... keys) {
        final DestinationSelector destinationSelector = m_destinationSelector;
        destinationSelector.reset();
        addNonNullKeys(destinationSelector.m_sourceKeys, keys);
        destinationSelector.m_modes.add(MANDATORY_MODEL);
        destinationSelector.m_recursive = true;
        return destinationSelector;
    }

    /**
     * Begins copying a node model setting identified by the keys, the corresponding variable setting, and all of their
     * sub-settings. If the model setting is not found, the finishing method will throws an exception. If corresponding
     * variable settings are not found, the finishing method will have no effect on the variable settings of the
     * destination.
     *
     * @param keys optional keys that identify the node setting to copy. If there are no keys, all the model and
     *            variable settings will be copied.
     * @return a {@link DestinationSelector} capable of finishing the copy operation when the destination is selected.
     */
    public DestinationSelector copyAllModelAndOptionalVariableSettings(final String... keys) {
        final DestinationSelector destinationSelector = m_destinationSelector;
        destinationSelector.reset();
        addNonNullKeys(destinationSelector.m_sourceKeys, keys);
        destinationSelector.m_modes.add(MANDATORY_MODEL);
        destinationSelector.m_modes.add(VARIABLE);
        destinationSelector.m_recursive = true;
        return destinationSelector;
    }

    /**
     * Begins copying a node variable setting identified by the keys and all of its sub-settings. If the variable
     * setting is not found, the finishing method will throws an exception.
     *
     * @param keys optional keys that identify the variable node setting to copy. If there are no keys, all the variable
     *            settings will be copied.
     * @return a {@link DestinationSelector} capable of finishing the copy operation when the destination is selected.
     */
    public DestinationSelector copyAllVariableSettings(final String... keys) {
        final DestinationSelector destinationSelector = m_destinationSelector;
        destinationSelector.reset();
        addNonNullKeys(destinationSelector.m_sourceKeys, keys);
        destinationSelector.m_modes.add(MANDATORY_VARIABLE);
        destinationSelector.m_recursive = true;
        return destinationSelector;
    }

    /**
     * Begins copying a node variable setting identified by the keys and all of its sub-settings. If the variable
     * setting is not found, the finishing method will have no effect.
     *
     * @param key the first key that identifies the variable node settings to copy.
     * @param keys subsequent optional keys required to identify the variable node settings to copy.
     * @return a {@link DestinationSelector} capable of finishing the copy operation when the destination is selected.
     */
    public DestinationSelector copyAllOptionalVariableSettings(final String key, final String... keys) {
        final DestinationSelector destinationSelector = m_destinationSelector;
        destinationSelector.reset();
        addNonNullKeys(destinationSelector.m_sourceKeys, key, keys);
        destinationSelector.m_modes.add(VARIABLE);
        destinationSelector.m_recursive = true;
        return destinationSelector;
    }

    /**
     * Begins copying a miscellaneous node setting identified by the keys. If the miscellaneous setting is not found,
     * the finishing method will throws an exception.
     *
     * @param key the first key that identifies the node setting to copy.
     * @param keys subsequent optional keys required to identify the node setting to copy.
     * @return a {@link DestinationSelector} capable of finishing the copy operation when the destination is selected.
     */
    public DestinationSelector copyMiscellaneousSetting(final String key, final String... keys) {
        final DestinationSelector destinationSelector = m_destinationSelector;
        destinationSelector.reset();
        addNonNullKeys(destinationSelector.m_sourceKeys, key, keys);
        destinationSelector.m_modes.add(MANDATORY_MISCELLANEOUS);
        return destinationSelector;
    }

    /**
     * Begins copying a node model setting identified by the keys. If the model setting is not found, the finishing
     * method will throws an exception.
     *
     * @param key the first key that identifies the node setting to copy.
     * @param keys subsequent optional keys required to identify the node setting to copy.
     * @return a {@link DestinationSelector} capable of finishing the copy operation when the destination is selected.
     */
    public DestinationSelector copyModelSetting(final String key, final String... keys) {
        final DestinationSelector destinationSelector = m_destinationSelector;
        destinationSelector.reset();
        addNonNullKeys(destinationSelector.m_sourceKeys, key, keys);
        destinationSelector.m_modes.add(MANDATORY_MODEL);
        return destinationSelector;
    }

    /**
     * Begins copying a node model setting and the corresponding variable setting, both identified by the same keys. If
     * the model setting is not found, the finishing method will throws an exception. If corresponding variable settings
     * are not found, the finishing method will have no effect on the variable settings of the destination.
     *
     * @param key the first key that identifies the node setting to copy.
     * @param keys subsequent optional keys required to identify the node setting to copy.
     * @return a {@link DestinationSelector} capable of finishing the copy operation when the destination is selected.
     */
    public DestinationSelector copyModelAndOptionalVariableSettings(final String key, final String... keys) {
        final DestinationSelector destinationSelector = m_destinationSelector;
        destinationSelector.reset();
        addNonNullKeys(destinationSelector.m_sourceKeys, key, keys);
        destinationSelector.m_modes.add(MANDATORY_MODEL);
        destinationSelector.m_modes.add(VARIABLE);
        return destinationSelector;
    }

    /**
     * Begins copying the node variable settings identified by the keys. If the variable settings are not found, the
     * finishing method will throws an exception.
     *
     * @param key the first key that identifies the variable node settings to copy.
     * @param keys subsequent optional keys required to identify the variable node settings to copy.
     * @return a {@link DestinationSelector} capable of finishing the copy operation when the destination is selected.
     */
    public DestinationSelector copyVariableSettings(final String key, final String... keys) {
        final DestinationSelector destinationSelector = m_destinationSelector;
        destinationSelector.reset();
        addNonNullKeys(destinationSelector.m_sourceKeys, key, keys);
        destinationSelector.m_modes.add(MANDATORY_VARIABLE);
        return destinationSelector;
    }

    /**
     * Begins copying the node variable settings identified by the keys. If the variable settings are not found, the
     * finishing method will have no effect.
     *
     * @param key the first key that identifies the variable node settings to copy.
     * @param keys subsequent optional keys required to identify the variable node settings to copy.
     * @return a {@link DestinationSelector} capable of finishing the copy operation when the destination is selected.
     */
    public DestinationSelector copyOptionalVariableSettings(final String key, final String... keys) {
        final DestinationSelector destinationSelector = m_destinationSelector;
        destinationSelector.reset();
        addNonNullKeys(destinationSelector.m_sourceKeys, key, keys);
        destinationSelector.m_modes.add(VARIABLE);
        return destinationSelector;
    }

    /**
     * Gets the modifiable miscellaneous settings of the new node.
     *
     * @return a {@link NodeSettingsWO} object.
     */
    public NodeSettingsWO getDestinationMiscellaneousSettings() {
        return m_destinationMiscellaneousSettings;
    }

    /**
     * Gets the modifiable model settings of the new node.
     *
     * @return a {@link NodeSettingsWO} object.
     */
    public NodeSettingsWO getDestinationModelSettings() {
        return m_destinationModelSettings;
    }

    /**
     * Gets the migration node that contains the new node which is the destination of node settings.
     *
     * @return a {@link MigrationNode} object.
     */
    public MigrationNode getDestinationNode() {
        return m_destinationNode;
    }

    /**
     * Gets the modifiable variable settings of the new node.
     *
     * @return a {@link NodeSettingsWO} object.
     */
    public NodeSettingsWO getDestinationVariableSettings() {
        return m_destinationVariableSettings;
    }

    /**
     * Gets the read-only miscellaneous settings of the original node.
     *
     * @return a {@link NodeSettingsRO} object.
     */
    public NodeSettingsRO getSourceMiscellaneousSettings() {
        return m_sourceMiscellaneousSettings;
    }

    /**
     * Gets the read-only model settings of the original node.
     *
     * @return a {@link NodeSettingsRO} object.
     */
    public NodeSettingsRO getSourceModelSettings() {
        return m_sourceModelSettings;
    }

    /**
     * Gets the migration node that contains the original node which is the source of node settings.
     *
     * @return a {@link MigrationNode} object.
     */
    public MigrationNode getSourceNode() {
        return m_sourceNode;
    }

    /**
     * Gets the read-only variable settings of the original node.
     *
     * @return a {@link NodeSettingsRO} object.
     */
    public NodeSettingsRO getSourceVariableSettings() {
        return m_destinationVariableSettings;
    }
}
