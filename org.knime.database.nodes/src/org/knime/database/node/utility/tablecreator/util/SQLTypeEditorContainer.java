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
 */
package org.knime.database.node.utility.tablecreator.util;

import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;

import org.knime.database.datatype.converter.registry.DBTypeConverterRegistry;

/**
 * Container for the SQL type editor.
 *
 * @author Mor Kalla
 */
public class SQLTypeEditorContainer {

    private final Map<String, SQLTypeCellEditor> m_sqlCellEditorMap = new HashMap<>();

    /**
     * Returns the SQLTypeCellEditor retrieved from the map using the specified key.
     *
     * @param editorKey key used to retrieve the SQLTypeCellEditor
     * @param relatedColumn related column for the SQLTypeCellEditor
     * @return the SQLTypeCellEditor retrieved from the map
     */
    public SQLTypeCellEditor getSqlTypeCellEditor(final String editorKey, final int relatedColumn) {
        SQLTypeCellEditor editor = m_sqlCellEditorMap.get(editorKey);
        if (editor == null) {
            editor = new SQLTypeCellEditor(relatedColumn);
            m_sqlCellEditorMap.put(editorKey, editor);
        }
        return editor;
    }

    /**
     * A helper method to save settings of SQLTypeCellEditor to StringHistory.
     */
    public void saveSettingsForSqlEditor() {
        for (Entry<String, SQLTypeCellEditor> entry : m_sqlCellEditorMap.entrySet()) {
            entry.getValue().saveSettings();
        }
    }

    /**
     * A helper method to load settings of SQLTypeCellEditor from StringHistory.
     *
     * @param dbTypeConverterRegistry {@link DBTypeConverterRegistry} object
     * @param dbType the type of the database
     */
    public void loadSettingsForSqlEditor(final DBTypeConverterRegistry dbTypeConverterRegistry, final String dbType) {
        for (Entry<String, SQLTypeCellEditor> entry : m_sqlCellEditorMap.entrySet()) {
            entry.getValue().loadSettings(entry.getKey() + "_" + dbType, dbTypeConverterRegistry);
        }
    }

}
