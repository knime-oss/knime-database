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
 *   2017. nov. 20. (Mor_Kalla): created
 */
package org.knime.database.node.io.reader.util;

import java.sql.SQLType;
import java.util.ArrayList;
import java.util.List;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.database.api.DBDataObject;
import org.knime.database.api.impl.TypeConverterUtil;
import org.knime.database.metadata.model.DBColumn;
import org.knime.database.types.DB2KNIMETypeConverterFactory;

/**
 *
 * @author Mor_Kalla
 */
public class DBReaderConfig {

    private final static String ELEMENTS_KEY = "elements";

    private List<DBReaderTableRow> m_rowElements = new ArrayList<>();

    private TypeConverterUtil m_typeConverterUtil;

    private DBDataObject m_dbDataObject;

    /**
     * @return the typeConverterUtil
     */
    public TypeConverterUtil getTypeConverterUtil() {
        return m_typeConverterUtil;
    }

    /**
     * @param typeConverterUtil the typeConverterUtil to set
     */
    public void setTypeConverterUtil(final TypeConverterUtil typeConverterUtil) {
        m_typeConverterUtil = typeConverterUtil;
    }

    /**
     * @return the dbDataObject
     */
    public DBDataObject getDbDataObject() {
        return m_dbDataObject;
    }

    /**
     * @return the rowElements
     */
    public List<DBReaderTableRow> getRowElements() {
        return m_rowElements;
    }

    /**
     * @param dbDataObject the dbDataObject to set
     */
    public void setDbDataObject(final DBDataObject dbDataObject) {
        m_dbDataObject = dbDataObject;
    }

    /**
     * @param settings
     */
    public void saveSettingsTo(final NodeSettingsWO settings) {
        final NodeSettingsWO root = settings.addNodeSettings(ELEMENTS_KEY);
        int idx = 0;
        for (DBReaderTableRow elem : m_rowElements) {
            final NodeSettingsWO cfg = root.addNodeSettings("DBReaderRow" + "_" + idx++);
            elem.saveSettingsTo(cfg);
        }
    }

    /**
     * @param settings
     * @throws InvalidSettingsException
     */
    public void loadValidatedSettings(final NodeSettingsRO settings) throws InvalidSettingsException {
        if (settings == null) {
            throw new IllegalArgumentException("settings must not be null");
        }

        m_rowElements.clear();
        final NodeSettingsRO root = settings.getNodeSettings(ELEMENTS_KEY);
        for (String settingsKey : root.keySet()) {
            final NodeSettingsRO cfg = root.getNodeSettings(settingsKey);
            String name = cfg.getString(DBReaderTableModel.COLUMN_NAME);
            String sqlType = cfg.getString(DBReaderTableModel.COLUMN_SQL_TYPE);
            String knimeConverterId = cfg.getString(DBReaderTableModel.COLUMN_KNIME_TYPE);
            DB2KNIMETypeConverterFactory converterFactory =
                m_typeConverterUtil.getDB2KnimeDefaultConverter(knimeConverterId);
            final DBReaderTableRow elem = new DBReaderTableRow(name, null, converterFactory);
            if (elem != null) {
                m_rowElements.add(elem);
            }
        }
    }

    /**
     * @param dbDataObject
     * @param typeConverterUtil
     */
    public void loadData(final DBDataObject dbDataObject, final TypeConverterUtil typeConverterUtil) {

        List<DBReaderTableRow> elements = new ArrayList<>();
        DBColumn[] dbColumns = dbDataObject.getDBTableSpec().getColumns();

        for (int i = 0; i < dbColumns.length; i++) {
            String name = dbColumns[i].getName();
            SQLType sqlType = dbColumns[i].getColumnType();
            DB2KNIMETypeConverterFactory defaultConverter =
                typeConverterUtil.getDB2KnimeDefaultConverter(sqlType);
            DBReaderTableRow element = new DBReaderTableRow(name, sqlType, defaultConverter);
            elements.add(element);
        }

        m_rowElements = elements;
    }

}
