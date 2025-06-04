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
 *   Jun 4, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.extension.vertica.node.connector;

import java.io.Serializable;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.knime.core.webui.node.dialog.defaultdialog.DefaultNodeSettings;
import org.knime.core.webui.node.dialog.defaultdialog.layout.After;
import org.knime.core.webui.node.dialog.defaultdialog.layout.Layout;
import org.knime.core.webui.node.dialog.defaultdialog.layout.Section;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Widget;
import org.knime.database.agent.metadata.impl.DefaultDBMetadataReader;
import org.knime.database.agent.writer.impl.DefaultDBWriter;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.Attribute.InvalidValueAction;
import org.knime.database.attribute.EditableAttribute;
import org.knime.database.dialect.impl.SQL92DBSQLDialect;
import org.knime.database.node.connector.DBConnectorAdditionalSettings;

/**
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 * @since 5.5
 */
//TODO Should be replaced by Dynamic Settings (UIEXT-2592)
@SuppressWarnings("restriction")
final class VerticaDBConnectorNodeAdditionalSettings implements DefaultNodeSettings, DBConnectorAdditionalSettings {

    void setAttributes(final Collection<Attribute<?>> attributes) {
        final var groupAttributes = groupAttributes(attributes);
        if (groupAttributes.containsKey("knime.db.dialect.syntax")) {
            this.m_dialectSyntax.setAttributes(groupAttributes.get("knime.db.dialect.syntax"));
        }
        if (groupAttributes.containsKey("knime.db.connection.metadata.configure")) {
            this.m_metadata.setAttributes(groupAttributes.get("knime.db.connection.metadata.configure"));
        }
        if (groupAttributes.containsKey("")) {
            this.m_other.setAttributes(groupAttributes.get(""));
        }
    }

    @Section(title = "Dialect syntax")
    interface DialectSyntaxSection {
    }

    @Section(title = "Metadata")
    @After(DialectSyntaxSection.class)
    interface MetadataSection {
    }

    @Section(title = "Other")
    @After(MetadataSection.class)
    interface OtherSection {
    }

    DialectSyntaxSettings m_dialectSyntax = new DialectSyntaxSettings();

    MetadataSettings m_metadata = new MetadataSettings();

    OtherSettings m_other = new OtherSettings();

    static final class DialectSyntaxSettings extends AttributeSetting {

        @Widget(title = "Delimit only identifier with spaces", description = "")
        @Layout(DialectSyntaxSection.class)
        boolean m_delimitOnlySpaces =
            SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_IDENTIFIER_DELIMITING_ONLY_SPACES.getDefaultValue();

        @Widget(title = "Identifier delimiter (closing)", description = "")
        @Layout(DialectSyntaxSection.class)
        String m_delemiterClosing = SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_DELIMITER_IDENTIFIER_CLOSING.getDefaultValue();

        @Widget(title = "Identifier delimiter (opening)", description = "")
        @Layout(DialectSyntaxSection.class)
        String m_delemiterOpening = SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_DELIMITER_IDENTIFIER_OPENING.getDefaultValue();

        @Widget(title = "Identifier non-word character replacement", description = "")
        @Layout(DialectSyntaxSection.class)
        String m_nonWordReplacement =
            SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_IDENTIFIER_NON_WORD_CHARACTER_REPLACEMENT.getDefaultValue();

        @Widget(title = "Replace non-word characters in identifiers", description = "")
        @Layout(DialectSyntaxSection.class)
        boolean m_replaceNonWord =
            SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_IDENTIFIER_REPLACE_NON_WORD_CHARACTERS.getDefaultValue();

        @Override
        Map<String, ? extends Serializable> getAttributes() {
            final Map<String, Serializable> map = new HashMap<String, Serializable>();

            addValue(map, SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_IDENTIFIER_DELIMITING_ONLY_SPACES.getId(),
                m_delimitOnlySpaces);

            addValue(map, SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_DELIMITER_IDENTIFIER_CLOSING.getId(), m_delemiterClosing);

            addValue(map, SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_DELIMITER_IDENTIFIER_OPENING.getId(), m_delemiterOpening);

            addValue(map, SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_IDENTIFIER_NON_WORD_CHARACTER_REPLACEMENT.getId(),
                m_nonWordReplacement);

            addValue(map, SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_IDENTIFIER_REPLACE_NON_WORD_CHARACTERS.getId(),
                m_replaceNonWord);

            return map;
        }

        @Override
        void setAttributes(final Map<String, Attribute<? extends Serializable>> attributes) {

            this.m_delimitOnlySpaces =
                getBooleanAttribute(attributes, SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_IDENTIFIER_DELIMITING_ONLY_SPACES);

            this.m_delemiterClosing =
                getStringAttribute(attributes, SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_DELIMITER_IDENTIFIER_CLOSING);

            this.m_delemiterOpening =
                getStringAttribute(attributes, SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_DELIMITER_IDENTIFIER_OPENING);

            this.m_nonWordReplacement = getStringAttribute(attributes,
                SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_IDENTIFIER_NON_WORD_CHARACTER_REPLACEMENT);

            this.m_replaceNonWord = getBooleanAttribute(attributes,
                SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_IDENTIFIER_REPLACE_NON_WORD_CHARACTERS);
        }
    }

