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

package org.knime.node.workflow.migration.util;

import static java.util.Objects.requireNonNull;

import java.util.List;
import java.util.Optional;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.config.base.AbstractConfigEntry;
import org.knime.core.node.config.base.ConfigBase;
import org.knime.core.node.config.base.ConfigEntries;
import org.knime.node.workflow.migration.MigrationException;

/**
 * Static utility methods for working with node settings.
 *
 * @author Noemi Balassa
 */
public final class NodeSettingsMigrationUtilities {
    /**
     * A mapping function that converts camel case strings to all caps strings.
     */
    public static final ThrowingFunction<String, String, MigrationException> CAMEL_CASE_TO_ALL_CAPS_STRING_MAPPER =
        t -> {
            final StringBuilder allCaps = new StringBuilder();
            for (int i = 0; i < t.length(); i++) {
                final char currentChar = t.charAt(i);
                if (i > 0 && Character.isUpperCase(currentChar)) {
                    allCaps.append("_");
                }
                allCaps.append(Character.toUpperCase(currentChar));
            }
            return allCaps.toString();
        };

    /**
     * Adds a new {@link NodeSettings} object identified by the given key, or gets the already existing one.
     *
     * @param parent the {@link NodeSettings} object to add a new instance to, or get the existing instance from.
     * @param key the identifier of the {@link NodeSettings} to be created, or returned if found.
     * @return a {@link NodeSettings} object identified by {@code key} and contained by {@code parent}.
     * @throws MigrationException if an error occurs during the operation.
     * @throws NullPointerException if {@code parent} or {@code key} is {@code null}.
     */
    public static NodeSettings addOrGetNodeSettings(final NodeSettings parent, final String key)
        throws MigrationException {
        if (requireNonNull(parent, "parent").containsKey(requireNonNull(key, "key"))) {
            try {
                return parent.getNodeSettings(key);
            } catch (final InvalidSettingsException settingsException) {
                throw new MigrationException(settingsException);
            }
        }
        return (NodeSettings)parent.addNodeSettings(key);
    }

    /**
     * Creates a node settings object, and all of its non-existing parents within an existing node settings object.
     *
     * @param settings the node settings to add the new settings object to.
     * @param keys the keys that identify the new object within the node settings.
     * @return a {@link NodeSettings} object.
     * @throws MigrationException if an error occurs during the operation.
     */
    public static NodeSettings createNodeSettings(final NodeSettings settings, final List<String> keys)
        throws MigrationException {
        NodeSettings parent = requireNonNull(settings, "settings");
        for (final String key : requireNonNull(keys, "keys")) {
            try {
                parent =
                    parent.containsKey(key) ? parent.getNodeSettings(key) : (NodeSettings)parent.addNodeSettings(key);
            } catch (final InvalidSettingsException settingsException) {
                throw new MigrationException(settingsException);
            }
        }
        return parent;
    }

    /**
     * Gets a node settings entry if it is present.
     *
     * @param settings the node settings to get the entry from.
     * @param keys the keys that identify the entry within the node settings.
     * @return an {@link Optional} {@link AbstractConfigEntry} object, {@linkplain Optional#empty() empty} if the entry
     *         could not be found.
     */
    public static Optional<AbstractConfigEntry> getNodeSettingsEntry(final NodeSettings settings,
        final List<String> keys) {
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

    /**
     * Gets a new {@link NodeSettings} object identified by the given keys, adding it if it does not already exist.
     *
     * @param settings the {@link NodeSettings} object to get the specified instance from, or add it to.
     * @param key the first key that identifies the node settings to get or add.
     * @param keys subsequent optional keys required to identify the node settings to get or add.
     * @return a {@link NodeSettings} object identified by {@code key} and {@code keys}, contained by {@code settings}.
     * @throws MigrationException if an error occurs during the operation.
     * @throws NullPointerException if {@code settings}, {@code key}, {@code keys}, or any element of {@code keys} is
     *             {@code null}.
     */
    public static NodeSettingsWO getOrAddNodeSettings(final NodeSettingsWO settings, final String key,
        final String... keys) throws MigrationException {
        if (!(requireNonNull(settings, "settings") instanceof NodeSettings)) {
            throw new IllegalArgumentException("settings cannot be cast NodeSettings.");
        }
        NodeSettings parent = (NodeSettings)settings;
        try {
            parent = parent.containsKey(requireNonNull(key, "key")) ? parent.getNodeSettings(key)
                : (NodeSettings)parent.addNodeSettings(key);
            final int subsequentKeyCount = requireNonNull(keys, "keys").length;
            for (int i = 0; i < subsequentKeyCount; ++i) {
                final String subsequentKey = keys[i];
                if (subsequentKey == null) {
                    throw new NullPointerException("keys[" + i + ']');
                }
                parent = parent.containsKey(subsequentKey) ? parent.getNodeSettings(subsequentKey)
                    : (NodeSettings)parent.addNodeSettings(subsequentKey);
            }
        } catch (final InvalidSettingsException settingsException) {
            throw new MigrationException(settingsException);
        }
        return parent;
    }

    private NodeSettingsMigrationUtilities() {
        throw new UnsupportedOperationException();
    }
}
