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
 *   Feb 14, 2018 (Noemi_Balassa): created
 */
package org.knime.database.node.component.attribute;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableModel;

import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.Attribute.InvalidValueAction;

/**
 * {@link TableModel} implementation for tables that contain {@link Attribute} data.
 *
 * @author Noemi Balassa
 */
public class AttributeTableModel extends AbstractTableModel {
    private static class AttributeTableRowModel<T extends Serializable> implements Serializable {
        private static final long serialVersionUID = 684738910716947579L;

        private final Attribute<T> m_attribute;

        AttributeTableRowModel(final Attribute<T> attribute) {
            m_attribute = Objects.requireNonNull(attribute, "attribute");
        }

        Attribute<T> getAttribute() {
            return m_attribute;
        }

        Object getValueAt(final int columnIndex) {
            final Object result;
            switch (columnIndex) {
                case 0:
                    result = m_attribute.getLabel();
                    break;
                case 1:
                    result = m_attribute.getValue();
                    break;
                default:
                    result = null;
                    break;
            }
            return result;
        }

        void setValueAt(final Object value, final int columnIndex) {
            if (columnIndex != 1) {
                throw new IllegalArgumentException("columnIndex must correspond to the attribute value.");
            }
            if (m_attribute.isEditable()) {
                if (m_attribute.getValueType().isInstance(value)) {
                    m_attribute.setValue(m_attribute.getValueType().cast(value), InvalidValueAction.DO_NOT_CHANGE);
                } else if (value instanceof String) {
                    m_attribute.setValueFromString((String)value, InvalidValueAction.DO_NOT_CHANGE);
                } else {
                    throw new IllegalArgumentException(
                        "value (" + (value == null ? null : value.getClass().getTypeName())
                            + ") cannot be converted to " + m_attribute.getValueType().getTypeName() + '.');
                }
            }
        }

        Class<?> getValueType(final int columnIndex) {
            final Class<?> result;
            switch (columnIndex) {
                case 0:
                    result = String.class;
                    break;
                case 1:
                    result = m_attribute.getValueType();
                    break;
                default:
                    result = null;
                    break;
            }
            return result;
        }

        boolean isEditable(final int columnIndex) {
            return columnIndex == 1 && m_attribute.isEditable();
        }
    }

    private static final long serialVersionUID = -2243575265519774985L;

    private static final List<String> COLUMN_HEADER_NAMES =
        Collections.unmodifiableList(Arrays.asList("Name", "Value"));

    private static final int COLUMN_COUNT = COLUMN_HEADER_NAMES.size();

    private final List<AttributeTableRowModel<?>> m_rows;

    private final int m_rowCount;

    /**
     * Constructs an {@link AttributeTableModel} object.
     *
     * @param attributes the {@linkplain Attribute attributes} whose data to display on the panel.
     */
    public AttributeTableModel(final Collection<Attribute<?>> attributes) {
        final List<AttributeTableRowModel<?>> rows;
        if (Objects.requireNonNull(attributes, "attributes").isEmpty()) {
            rows = Collections.emptyList();
        } else {
            rows = new ArrayList<AttributeTableRowModel<?>>(attributes.size());
            for (Attribute<?> attribute : attributes) {
                rows.add(new AttributeTableRowModel<>(attribute));
            }
        }
        m_rows = rows.isEmpty() ? rows : Collections.unmodifiableList(rows);
        m_rowCount = rows.size();
    }

    /**
     * Gets the {@link Attribute} object of a row.
     *
     * @param row the index of the row.
     * @return the {@link Attribute} object of the row at the index.
     */
    public Attribute<?> getAttribute(final int row) {
        return m_rows.get(row).getAttribute();
    }

    /**
     * Gets the type of the cell at the coordinates.
     *
     * @param row the row of the cell being queried.
     * @param column the column of the cell being queried.
     * @return the type of the cell at the coordinates.
     */
    public Class<?> getCellClass(final int row, final int column) {
        return m_rows.get(row).getValueType(column);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int getRowCount() {
        return m_rowCount;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int getColumnCount() {
        return COLUMN_COUNT;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getColumnName(final int column) {
        return COLUMN_HEADER_NAMES.get(column);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Object getValueAt(final int rowIndex, final int columnIndex) {
        return m_rows.get(rowIndex).getValueAt(columnIndex);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void setValueAt(final Object value, final int rowIndex, final int columnIndex) {
        if (columnIndex == 1) {
            m_rows.get(rowIndex).setValueAt(value, columnIndex);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isCellEditable(final int rowIndex, final int columnIndex) {
        return m_rows.get(rowIndex).isEditable(columnIndex);
    }
}
