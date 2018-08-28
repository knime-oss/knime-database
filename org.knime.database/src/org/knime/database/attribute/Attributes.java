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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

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
    @FunctionalInterface
    private interface PreferencesLoader<T> {
        T apply(Preferences preferences, String key) throws BackingStoreException;
    }

    // Definition of the decoding (load) method for a Java type stored in preferences.
    private static class TypeDecoderDefinition<T extends Serializable> {
        private final PreferencesLoader<? extends T> m_loadMethod;

        private final Class<T> m_type;

        private final String m_typeName;

        TypeDecoderDefinition(final Class<T> type, final PreferencesLoader<? extends T> loadMethod) {
            m_type = Objects.requireNonNull(type, "type");
            m_typeName = type.getTypeName();
            m_loadMethod = Objects.requireNonNull(loadMethod, "loadMethod");
        }

        T load(final Preferences preferences, final String key) throws BackingStoreException {
            return m_loadMethod.apply(preferences, key);
        }

        Class<T> getType() {
            return m_type;
        }

        String getTypeName() {
            return m_typeName;
        }
    }

    private static final NodeLogger LOGGER = NodeLogger.getLogger(Attributes.class);

    private static final List<TypeDecoderDefinition<?>> TYPE_DECODERS =
        Arrays.asList(new TypeDecoderDefinition<>(DerivableProperties.class, Attributes::getDerivableProperties));

    /**
     * Loads a mapping from {@link Attribute} {@linkplain Attribute#getId() IDs} to values from an Eclipse preferences
     * object.
     *
     * @param preferences the Eclipse preferences to load from.
     * @return a mapping from attribute identifiers to values.
     * @throws NullPointerException if {@code preferences} is {@code null}.
     * @throws BackingStoreException if a backing store failure or communication error occurs.
     */
    public static Map<String, Serializable> loadAttributeValues(final Preferences preferences)
        throws BackingStoreException {
        Objects.requireNonNull(preferences, "preferences");
        final Map<String, Serializable> attributeValues = new HashMap<>();
        for (final String key : preferences.childrenNames()) {
            for (final TypeDecoderDefinition<?> typeDecoder : TYPE_DECODERS) {
                if (typeDecoder.getTypeName().equals(key)) {
                    final Preferences typedPreferences = preferences.node(key);
                    for (final String attributeId : typedPreferences.childrenNames()) {
                        attributeValues.put(attributeId, typeDecoder.load(typedPreferences, attributeId));
                    }
                }
            }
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

    private Attributes() {
        throw new UnsupportedOperationException();
    }
}
