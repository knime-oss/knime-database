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
 *   Jan 08, 2019 (Noemi_Balassa): created
 */
package org.knime.node.workflow.migration;

import static java.util.Objects.requireNonNull;
import static org.apache.commons.lang3.StringUtils.isBlank;
import static org.knime.node.workflow.migration.model.MigrationNode.CONFIGURATION_KEY_VARIABLE_EXPOSED;
import static org.knime.node.workflow.migration.model.MigrationNode.CONFIGURATION_KEY_VARIABLE_USED;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.config.base.AbstractConfigEntry;
import org.knime.core.node.config.base.ConfigBase;
import org.knime.core.node.config.base.ConfigBooleanEntry;
import org.knime.core.node.config.base.ConfigByteEntry;
import org.knime.core.node.config.base.ConfigCharEntry;
import org.knime.core.node.config.base.ConfigDoubleEntry;
import org.knime.core.node.config.base.ConfigEntries;
import org.knime.core.node.config.base.ConfigFloatEntry;
import org.knime.core.node.config.base.ConfigIntEntry;
import org.knime.core.node.config.base.ConfigLongEntry;
import org.knime.core.node.config.base.ConfigPasswordEntry;
import org.knime.core.node.config.base.ConfigShortEntry;
import org.knime.core.node.config.base.ConfigStringEntry;
import org.knime.node.workflow.migration.model.MigrationNode;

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

        private DestinationSelectorMode m_mode;

        private final ArrayList<String> m_sourceKeys = new ArrayList<>();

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
            final DestinationSelectorMode mode = m_mode;
            if (mode == null) {
                throw new IllegalStateException("Mode has not been set.");
            }
            final NodeSettings destinationSettings;
            final NodeSettings sourceSettings;
            switch (mode) {
                case MISCELLANEOUS:
                    destinationSettings = m_destinationMiscellaneousSettings;
                    sourceSettings = m_sourceMiscellaneousSettings;
                    break;
                case MODEL:
                    destinationSettings = m_destinationModelSettings;
                    sourceSettings = m_sourceModelSettings;
                    break;
                case VARIABLE:
                    destinationSettings = m_destinationVariableSettings;
                    sourceSettings = m_sourceVariableSettings;
                    break;
                default:
                    throw new IllegalStateException("Unhandled mode: " + mode);
            }
            final boolean variable = mode == DestinationSelectorMode.VARIABLE;
            final Optional<AbstractConfigEntry> sourceEntry = getEntry(sourceSettings, m_sourceKeys);
            if (!sourceEntry.isPresent()) {
                // Source not found.
                return;
            }
            final List<String> destinationKeys = m_destinationKeys;
            final int destinationKeyCount = destinationKeys.size();
            final int parentCount = destinationKeyCount - (variable ? 0 : 1);
            final NodeSettings parentSettings = parentCount > 0 ? createParents(destinationSettings,
                variable ? destinationKeys : destinationKeys.subList(0, parentCount)) : destinationSettings;
            if (variable) {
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
                DEFAULT_SETTINGS_ENTRY_MIGRATION_HANDLER.handle(sourceEntry.get(), parentSettings,
                    destinationKeys.get(destinationKeyCount - 1));
            }
        }

        private NodeSettings createParents(final NodeSettings settings, final List<String> keys)
            throws MigrationException {
            NodeSettings parent = requireNonNull(settings, "settings");
            for (final String key : requireNonNull(keys, "keys")) {
                try {
                    parent = parent.containsKey(key) ? parent.getNodeSettings(key)
                        : (NodeSettings)parent.addNodeSettings(key);
                } catch (final InvalidSettingsException settingsException) {
                    throw new MigrationException(settingsException);
                }
            }
            return parent;
        }

        private Optional<AbstractConfigEntry> getEntry(final NodeSettings settings, final List<String> keys) {
            AbstractConfigEntry entry = requireNonNull(settings, "settings");
            for (final String key : requireNonNull(keys, "keys")) {
                if (entry.getType() != ConfigEntries.config) {
                    return Optional.empty();
                }
                entry = ((ConfigBase)entry).getEntry(key);
                if (entry == null) {
                    return Optional.empty();
                }
            }
            return Optional.of(entry);
        }

        private void reset() {
            m_destinationKeys.clear();
            m_mode = null;
            m_sourceKeys.clear();
        }
    }

    /**
     * Represents a function that handles the migration of a node setting entry to a new parent.
     *
     * @author Noemi Balassa
     */
    @FunctionalInterface
    public interface SettingsEntryMigrationHandler {
        /**
         * Handles the migration (copying) of a node settings entry to a new parent.
         *
         * @param sourceEntry the entry to migrate.
         * @param destinationParent the parent to add the migrated entry to.
         * @param destinationKey the key for the migrated entry to be identified by.
         * @throws MigrationException if an error occurs during the operation.
         */
        void handle(AbstractConfigEntry sourceEntry, NodeSettings destinationParent, String destinationKey)
            throws MigrationException;
    }

    private enum DestinationSelectorMode {
            MISCELLANEOUS, MODEL, VARIABLE
    }

    private static final SettingsEntryMigrationHandler DEFAULT_SETTINGS_ENTRY_MIGRATION_HANDLER =
        (sourceEntry, destinationParent, destinationKey) -> {
            final AbstractConfigEntry destinationEntry;
            // ConfigEntries::createEntry is not visible.
            switch (sourceEntry.getType()) {
                case xboolean:
                    destinationEntry = new ConfigBooleanEntry(destinationKey, sourceEntry.toStringValue());
                    break;
                case xbyte:
                    destinationEntry = new ConfigByteEntry(destinationKey, sourceEntry.toStringValue());
                    break;
                case xchar:
                    destinationEntry = new ConfigCharEntry(destinationKey, sourceEntry.toStringValue());
                    break;
                case xdouble:
                    destinationEntry = new ConfigDoubleEntry(destinationKey, sourceEntry.toStringValue());
                    break;
                case xfloat:
                    destinationEntry = new ConfigFloatEntry(destinationKey, sourceEntry.toStringValue());
                    break;
                case xint:
                    destinationEntry = new ConfigIntEntry(destinationKey, sourceEntry.toStringValue());
                    break;
                case xlong:
                    destinationEntry = new ConfigLongEntry(destinationKey, sourceEntry.toStringValue());
                    break;
                case xpassword:
                    destinationEntry = new ConfigPasswordEntry(destinationKey, sourceEntry.toStringValue());
                    break;
                case xshort:
                    destinationEntry = new ConfigShortEntry(destinationKey, sourceEntry.toStringValue());
                    break;
                case xstring:
                    destinationEntry = new ConfigStringEntry(destinationKey, sourceEntry.toStringValue());
                    break;
                default:
                    throw new MigrationException("Unsupported node setting entry type: " + sourceEntry.getType());
            }
            destinationParent.addEntry(destinationEntry);
        };

    private static void addNonNullKeys(final ArrayList<String> list, final String key, final String... keys) {
        if (isBlank(requireNonNull(key, "key"))) {
            throw new IllegalArgumentException("key must not be empty or whitespace only.");
        }
        list.add(key);
        final int keyCount = requireNonNull(keys, "keys").length;
        list.ensureCapacity(keyCount + 1);
        for (int i = 0; i < keyCount; ++i) {
            final int index = i;
            final String additionalKey = keys[index];
            if (isBlank(requireNonNull(additionalKey, () -> "keys[" + index + ']'))) {
                throw new IllegalArgumentException("keys[" + index + "] must not be empty or whitespace only.");
            }
            list.add(additionalKey);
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
     * Begins copying a miscellaneous node setting identified by the keys.
     *
     * @param key the first key that identifies the node setting to copy.
     * @param keys subsequent optional keys required to identify the node setting to copy.
     * @return a {@link DestinationSelector} capable of finishing the copy operation when the destination is selected.
     */
    public DestinationSelector copyMiscellaneousSetting(final String key, final String... keys) {
        final DestinationSelector destinationSelector = m_destinationSelector;
        destinationSelector.reset();
        addNonNullKeys(destinationSelector.m_sourceKeys, key, keys);
        destinationSelector.m_mode = DestinationSelectorMode.MISCELLANEOUS;
        return destinationSelector;
    }

    /**
     * Begins copying a node model setting identified by the keys.
     *
     * @param key the first key that identifies the node setting to copy.
     * @param keys subsequent optional keys required to identify the node setting to copy.
     * @return a {@link DestinationSelector} capable of finishing the copy operation when the destination is selected.
     */
    public DestinationSelector copyModelSetting(final String key, final String... keys) {
        final DestinationSelector destinationSelector = m_destinationSelector;
        destinationSelector.reset();
        addNonNullKeys(destinationSelector.m_sourceKeys, key, keys);
        destinationSelector.m_mode = DestinationSelectorMode.MODEL;
        return destinationSelector;
    }

    /**
     * Begins copying the node variable settings identified by the keys.
     *
     * @param key the first key that identifies the variable node settings to copy.
     * @param keys subsequent optional keys required to identify the variable node settings to copy.
     * @return a {@link DestinationSelector} capable of finishing the copy operation when the destination is selected.
     */
    public DestinationSelector copyVariableSettings(final String key, final String... keys) {
        final DestinationSelector destinationSelector = m_destinationSelector;
        destinationSelector.reset();
        addNonNullKeys(destinationSelector.m_sourceKeys, key, keys);
        destinationSelector.m_mode = DestinationSelectorMode.VARIABLE;
        return destinationSelector;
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
     * Gets the migration node that contains the original node which is the source of node settings.
     *
     * @return a {@link MigrationNode} object.
     */
    public MigrationNode getSourceNode() {
        return m_sourceNode;
    }
}
