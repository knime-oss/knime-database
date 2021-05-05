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

package org.knime.database.node.component.dbrowser;

import javax.swing.event.ChangeListener;

import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.ImmutableTriple;
import org.apache.commons.lang3.tuple.Triple;
import org.knime.core.node.FlowVariableModel;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.config.Config;
import org.knime.core.node.defaultnodesettings.SettingsModel;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.workflow.FlowVariable;
import org.knime.core.node.workflow.VariableType.StringType;
import org.knime.core.util.Pair;
import org.knime.database.model.DBColumnContainer;
import org.knime.database.model.DBTable;
import org.knime.database.model.impl.DefaultDBColumnContainer;
import org.knime.database.model.impl.DefaultDBTable;

/**
 * Settings model for database metadata.
 *
 * @author Noemi Balassa
 */
public class SettingsModelDBMetadata extends SettingsModel {

    /**
     * Default configuration name.
     * @since 4.4
     */
    public static final String DEFAULT_CONFIG_NAME = "dbTable";

    /**
     * No table name error message.
     */
    public static final String MSG_NO_TABLE_NAME = "Please provide the table name";

    private static final String DATABASE = "database";

    private static final String SCHEMA = "schema";

    private static final String TABLE = "table";

    private static final String DATABASE_DEFAULT = "";

    //user facing it is database internal it is called catalog
    private String m_database = "";

    private String m_schema = "";

    private String m_table = "";

    private final String m_configName;

    private boolean m_optional;

    /**
     * Constructs a {@link SettingsModelDBMetadata} object with the default configuration name.
     * @see #DEFAULT_CONFIG_NAME
     * @since 4.4
     */
    public SettingsModelDBMetadata() {
        this(DEFAULT_CONFIG_NAME);
    }

    /**
     * Constructs a {@link SettingsModelDBMetadata} object.
     *
     * @param configName the key of the configuration element containing the data of the settings model.
     */
    public SettingsModelDBMetadata(final String configName) {
        this(configName, false);
    }

    /**
     * Constructs a {@link SettingsModelDBMetadata} object.
     *
     * @param configName the key of the configuration element containing the data of the settings model.
     * @param optional <code>true</code> if the table name is optional
     */
    public SettingsModelDBMetadata(final String configName, final boolean optional) {
        m_configName = configName;
        m_optional = optional;
    }

    /**
     * Get the database (internal catalog) name.
     *
     * @return the database name
     * @since 4.4
     */
    public String getDatabase() {
        return m_database;
    }

    /**
     * Get the schema name.
     *
     * @return schema the schema name
     */
    public String getSchema() {
        return m_schema;
    }

    /**
     * Get the table name.
     *
     * @return table the table name
     */
    public String getTable() {
        return m_table;
    }

    /**
     * Set the schema and table values.
     *
     * @param schema the schema name
     * @param table the table name
     * @deprecated use {@link #setValues(DBColumnContainer)} instead
     */
    @Deprecated
    public void setValues(final String schema, final String table) {
        setValues(DATABASE_DEFAULT, schema, table);
    }

    /**
     * Set the {@link DBColumnContainer} values.
     *
     * @param container with all necessary information
     * @since 4.4
     */
    public void setValues(final DBColumnContainer container) {
        setValues(container.getCatalogName(), container.getSchemaName(), container.getName());
    }

    /**
     * Set the database, schema and table values.
     *
     * @param database the database name
     * @param schema the schema name
     * @param table the table name
     * @since 4.4
     */
    private void setValues(final String database, final String schema, final String table) {
        boolean changed = false;
        changed = setDatabase(database) || changed;
        changed = setSchema(schema) || changed;
        changed = setTable(table) || changed;
        if (changed) {
            notifyChangeListeners();
        }
    }

    /**
     * Gets the {@link DBColumnContainer} representation of this metadata.
     *
     * @return a {@link DBColumnContainer} that contains the same schema and table names.
     * @since 4.4
     */
    public DBColumnContainer toDBColumnContainer() {
        return new DefaultDBColumnContainer(m_table, m_schema, m_database);
    }

    /**
     * Gets the {@link DBTable} representation of this metadata.
     *
     * @return a {@link DBTable} that contains the same schema and table names.
     */
    public DBTable toDBTable() {
        return new DefaultDBTable(m_table, m_schema, m_database);
    }

    @SuppressWarnings("unchecked")
    @Override
    protected SettingsModelDBMetadata createClone() {
        return new SettingsModelDBMetadata(m_configName);
    }

    @Override
    protected String getModelTypeID() {
        return "SMID_dbmetadata";
    }

