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
 *   Feb 7, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.connector.generic;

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
import org.knime.core.webui.node.dialog.defaultdialog.layout.Inside;
import org.knime.core.webui.node.dialog.defaultdialog.layout.Layout;
import org.knime.core.webui.node.dialog.defaultdialog.layout.Section;
import org.knime.core.webui.node.dialog.defaultdialog.persistence.api.Persist;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Widget;
import org.knime.database.agent.metadata.impl.DefaultDBMetadataReader;
import org.knime.database.agent.writer.impl.DefaultDBWriter;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.Attribute.InvalidValueAction;
import org.knime.database.attribute.EditableAttribute;
import org.knime.database.connection.DBConnectionManagerAttributes;
import org.knime.database.dialect.impl.SQL92DBSQLDialect;
import org.knime.database.node.connector.generic.DBConnectorNodeSettings.AdditionalSettingsSection;

/**
 * Advanced/Additional settings subpanel.
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 * @since 5.5
 */

@SuppressWarnings("restriction")
@Inside(AdditionalSettingsSection.class)
//TODO Should be replaced by Dynamic Settings (UIEXT-2592)
public final class DBConnectorNodeAdditionalDBSettings implements DefaultNodeSettings {

    public void setAttributes(final Collection<Attribute<?>> attributes) {
        final var groupAttributes = groupAttributes(attributes);
        if (groupAttributes.containsKey("knime.db.connection")) {
            this.m_connections.setAttributes(groupAttributes.get("knime.db.connection"));
        }
        if (groupAttributes.containsKey("knime.db.dialect.capabilities")) {
            this.m_dialectCap.setAttributes(groupAttributes.get("knime.db.dialect.capabilities"));
        }
        if (groupAttributes.containsKey("knime.db.dialect.syntax")) {
            this.m_dialectSyntax.setAttributes(groupAttributes.get("knime.db.dialect.syntax"));
        }
        if (groupAttributes.containsKey("knime.db.connection.logger")) {
            this.m_jdbcLogger.setAttributes(groupAttributes.get("knime.db.connection.logger"));
        }
        if (groupAttributes.containsKey("knime.db.connection.statement.cancellation")) {
            this.m_jdbcStatement.setAttributes(groupAttributes.get("knime.db.connection.statement.cancellation"));
        }
        if (groupAttributes.containsKey("knime.db.connection.metadata.configure")) {
            this.m_metadata.setAttributes(groupAttributes.get("knime.db.connection.metadata.configure"));
        }
        if (groupAttributes.containsKey("")) {
            this.m_other.setAttributes(groupAttributes.get(""));
        }
    }

    @Section(title = "Connection")
    interface ConnectionSection {
    }

    @Section(title = "Dialect capabilities")
    @After(ConnectionSection.class)
    interface DialectCapabilitiesSection {
    }

    @Section(title = "Dialect syntax")
    @After(DialectCapabilitiesSection.class)
    interface DialectSyntaxSection {
    }

    @Section(title = "JDBC logger")
    @After(DialectSyntaxSection.class)
    interface JDBCLoggerSection {
    }

    @Section(title = "JDBC statement cancellation")
    @After(JDBCLoggerSection.class)
    interface JDBCStatementSection {
    }

    @Section(title = "Metadata")
    @After(JDBCStatementSection.class)
    interface MetadataSection {
    }

    @Section(title = "Other")
    @After(MetadataSection.class)
    interface OtherSection {
    }

    ConnectionSettings m_connections = new ConnectionSettings();

    DialectCapabilitiesSettings m_dialectCap = new DialectCapabilitiesSettings();

    DialectSyntaxSettings m_dialectSyntax = new DialectSyntaxSettings();

    JDBCLoggerSettings m_jdbcLogger = new JDBCLoggerSettings();

    JDBCStatementSettings m_jdbcStatement = new JDBCStatementSettings();

    MetadataSettings m_metadata = new MetadataSettings();

    OtherSettings m_other = new OtherSettings();

    static final class ConnectionSettings extends AttributeSetting {

        //TODO Descriptions should be taken care of by the Dynamic Settings
        @Widget(title = "Automatically close idle connection timeout (seconds)", description = "")
        @Layout(ConnectionSection.class)
        int m_idleTimeout = DBConnectionManagerAttributes.ATTRIBUTE_IDLE_CONNECTION_TIMEOUT.getDefaultValue();

