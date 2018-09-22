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
 *   Aug 29, 2018 (Noemi_Balassa): created
 */
package org.knime.database.attribute;

import java.io.Serializable;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiPredicate;

import org.knime.core.node.NodeLogger;
import org.knime.database.util.DerivableProperties;
import org.knime.database.util.DerivableProperties.ValueType;
import org.osgi.service.prefs.BackingStoreException;
import org.osgi.service.prefs.Preferences;

/**
 * Static utility methods for managing {@linkplain Attribute attributes}.
 *
 * @author Noemi Balassa
 */
public final class Attributes {
    private static class EntryKeyMatcherDefinition<T extends Serializable> {
        private final BiPredicate<T, String> m_predicate;

        private final Class<T> m_type;

        EntryKeyMatcherDefinition(final Class<T> type, final BiPredicate<T, String> predicate) {
            m_type = Objects.requireNonNull(type, "type");
            m_predicate = Objects.requireNonNull(predicate, "predicate");
        }

        Class<T> getType() {
            return m_type;
        }

        BiPredicate<T, String> getPredicate() {
            return m_predicate;
        }

        <V extends Serializable> boolean test(final V value, final String key) {
            return m_predicate.test(m_type.cast(value), key);
        }
    }

    private static class KeySetLoaderDefinition<T extends Serializable> extends LoaderDefinition<T, Set<String>> {
        KeySetLoaderDefinition(final Class<T> type, final PreferencesLoader<Set<String>> loadMethod) {
            super(type, loadMethod);
        }
    }

    private abstract static class LoaderDefinition<T extends Serializable, R> {
        private final PreferencesLoader<? extends R> m_loadMethod;

        private final Class<T> m_type;

        private final String m_typeName;

        LoaderDefinition(final Class<T> type, final PreferencesLoader<? extends R> loadMethod) {
            m_type = Objects.requireNonNull(type, "type");
            m_typeName = type.getTypeName();
            m_loadMethod = Objects.requireNonNull(loadMethod, "loadMethod");
        }

        R load(final Preferences preferences, final String key) throws BackingStoreException {
            return m_loadMethod.apply(preferences, key);
        }

        Class<T> getType() {
            return m_type;
        }

        String getTypeName() {
            return m_typeName;
        }
    }

    @FunctionalInterface
    private interface PreferencesLoader<T> {
        T apply(Preferences preferences, String key) throws BackingStoreException;
    }

    // Definition of the decoding (load) method for a Java type stored in preferences.
    private static class TypeDecoderDefinition<T extends Serializable> extends LoaderDefinition<T, T> {
        TypeDecoderDefinition(final Class<T> type, final PreferencesLoader<? extends T> loadMethod) {
            super(type, loadMethod);
        }
    }

    private static final NodeLogger LOGGER = NodeLogger.getLogger(Attributes.class);

    private static final List<EntryKeyMatcherDefinition<?>> ENTRY_KEY_MATCHERS =
        Arrays.asList(new EntryKeyMatcherDefinition<>(DerivableProperties.class, DerivableProperties::containsKey));

    private static final List<KeySetLoaderDefinition<?>> KEY_SET_LOADERS =
        Arrays.asList(new KeySetLoaderDefinition<>(DerivableProperties.class, Attributes::getEnabledEntryKeys),
            new KeySetLoaderDefinition<Serializable>(Serializable.class, Attributes::getEnabledEntryKeys) {
                @Override
                String getTypeName() {
                    return "*";
                }
            });

    private static final List<TypeDecoderDefinition<?>> TYPE_DECODERS =
        Arrays.asList(new TypeDecoderDefinition<>(DerivableProperties.class, Attributes::getDerivableProperties));

    /**
     * Gets whether any of the attribute values in the first argument contain an entry key that matches a key from the
     * set associated with the same attribute ID in the second argument.
     *
     * @param attributeValues the attribute value mappings to be tested.
     * @param attributeEntryKeys the mapping of attribute identifiers to key sets.
     * @return {@code true} iff both arguments have values associated with the same identifier, and the value in
     *         {@code attributeValues} contains a key that is an element of the set from {@code attributeEntryKeys}.
     */
    public static boolean isEntryKeyMatching(final Map<String, ? extends Serializable> attributeValues,
        final Map<String, Set<String>> attributeEntryKeys) {
        entryLoop: for (final Map.Entry<String, ? extends Serializable> attributeValueEntry : attributeValues
            .entrySet()) {
            final Set<String> keys = attributeEntryKeys.get(attributeValueEntry.getKey());
            if (keys != null && !keys.isEmpty()) {
                final Serializable value = attributeValueEntry.getValue();
                for (final EntryKeyMatcherDefinition<?> entryKeyMatcher : ENTRY_KEY_MATCHERS) {
                    if (entryKeyMatcher.getType().isInstance(value)) {
                        for (final String key : keys) {
                            if (entryKeyMatcher.test(value, key)) {
                                return true;
                            }
                        }
                        continue entryLoop;
                    }
                }
                if (LOGGER.isDebugEnabled()) {
                    LOGGER.debugWithFormat("No entry key matcher found for attribute value type: %s",
                        value.getClass().getTypeName());
                }
            }
        }
        return false;
    }

