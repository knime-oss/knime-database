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

package org.knime.database.node.utility.tablecreator.util;

import java.sql.SQLType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.data.convert.map.ConsumptionPath;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.defaultnodesettings.SettingsModelBoolean;
import org.knime.core.node.defaultnodesettings.SettingsModelString;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.dialect.DBColumn;
import org.knime.database.dialect.DBUniqueConstraint;
import org.knime.database.node.utility.tablecreator.DBTableCreateNodeModel2;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;

/**
 * A configuration class to store the settings of DBTable.
 *
 * @author Mor Kalla
 */
@Deprecated
public class DBTableCreatorConfiguration {

    /** Default schema. **/
    public static final String DEFAULT_SCHEMA = "";

    /** Default table name. **/
    public static final String DEFAULT_TABLE_NAME = "";

    /** Default temporary table value. **/
    public static final boolean DEFAULT_IS_TEMP_TABLE = false;

    /** Default fail if not exists value. **/
    public static final boolean DEFAULT_FAIL_IF_TABLE_EXISTS = false;

    /** Default use dynamic settings value. **/
    public static final boolean DEFAULT_USE_DYNAMIC_SETTINGS = false;

    /** Configuration key for the schema. **/
    public static final String CFG_SCHEMA = "Schema";

    /** Configuration key for the table name. **/
    public static final String CFG_TABLE_NAME = "TableName";

    /** Configuration key for the temporary table. **/
    public static final String CFG_TEMP_TABLE = "TempTable";

    /** Configuration key for fail if table exists. **/
    public static final String CFG_FAIL_IF_TABLE_EXISTS = "FailIfTableExists";

    /** Configuration key for use dynamic settings. **/
    public static final String CFG_USE_DYNAMIC_SETTINGS = "UseDynamicSettings";

    /** Configuration key for additional SQL statement. **/
    public static final String CFG_ADDITIONAL_OPTIONS = "AdditionalOptions";

    /** Configuration key for the column definitions settings. **/
    public static final String CFG_COLUMNS_SETTINGS = "Columns";

    /** Configuration key for the key definitions settings. **/
    public static final String CFG_KEYS_SETTINGS = "Keys";

    /** Configuration key for the column name based type mapping. **/
    public static final String CFG_NAME_BASED_TYPE_MAPPING = "NameBasedTypeMapping";

    /** Configuration key for the knime type based mapping. **/
    public static final String CFG_KNIME_BASED_TYPE_MAPPING = "KnimeBasedTypeMapping";

    /** Configuration key for the column name based keys mapping. **/
    public static final String CFG_NAME_BASED_KEYS = "NameBasedKeys";

    private final SettingsModelString m_schemaSettingsModel = new SettingsModelString(CFG_SCHEMA, DEFAULT_SCHEMA);

    private final SettingsModelString m_tableNameSettingsModel = new SettingsModelString(CFG_TABLE_NAME, "");

    private final SettingsModelBoolean m_tempTableSettingsModel =
        new SettingsModelBoolean(CFG_TEMP_TABLE, DEFAULT_IS_TEMP_TABLE);

    private final SettingsModelBoolean m_failIfTableExistsSettingsModel =
        new SettingsModelBoolean(CFG_FAIL_IF_TABLE_EXISTS, DEFAULT_FAIL_IF_TABLE_EXISTS);

    private final SettingsModelBoolean m_useDynamicSettingsModel =
        new SettingsModelBoolean(CFG_USE_DYNAMIC_SETTINGS, DEFAULT_USE_DYNAMIC_SETTINGS);

    private final SettingsModelString m_additionalOptionsModel = new SettingsModelString(CFG_ADDITIONAL_OPTIONS, "");

    private final Map<String, List<RowElement>> m_tableMap = new HashMap<>();

    private DataTableSpec m_tableSpec;

    private SQLTypeEditorContainer m_sqlTypeEditorContainer;

    private DBTypeMappingService<?, ?> m_dbTypeMappingService;

    private DataTypeMappingConfiguration<SQLType> m_dbTypeMappingConfiguration;