        @Widget(title = "Automatically reconnect to database", description = "")
        @Layout(ConnectionSection.class)
        boolean m_autoReconnect = DBConnectionManagerAttributes.ATTRIBUTE_RECONNECT.getDefaultValue();

        @Widget(title = "Reconnect to database timeout (seconds)", description = "")
        @Layout(ConnectionSection.class)
        int m_reconnectTimeout = DBConnectionManagerAttributes.ATTRIBUTE_RECONNECT_TIMEOUT.getDefaultValue();

        @Widget(title = "Restore database connection", description = "")
        @Layout(ConnectionSection.class)
        boolean m_restoreConnection = DBConnectionManagerAttributes.ATTRIBUTE_RESTORE_CONNECTION.getDefaultValue();

        @Widget(title = "Validation query", description = "")
        @Layout(ConnectionSection.class)
        String m_validationQuery = DBConnectionManagerAttributes.ATTRIBUTE_VALIDATION_QUERY.getDefaultValue();

        @Override
        Map<String, ? extends Serializable> getAttributes() {
            final Map<String, Serializable> map = new HashMap<String, Serializable>();

            addValue(map, DBConnectionManagerAttributes.ATTRIBUTE_IDLE_CONNECTION_TIMEOUT.getId(), m_idleTimeout);

            addValue(map, DBConnectionManagerAttributes.ATTRIBUTE_RECONNECT.getId(), m_autoReconnect);

            addValue(map, DBConnectionManagerAttributes.ATTRIBUTE_RECONNECT_TIMEOUT.getId(), m_reconnectTimeout);

            addValue(map, DBConnectionManagerAttributes.ATTRIBUTE_RESTORE_CONNECTION.getId(), m_restoreConnection);

            addValue(map, DBConnectionManagerAttributes.ATTRIBUTE_VALIDATION_QUERY.getId(), m_validationQuery);

            return map;
        }

        @Override
        void setAttributes(final Map<String, Attribute<? extends Serializable>> attributes) {
            this.m_idleTimeout =
                getIntegerAttribute(attributes, DBConnectionManagerAttributes.ATTRIBUTE_IDLE_CONNECTION_TIMEOUT);

            this.m_autoReconnect = getBooleanAttribute(attributes, DBConnectionManagerAttributes.ATTRIBUTE_RECONNECT);
            this.m_reconnectTimeout =
                getIntegerAttribute(attributes, DBConnectionManagerAttributes.ATTRIBUTE_RECONNECT_TIMEOUT);
            this.m_restoreConnection =
                getBooleanAttribute(attributes, DBConnectionManagerAttributes.ATTRIBUTE_RESTORE_CONNECTION);

            this.m_validationQuery =
                getStringAttribute(attributes, DBConnectionManagerAttributes.ATTRIBUTE_VALIDATION_QUERY);
        }
    }

    static final class DialectCapabilitiesSettings extends AttributeSetting {

        @Widget(title = "CASE expression", description = "")
        @Layout(DialectCapabilitiesSection.class)
        boolean m_expressionCase = SQL92DBSQLDialect.ATTRIBUTE_CAPABILITY_EXPRESSION_CASE.getDefaultValue();

        @Widget(title = "CREATE TABLE CONSTRAINT name", description = "")
        @Layout(DialectCapabilitiesSection.class)
        boolean m_createTableConstraint =
            SQL92DBSQLDialect.ATTRIBUTE_CAPABILITY_DEFINE_CREATE_TABLE_CONSTRAINT_NAME.getDefaultValue();

        @Widget(title = "DROP TABLE statement", description = "")
        @Layout(DialectCapabilitiesSection.class)
        boolean m_dropTable = SQL92DBSQLDialect.ATTRIBUTE_CAPABILITY_DROP_TABLE.getDefaultValue();

        @Widget(title = "Derived table reference", description = "")
        @Layout(DialectCapabilitiesSection.class)
        boolean m_tableReference =
            SQL92DBSQLDialect.ATTRIBUTE_CAPABILITY_TABLE_REFERENCE_DERIVED_TABLE.getDefaultValue();

        @Widget(title = "Insert into table from query", description = "")
        @Layout(DialectCapabilitiesSection.class)
        boolean m_insertInto = SQL92DBSQLDialect.ATTRIBUTE_CAPABILITY_INSERT_AS_SELECT.getDefaultValue();

