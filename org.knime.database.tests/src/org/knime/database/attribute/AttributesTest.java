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

package org.knime.database.attribute;

import static java.util.Arrays.asList;
import static java.util.Collections.emptyMap;
import static java.util.Collections.unmodifiableMap;
import static java.util.Collections.unmodifiableSet;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.is;
import static org.junit.Assert.assertThat;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.Serializable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.junit.Test;
import org.knime.database.util.DerivableProperties;
import org.knime.database.util.DerivableProperties.ValueType;
import org.mockito.ArgumentMatchers;
import org.osgi.service.prefs.BackingStoreException;
import org.osgi.service.prefs.Preferences;

@SuppressWarnings("javadoc")
public class AttributesTest {
    private static final String ID_ATTRIBUTE_0 = "attribute.id.0";

    private static final String ID_ATTRIBUTE_1 = "attribute.id.1";

    private static final String ID_ATTRIBUTE_2 = "attribute.id.2";

    private static final String ID_ATTRIBUTE_B = "attribute.id.b";

    private static final String ID_ATTRIBUTE_I = "attribute.id.i";

    private static final String ID_ATTRIBUTE_S = "attribute.id.s";

    private static final String KEY_0 = "key0";

    private static final String KEY_0_DIFFERENT_CASE = "Key0";

    private static final String KEY_1 = "key1";

    private static final String KEY_2 = "key2";

    private static final String KEY_TYPE = "type";

    private static final String KEY_VALUE = "value";

    private static final String TYPE_NAME_INVALID = "invalid.Type";

    private static final String TYPE_NAME_WILDCARD = "*";

    private static final String VALUE_0 = "value0";

    private static final String VALUE_1 = "value1";

    private static final String VALUE_2 = "value2";

    private static final Boolean VALUE_B = true;

    private static final Integer VALUE_I = -9999;

    private static final String VALUE_S = "valueS";

    private static final String VALUE_TYPE_INVALID = "INVALID";

    private static final Map<String, Set<String>> EXPECTED_ATTRIBUTE_ENTRY_KEYS;

    private static final Map<String, Serializable> EXPECTED_ATTRIBUTE_VALUES;

    static {
        // Keys
        final Map<String, Set<String>> keySetMap = new HashMap<>();
        keySetMap.put(ID_ATTRIBUTE_0, unmodifiableSet(new HashSet<>(asList(KEY_0, KEY_2))));
        keySetMap.put(ID_ATTRIBUTE_1, unmodifiableSet(new HashSet<>(asList(KEY_0_DIFFERENT_CASE))));
        keySetMap.put(ID_ATTRIBUTE_2, unmodifiableSet(new HashSet<>(asList(KEY_1))));
        EXPECTED_ATTRIBUTE_ENTRY_KEYS = unmodifiableMap(keySetMap);
        // Values
        final DerivableProperties expected0 = new DerivableProperties();
        expected0.setDerivableProperty(KEY_0, ValueType.FLOW_VARIABLE, VALUE_0);
        final DerivableProperties expected1 = new DerivableProperties();
        expected1.setDerivableProperty(KEY_0, ValueType.LITERAL, VALUE_1);
        expected1.setDerivableProperty(KEY_1, ValueType.LITERAL, "");
        expected1.setDerivableProperty(KEY_2, ValueType.LITERAL, VALUE_2);
        final Map<String, Serializable> valueMap = new HashMap<>();
        valueMap.put(ID_ATTRIBUTE_0, expected0);
        valueMap.put(ID_ATTRIBUTE_1, expected1);

        valueMap.put(ID_ATTRIBUTE_B, VALUE_B);
        valueMap.put(ID_ATTRIBUTE_I, VALUE_I);
        valueMap.put(ID_ATTRIBUTE_S, VALUE_S);
        EXPECTED_ATTRIBUTE_VALUES = unmodifiableMap(valueMap);
    }

    @Test
    public void canGetCaseInsensitivelyMatchingEntryKeys() {
        // When
        final Map<String, Set<String>> result =
            Attributes.getCaseInsensitivelyMatchingEntryKeys(EXPECTED_ATTRIBUTE_VALUES, EXPECTED_ATTRIBUTE_ENTRY_KEYS);

        // Then
        final Set<String> set = new HashSet<>(asList(KEY_0));
        final Map<String, Set<String>> expected = new HashMap<>();
        expected.put(ID_ATTRIBUTE_0, set);
        expected.put(ID_ATTRIBUTE_1, set);
        assertThat(result, is(equalTo(expected)));
    }