    /**
     * Creates a new instance of DBTableCreatorConfiguration.
     */
    public DBTableCreatorConfiguration() {
        m_tableMap.put(CFG_COLUMNS_SETTINGS, new ArrayList<RowElement>());
        m_tableMap.put(CFG_KEYS_SETTINGS, new ArrayList<RowElement>());
        m_tableMap.put(CFG_NAME_BASED_TYPE_MAPPING, new ArrayList<RowElement>());
        m_tableMap.put(CFG_KNIME_BASED_TYPE_MAPPING, new ArrayList<RowElement>());
        m_tableMap.put(CFG_NAME_BASED_KEYS, new ArrayList<RowElement>());

        m_schemaSettingsModel.setEnabled(!m_tempTableSettingsModel.getBooleanValue());
    }

    /**
     * Updates the SQL type editor container.
     *
     * @param sqlTypeEditorContainer the given {@link SQLTypeEditorContainer}
     */
    public void updateSQLTypeEditorContainer(final SQLTypeEditorContainer sqlTypeEditorContainer) {
        m_sqlTypeEditorContainer = sqlTypeEditorContainer;
    }

    /**
     * Gets the provided {@code SQLTypeEditorContainer} object.
     *
     * @return {@link SQLTypeEditorContainer} object
     */
    public SQLTypeEditorContainer getSQLTypeEditorContainer() {
        return m_sqlTypeEditorContainer;
    }

    /**
     * Gets the settings model for schema.
     *
     * @return {@link SettingsModelString} for table schema
     */
    public SettingsModelString getSchemaSettingsModel() {
        return m_schemaSettingsModel;
    }

    /**
     * Gets the settings model for table name.
     *
     * @return {@link SettingsModelString} for table name
     */
    public SettingsModelString getTableNameSettingsModel() {
        return m_tableNameSettingsModel;
    }

    /**
     * Gets the settings model for temporary table flag.
     *
     * @return {@link SettingsModelBoolean} for temporary table
     */
    public SettingsModelBoolean getTempTableSettingsModel() {
        return m_tempTableSettingsModel;
    }

    /**
     * Gets the settings model for fail if table exists flag.
     *
     * @return {@link SettingsModelBoolean} for fail if table exists
     */
    public SettingsModelBoolean getFailIfTableExistsSettingsModel() {
        return m_failIfTableExistsSettingsModel;
    }

    /**
     * Gets the settings model for use dynamic settings flag.
     *
     * @return {@link SettingsModelBoolean} for use dynamic settings
     */
    public SettingsModelBoolean getUseDynamicSettingsModel() {
        return m_useDynamicSettingsModel;
    }

    /**
     * Returns the schema.
     *
     * @return the schema
     */
    public String getSchema() {
        return m_schemaSettingsModel.getStringValue();
    }

    /**
     * Sets the schema.
     *
     * @param schema the schema to set
     */
    public void setSchema(final String schema) {
        m_schemaSettingsModel.setStringValue(schema);
    }

    /**
     * Returns the table name.
     *
     * @return the table name
     */
    public String getTableName() {
        return m_tableNameSettingsModel.getStringValue();
    }

    /**
     * Sets the table name.
     *
     * @param tableName the table name to set
     */
    public void setTableName(final String tableName) {
        m_tableNameSettingsModel.setStringValue(tableName);
    }

    /**
     * Returns true if the table is a temporary table, otherwise returns false.
     *
     * @return true if the table is a temporary table, otherwise false
     */
    public boolean isTempTable() {
        return m_tempTableSettingsModel.getBooleanValue();
    }

    /**
     * Sets to true if the table is a temporary table, otherwise set to false.
     *
     * @param isTempTable true if the table is a temporary table, otherwise false
     */
    public void setTempTable(final boolean isTempTable) {
        m_tempTableSettingsModel.setBooleanValue(isTempTable);
    }

    /**
     * Gets if the node should fail if table exists or not.
     *
     * @return true if the node should fail if the table exists, otherwise false
     */
    public boolean failIfTableExists() {
        return m_failIfTableExistsSettingsModel.getBooleanValue();
    }

    /**
     * Gets if the the dynamic settings should be used or not.
     *
     * @return true if the the dynamic settings should be used, otherwise false
     */
    public boolean useDynamicSettings() {
        return m_useDynamicSettingsModel.getBooleanValue();
    }

    /**
     * Gets the additional options.
     *
     * @return the additional options
     */
    public String getAdditionalOptions() {
        return m_additionalOptionsModel.getStringValue();
    }

