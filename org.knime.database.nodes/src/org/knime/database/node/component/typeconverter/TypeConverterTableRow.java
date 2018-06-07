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
 *   Dec 8, 2017 (Viktor_Buria): created
 */
package org.knime.database.node.component.typeconverter;

/**
 * This class contains representation of TypeConverter table row
 *
 * @param <T> a type for conversion
 *
 * @author Viktor Buria
 */
public class TypeConverterTableRow<T> implements Comparable<TypeConverterTableRow<T>> {

    private final String m_name;

    private final TypeUI<T> m_type;

    private String m_typeConverterId;

    /**
     * Constructor
     *
     * @param name - database name column's value
     * @param type - KNIME type column's value
     * @param typeConverterId - SQL type column's value
     */
    public TypeConverterTableRow(final String name, final TypeUI<T> type, final String typeConverterId) {
        m_name = name;
        m_type = type;
        m_typeConverterId = typeConverterId;
    }

    /**
     * @return the name
     */
    public String getName() {
        return m_name;
    }

    /**
     * @return the type
     */
    public TypeUI<T> getType() {
        return m_type;
    }

    /**
     * @return the ID of type converter
     */
    public String getTypeConverterId() {
        return m_typeConverterId;
    }

    /**
     * @param typeConverterId the type converter id to set
     */
    public void setTypeConverterId(final String typeConverterId) {
        m_typeConverterId = typeConverterId;
    }

    @Override
    public String toString() {
        return "ConverterTableRow [m_name=" + m_name + ", m_type=" + m_type + ", m_typeConverterId=" + m_typeConverterId
            + "]";
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int compareTo(final TypeConverterTableRow<T> otherData) {
        return m_name.compareTo(otherData.getName());
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((m_type == null) ? 0 : m_type.hashCode());
        result = prime * result + ((m_name == null) ? 0 : m_name.hashCode());
        return result;
    }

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
        @SuppressWarnings("unchecked")
        final TypeConverterTableRow<T> other = (TypeConverterTableRow<T>)obj;
        if (m_type == null) {
            if (other.m_type != null) {
                return false;
            }
        } else if (!m_type.equals(other.m_type)) {
            return false;
        }
        if (m_name == null) {
            return other.m_name == null;
        } else {
            return m_name.equals(other.m_name);
        }
    }

}