    /**
     * Gets a mapping of attribute IDs from the first argument associated with entry keys that match keys from the set
     * associated with the same attribute ID in the second argument.
     *
     * @param attributeValues the attribute value mappings.
     * @param attributeEntryKeys the mapping of attribute identifiers to key sets.
     * @return a mapping of attribute IDs to entry key strings.
     */
    public static Map<String, Set<String>> getMatchingEntryKeys(
        final Map<String, ? extends Serializable> attributeValues, final Map<String, Set<String>> attributeEntryKeys) {
        final Map<String, Set<String>> result = new HashMap<>();
        entryLoop: for (final Map.Entry<String, ? extends Serializable> attributeValueEntry : attributeValues
            .entrySet()) {
            final String attributeId = attributeValueEntry.getKey();
            final Set<String> keys = attributeEntryKeys.get(attributeId);
            if (keys != null && !keys.isEmpty()) {
                final Serializable value = attributeValueEntry.getValue();
                for (final EntryKeyMatcherDefinition<?> entryKeyMatcher : ENTRY_KEY_MATCHERS) {
                    if (entryKeyMatcher.getType().isInstance(value)) {
                        for (final String key : keys) {
                            if (entryKeyMatcher.test(value, key)) {
                                result.computeIfAbsent(attributeId, id -> new HashSet<>()).add(key);
                            }
                        }
                        continue entryLoop;
                    }
                }
                if (LOGGER.isDebugEnabled()) {
                    LOGGER.debugWithFormat("No entry key matcher found for attribute value type: %s",
                        value.getClass().getTypeName());
                }
            }
        }
        return result.isEmpty() ? Collections.emptyMap() : Collections.unmodifiableMap(result);
    }

    /**
     * Loads a mapping from {@link Attribute} {@linkplain Attribute#getId() IDs} to key sets from an Eclipse preferences
     * object.
     *
     * @param preferences the Eclipse preferences to load from.
     * @return a mutable mapping of attribute identifiers to immutable key sets.
     * @throws NullPointerException if {@code preferences} is {@code null}.
     * @throws BackingStoreException if a backing store failure or communication error occurs.
     */
    public static Map<String, Set<String>> loadAttributeEntryKeys(final Preferences preferences)
        throws BackingStoreException {
        Objects.requireNonNull(preferences, "preferences");
        final Map<String, Set<String>> attributeEntryKeys = new HashMap<>();
        keyLoop: for (final String key : preferences.childrenNames()) {
            for (final KeySetLoaderDefinition<?> keySetLoader : KEY_SET_LOADERS) {
                if (keySetLoader.getTypeName().equals(key)) {
                    final Preferences typedPreferences = preferences.node(key);
                    for (final String attributeId : typedPreferences.childrenNames()) {
                        attributeEntryKeys.put(attributeId, keySetLoader.load(typedPreferences, attributeId));
                    }
                    continue keyLoop;
                }
            }
            LOGGER.warnWithFormat("No entry key set loader found for attribute value type in preferences: %s", key);
        }
        return attributeEntryKeys;
    }

    /**
     * Loads a mapping from {@link Attribute} {@linkplain Attribute#getId() IDs} to values from an Eclipse preferences
     * object.
     *
     * @param preferences the Eclipse preferences to load from.
     * @return a mutable mapping of attribute identifiers to values.
     * @throws NullPointerException if {@code preferences} is {@code null}.
     * @throws BackingStoreException if a backing store failure or communication error occurs.
     */
    public static Map<String, Serializable> loadAttributeValues(final Preferences preferences)
        throws BackingStoreException {
        Objects.requireNonNull(preferences, "preferences");
        final Map<String, Serializable> attributeValues = new HashMap<>();
        keyLoop: for (final String key : preferences.childrenNames()) {
            for (final TypeDecoderDefinition<?> typeDecoder : TYPE_DECODERS) {
                if (typeDecoder.getTypeName().equals(key)) {
                    final Preferences typedPreferences = preferences.node(key);
                    for (final String attributeId : typedPreferences.childrenNames()) {
                        attributeValues.put(attributeId, typeDecoder.load(typedPreferences, attributeId));
                    }
                    continue keyLoop;
                }
            }
            LOGGER.warnWithFormat("No type decoder found for loading attribute value type from preferences: %s", key);
        }
        return attributeValues;
    }

    private static DerivableProperties getDerivableProperties(final Preferences preferences, final String key)
        throws BackingStoreException {
        final Preferences propertiesPreferences = preferences.node(key);
        final String defaultTypeString = ValueType.LITERAL.name();
        final DerivableProperties properties = new DerivableProperties();
        for (final String propertyKey : propertiesPreferences.childrenNames()) {
            final Preferences propertyPreferences = propertiesPreferences.node(propertyKey);
            final String typeString = propertyPreferences.get("type", defaultTypeString);
            ValueType type;
            try {
                type = ValueType.valueOf(typeString);
            } catch (final IllegalArgumentException exception) {
                type = ValueType.LITERAL;
            }
            final String value = propertyPreferences.get("value", "");
            properties.setDerivableProperty(propertyKey, type, value);
        }
        return properties;
    }

    private static Set<String> getEnabledEntryKeys(final Preferences preferences, final String setKey)
        throws BackingStoreException {
        final Preferences setPreferences = preferences.node(setKey);
        final String[] keys = setPreferences.keys();
        if (keys.length == 0) {
            return Collections.emptySet();
        }
        final Set<String> enabledKeys = new HashSet<>();
        for (final String key : keys) {
            if (setPreferences.getBoolean(key, false)) {
                enabledKeys.add(key);
            }
        }
        return enabledKeys.isEmpty() ? Collections.emptySet() : Collections.unmodifiableSet(enabledKeys);
    }

    private Attributes() {
        throw new UnsupportedOperationException();
    }
}