        @Override
        Map<String, ? extends Serializable> getAttributes() {
            final Map<String, Serializable> map = new HashMap<String, Serializable>();

            addValue(map, SQL92DBSQLDialect.ATTRIBUTE_CAPABILITY_EXPRESSION_CASE.getId(), m_expressionCase);

            addValue(map, SQL92DBSQLDialect.ATTRIBUTE_CAPABILITY_DEFINE_CREATE_TABLE_CONSTRAINT_NAME.getId(),
                m_createTableConstraint);

            addValue(map, SQL92DBSQLDialect.ATTRIBUTE_CAPABILITY_DROP_TABLE.getId(), m_dropTable);

            addValue(map, SQL92DBSQLDialect.ATTRIBUTE_CAPABILITY_TABLE_REFERENCE_DERIVED_TABLE.getId(),
                m_tableReference);

            addValue(map, SQL92DBSQLDialect.ATTRIBUTE_CAPABILITY_INSERT_AS_SELECT.getId(), m_insertInto);

            return map;
        }

        @Override
        void setAttributes(final Map<String, Attribute<? extends Serializable>> attributes) {
            this.m_expressionCase =
                getBooleanAttribute(attributes, SQL92DBSQLDialect.ATTRIBUTE_CAPABILITY_EXPRESSION_CASE);

            this.m_createTableConstraint = getBooleanAttribute(attributes,
                SQL92DBSQLDialect.ATTRIBUTE_CAPABILITY_DEFINE_CREATE_TABLE_CONSTRAINT_NAME);

            this.m_dropTable = getBooleanAttribute(attributes, SQL92DBSQLDialect.ATTRIBUTE_CAPABILITY_DROP_TABLE);

            this.m_tableReference =
                getBooleanAttribute(attributes, SQL92DBSQLDialect.ATTRIBUTE_CAPABILITY_TABLE_REFERENCE_DERIVED_TABLE);

            this.m_insertInto =
                getBooleanAttribute(attributes, SQL92DBSQLDialect.ATTRIBUTE_CAPABILITY_INSERT_AS_SELECT);
        }
    }

    static final class DialectSyntaxSettings extends AttributeSetting {

        @Widget(title = "CREATE \"temporary\" TABLE syntax", description = "")
        @Layout(DialectSyntaxSection.class)
        @Persist(configKey = "", hidden = true)
        String m_createTemporaryTable = SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_CREATE_TABLE_TEMPORARY.getDefaultValue();

        @Widget(title = "CREATE TABLE \"if not exists\" syntax", description = "")
        @Layout(DialectSyntaxSection.class)
        String m_createTableIfNotExists =
            SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_CREATE_TABLE_IF_NOT_EXISTS.getDefaultValue();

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

        @Widget(title = "Table reference keyword", description = "")
        @Layout(DialectSyntaxSection.class)
        String m_tableReference = SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_TABLE_REFERENCE_KEYWORD.getDefaultValue();

        @Override
        Map<String, ? extends Serializable> getAttributes() {
            final Map<String, Serializable> map = new HashMap<String, Serializable>();

            addValue(map, SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_CREATE_TABLE_TEMPORARY.getId(), m_createTemporaryTable);

            addValue(map, SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_CREATE_TABLE_IF_NOT_EXISTS.getId(),
                m_createTableIfNotExists);

            addValue(map, SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_IDENTIFIER_DELIMITING_ONLY_SPACES.getId(),
                m_delimitOnlySpaces);

            addValue(map, SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_DELIMITER_IDENTIFIER_CLOSING.getId(), m_delemiterClosing);

            addValue(map, SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_DELIMITER_IDENTIFIER_OPENING.getId(), m_delemiterOpening);

            addValue(map, SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_IDENTIFIER_NON_WORD_CHARACTER_REPLACEMENT.getId(),
                m_nonWordReplacement);

            addValue(map, SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_IDENTIFIER_REPLACE_NON_WORD_CHARACTERS.getId(),
                m_replaceNonWord);

            addValue(map, SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_TABLE_REFERENCE_KEYWORD.getId(), m_tableReference);

            return map;
        }

