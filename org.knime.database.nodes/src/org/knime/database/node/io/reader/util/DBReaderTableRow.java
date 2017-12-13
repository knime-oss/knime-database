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
 *   2017. nov. 23. (Mor_Kalla): created
 */
package org.knime.database.node.io.reader.util;

import java.sql.SQLType;

import org.knime.core.node.NodeSettingsWO;

/**
 *
 * @author Mor_Kalla
 */
@Deprecated
public class DBReaderTableRow implements Comparable<DBReaderTableRow> {

    private String m_name;

    private SQLType m_sqlType;

    private String m_knimeTypeConverterId;

    /**
     * @param name - database name column's value
     * @param sqlType - database type column's value
     * @param knimeTypeConverterId - KNIME type column's value
     */
    public DBReaderTableRow(final String name, final SQLType sqlType, final String knimeTypeConverterId) {
        super();
        m_name = name;
        m_sqlType = sqlType;
        m_knimeTypeConverterId = knimeTypeConverterId;
    }

    /**
     * @return the name
     */
    public String getName() {
        return m_name;
    }

    /**
     * @return the sqlType
     */
    public SQLType getSqlType() {
        return m_sqlType;
    }

    /**
     * @return the knimeTypeConverterId
     */
    public String getKnimeTypeConverterId() {
        return m_knimeTypeConverterId;
    }

    /**
     * @param knimeTypeConverterId the knimeType converter id to set
     */
    public void setKnimeTypeConverterId(final String knimeTypeConverterId) {
        m_knimeTypeConverterId = knimeTypeConverterId;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String toString() {
        return "TableRowData [m_name=" + m_name + ", m_sqlType=" + m_sqlType + ", m_knimeType=" + m_knimeTypeConverterId
            + "]";
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int compareTo(final DBReaderTableRow otherData) {
        return m_name.compareTo(otherData.getName());
    }

    /**
     * @param settings
     */
    public void saveSettingsTo(final NodeSettingsWO settings) {
        settings.addString(DBReaderTableModel.COLUMN_NAME, m_name);
        settings.addString(DBReaderTableModel.COLUMN_SQL_TYPE, m_sqlType.getName());
        settings.addString(DBReaderTableModel.COLUMN_KNIME_TYPE, m_knimeTypeConverterId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((m_name == null) ? 0 : m_name.hashCode());
        result = prime * result + ((m_sqlType == null) ? 0 : m_sqlType.hashCode());
        return result;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean equals(final Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null) {
            return false;
        }
        if (getClass() != obj.getClass()) {
            return false;
        }
        DBReaderTableRow other = (DBReaderTableRow)obj;
        if (m_name == null) {
            if (other.m_name != null) {
                return false;
            }
        } else if (!m_name.equals(other.m_name)) {
            return false;
        }
        if (m_sqlType == null) {
            if (other.m_sqlType != null) {
                return false;
            }
        } else if (!m_sqlType.equals(other.m_sqlType)) {
            return false;
        }
        return true;
    }

}