    @Test
    public void canLoadAttributeEntryKeys() throws BackingStoreException {
        // Given
        // Root
        final Preferences preferences = mock(Preferences.class);
        final String typeName = DerivableProperties.class.getTypeName();
        when(preferences.childrenNames()).thenReturn(new String[]{typeName, TYPE_NAME_INVALID, TYPE_NAME_WILDCARD});
        // Typed
        final Preferences derivablePropertiesTypePreferences = mock(Preferences.class);
        when(preferences.node(typeName)).thenReturn(derivablePropertiesTypePreferences);
        when(derivablePropertiesTypePreferences.childrenNames())
            .thenReturn(new String[]{ID_ATTRIBUTE_0, ID_ATTRIBUTE_1});
        // Attribute #1
        final Preferences derivablePropertiesPreferences0 = mock(Preferences.class);
        when(derivablePropertiesTypePreferences.node(ID_ATTRIBUTE_0)).thenReturn(derivablePropertiesPreferences0);
        when(derivablePropertiesPreferences0.keys()).thenReturn(new String[]{KEY_0, KEY_1, KEY_2});
        // Key #1 of #1
        when(derivablePropertiesPreferences0.getBoolean(eq(KEY_0), anyBoolean())).thenReturn(true);
        // Key #2 of #1
        when(derivablePropertiesPreferences0.getBoolean(eq(KEY_1), anyBoolean())).thenReturn(false);
        // Key #3 of #1
        when(derivablePropertiesPreferences0.getBoolean(eq(KEY_2), anyBoolean())).thenReturn(true);
        // Attribute #2
        final Preferences derivablePropertiesPreferences1 = mock(Preferences.class);
        when(derivablePropertiesTypePreferences.node(ID_ATTRIBUTE_1)).thenReturn(derivablePropertiesPreferences1);
        when(derivablePropertiesPreferences1.keys()).thenReturn(new String[]{KEY_0_DIFFERENT_CASE});
        // Key #1 of #2
        when(derivablePropertiesPreferences1.getBoolean(eq(KEY_0_DIFFERENT_CASE), anyBoolean())).thenReturn(true);
        // Wildcard
        final Preferences wildcardTypePreferences = mock(Preferences.class);
        when(preferences.node(TYPE_NAME_WILDCARD)).thenReturn(wildcardTypePreferences);
        when(wildcardTypePreferences.childrenNames()).thenReturn(new String[]{ID_ATTRIBUTE_2});
        // Attribute #3
        final Preferences keyPreferences = mock(Preferences.class);
        when(wildcardTypePreferences.node(ID_ATTRIBUTE_2)).thenReturn(keyPreferences);
        when(keyPreferences.keys()).thenReturn(new String[]{KEY_1});
        // Key #1 of #3
        when(keyPreferences.getBoolean(eq(KEY_1), anyBoolean())).thenReturn(true);

        // When
        final Map<String, Set<String>> result = Attributes.loadAttributeEntryKeys(preferences);

        // Then
        assertThat(result, is(equalTo(EXPECTED_ATTRIBUTE_ENTRY_KEYS)));
    }