        @Override
        void setAttributes(final Map<String, Attribute<? extends Serializable>> attributes) {
            this.m_createTemporaryTable =
                getStringAttribute(attributes, SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_CREATE_TABLE_TEMPORARY);

            this.m_createTableIfNotExists =
                getStringAttribute(attributes, SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_CREATE_TABLE_IF_NOT_EXISTS);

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

            this.m_tableReference =
                getStringAttribute(attributes, SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_TABLE_REFERENCE_KEYWORD);
        }
    }

    static final class JDBCLoggerSettings extends AttributeSetting {

        @Widget(title = "Enable", description = "")
        @Layout(JDBCLoggerSection.class)
        boolean m_enabled = DBConnectionManagerAttributes.ATTRIBUTE_JDBC_LOGGER_ENABLED.getDefaultValue();

        @Override
        Map<String, ? extends Serializable> getAttributes() {
            final Map<String, Serializable> map = new HashMap<String, Serializable>();

            addValue(map, DBConnectionManagerAttributes.ATTRIBUTE_JDBC_LOGGER_ENABLED.getId(), m_enabled);

            return map;
        }

        @Override
        void setAttributes(final Map<String, Attribute<? extends Serializable>> attributes) {
            this.m_enabled =
                getBooleanAttribute(attributes, DBConnectionManagerAttributes.ATTRIBUTE_JDBC_LOGGER_ENABLED);
        }
    }

    static final class JDBCStatementSettings extends AttributeSetting {
        @Widget(title = "Enabled", description = "")
        @Layout(JDBCStatementSection.class)
        boolean m_enabled = DBConnectionManagerAttributes.ATTRIBUTE_STATEMENT_CANCELLATION_ENABLED.getDefaultValue();

        @Widget(title = "Node cancellation polling interval (milliseconds)", description = "")
        @Layout(JDBCStatementSection.class)
        int m_pollingPeriod =
            DBConnectionManagerAttributes.ATTRIBUTE_STATEMENT_CANCELLATION_POLLING_PERIOD.getDefaultValue();

        @Override
        Map<String, ? extends Serializable> getAttributes() {
            final Map<String, Serializable> map = new HashMap<String, Serializable>();

            addValue(map, DBConnectionManagerAttributes.ATTRIBUTE_STATEMENT_CANCELLATION_ENABLED.getId(), m_enabled);
            addValue(map, DBConnectionManagerAttributes.ATTRIBUTE_STATEMENT_CANCELLATION_POLLING_PERIOD.getId(),
                m_pollingPeriod);

            return map;
        }

        @Override
        void setAttributes(final Map<String, Attribute<? extends Serializable>> attributes) {
            this.m_enabled =
                getBooleanAttribute(attributes, DBConnectionManagerAttributes.ATTRIBUTE_STATEMENT_CANCELLATION_ENABLED);

            this.m_pollingPeriod = getIntegerAttribute(attributes,
                DBConnectionManagerAttributes.ATTRIBUTE_STATEMENT_CANCELLATION_POLLING_PERIOD);
        }
    }

    static final class MetadataSettings extends AttributeSetting {
        @Widget(title = "Flatten sub-queries where possible", description = "")
        @Layout(MetadataSection.class)
        boolean m_flattenSubQueries = DefaultDBMetadataReader.ATTRIBUTE_FLATTEN_QUERY.getDefaultValue();

        @Widget(title = "List of table types to show in metadata browser", description = "")
        @Layout(MetadataSection.class)
        String m_tabletypes = DefaultDBMetadataReader.ATTRIBUTE_TABLE_TYPES.getDefaultValue();

        @Widget(title = "Retrieve in configure", description = "")
        @Layout(MetadataSection.class)
        boolean m_retrieveInConfigure =
            DBConnectionManagerAttributes.ATTRIBUTE_METADATA_IN_CONFIGURE_ENABLED.getDefaultValue();

        @Widget(title = "Retrieve in configure timeout (seconds)", description = "")
        @Layout(MetadataSection.class)
        int m_retrieveTimeout = DBConnectionManagerAttributes.ATTRIBUTE_METADATA_IN_CONFIGURE_TIMEOUT.getDefaultValue();