    /**
     * Sets the additional options.
     *
     * @param options the additional options to set
     */
    public void setAdditionalOptions(final String options) {
        m_additionalOptionsModel.setStringValue(options);
    }

    /**
     * Returns the DataTableSpec instance.
     *
     * @return the {@link DataTableSpec} instance. Can be {@code null}
     */
    public DataTableSpec getTableSpec() {
        return m_tableSpec;
    }

    /**
     * Returns the columns.
     *
     * @return the columns
     */
    public List<DBColumn> getColumns() {
        final List<DBColumn> columns = new ArrayList<>();
        for (RowElement el : getRowElements(CFG_COLUMNS_SETTINGS)) {
            final ColumnElement col = (ColumnElement)el;
            columns.add(col.getDBColumn());
        }
        return columns;
    }

    /**
     * Returns the keys.
     *
     * @return the keys
     */
    public List<DBUniqueConstraint> getKeys() {
        final List<DBUniqueConstraint> keys = new ArrayList<>();
        for (RowElement el : getRowElements(CFG_KEYS_SETTINGS)) {
            final KeyElement elem = (KeyElement)el;
            keys.add(elem.getDBKey());
        }
        return keys;
    }

    /**
     * Returns the list of RowElements retrieved from the map using the specified key.
     *
     * @param cfgKey key used to retrieve the RowElements
     * @return the list of RowElements retrieved from the map
     */
    public List<RowElement> getRowElements(final String cfgKey) {
        return m_tableMap.computeIfAbsent(cfgKey, k -> new ArrayList<>());
    }

    /**
     * Sets the data table specification.
     *
     * @param spec the given {@link DataTableSpec} object.
     */
    public void setTableSpec(final DataTableSpec spec) {
        m_tableSpec = spec;
    }

    /**
     * Sets {@code DBTypeMappingService<?, ?> } and {@code DataTypeMappingConfiguration<SQLType> } which are used
     * when creating the default column mapping.
     *
     * @param service {@link DBTypeMappingService}
     * @param typeMapping the {@link DataTypeMappingConfiguration} object
     */
    public void setDBTypeMappingInfo(final DBTypeMappingService<?, ?> service,
        final DataTypeMappingConfiguration<SQLType> typeMapping) {
        m_dbTypeMappingService = service;
        m_dbTypeMappingConfiguration = typeMapping;
    }

    /**
     * Gets {@code true} if the table spec is new.
     *
     * @param spec the input {@link DataTableSpec}
     * @return {@code true} if the given {@link DataTableSpec} is a new one, otherwise {@code false}
     */
    public boolean isNewTableSpec(final DataTableSpec spec) {
        return (spec != null) && (m_tableSpec == null || !m_tableSpec.equalStructure(spec));
    }

    /**
     * Loads settings for NodeModel.
     *
     * @param settings NodeSettingsRO instance to load from
     * @throws InvalidSettingsException if the settings are invalid
     */
    public void loadSettingsForModel(final NodeSettingsRO settings) throws InvalidSettingsException {
        if (settings == null) {
            throw new IllegalArgumentException("settings must not be null");
        }

        loadSettingsForSettingsModel(settings);
        loadSettingsForRowElements(CFG_NAME_BASED_TYPE_MAPPING, settings);
        loadSettingsForRowElements(CFG_KNIME_BASED_TYPE_MAPPING, settings);
        loadSettingsForRowElements(CFG_NAME_BASED_KEYS, settings);
        loadSettingsForRowElements(CFG_COLUMNS_SETTINGS, settings);
        loadSettingsForRowElements(CFG_KEYS_SETTINGS, settings);
    }

