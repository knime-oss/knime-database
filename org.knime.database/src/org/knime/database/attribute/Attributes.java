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

package org.knime.database.attribute;

import static java.util.Arrays.asList;
import static java.util.Collections.emptyMap;
import static java.util.Collections.emptySet;
import static java.util.Collections.unmodifiableMap;
import static java.util.Collections.unmodifiableSet;
import static java.util.Locale.ENGLISH;
import static java.util.Objects.requireNonNull;

import java.io.Serializable;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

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
    private static class EntryKeyMatcher<T extends Serializable> {
        private static final Optional<Set<String>> EMPTY_STRING_SET = Optional.of(emptySet());

        private final Function<T, Set<String>> m_keyFuntion;

        private final Function<T, Set<String>> m_lowerCaseKeyFuntion;

        private final Class<T> m_type;

        EntryKeyMatcher(final Class<T> type, final Function<T, Set<String>> keyFunction,
            final Function<T, Set<String>> lowerCaseKeyFuntion) {
            m_type = requireNonNull(type, "type");
            m_keyFuntion = requireNonNull(keyFunction, "keyFunction");
            m_lowerCaseKeyFuntion = requireNonNull(lowerCaseKeyFuntion, "lowerCaseKeyFuntion");
        }

        <V extends Serializable> Optional<Set<String>> getLowerCaseKeys(final V value) {
            final Class<T> type = m_type;
            if (!type.isInstance(value)) {
                return Optional.empty();
            }
            return Optional.of(m_lowerCaseKeyFuntion.apply(type.cast(value)));
        }

        <V extends Serializable> Optional<Set<String>> getLowerCaseMatches(final V value,
            final Collection<String> keys) {
            if (!m_type.isInstance(value)) {
                return Optional.empty();
            }
            final Set<String> entryKeys = m_keyFuntion.apply(m_type.cast(value));
            if (entryKeys.isEmpty()) {
                return EMPTY_STRING_SET;
            }
            final Map<String, Set<String>> lowerCaseToKeys = new HashMap<>(entryKeys.size());
            for (final String entryKey : entryKeys) {
                lowerCaseToKeys.computeIfAbsent(toLowerCase(entryKey), id -> new HashSet<>()).add(entryKey);
            }
            final Set<String> matchingKeys = new HashSet<>();
            for (final String key : keys) {
                final Set<String> matchingEntryKeys = lowerCaseToKeys.get(toLowerCase(key));
                if (matchingEntryKeys != null) {
                    matchingKeys.addAll(matchingEntryKeys);
                }
            }
            return matchingKeys.isEmpty() ? EMPTY_STRING_SET : Optional.of(unmodifiableSet(matchingKeys));
        }
    }

    private static class KeySetLoader<T extends Serializable> extends Loader<T, Set<String>> {
        KeySetLoader(final Class<T> type, final PreferencesLoader<Set<String>> loadMethod) {
            super(type, loadMethod);
        }
    }

    private abstract static class Loader<T extends Serializable, R> {
        private final PreferencesLoader<? extends R> m_loadMethod;

        private final String m_typeName;

        Loader(final Class<T> type, final PreferencesLoader<? extends R> loadMethod) {
            m_typeName = requireNonNull(type, "type").getTypeName();
            m_loadMethod = requireNonNull(loadMethod, "loadMethod");
        }

        R load(final Preferences preferences, final String key) throws BackingStoreException {
            return m_loadMethod.apply(preferences, key);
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
    private static class TypeDecoder<T extends Serializable> extends Loader<T, T> {
        TypeDecoder(final Class<T> type, final PreferencesLoader<? extends T> loadMethod) {
            super(type, loadMethod);
        }
    }

    private static final NodeLogger LOGGER = NodeLogger.getLogger(Attributes.class);

    private static final List<EntryKeyMatcher<?>> ENTRY_KEY_MATCHERS =
        asList(new EntryKeyMatcher<>(DerivableProperties.class, DerivableProperties::getKeySet,
            DerivableProperties::getLowerCaseKeySet));

    private static final List<KeySetLoader<?>> KEY_SET_LOADERS =
        asList(new KeySetLoader<>(DerivableProperties.class, Attributes::getEnabledEntryKeys),
            new KeySetLoader<Serializable>(Serializable.class, Attributes::getEnabledEntryKeys) {
                @Override
                String getTypeName() {
                    return "*";
                }
            });

    private static final List<TypeDecoder<?>> TYPE_DECODERS =
        asList(new TypeDecoder<>(DerivableProperties.class, Attributes::getDerivableProperties),
            new TypeDecoder<>(Boolean.class, Attributes::getBooleanProperties),
            new TypeDecoder<>(Integer.class, Attributes::getIntegerProperties),
            new TypeDecoder<>(String.class, Attributes::getStringProperties));

    /**
     * Gets a mapping of attribute IDs from the first argument associated with entry keys that case-insensitively match
     * keys from the set associated with the same attribute ID in the second argument.
     *
     * @param attributeValues the attribute value mappings.
     * @param attributeEntryKeys the mapping of attribute identifiers to key sets.
     * @return a mapping of attribute IDs to entry key strings.
     */
    public static Map<String, Set<String>> getCaseInsensitivelyMatchingEntryKeys(
        final Map<String, ? extends Serializable> attributeValues, final Map<String, Set<String>> attributeEntryKeys) {
        final Map<String, Set<String>> result = new HashMap<>();
        entryLoop: for (final Map.Entry<String, ? extends Serializable> attributeValueEntry : attributeValues
            .entrySet()) {
            final String attributeId = attributeValueEntry.getKey();
            final Set<String> keys = attributeEntryKeys.get(attributeId);
            if (keys != null && !keys.isEmpty()) {
                final Serializable value = attributeValueEntry.getValue();
                for (final EntryKeyMatcher<?> entryKeyMatcher : ENTRY_KEY_MATCHERS) {
                    final Optional<Set<String>> optionalMatchingKeys = entryKeyMatcher.getLowerCaseMatches(value, keys);
                    if (optionalMatchingKeys.isPresent()) {
                        final Collection<String> matchingKeys = optionalMatchingKeys.get();
                        if (!matchingKeys.isEmpty()) {
                            result.computeIfAbsent(attributeId, id -> new HashSet<>()).addAll(matchingKeys);
                        }
                        // Only the first matcher for the value type is used.
                        continue entryLoop;
                    }
                }
                if (LOGGER.isDebugEnabled()) {
                    LOGGER.debugWithFormat("No entry key matcher found for attribute value type: %s",
                        value.getClass().getTypeName());
                }
            }
        }
        return result.isEmpty() ? emptyMap() : unmodifiableMap(result);
    }

    /**
     * Gets whether any of the attribute values in the first argument contain an entry key that case-insensitively
     * matches a key from the set associated with the same attribute ID in the second argument.
     *
     * @param attributeValues the attribute value mappings to be tested.
     * @param attributeEntryKeys the mapping of attribute identifiers to key sets.
     * @return {@code true} iff both arguments have values associated with the same identifier, and the value in
     *         {@code attributeValues} contains a key that case-insensitively matches an element of the corresponding
     *         set from {@code attributeEntryKeys}.
     */
    public static boolean isEntryKeyCaseInsensitivelyMatching(final Map<String, ? extends Serializable> attributeValues,
        final Map<String, Set<String>> attributeEntryKeys) {
        entryLoop: for (final Map.Entry<String, ? extends Serializable> attributeValueEntry : attributeValues
            .entrySet()) {
            final Set<String> keys = attributeEntryKeys.get(attributeValueEntry.getKey());
            if (keys != null && !keys.isEmpty()) {
                final Serializable value = attributeValueEntry.getValue();
                for (final EntryKeyMatcher<?> entryKeyProducer : ENTRY_KEY_MATCHERS) {
                    final Optional<Set<String>> optionalEntryKeys = entryKeyProducer.getLowerCaseKeys(value);
                    if (optionalEntryKeys.isPresent()) {
                        final Set<String> entryKeys = optionalEntryKeys.get();
                        if (!entryKeys.isEmpty()) {
                            for (final String key : keys) {
                                if (entryKeys.contains(toLowerCase(key))) {
                                    return true;
                                }
                            }
                        }
                        // Only the first matcher for the value type is used.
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
        requireNonNull(preferences, "preferences");
        final Map<String, Set<String>> attributeEntryKeys = new HashMap<>();
        keyLoop: for (final String key : preferences.childrenNames()) {
            for (final KeySetLoader<?> keySetLoader : KEY_SET_LOADERS) {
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
        requireNonNull(preferences, "preferences");
        final Map<String, Serializable> attributeValues = new HashMap<>();
        keyLoop: for (final String key : preferences.childrenNames()) {
            for (final TypeDecoder<?> typeDecoder : TYPE_DECODERS) {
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

    private static Boolean getBooleanProperties(final Preferences preferences, final String key)
        throws BackingStoreException {
        final Preferences propertiesPreferences = preferences.node(key);
        return propertiesPreferences.getBoolean("value", false);
    }

    private static Integer getIntegerProperties(final Preferences preferences, final String key)
        throws BackingStoreException {
        final Preferences propertiesPreferences = preferences.node(key);
        return propertiesPreferences.getInt("value", 0);
    }

    private static String getStringProperties(final Preferences preferences, final String key)
        throws BackingStoreException {
        final Preferences propertiesPreferences = preferences.node(key);
        return propertiesPreferences.get("value", "");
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
            return emptySet();
        }
        final Set<String> enabledKeys = new HashSet<>();
        for (final String key : keys) {
            if (setPreferences.getBoolean(key, false)) {
                enabledKeys.add(key);
            }
        }
        return enabledKeys.isEmpty() ? emptySet() : unmodifiableSet(enabledKeys);
    }

    private static String toLowerCase(final String string) {
        return string == null ? null : string.toLowerCase(ENGLISH);
    }

    private Attributes() {
        throw new UnsupportedOperationException();
    }
}