        @Override
        Map<String, ? extends Serializable> getAttributes() {
            final Map<String, Serializable> map = new HashMap<String, Serializable>();

            addValue(map, DefaultDBMetadataReader.ATTRIBUTE_FLATTEN_QUERY.getId(), m_flattenSubQueries);
            addValue(map, DefaultDBMetadataReader.ATTRIBUTE_TABLE_TYPES.getId(), m_tabletypes);
            addValue(map, DBConnectionManagerAttributes.ATTRIBUTE_METADATA_IN_CONFIGURE_ENABLED.getId(),
                m_retrieveInConfigure);
            addValue(map, DBConnectionManagerAttributes.ATTRIBUTE_METADATA_IN_CONFIGURE_TIMEOUT.getId(),
                m_retrieveTimeout);

            return map;
        }

        @Override
        void setAttributes(final Map<String, Attribute<? extends Serializable>> attributes) {
            this.m_flattenSubQueries = getBooleanAttribute(attributes, DefaultDBMetadataReader.ATTRIBUTE_FLATTEN_QUERY);

            this.m_tabletypes = getStringAttribute(attributes, DefaultDBMetadataReader.ATTRIBUTE_TABLE_TYPES);

            this.m_retrieveInConfigure =
                getBooleanAttribute(attributes, DBConnectionManagerAttributes.ATTRIBUTE_METADATA_IN_CONFIGURE_ENABLED);

            this.m_retrieveTimeout =
                getIntegerAttribute(attributes, DBConnectionManagerAttributes.ATTRIBUTE_METADATA_IN_CONFIGURE_TIMEOUT);
        }
    }

    static final class OtherSettings extends AttributeSetting {
        @Widget(title = "Fail if WHERE clause contains any missing value", description = "")
        @Layout(OtherSection.class)
        boolean m_failOnMissing = DefaultDBWriter.ATTRIBUTE_FAIL_ON_MISSING_IN_WHERE_CLAUSE.getDefaultValue();

        @Widget(title = "Fetch size", description = "")
        @Layout(OtherSection.class)
        int m_fetchSize = DBConnectionManagerAttributes.ATTRIBUTE_FETCH_SIZE.getDefaultValue();

        @Widget(title = "Support multiple databases", description = "")
        @Layout(OtherSection.class)
        boolean m_multipleDB = DefaultDBMetadataReader.ATTRIBUTE_CAPABILITY_MULTI_DBS.getDefaultValue();

        @Override
        Map<String, ? extends Serializable> getAttributes() {
            final Map<String, Serializable> map = new HashMap<String, Serializable>();

            addValue(map, DefaultDBWriter.ATTRIBUTE_FAIL_ON_MISSING_IN_WHERE_CLAUSE.getId(), m_failOnMissing);
            addValue(map, DBConnectionManagerAttributes.ATTRIBUTE_FETCH_SIZE.getId(), m_fetchSize);
            addValue(map, DefaultDBMetadataReader.ATTRIBUTE_CAPABILITY_MULTI_DBS.getId(), m_multipleDB);

            return map;
        }

        @Override
        void setAttributes(final Map<String, Attribute<? extends Serializable>> attributes) {
            this.m_failOnMissing =
                getBooleanAttribute(attributes, DefaultDBWriter.ATTRIBUTE_FAIL_ON_MISSING_IN_WHERE_CLAUSE);

            this.m_fetchSize = getIntegerAttribute(attributes, DBConnectionManagerAttributes.ATTRIBUTE_FETCH_SIZE);

            this.m_multipleDB = getBooleanAttribute(attributes, DefaultDBMetadataReader.ATTRIBUTE_CAPABILITY_MULTI_DBS);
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

    private Map<String, Collection<Attribute<?>>> groupAttributes(final Collection<Attribute<?>> attributes) {
        return attributes.stream()
            .collect(Collectors.groupingBy(attr -> attr.getGroup().getId() == null ? "" : attr.getGroup().getId(),
                Collectors.mapping(Function.identity(),
                    Collectors.toCollection(() -> new TreeSet<>(Comparator.comparing(Attribute::getLabel))))));
    }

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
        map.putAll(m_connections.getAttributes());
        map.putAll(m_dialectCap.getAttributes());
        map.putAll(m_dialectSyntax.getAttributes());
        map.putAll(m_jdbcLogger.getAttributes());
        map.putAll(m_jdbcStatement.getAttributes());
        map.putAll(m_metadata.getAttributes());
        map.putAll(m_other.getAttributes());

        return map;
    }
}
