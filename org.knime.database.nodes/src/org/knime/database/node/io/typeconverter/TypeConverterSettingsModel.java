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
package org.knime.database.node.io.typeconverter;

import java.util.ArrayList;
import java.util.List;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.defaultnodesettings.SettingsModel;

/**
 *
 * @author Viktor Buria, KNIME
 */
public abstract class TypeConverterSettingsModel<T> extends SettingsModel {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(TypeConverterSettingsModel.class);

    protected static final int LIMIT_OF_COLUMNS_IN_UI_WARNING = 5;

    protected static final int NUMBER_OF_COLUMNS_IN_UI_WARNING = 3;

    //private static final String ELEMENTS_KEY = "DBReaderRowElements";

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

    protected final String m_config;

    protected final TypeConverterTableModel<T> m_tableModel;

    protected List<TypeConverterTableRow<T>> m_rows = new ArrayList<>();

    public TypeConverterSettingsModel(final String config, final TypeConverterTableModel<T> tableModel) {
        m_config = config;
        m_tableModel = tableModel;
    }

    abstract protected void saveTableRowTo(final TypeConverterTableRow<T> tableRow, final NodeSettingsWO settings);

    abstract protected TypeConverterTableRow<T> loadTableRowFrom(final NodeSettingsRO settings)
        throws InvalidSettingsException;

    abstract protected TypeConverterTableRow<T> createTableRow(final String name, final T type, final String typeConverterId);

    public TypeConverterTableModel<T> getTableModel() {
        return m_tableModel;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected <T extends SettingsModel> T createClone() {
        // TK_TODO Auto-generated method stub
        return null;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected String getModelTypeID() {
        return "SMID_typeselector";
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected String getConfigName() {
        return m_config;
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
        // TK_TODO Auto-generated method stub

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
        final NodeSettingsRO root = settings.getNodeSettings(m_config);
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
        final NodeSettingsWO root = settings.addNodeSettings(m_config);
        int idx = 0;
        for (TypeConverterTableRow<T> row : m_rows) {
            final NodeSettingsWO cfg = root.addNodeSettings("DBReaderRow" + "_" + idx++);
            saveTableRowTo(row, cfg);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String toString() {
        // TK_TODO Auto-generated method stub
        return null;
    }

}