    @Override
    protected String getConfigName() {
        return m_configName;
    }

    @Override
    protected void loadSettingsForDialog(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {
        // Does not prevent the dialog from opening if the configuration is missing.
        if (settings.containsKey(m_configName)) {
            try {
                loadSettingsForModel(settings);
            } catch (InvalidSettingsException ex) {
                throw new NotConfigurableException(ex.getMessage(), ex);
            }
        }
    }

    @Override
    protected void loadSettingsForModel(final NodeSettingsRO settings) throws InvalidSettingsException {
        final NodeSettingsRO metadataSettings = settings.getNodeSettings(m_configName);
        setValues(metadataSettings.getString(DATABASE, DATABASE_DEFAULT),
            metadataSettings.getString(SCHEMA, m_schema),
            metadataSettings.getString(TABLE, m_table));
    }

    @Override
    protected void prependChangeListener(final ChangeListener l) {
        super.prependChangeListener(l);
    }

    @Override
    protected void saveSettingsForDialog(final NodeSettingsWO settings) throws InvalidSettingsException {
        saveSettingsForModel(settings);
    }

    @Override
    protected void saveSettingsForModel(final NodeSettingsWO settings) {
        final Config config = settings.addConfig(m_configName);
        config.addString(DATABASE, m_database);
        config.addString(SCHEMA, m_schema);
        config.addString(TABLE, m_table);
    }

    @Override
    protected void validateSettingsForModel(final NodeSettingsRO settings) throws InvalidSettingsException {
        final Config config = settings.getConfig(m_configName);
        final String table = config.getString(TABLE, m_table);
        if (!m_optional && StringUtils.isBlank(table)) {
            throw new InvalidSettingsException(MSG_NO_TABLE_NAME);
        }
    }

    private boolean setDatabase(final String newValue) {
        final boolean sameValue = sameValue(newValue, m_database);
        m_database = newValue;
        return !sameValue;
    }

    private boolean setSchema(final String newValue) {
        final boolean sameValue = sameValue(newValue, m_schema);
        m_schema = newValue;
        return !sameValue;
    }

    private boolean setTable(final String newValue) {
        final boolean sameValue = sameValue(newValue, m_table);
        m_table = newValue;
        return !sameValue;
    }

    private static boolean sameValue(final String newValue, final String oldValue) {
        final boolean sameValue;
        if (newValue == null) {
            sameValue = (oldValue == null);
        } else {
            sameValue = newValue.equals(oldValue);
        }
        return sameValue;
    }

    /**
     * @param creator {@link FlowVariableModelCreator}
     * @return {@link Pair} with the schema {@link FlowVariableModel} as first element and the
     * table {@link FlowVariableModel} as second element
     * @deprecated use {@link #registerVariableModels(VariableModelCreator)} instead
     */
    @Deprecated
    public Pair<FlowVariableModel, FlowVariableModel> registerFlowVariableModels(
        final FlowVariableModelCreator creator) {
        final FlowVariableModel schemaModel = creator.create(new String[] {m_configName, SCHEMA},
            FlowVariable.Type.STRING);
        final FlowVariableModel tableModel = creator.create(new String[] {m_configName, TABLE},
            FlowVariable.Type.STRING);
        return new Pair<>(schemaModel, tableModel);
    }


    /**
     * @param creator {@link FlowVariableModelCreator}
     * @return {@link Triple} with the catalog {@link FlowVariableModel} as left, the schema {@link FlowVariableModel}
     * as middle and the table {@link FlowVariableModel} as right element
     * @since 4.4
     */
    public Triple<FlowVariableModel, FlowVariableModel, FlowVariableModel> registerVariableModels(
        final VariableModelCreator<String> creator) {
        final FlowVariableModel catalogModel = creator.create(new String[] {m_configName, DATABASE},
            StringType.INSTANCE);
        final FlowVariableModel schemaModel = creator.create(new String[] {m_configName, SCHEMA},
            StringType.INSTANCE);
        final FlowVariableModel tableModel = creator.create(new String[] {m_configName, TABLE},
            StringType.INSTANCE);
        return new ImmutableTriple<>(catalogModel, schemaModel, tableModel);
    }

    @Override
    public String toString() {
        final StringBuilder builder = new StringBuilder();
        builder.append("SettingsModelDBMetadata [m_database=");
        builder.append(m_database);
        builder.append(", m_schema=");
        builder.append(m_schema);
        builder.append(", m_table=");
        builder.append(m_table);
        builder.append(", m_configName=");
        builder.append(m_configName);
        builder.append(", m_optional=");
        builder.append(m_optional);
        builder.append("]");
        return builder.toString();
    }


}
