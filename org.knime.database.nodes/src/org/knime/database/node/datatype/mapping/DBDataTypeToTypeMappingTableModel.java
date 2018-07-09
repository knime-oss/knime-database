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

import java.sql.JDBCType;
import java.sql.SQLType;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

import javax.swing.table.TableModel;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.data.DataType;
import org.knime.core.data.convert.map.ConsumptionPath;
import org.knime.core.data.convert.map.ProductionPath;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.database.datatype.mapping.DataTypeMappingDirection;

/**
 * {@link TableModel} implementation for tables that contain data-type-to-data-type mappings.
 *
 * @author Noemi Balassa
 */
public class DBDataTypeToTypeMappingTableModel extends DataTypeToTypeMappingTableModel<SQLType> {

    private static final long serialVersionUID = 7494180260866211376L;

    /**
     * The name for the column that contains external types.
     */
    public static final String COLUMN_NAME_EXTERNAL_TYPE = "Database Type";

    private static DataTypeMappingTableRowModel
        createExternalToKnimeRow(final DataTypeMappingConfiguration<SQLType>.Rule rule) {
        final DataTypeMappingTableRowModel row =
            new DataTypeMappingTableRowModel(new DataTypeMappingTableCellModel<String>(String.class) {
                private static final long serialVersionUID = 0L;

                @Override
                List<String> getValues(final DataTypeMappingTableModel<?> table,
                    @SuppressWarnings("hiding") final DataTypeMappingTableRowModel row, final int rowIndex,
                    final int columnIndex) {
                    final List<Object> columnValues = table.getValuesOfColumnAt(rowIndex, columnIndex);
                    final Collection<Object> valuesAlreadyPresent =
                        columnValues.isEmpty() ? Collections.emptySet() : new HashSet<>(columnValues);
                    final Collection<SQLType> sourceTypes =
                        DBTypeMappingRegistry.getInstance().getExternalSourceTypes();
                    // Space is left for the empty or erroneous current value.
                    final List<String> values = new ArrayList<>(sourceTypes.size() - valuesAlreadyPresent.size() + 1);
                    final String currentValue = getValue();
                    boolean found = StringUtils.isBlank(currentValue);
                    if (found) {
                        values.add("");
                    }
                    for (final SQLType sourceType : sourceTypes) {
                        final String value = sourceType.getName();
                        if (!valuesAlreadyPresent.contains(value)) {
                            if (Objects.equals(currentValue, value)) {
                                found = true;
                            }
                            values.add(value);
                        } else if (!found && Objects.equals(currentValue, value)) {
                            found = true;
                            values.add(value);
                        }
                    }
                    if (!found) {
                        values.add(currentValue);
                    }
                    values.sort(LIST_COMPARATOR);
                    return values;
                }
            }, new DataTypeMappingTableCellModel<ProductionPathCellValue>(ProductionPathCellValue.class) {
                private static final long serialVersionUID = 0L;

                @Override
                List<ProductionPathCellValue> getValues(final DataTypeMappingTableModel<?> table,
                    @SuppressWarnings("hiding") final DataTypeMappingTableRowModel row, final int rowIndex,
                    final int columnIndex) {
                    final String sourceTypeName = (String)row.getValueAt(0);
                    if (StringUtils.isBlank(sourceTypeName)) {
                        return Collections.emptyList();
                    }
                    final SQLType sourceType = JDBCType.valueOf(sourceTypeName);
                    final Collection<ProductionPath> productionPaths =
                        DBTypeMappingRegistry.getInstance().getAvailableProductionPathsFor(sourceType);
                    // Space is left for the empty or erroneous current value.
                    final List<ProductionPathCellValue> values = new ArrayList<>(productionPaths.size() + 1);
                    final ProductionPathCellValue currentValue = getValue();
                    boolean found = currentValue == ProductionPathCellValue.EMPTY;
                    if (found) {
                        values.add(currentValue);
                    }
                    for (final ProductionPath productionPath : productionPaths) {
                        final ProductionPathCellValue value = new ProductionPathCellValue(productionPath);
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
            });
        if (rule == null) {
            row.setValueAt(ProductionPathCellValue.EMPTY, 1);
        } else {
            final SQLType externalType = rule.getExternalType();
            if (externalType != null) {
                row.setValueAt(externalType.getName(), 0);
            }
            final ProductionPath productionPath = rule.getProductionPath();
            if (productionPath == null) {
                final DataType knimeType = rule.getKnimeType();
                if (knimeType == null) {
                    row.setValueAt(ProductionPathCellValue.EMPTY, 1);
                } else {
                    final Class<?> intermediateType = rule.getIntermediateType();
                    final String text = "\u2192 " + (intermediateType == null ? "?" : intermediateType.getSimpleName())
                        + " \u2192 " + knimeType.getName();
                    row.setValueAt(new ProductionPathCellValue(text), 1);
                }
            } else {
                row.setValueAt(new ProductionPathCellValue(productionPath), 1);
            }
        }
        return row;
    }

    private static DataTypeMappingTableRowModel
        createKnimeToExternalRow(final DataTypeMappingConfiguration<SQLType>.Rule rule) {
        final DataTypeMappingTableRowModel row = new DataTypeMappingTableRowModel(
            new DataTypeMappingTableCellModel<DataTypeCellValue>(DataTypeCellValue.class) {
                private static final long serialVersionUID = 0L;

                @Override
                List<DataTypeCellValue> getValues(final DataTypeMappingTableModel<?> table,
                    @SuppressWarnings("hiding") final DataTypeMappingTableRowModel row, final int rowIndex,
                    final int columnIndex) {
                    final List<Object> columnValues = table.getValuesOfColumnAt(rowIndex, columnIndex);
                    final Collection<Object> valuesAlreadyPresent =
                        columnValues.isEmpty() ? Collections.emptySet() : new HashSet<>(columnValues);
                    final Collection<DataType> sourceTypes = DBTypeMappingRegistry.getInstance().getKnimeSourceTypes();
                    // Space is left for the empty or erroneous current value.
                    final List<DataTypeCellValue> values =
                        new ArrayList<>(sourceTypes.size() - valuesAlreadyPresent.size() + 1);
                    final DataTypeCellValue currentValue = getValue();
                    boolean found = currentValue == DataTypeCellValue.EMPTY;
                    if (found) {
                        values.add(currentValue);
                    }
                    for (final DataType sourceType : sourceTypes) {
                        final DataTypeCellValue value = new DataTypeCellValue(sourceType);
                        if (!valuesAlreadyPresent.contains(value)) {
                            if (Objects.equals(currentValue, value)) {
                                found = true;
                            }
                            values.add(value);
                        } else if (!found && Objects.equals(currentValue, value)) {
                            found = true;
                            values.add(value);
                        }
                    }
                    if (!found) {
                        values.add(currentValue);
                    }
                    values.sort(LIST_COMPARATOR);
                    return values;
                }
            }, new DataTypeMappingTableCellModel<ConsumptionPathCellValue>(ConsumptionPathCellValue.class) {
                private static final long serialVersionUID = 0L;

                @Override
                List<ConsumptionPathCellValue> getValues(final DataTypeMappingTableModel<?> table,
                    @SuppressWarnings("hiding") final DataTypeMappingTableRowModel row, final int rowIndex,
                    final int columnIndex) {
                    final DataTypeCellValue sourceValue = (DataTypeCellValue)row.getValueAt(0);
                    final DataType sourceType = sourceValue.getDataType();
                    final ConsumptionPathCellValue currentValue = getValue();
                    if (sourceType == null) {
                        if (StringUtils.isBlank(sourceValue.toString())
                            || currentValue == ConsumptionPathCellValue.EMPTY) {
                            return Collections.emptyList();
                        } else {
                            final List<ConsumptionPathCellValue> values = new ArrayList<>(2);
                            values.add(ConsumptionPathCellValue.EMPTY);
                            values.add(currentValue);
                            return values;
                        }
                    }
                    final Collection<ConsumptionPath> consumptionPaths =
                        DBTypeMappingRegistry.getInstance().getAvailableConsumptionPathsFor(sourceType);
                    // Space is left for the empty or erroneous current value.
                    final List<ConsumptionPathCellValue> values = new ArrayList<>(consumptionPaths.size() + 1);
                    boolean found = currentValue == ConsumptionPathCellValue.EMPTY;
                    if (found) {
                        values.add(currentValue);
                    }
                    for (final ConsumptionPath consumptionPath : consumptionPaths) {
                        final ConsumptionPathCellValue value = new ConsumptionPathCellValue(consumptionPath);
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
            });
        if (rule == null) {
            row.setValueAt(DataTypeCellValue.EMPTY, 0);
            row.setValueAt(ConsumptionPathCellValue.EMPTY, 1);
        } else {
            final DataType knimeType = rule.getKnimeType();
            row.setValueAt(knimeType == null ? DataTypeCellValue.EMPTY : new DataTypeCellValue(knimeType), 0);
            final ConsumptionPath consumptionPath = rule.getConsumptionPath();
            if (consumptionPath == null) {
                final SQLType externalType = rule.getExternalType();
                if (externalType == null) {
                    row.setValueAt(ConsumptionPathCellValue.EMPTY, 1);
                } else {
                    final Class<?> intermediateType = rule.getIntermediateType();
                    final String text = "\u2192 " + (intermediateType == null ? "?" : intermediateType.getSimpleName())
                        + " \u2192 " + externalType.getName();
                    row.setValueAt(new ConsumptionPathCellValue(text), 1);
                }
            } else {
                row.setValueAt(new ConsumptionPathCellValue(consumptionPath), 1);
            }
        }
        return row;
    }

    /**
     * Constructs a {@link DBDataTypeToTypeMappingTableModel}.
     *
     * @param mappingDirection the direction of the data type mapping.
     */
    public DBDataTypeToTypeMappingTableModel(final DataTypeMappingDirection mappingDirection) {
        super(mappingDirection, COLUMN_NAME_EXTERNAL_TYPE);
    }

    @Override
    DataTypeMappingTableRowModel createRow(final DataTypeMappingConfiguration<SQLType>.Rule rule) {
        return geDataTypeMappingDirection() == DataTypeMappingDirection.EXTERNAL_TO_KNIME
            ? createExternalToKnimeRow(rule) : createKnimeToExternalRow(rule);
    }

}