    /**
     * Loads settings for NodeDialog.
     *
     * @param settings {@link NodeSettingsRO} instance to load from
     * @param specs {@link PortObjectSpec}s to load from
     * @throws NotConfigurableException if settings are invalid
     */
    public void loadSettingsForDialog(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {
        try {
            loadSettingsForModel(settings);
            m_tableSpec = (DataTableSpec)specs[1];

            if (m_tableSpec != null && (useDynamicSettings() || getColumns().isEmpty())) {
                m_useDynamicSettingsModel.setBooleanValue(true);
                loadColumnSettingsFromTableSpec(m_tableSpec);
                if (useDynamicSettings()) {
                    updateKeysWithDynamicSettings();
                }
            } else {
                loadSettingsForRowElements(CFG_COLUMNS_SETTINGS, settings);
                loadSettingsForRowElements(CFG_KEYS_SETTINGS, settings);
            }
        } catch (InvalidSettingsException e) {
            throw new NotConfigurableException(e.getMessage());
        }
    }

    /**
     * A helper method to load settings for all SettingsModel instances.
     *
     * @param settings NodeSettingsRO instance to load from
     * @throws InvalidSettingsException if the settings are invalid
     */
    private void loadSettingsForSettingsModel(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_tableNameSettingsModel.loadSettingsFrom(settings);
        m_tempTableSettingsModel.loadSettingsFrom(settings);
        m_schemaSettingsModel.setEnabled(!m_tempTableSettingsModel.getBooleanValue());
        m_schemaSettingsModel.loadSettingsFrom(settings);
        m_failIfTableExistsSettingsModel.loadSettingsFrom(settings);
        m_useDynamicSettingsModel.loadSettingsFrom(settings);
        m_additionalOptionsModel.loadSettingsFrom(settings);
        if (StringUtils.isBlank(getTableName())) {
            setTableName(DEFAULT_TABLE_NAME);
        }
    }

    /**
     * A helper method to load settings for all RowElements.
     *
     * @param cfgKey key used to retrieve the RowElement list from the map
     * @param settings NodeSettingsRO instance to load from
     * @throws InvalidSettingsException if the settings are invalid
     */
    private void loadSettingsForRowElements(final String cfgKey, final NodeSettingsRO settings)
        throws InvalidSettingsException {
        final NodeSettingsRO root = settings.getNodeSettings(cfgKey);
        final List<RowElement> elements = m_tableMap.get(cfgKey);
        elements.clear();
        for (String settingsKey : root.keySet()) {
            final NodeSettingsRO cfg = root.getNodeSettings(settingsKey);
            final RowElement elem = createRowElement(cfgKey, cfg);
            if (elem != null) {
                elements.add(elem);
            }
        }
    }

    /**
     * A helper method to create a new instance of RowElement from NodeSettingsRO instance.
     *
     * @param cfgKey key to determine which kind of RowElement to create
     * @param settings NodeSettingsRO instance used to create a new RowElement
     * @return a new instance of RowElement
     */
    private RowElement createRowElement(final String cfgKey, final NodeSettingsRO settings) {
        switch (cfgKey) {
            case CFG_COLUMNS_SETTINGS:
                return new ColumnElement(settings);
            case CFG_KEYS_SETTINGS:
                final KeyElement elem = new KeyElement(settings);
                final Set<ColumnElement> columns = new HashSet<>();
                for (DBColumn dbCol : elem.getColumns()) {
                    boolean isFound = false;
                    for (RowElement el : getRowElements(CFG_COLUMNS_SETTINGS)) {
                        final ColumnElement colElem = (ColumnElement)el;
                        if (dbCol.getName().equalsIgnoreCase(colElem.getColumnName())) {
                            columns.add(colElem);
                            isFound = true;
                            break;
                        }
                    }
                    if (!isFound) {
                        throw new IllegalArgumentException(String.format("Column '%s' is undefined", dbCol.getName()));
                    }
                }
                elem.setColumnElements(columns);
                return elem;
            case CFG_NAME_BASED_TYPE_MAPPING:
                return new NameBasedMappingElement(settings);
            case CFG_KNIME_BASED_TYPE_MAPPING:
                return new KNIMEBasedMappingElement(settings);
            case CFG_NAME_BASED_KEYS:
                return new NameBasedKeysElement(settings);
            default:
                return null;
        }
    }

    /**
     * Validates settings.
     *
     * @param settings settings to validate
     * @throws InvalidSettingsException if settings are invalid
     */
    public void validateSettings(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_schemaSettingsModel.validateSettings(settings);
        m_tableNameSettingsModel.validateSettings(settings);
        m_tempTableSettingsModel.validateSettings(settings);
        m_failIfTableExistsSettingsModel.validateSettings(settings);
        m_useDynamicSettingsModel.validateSettings(settings);
        for (String key : m_tableMap.keySet()) {
            settings.getNodeSettings(key);
        }
    }

    /**
     * Saves settings for NodeModel.
     *
     * @param settings NodeSettingsWO instance to save settings to
     */
    public void saveSettingsForModel(final NodeSettingsWO settings) {
        m_schemaSettingsModel.saveSettingsTo(settings);
        m_tableNameSettingsModel.saveSettingsTo(settings);
        m_tempTableSettingsModel.saveSettingsTo(settings);
        m_failIfTableExistsSettingsModel.saveSettingsTo(settings);
        m_useDynamicSettingsModel.saveSettingsTo(settings);
        m_additionalOptionsModel.saveSettingsTo(settings);
        for (Entry<String, List<RowElement>> entry : m_tableMap.entrySet()) {
            final NodeSettingsWO root = settings.addNodeSettings(entry.getKey());
            int idx = 0;
            for (RowElement elem : entry.getValue()) {
                final NodeSettingsWO cfg = root.addNodeSettings(elem.getPrefix() + idx++);
                elem.saveSettingsTo(cfg);
            }
        }
    }

    /**
     * Saves settings for NodeDialog.
     *
     * @param settings NodeSettingsWO instance to save settings to
     * @throws InvalidSettingsException if settings are invalid
     */
    public void saveSettingsForDialog(final NodeSettingsWO settings) throws InvalidSettingsException {
        if (StringUtils.isEmpty(getTableName())) {
            throw new InvalidSettingsException(DBTableCreateNodeModel2.MSG_EMPTY_TABLE);
        }
        saveSettingsForModel(settings);
    }

    /**
     * Loads column settings from table spec.
     *
     * @param spec DataTableSpec to load from
     * @throws InvalidSettingsException if the mapping is invalid
     */
    public void loadColumnSettingsFromTableSpec(final DataTableSpec spec) throws InvalidSettingsException {
        if (spec == null) {
            throw new IllegalArgumentException("spec cannot be null");
        }

        final List<RowElement> columnElements = getRowElements(CFG_COLUMNS_SETTINGS);
        columnElements.clear();

        final List<RowElement> nameBasedMappingElements = getRowElements(CFG_NAME_BASED_TYPE_MAPPING);
        final List<RowElement> knimeBasedMappingElements = getRowElements(CFG_KNIME_BASED_TYPE_MAPPING);

        //get the default consumption paths for the input spec
        final ConsumptionPath[] consumptionPaths = m_dbTypeMappingConfiguration.getConsumptionPathsFor(spec);

        for (int colIdx = 0; colIdx < spec.getNumColumns(); colIdx++) {
            final DataColumnSpec colSpec = spec.getColumnSpec(colIdx);
            final String name = colSpec.getName();
            boolean isMatched = false;
            SQLTypeUI sqlTypeUI = null;
            boolean notNull = false;

            if (useDynamicSettings()) {
                for (final RowElement el : nameBasedMappingElements) {
                    final NameBasedMappingElement elem = (NameBasedMappingElement)el;
                    final Pattern pattern =
                        PatternUtil.compile(elem.getNamePattern(), elem.isRegex(), Pattern.CASE_INSENSITIVE);
                    final Matcher matcher = pattern.matcher(name);
                    if (matcher.matches()) {
                        sqlTypeUI = elem.getSqlType();
                        notNull = elem.isNotNull();
                        isMatched = true;
                        break;
                    }
                }

                if (!isMatched) { // No match on name-based mapping, try to look at Knime-based mapping
                    for (final RowElement el : knimeBasedMappingElements) {
                        final KNIMEBasedMappingElement elem = (KNIMEBasedMappingElement)el;
                        final DataType colType = colSpec.getType();
                        final DataType elementType = elem.getKnimeType();
                        if (elementType.equals(colType)) {
                            sqlTypeUI = elem.getSqlType();
                            notNull = elem.isNotNull();
                            isMatched = true;
                            break;
                        }
                    }
                }
            }

            if (!isMatched) { // No match on name-based and knime-based mapping, use default value from type mapping
                final ConsumptionPath consumptionPath = consumptionPaths[colIdx];
                final SQLType sqlType = (SQLType)consumptionPath.getConsumerFactory().getDestinationType();
                final String columnType = m_dbTypeMappingService.getColumnType(sqlType);
                sqlTypeUI = new SQLTypeUI(sqlType, columnType);
            }

            final ColumnElement elem = new ColumnElement(name, colSpec.getType(), sqlTypeUI, notNull);
            columnElements.add(elem);
        }

    }

    /**
     * A helper method to update the keys with dynamic settings if available.
     */
    public void updateKeysWithDynamicSettings() {
        final List<RowElement> keyElements = getRowElements(CFG_KEYS_SETTINGS);
        keyElements.clear();
        final List<RowElement> nameBasedKeyElems = getRowElements(CFG_NAME_BASED_KEYS);
        if (!nameBasedKeyElems.isEmpty()) {
            final List<RowElement> colElems = getRowElements(CFG_COLUMNS_SETTINGS);
            for (final RowElement el : nameBasedKeyElems) {
                final NameBasedKeysElement nameBasedKeyElem = (NameBasedKeysElement)el;
                // Looking for columns that match the search pattern
                final Set<ColumnElement> columns = new HashSet<>();
                final String searchPattern = nameBasedKeyElem.getNamePattern();
                final Pattern pattern =
                    PatternUtil.compile(searchPattern, nameBasedKeyElem.isRegex(), Pattern.CASE_INSENSITIVE);
                for (final RowElement re : colElems) {
                    final ColumnElement colElem = (ColumnElement)re;
                    final Matcher m = pattern.matcher(colElem.getColumnName());
                    if (m.matches()) {
                        columns.add(colElem);
                    }
                }

                // Add a new key if there is at least one column that matches the search pattern
                if (!columns.isEmpty()) {
                    final String keyName = nameBasedKeyElem.getKeyName();
                    final boolean primaryKey = nameBasedKeyElem.isPrimaryKey();
                    final KeyElement newElem = new KeyElement(keyName, columns, primaryKey);
                    keyElements.add(newElem);
                }
            }
        }
    }

    /**
     * Updates SQL types according to table creator mapping.
     *
     * @return the optional message that contains column type changes
     */
    public Optional<String> updateSQLTypes() {
        final Map<String, String> changedColumns = new HashMap<>();

        replaceColumns(changedColumns, m_tableMap.get(CFG_COLUMNS_SETTINGS));
        replaceColumns(changedColumns, m_tableMap.get(CFG_NAME_BASED_TYPE_MAPPING));
        replaceColumns(changedColumns, m_tableMap.get(CFG_KNIME_BASED_TYPE_MAPPING));

        if (!changedColumns.isEmpty()) {

            final StringBuilder message = new StringBuilder("Type changes: \n");
            for (Entry<String, String> entry : changedColumns.entrySet()) {
                message.append(entry.getKey() + " -> " + entry.getValue() + "\n");
            }

            return Optional.of(message.toString());

        }
        return Optional.empty();
    }

    private void replaceColumns(final Map<String, String> changedColumns, final List<RowElement> elements) {
        for (RowElement rowElement : elements) {
            final SQLTypeHolderElement columnElement = (SQLTypeHolderElement)rowElement;
            final SQLTypeUI sqlTypeUI = columnElement.getSqlType();
            if (!sqlTypeUI.isManuallyAdded()) {
                final SQLType type = sqlTypeUI.getSqlType().get();
                final String oldType = sqlTypeUI.toString();
                final String newType = m_dbTypeMappingService.getColumnType(type);

                if (!oldType.equals(newType)) {
                    columnElement.setSqlType(new SQLTypeUI(type, newType));
                    changedColumns.put(oldType, newType);
                }
            }
        }
    }

    /**
     * Returns the prefix of RowElement.
     *
     * @param cfgKey key to identify the kind of RowElement
     * @return the prefix of RowElement
     */
    static String getPrefix(final String cfgKey) {
        switch (cfgKey) {
            case CFG_COLUMNS_SETTINGS:
                return ColumnElement.DEFAULT_PREFIX;
            case CFG_KEYS_SETTINGS:
                return KeyElement.DEFAULT_PREFIX;
            case CFG_NAME_BASED_TYPE_MAPPING:
                return NameBasedMappingElement.DEFAULT_PREFIX;
            case CFG_KNIME_BASED_TYPE_MAPPING:
                return KNIMEBasedMappingElement.DEFAULT_PREFIX;
            case CFG_NAME_BASED_KEYS:
                return NameBasedKeysElement.DEFAULT_PREFIX;
            default:
                return null;
        }
    }

}
