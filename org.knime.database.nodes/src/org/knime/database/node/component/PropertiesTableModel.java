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
 *   Aug 09, 2018 (Noemi_Balassa): created
 */
package org.knime.database.node.component;

import java.util.Map.Entry;
import java.util.Objects;
import java.util.function.Function;

import javax.swing.table.TableModel;

import org.knime.database.util.DerivableProperties.Value;

/**
 * {@link TableModel} implementation for tables that contain a dynamic amount of rows with editable property keys and
 * values.
 *
 * @author Noemi Balassa
 * @author Viktor Buria
 */
public class PropertiesTableModel extends AbstractPropertiesTableModel<PropertiesTableModel.TableRowData> {
    /**
     * Row data with an editable property key and value.
     *
     * @author Noemi Balassa
     */
    class TableRowData extends AbstractPropertiesTableModel<TableRowData>.TableRowData<TableRowData> {
        private String m_key;

        private String m_value;

        /**
         * Constructs a {@link TableRowData} object with an {@linkplain String#isEmpty() empty} {@linkplain #getKey()
         * key} and {@linkplain #getValue() value}.
         */
        TableRowData() {
            this("", "");
        }

        /**
         * Constructs a {@link TableRowData} object with the specified name and value.
         *
         * @param key the key value of the row.
         * @param value the value of the row.
         */
        TableRowData(final String key, final String value) {
            this.m_key = Objects.requireNonNull(key, "key");
            this.m_value = Objects.requireNonNull(value, "value");
        }

        @Override
        public String getStringKey() {
            return m_key;
        }

        @Override
        public String getStringValue() {
            return m_value;
        }

        @Override
        public Object getValue() {
            final String value = m_value;
            return value.isEmpty() ? EMPTY_CELL_DATA : value;
        }

        @Override
        public void setKey(final String key) {
            m_key = key;
        }

        @Override
        public void setValue(final String value) {
            m_value = value;
        }

        @Override
        public int hashCode() {
            return Objects.hash(m_key, m_value);
        }

        @Override
        public boolean equals(final Object obj) {
            if (this == obj) {
                return true;
            }
            if (obj == null || getClass() != obj.getClass()) {
                return false;
            }
            final TableRowData other = (TableRowData)obj;
            return Objects.equals(m_key, other.m_key) && Objects.equals(m_value, other.m_value);
        }

        @Override
        public String toString() {
            return "TableRowData [m_key=" + m_key + ", m_value=" + m_value + "]";
        }
    }

    private static final long serialVersionUID = 8250685292520666528L;

    private static final String[] COLUMN_NAMES = {"Name", "Value"};

    private static final int NO_TYPE_COLUMN = -1;

    private static final int INDEX_COLUMN_VALUE = 1;

    /**
     * Constructs a {@link PropertiesTableModel}.
     *
     * @param keyErrorMessageFunction the function that results in an error message iff the key value argument is
     *            erroneous.
     */
    public PropertiesTableModel(final Function<String, String> keyErrorMessageFunction) {
        super(COLUMN_NAMES, NO_TYPE_COLUMN, INDEX_COLUMN_VALUE, keyErrorMessageFunction);
    }

    @Override
    TableRowData createDerivableRow(final Entry<String, Value> entry) {
        throw new UnsupportedOperationException("This table model does not support derivable properties.");
    }

    @Override
    TableRowData createEmptyRow() {
        return new TableRowData();
    }

    @Override
    TableRowData createRow(final Entry<String, String> entry) {
        return new TableRowData(entry.getKey(), entry.getValue());
    }

    @Override
    TableRowData createRow(final String key, final String value) {
        return new TableRowData(key, value);
    }
}