    static final class MetadataSettings extends AttributeSetting {
        @Widget(title = "Flatten sub-queries where possible", description = "")
        @Layout(MetadataSection.class)
        boolean m_flattenSubQueries = DefaultDBMetadataReader.ATTRIBUTE_FLATTEN_QUERY.getDefaultValue();

        @Widget(title = "List of table types to show in metadata browser", description = "")
        @Layout(MetadataSection.class)
        String m_tabletypes = DefaultDBMetadataReader.ATTRIBUTE_TABLE_TYPES.getDefaultValue();

        @Override
        Map<String, ? extends Serializable> getAttributes() {
            final Map<String, Serializable> map = new HashMap<String, Serializable>();

            addValue(map, DefaultDBMetadataReader.ATTRIBUTE_FLATTEN_QUERY.getId(), m_flattenSubQueries);
            addValue(map, DefaultDBMetadataReader.ATTRIBUTE_TABLE_TYPES.getId(), m_tabletypes);

            return map;
        }

        @Override
        void setAttributes(final Map<String, Attribute<? extends Serializable>> attributes) {
            this.m_flattenSubQueries = getBooleanAttribute(attributes, DefaultDBMetadataReader.ATTRIBUTE_FLATTEN_QUERY);

            this.m_tabletypes = getStringAttribute(attributes, DefaultDBMetadataReader.ATTRIBUTE_TABLE_TYPES);
        }
    }

    static final class OtherSettings extends AttributeSetting {
        @Widget(title = "Fail if WHERE clause contains any missing value", description = "")
        @Layout(OtherSection.class)
        boolean m_failOnMissing = DefaultDBWriter.ATTRIBUTE_FAIL_ON_MISSING_IN_WHERE_CLAUSE.getDefaultValue();

        @Override
        Map<String, ? extends Serializable> getAttributes() {
            final Map<String, Serializable> map = new HashMap<String, Serializable>();

            addValue(map, DefaultDBWriter.ATTRIBUTE_FAIL_ON_MISSING_IN_WHERE_CLAUSE.getId(), m_failOnMissing);

            return map;
        }

        @Override
        void setAttributes(final Map<String, Attribute<? extends Serializable>> attributes) {
            this.m_failOnMissing =
                getBooleanAttribute(attributes, DefaultDBWriter.ATTRIBUTE_FAIL_ON_MISSING_IN_WHERE_CLAUSE);
        }
    }

    private abstract static class AttributeSetting implements DefaultNodeSettings {
        protected int getIntegerAttribute(final Map<String, Attribute<? extends Serializable>> attributes,
            final Attribute<Integer> attribute) {
            return attributes.containsKey(attribute.getId()) ? (Integer)attributes.get(attribute.getId()).getValue()
                : attribute.getDefaultValue();
        }

        protected boolean getBooleanAttribute(final Map<String, Attribute<? extends Serializable>> attributes,
            final Attribute<Boolean> attribute) {
            return attributes.containsKey(attribute.getId()) ? (Boolean)attributes.get(attribute.getId()).getValue()
                : attribute.getDefaultValue();
        }

        protected String getStringAttribute(final Map<String, Attribute<? extends Serializable>> attributes,
            final Attribute<String> defaultAttribute) {
            return attributes.containsKey(defaultAttribute.getId())
                ? (String)attributes.get(defaultAttribute.getId()).getValue() : defaultAttribute.getDefaultValue();
        }

        protected <T extends Serializable> void addValue(final Map<String, Serializable> map, final String key,
            final T value) {
            map.put(key, value);
        }

        void setAttributes(final Collection<Attribute<? extends Serializable>> attributes) {
            setAttributes(Collections
                .unmodifiableMap(attributes.stream().collect(Collectors.toMap(Attribute::getId, Function.identity()))));
        }

        abstract void setAttributes(Map<String, Attribute<? extends Serializable>> attributes);

        abstract Map<String, ? extends Serializable> getAttributes();
    }

    private static Map<String, Collection<Attribute<?>>> groupAttributes(final Collection<Attribute<?>> attributes) {
        return attributes.stream()
            .collect(Collectors.groupingBy(attr -> attr.getGroup().getId() == null ? "" : attr.getGroup().getId(),
                Collectors.mapping(Function.identity(),
                    Collectors.toCollection(() -> new TreeSet<>(Comparator.comparing(Attribute::getLabel))))));
    }

    @Override
    @SuppressWarnings("unchecked")
    public void updateAttributesFromSettings(final Map<String, Attribute<? extends Serializable>> attributes) {
        final var attributeValues = getAttributeValues();
        attributes.entrySet().forEach(entry -> {
            if (entry.getValue().isEditable() && attributeValues.containsKey(entry.getKey())) {
                ((EditableAttribute<Serializable>)entry.getValue()).setValue(attributeValues.get(entry.getKey()),
                    InvalidValueAction.THROW_EXCEPTION);
            }
        });
    }

    public Map<String, ? extends Serializable> getAttributeValues() {
        final Map<String, Serializable> map = new HashMap<String, Serializable>();
        map.putAll(m_dialectSyntax.getAttributes());
        map.putAll(m_metadata.getAttributes());
        map.putAll(m_other.getAttributes());

        return map;
    }
}
