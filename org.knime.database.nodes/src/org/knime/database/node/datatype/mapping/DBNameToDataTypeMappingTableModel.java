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
 *   Jul 09, 2018 (Noemi_Balassa): created
 */
package org.knime.database.node.datatype.mapping;

import java.sql.SQLType;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import javax.swing.table.TableModel;

import org.knime.core.data.DataType;
import org.knime.core.data.convert.ConverterFactory;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.database.datatype.mapping.DataTypeMappingDirection;

/**
 * {@link TableModel} implementation for tables that contain name-to-data-type mappings.
 *
 * @author Noemi Balassa
 */
public class DBNameToDataTypeMappingTableModel extends NameToDataTypeMappingTableModel<SQLType> {

    private static final long serialVersionUID = 5265216920749966598L;

    private static List<ConverterFactoryCellValue> createCellValues(
        final Collection<? extends ConverterFactory<Class<?>, ?>> factories,
        final ConverterFactoryCellValue currentValue) {
        Objects.requireNonNull(factories, "factories");
        Objects.requireNonNull(currentValue, "currentValue");
        // Space is left for the empty or erroneous current value.
        final List<ConverterFactoryCellValue> values = new ArrayList<>(factories.size() + 1);
        boolean found = currentValue == ConverterFactoryCellValue.EMPTY;
        for (final ConverterFactory<Class<?>, ?> factory : factories) {
            final ConverterFactoryCellValue value = new ConverterFactoryCellValue(factory);
            if (Objects.equals(currentValue, value)) {
                found = true;
            }
            values.add(value);
        }
        if (!found) {
            values.add(currentValue);
        }
        values.sort(LIST_COMPARATOR);
        return values;
    }

    private static DataTypeMappingTableRowModel
        createExternalToKnimeRow(final DataTypeMappingConfiguration<SQLType>.Rule rule) {
        final DataTypeMappingTableRowModel row =
            new DataTypeMappingTableRowModel(new DataTypeMappingTableCellModel<String>(String.class) {
                private static final long serialVersionUID = 0L;

                @Override
                List<String> getValues(final DataTypeMappingTableModel<?> table,
                    @SuppressWarnings("hiding") final DataTypeMappingTableRowModel row, final int rowIndex,
                    final int columnIndex) {
                    final Collection<String> columnNames = table.getInputColumnNames();
                    return columnNames == null || columnNames.isEmpty() ? Collections.emptyList()
                        : new ArrayList<>(columnNames);
                }
            }, new DataTypeMappingTableCellModel<>(Boolean.class),
                new DataTypeMappingTableCellModel<ConverterFactoryCellValue>(ConverterFactoryCellValue.class) {
                    private static final long serialVersionUID = 0L;

                    @Override
                    List<ConverterFactoryCellValue> getValues(final DataTypeMappingTableModel<?> table,
                        @SuppressWarnings("hiding") final DataTypeMappingTableRowModel row, final int rowIndex,
                        final int columnIndex) {
                        final Collection<? extends ConverterFactory<Class<?>, ?>> factories =
                            DBTypeMappingRegistry.getInstance().getAvailableKnimeMappings();
                        return createCellValues(factories, getValue());
                    }
                });
        if (rule == null) {
            row.setValueAt(Boolean.FALSE, 1);
            row.setValueAt(ConverterFactoryCellValue.EMPTY, 2);
        } else {
            row.setValueAt(rule.getColumnName(), 0);
            row.setValueAt(rule.isRegex(), 1);
            final ConverterFactory<Class<?>, DataType> factory = rule.getConverterFactory();
            if (factory == null) {
                final DataType knimeType = rule.getKnimeType();
                if (knimeType == null) {
                    row.setValueAt(ConverterFactoryCellValue.EMPTY, 2);
                } else {
                    final Class<?> intermediateType = rule.getIntermediateType();
                    final String text = "\u2192 " + (intermediateType == null ? "?" : intermediateType.getSimpleName())
                        + " \u2192 " + knimeType.getName();
                    row.setValueAt(new ConverterFactoryCellValue(text), 2);
                }
            } else {
                row.setValueAt(new ConverterFactoryCellValue(factory), 2);
            }
        }
        return row;
    }

    private static DataTypeMappingTableRowModel
        createKnimeToExternalRow(final DataTypeMappingConfiguration<SQLType>.Rule rule) {
        final DataTypeMappingTableRowModel row =
            new DataTypeMappingTableRowModel(new DataTypeMappingTableCellModel<String>(String.class) {
                private static final long serialVersionUID = 0L;

                @Override
                List<String> getValues(final DataTypeMappingTableModel<?> table,
                    @SuppressWarnings("hiding") final DataTypeMappingTableRowModel row, final int rowIndex,
                    final int columnIndex) {
                    final Collection<String> columnNames = table.getInputColumnNames();
                    return columnNames == null || columnNames.isEmpty() ? Collections.emptyList()
                        : new ArrayList<>(columnNames);
                }
            }, new DataTypeMappingTableCellModel<>(Boolean.class),
                new DataTypeMappingTableCellModel<ConverterFactoryCellValue>(ConverterFactoryCellValue.class) {
                    private static final long serialVersionUID = 0L;

                    @Override
                    List<ConverterFactoryCellValue> getValues(final DataTypeMappingTableModel<?> table,
                        @SuppressWarnings("hiding") final DataTypeMappingTableRowModel row, final int rowIndex,
                        final int columnIndex) {
                        final Collection<? extends ConverterFactory<Class<?>, ?>> factories =
                            DBTypeMappingRegistry.getInstance().getAvailableExternalMappings();
                        return createCellValues(factories, getValue());
                    }
                });
        if (rule == null) {
            row.setValueAt(Boolean.FALSE, 1);
            row.setValueAt(ConverterFactoryCellValue.EMPTY, 2);
        } else {
            row.setValueAt(rule.getColumnName(), 0);
            row.setValueAt(rule.isRegex(), 1);
            final ConverterFactory<Class<?>, SQLType> factory = rule.getConsumerFactory();
            if (factory == null) {
                final SQLType externalType = rule.getExternalType();
                if (externalType == null) {
                    row.setValueAt(ConverterFactoryCellValue.EMPTY, 2);
                } else {
                    final Class<?> intermediateType = rule.getIntermediateType();
                    final String text = "\u2192 " + (intermediateType == null ? "?" : intermediateType.getSimpleName())
                        + " \u2192 " + externalType.getName();
                    row.setValueAt(new ConverterFactoryCellValue(text), 2);
                }
            } else {
                row.setValueAt(new ConverterFactoryCellValue(factory), 2);
            }
        }
        return row;
    }

    /**
     * Constructs a {@link DBNameToDataTypeMappingTableModel}.
     *
     * @param mappingDirection the direction of the data type mapping.
     */
    public DBNameToDataTypeMappingTableModel(final DataTypeMappingDirection mappingDirection) {
        super(mappingDirection);
    }

    @Override
    DataTypeMappingTableRowModel createRow(final DataTypeMappingConfiguration<SQLType>.Rule rule) {
        return geDataTypeMappingDirection() == DataTypeMappingDirection.EXTERNAL_TO_KNIME
            ? createExternalToKnimeRow(rule) : createKnimeToExternalRow(rule);
    }

}
