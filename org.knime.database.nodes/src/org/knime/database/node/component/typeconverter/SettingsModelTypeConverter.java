/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME GmbH, Konstanz, Germany
 *  Website: http://www.knime.org; Email: contact@knime.org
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
 *  KNIME and ECLIPSE being a combined program, KNIME GMBH herewith grants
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
 *   Dec 11, 2017 (Viktor_Buria): created
 */
package org.knime.database.node.component.typeconverter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.defaultnodesettings.SettingsModel;

/**
 *
 * @author Viktor Buria, KNIME
 * @param <T>
 */
public abstract class SettingsModelTypeConverter<T> extends SettingsModel {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(SettingsModelTypeConverter.class);

    /**
     * Name of column
     */
    public static final String KEY_NAME = "name";

    /**
     * Name of column type
     */
    public static final String KEY_TYPE = "type";

    /**
     * Name of type to be use for the column type conversion
     */
    public static final String KEY_TYPE_CONVERT_ID = "typeConvertID";

    /**
     * The name of configuration
     */
    private final String m_configName;

    /**
     * The table model
     */
    private final TypeConverterTableModel<T> m_tableModel;

    /**
     * The table rows with a payload
     */
    private List<TypeConverterTableRow<T>> m_rows = new ArrayList<>();

    /**
     * Constructor
     *
     * @param config the name of configuration
     * @param tableModel the type converter table model
     */
    public SettingsModelTypeConverter(final String config, final TypeConverterTableModel<T> tableModel) {
        m_configName = config;
        m_tableModel = tableModel;
    }

    /**
     * Store table row to the Node settings
     *
     * @param tableRow the table row to store
     * @param settings the Node settings
     */
    protected abstract void saveTableRowTo(TypeConverterTableRow<T> tableRow, NodeSettingsWO settings);

    /**
     * @param settings the Node settings
     * @return the restored table row from the Node settings
     * @throws InvalidSettingsException throw this exception if table row can't be restored
     */
    protected abstract TypeConverterTableRow<T> loadTableRowFrom(NodeSettingsRO settings)
        throws InvalidSettingsException;

    /**
     *
     * Create a new table row
     *
     * @param name the name
     * @param type the type for conversion
     * @param typeConverterId the type converter's key
     * @return the new table row
     */
    protected abstract TypeConverterTableRow<T> createTableRow(String name, T type, String typeConverterId);

    /**
     * @return the table model
     */
    protected TypeConverterTableModel<T> getTableModel() {
        return m_tableModel;
    }

    /**
     * @return the list of table rows
     */
    public List<TypeConverterTableRow<T>> getRows() {
        return Collections.unmodifiableList(m_rows);
    }

    /**
     * @param rows the list of converter table rows to set.
     */
    protected void setRows(final List<TypeConverterTableRow<T>> rows) {
        m_rows = rows;
    }

    /**
     * @return <code>true</code> when table model has rows, otherwise <code>false</code>
     */
    public boolean isEmpty() {
        return m_rows.isEmpty();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected String getModelTypeID() {
        return "SMID_typeconverter";
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected String getConfigName() {
        return m_configName;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void saveSettingsForDialog(final NodeSettingsWO settings) throws InvalidSettingsException {
        saveSettingsForModel(settings);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void validateSettingsForModel(final NodeSettingsRO settings) throws InvalidSettingsException {
        //do nothing
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void loadSettingsForModel(final NodeSettingsRO settings) throws InvalidSettingsException {
        if (settings == null) {
            throw new IllegalArgumentException("settings must not be null");
        }

        m_rows.clear();
        final NodeSettingsRO root = settings.getNodeSettings(m_configName);
        for (String settingsKey : root.keySet()) {
            final NodeSettingsRO cfg = root.getNodeSettings(settingsKey);
            m_rows.add(loadTableRowFrom(cfg));
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void saveSettingsForModel(final NodeSettingsWO settings) {
        final NodeSettingsWO root = settings.addNodeSettings(m_configName);
        int idx = 0;
        for (TypeConverterTableRow<T> row : m_rows) {
            final NodeSettingsWO cfg = root.addNodeSettings("row" + "_" + idx++);
            saveTableRowTo(row, cfg);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String toString() {
        return getClass().getSimpleName() + " ('" + m_configName + "')";
    }

}