    @Test
    public void canLoadAttributeValues() throws BackingStoreException {
        // Given
        // Root
        final Preferences preferences = mock(Preferences.class);
        final String typeName = DerivableProperties.class.getTypeName();
        when(preferences.childrenNames()).thenReturn(new String[]{typeName, TYPE_NAME_INVALID,
            Boolean.class.getTypeName(), Integer.class.getTypeName(), String.class.getTypeName()});

        // Typed
        final Preferences derivablePropertiesTypePreferences = mock(Preferences.class);
        when(preferences.node(typeName)).thenReturn(derivablePropertiesTypePreferences);
        when(derivablePropertiesTypePreferences.childrenNames())
            .thenReturn(new String[]{ID_ATTRIBUTE_0, ID_ATTRIBUTE_1});
        // Attribute #1
        final Preferences derivablePropertiesPreferences0 = mock(Preferences.class);
        when(derivablePropertiesTypePreferences.node(ID_ATTRIBUTE_0)).thenReturn(derivablePropertiesPreferences0);
        when(derivablePropertiesPreferences0.childrenNames()).thenReturn(new String[]{KEY_0});
        // Key #1 of #1
        final Preferences keyPreferences0Of0 = mock(Preferences.class);
        when(derivablePropertiesPreferences0.node(KEY_0)).thenReturn(keyPreferences0Of0);
        when(keyPreferences0Of0.get(eq(KEY_TYPE), anyString())).thenReturn(ValueType.FLOW_VARIABLE.name());
        when(keyPreferences0Of0.get(eq(KEY_VALUE), anyString())).thenReturn(VALUE_0);
        // Attribute #2
        final Preferences derivablePropertiesPreferences1 = mock(Preferences.class);
        when(derivablePropertiesTypePreferences.node(ID_ATTRIBUTE_1)).thenReturn(derivablePropertiesPreferences1);
        when(derivablePropertiesPreferences1.childrenNames()).thenReturn(new String[]{KEY_0, KEY_1, KEY_2});
        // Key #1 of #2
        final Preferences keyPreferences0Of1 = mock(Preferences.class);
        when(derivablePropertiesPreferences1.node(KEY_0)).thenReturn(keyPreferences0Of1);
        when(keyPreferences0Of1.get(eq(KEY_TYPE), anyString())).thenReturn(ValueType.LITERAL.name());
        when(keyPreferences0Of1.get(eq(KEY_VALUE), anyString())).thenReturn(VALUE_1);
        // Key #2 of #2
        final Preferences keyPreferences1Of1 = mock(Preferences.class);
        when(derivablePropertiesPreferences1.node(KEY_1)).thenReturn(keyPreferences1Of1);
        when(keyPreferences1Of1.get(eq(KEY_TYPE), anyString())).thenAnswer(invocation -> invocation.getArgument(1));
        when(keyPreferences1Of1.get(eq(KEY_VALUE), anyString())).thenAnswer(invocation -> invocation.getArgument(1));
        // Key #3 of #2
        final Preferences keyPreferences2Of1 = mock(Preferences.class);
        when(derivablePropertiesPreferences1.node(KEY_2)).thenReturn(keyPreferences2Of1);
        when(keyPreferences2Of1.get(eq(KEY_TYPE), anyString())).thenReturn(VALUE_TYPE_INVALID);
        when(keyPreferences2Of1.get(eq(KEY_VALUE), anyString())).thenReturn(VALUE_2);

        // Attribute B
        final Preferences booleanTypePreferences = mock(Preferences.class);
        when(preferences.node(Boolean.class.getTypeName())).thenReturn(booleanTypePreferences);
        when(booleanTypePreferences.childrenNames()).thenReturn(new String[]{ID_ATTRIBUTE_B});
        // Value B
        final Preferences booleanTypeValue = mock(Preferences.class);
        when(booleanTypePreferences.node(ID_ATTRIBUTE_B)).thenReturn(booleanTypeValue);
        when(booleanTypeValue.getBoolean(eq(KEY_VALUE), anyBoolean())).thenReturn(VALUE_B);

        // Attribute I
        final Preferences integerTypePreferences = mock(Preferences.class);
        when(preferences.node(Integer.class.getTypeName())).thenReturn(integerTypePreferences);
        when(integerTypePreferences.childrenNames()).thenReturn(new String[]{ID_ATTRIBUTE_I});
        // Value I
        final Preferences integerTypeValue = mock(Preferences.class);
        when(integerTypePreferences.node(ID_ATTRIBUTE_I)).thenReturn(integerTypeValue);
        when(integerTypeValue.getInt(eq(KEY_VALUE), ArgumentMatchers.anyInt())).thenReturn(VALUE_I);

        // Attribute S
        final Preferences stringTypePreferences = mock(Preferences.class);
        when(preferences.node(String.class.getTypeName())).thenReturn(stringTypePreferences);
        when(stringTypePreferences.childrenNames()).thenReturn(new String[]{ID_ATTRIBUTE_S});
        // Value S
        final Preferences stringTypeValue = mock(Preferences.class);
        when(stringTypePreferences.node(ID_ATTRIBUTE_S)).thenReturn(stringTypeValue);
        when(stringTypeValue.get(eq(KEY_VALUE), ArgumentMatchers.anyString())).thenReturn(VALUE_S);

        // When
        final Map<String, Serializable> result = Attributes.loadAttributeValues(preferences);

        // Then
        assertThat(result, is(equalTo(EXPECTED_ATTRIBUTE_VALUES)));
    }

    @Test
    public void canTellIfThereIsMatchingEntryKey() {
        // When
        final boolean result0 =
            Attributes.isEntryKeyCaseInsensitivelyMatching(EXPECTED_ATTRIBUTE_VALUES, EXPECTED_ATTRIBUTE_ENTRY_KEYS);
        final boolean result1 = Attributes.isEntryKeyCaseInsensitivelyMatching(EXPECTED_ATTRIBUTE_VALUES, emptyMap());

        // Then
        assertThat(result0, is(true));
        assertThat(result1, is(false));
    }
}
