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
 *   May 31, 2018 (Noemi_Balassa): created
 */
package org.knime.node.datatype.mapping;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import javax.swing.table.TableModel;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.data.DataType;
import org.knime.core.data.convert.map.ConsumptionPath;
import org.knime.core.data.convert.map.ProductionPath;
import org.knime.core.node.InvalidSettingsException;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;

/**
 * {@link TableModel} implementation for tables that contain data-type-to-data-type mappings.
 *
 * @param <X> the type whose instances describe the external data types.
 * @author Noemi Balassa
 */
public class DataTypeToTypeMappingTableModel<X> extends DataTypeMappingTableModel<X> {

    private static final long serialVersionUID = -8158308888664271752L;

    /**
     * Constructs a {@link DataTypeToTypeMappingTableModel}.
     *
     * @param settingsModel the model of the data type mapping settings.
     */
    public DataTypeToTypeMappingTableModel(final SettingsModelDataTypeMapping<X> settingsModel) {
        super(Objects.requireNonNull(settingsModel, "settingsModel"),
            settingsModel.getDataTypeMappingDirection() == DataTypeMappingDirection.EXTERNAL_TO_KNIME
                ? settingsModel.getExternalTypeColumnName() : COLUMN_NAME_KNIME_TYPE,
            COLUMN_NAME_MAPPING);
    }

    @Override
    public boolean isCellEditable(final int rowIndex, final int columnIndex) {

        final DataTypeMappingTableRowType rowType = getRowType(rowIndex);

        if (columnIndex == 0
            && (rowType == DataTypeMappingTableRowType.INPUT || rowType == DataTypeMappingTableRowType.CHANGED)) {
            return false;
        }

        return super.isCellEditable(rowIndex, columnIndex);
    }

    @Override
    void addRowsFrom(final DataTypeMappingConfiguration<X> inputConfiguration,
        final DataTypeMappingConfiguration<X> userConfiguration) {

        final List<DataTypeMappingConfiguration<X>.Rule> inputTypes = inputConfiguration.getTypeRules();
        final List<DataTypeMappingConfiguration<X>.Rule> userTypes = userConfiguration.getTypeRules();

        final List<DataTypeMappingConfiguration<X>.Rule> addedTypes = new ArrayList<>();
        inputTypes.forEach(t -> {
            if (userTypes.contains(t)) {
                final DataTypeMappingConfiguration<X>.Rule userRule = userTypes.get(userTypes.indexOf(t));
                addRow(userRule, DataTypeMappingTableRowType.CHANGED);
                addedTypes.add(t);
            } else {
                addRow(t, DataTypeMappingTableRowType.INPUT);
            }
        });

        userTypes.forEach(t -> {
            if (!addedTypes.contains(t)) {
                addRow(t, DataTypeMappingTableRowType.NEW);
            }
        });

    }

    @Override
    protected void resetRowValue(final DataTypeMappingTableRowModel row) throws InvalidSettingsException {

        final List<DataTypeMappingConfiguration<X>.Rule> rules = getInputDataTypeMappingConfiguration().getTypeRules();

        if (getDataTypeMappingDirection() == DataTypeMappingDirection.EXTERNAL_TO_KNIME) {
            final ProductionPath productionPath = findProductionPath(row);
            final DataTypeMappingConfiguration<X>.Rule rule =
                getInputDataTypeMappingConfiguration().new Rule(productionPath);

            final DataTypeMappingConfiguration<X>.Rule inputRule =
                rules.stream().filter(r -> r.equals(rule)).findFirst().get();

            row.setValueAt(new ProductionPathCellValue(inputRule.getProductionPath()), 1);
        } else {
            final DataType knimeType = findKnimeType(row);
            final ConsumptionPath consumptionPath = findConsumptionPath(row);

            final DataTypeMappingConfiguration<X>.Rule rule =
                getInputDataTypeMappingConfiguration().new Rule(knimeType, consumptionPath);

            final DataTypeMappingConfiguration<X>.Rule inputRule =
                rules.stream().filter(r -> r.equals(rule)).findFirst().get();

            row.setValueAt(new ConsumptionPathCellValue(inputRule.getConsumptionPath()), 1);
        }

    }

    @Override
    protected void changeRowStatus(final DataTypeMappingTableRowModel row) throws InvalidSettingsException {

        if (DataTypeMappingTableRowType.NEW != row.getRowType()) {
            final List<DataTypeMappingConfiguration<X>.Rule> rules =
                getInputDataTypeMappingConfiguration().getTypeRules();

            if (getDataTypeMappingDirection() == DataTypeMappingDirection.EXTERNAL_TO_KNIME) {
                final ProductionPath productionPath = findProductionPath(row);
                final DataTypeMappingConfiguration<X>.Rule rule =
                    getInputDataTypeMappingConfiguration().new Rule(productionPath);

                final Optional<DataTypeMappingConfiguration<X>.Rule> inputRule =
                    rules.stream().filter(r -> r.equals(rule)).findFirst();

                if (inputRule.isPresent()) {
                    final ProductionPath inputProductionPath = inputRule.get().getProductionPath();
                    if (inputProductionPath.equals(rule.getProductionPath())) {
                        row.setRowType(DataTypeMappingTableRowType.INPUT);
                    } else {
                        row.setRowType(DataTypeMappingTableRowType.CHANGED);
                    }
                }
            } else {
                final DataType knimeType = findKnimeType(row);
                final ConsumptionPath consumptionPath = findConsumptionPath(row);

                final DataTypeMappingConfiguration<X>.Rule rule =
                    getInputDataTypeMappingConfiguration().new Rule(knimeType, consumptionPath);

                final Optional<DataTypeMappingConfiguration<X>.Rule> inputRule =
                    rules.stream().filter(r -> r.equals(rule)).findFirst();

                if (inputRule.isPresent()) {
                    final DataType inputKnimeType = inputRule.get().getKnimeType();
                    final ConsumptionPath inputConsumptionPath = inputRule.get().getConsumptionPath();
                    if (inputKnimeType.equals(rule.getKnimeType())
                        && inputConsumptionPath.equals(rule.getConsumptionPath())) {
                        row.setRowType(DataTypeMappingTableRowType.INPUT);
                    } else {
                        row.setRowType(DataTypeMappingTableRowType.CHANGED);
                    }
                }
            }
        }
    }

    @Override
    void addRule(final DataTypeMappingTableRowModel row, final DataTypeMappingConfiguration<X> configuration)
        throws InvalidSettingsException {
        if (getDataTypeMappingDirection() == DataTypeMappingDirection.EXTERNAL_TO_KNIME) {
            final ProductionPath productionPath = findProductionPath(row);
            configuration.addRule(productionPath);
        } else {
            final DataType knimeType = findKnimeType(row);
            final ConsumptionPath consumptionPath = findConsumptionPath(row);
            configuration.addRule(knimeType, consumptionPath);
        }
    }

    private ProductionPath findProductionPath(final DataTypeMappingTableRowModel row) throws InvalidSettingsException {
        final String externalTypeValue = (String)row.getValueAt(0);
        if (StringUtils.isBlank(externalTypeValue)) {
            throw new InvalidSettingsException(getColumnName(0) + " must not be empty.");
        }
        final ProductionPathCellValue cellValue = (ProductionPathCellValue)row.getValueAt(1);
        if (cellValue == ProductionPathCellValue.EMPTY) {
            throw new InvalidSettingsException(getColumnName(1) + " must not be empty.");
        }
        final ProductionPath productionPath = cellValue.getProductionPath();
        if (productionPath == null) {
            throw new InvalidSettingsException(getColumnName(1) + " contains invalid value.");
        }
        return productionPath;
    }

    private DataType findKnimeType(final DataTypeMappingTableRowModel row) throws InvalidSettingsException {
        final DataTypeCellValue dataTypeValue = (DataTypeCellValue)row.getValueAt(0);
        if (dataTypeValue == DataTypeCellValue.EMPTY) {
            throw new InvalidSettingsException(getColumnName(0) + " must not be empty.");
        }
        final DataType knimeType = dataTypeValue.getDataType();
        return knimeType;
    }

    private ConsumptionPath findConsumptionPath(final DataTypeMappingTableRowModel row)
        throws InvalidSettingsException {
        final ConsumptionPathCellValue cellValue = (ConsumptionPathCellValue)row.getValueAt(1);
        if (cellValue == ConsumptionPathCellValue.EMPTY) {
            throw new InvalidSettingsException(getColumnName(1) + " must not be empty.");
        }
        final ConsumptionPath consumptionPath = cellValue.getConsumptionPath();
        if (consumptionPath == null) {
            throw new InvalidSettingsException(getColumnName(1) + " contains invalid value.");
        }
        return consumptionPath;
    }

    @Override
    DataTypeMappingTableRowModel createRow(final DataTypeMappingTableRowType rowType,
        final DataTypeMappingConfiguration<X>.Rule rule) {
        return getDataTypeMappingDirection() == DataTypeMappingDirection.EXTERNAL_TO_KNIME
            ? createExternalToKnimeRow(rowType, rule) : createKnimeToExternalRow(rowType, rule);
    }

    private DataTypeMappingTableRowModel createExternalToKnimeRow(final DataTypeMappingTableRowType rowType,
        final DataTypeMappingConfiguration<X>.Rule rule) {
        final SettingsModelDataTypeMapping<X> settingsModel = getDataTypeMappingModel();
        final DataTypeMappingTableRowModel row =
            new DataTypeMappingTableRowModel(rowType, new DataTypeMappingTableCellModel<String>(String.class) {
                private static final long serialVersionUID = 0L;

                @Override
                protected List<String> getValues(final DataTypeMappingTableModel<?> table,
                    @SuppressWarnings("hiding") final DataTypeMappingTableRowModel row, final int rowIndex,
                    final int columnIndex) {
                    final List<Object> columnValues = table.getValuesOfColumnAt(rowIndex, columnIndex);
                    final Collection<Object> valuesAlreadyPresent =
                        columnValues.isEmpty() ? Collections.emptySet() : new HashSet<>(columnValues);
                    final Collection<X> sourceTypes =
                        settingsModel.getDataTypeMappingRegistry().getExternalSourceTypes();
                    // Space is left for the empty or erroneous current value.
                    final List<String> values = new ArrayList<>(sourceTypes.size() - valuesAlreadyPresent.size() + 1);
                    final String currentValue = getValue();
                    boolean found = StringUtils.isBlank(currentValue);
                    if (found) {
                        values.add("");
                    }
                    for (final X sourceType : sourceTypes) {
                        final String value = settingsModel.convertExternalTypeToString(sourceType);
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
                    values.sort(LIST_COMPARATOR);
                    if (!found) {
                        values.add(currentValue);
                    }
                    return values;
                }

                @Override
                void setValue(final Object value, @SuppressWarnings("hiding") final DataTypeMappingTableRowModel row) {
                    final boolean valueChanging = !Objects.equals(getValue(), value);
                    super.setValue(value, row);
                    if (valueChanging) {
                        row.setValueAt(ProductionPathCellValue.EMPTY, 1);
                    }
                }
            }, new DataTypeMappingTableCellModel<ProductionPathCellValue>(ProductionPathCellValue.class) {
                private static final long serialVersionUID = 0L;

                @Override
                protected List<ProductionPathCellValue> getValues(final DataTypeMappingTableModel<?> table,
                    @SuppressWarnings("hiding") final DataTypeMappingTableRowModel row, final int rowIndex,
                    final int columnIndex) {
                    final String sourceTypeName = (String)row.getValueAt(0);
                    if (StringUtils.isBlank(sourceTypeName)) {
                        return Collections.emptyList();
                    }
                    final X sourceType = settingsModel.convertStringToExternalType(sourceTypeName);
                    final Collection<ProductionPath> productionPaths =
                        settingsModel.getDataTypeMappingRegistry().getProductionPathsFor(sourceType);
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
                    values.sort(LIST_COMPARATOR);
                    if (!found) {
                        values.add(currentValue);
                    }
                    return values;
                }
            });
        if (rule == null) {
            row.setValueAt(ProductionPathCellValue.EMPTY, 1);
        } else {
            final X externalType = rule.getExternalType();
            if (externalType != null) {
                row.setValueAt(settingsModel.convertExternalTypeToString(externalType), 0);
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

    private DataTypeMappingTableRowModel createKnimeToExternalRow(final DataTypeMappingTableRowType rowType,
        final DataTypeMappingConfiguration<X>.Rule rule) {
        final SettingsModelDataTypeMapping<X> settingsModel = getDataTypeMappingModel();
        final DataTypeMappingTableRowModel row = new DataTypeMappingTableRowModel(rowType,
            new DataTypeMappingTableCellModel<DataTypeCellValue>(DataTypeCellValue.class) {
                private static final long serialVersionUID = 0L;

                @Override
                protected List<DataTypeCellValue> getValues(final DataTypeMappingTableModel<?> table,
                    @SuppressWarnings("hiding") final DataTypeMappingTableRowModel row, final int rowIndex,
                    final int columnIndex) {
                    final List<Object> columnValues = table.getValuesOfColumnAt(rowIndex, columnIndex);
                    final Collection<Object> valuesAlreadyPresent =
                        columnValues.isEmpty() ? Collections.emptySet() : new HashSet<>(columnValues);
                    final Collection<DataType> sourceTypes =
                        settingsModel.getDataTypeMappingRegistry().getKnimeSourceTypes();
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
                    values.sort(LIST_COMPARATOR);
                    if (!found) {
                        values.add(currentValue);
                    }
                    return values;
                }

                @Override
                void setValue(final Object value, @SuppressWarnings("hiding") final DataTypeMappingTableRowModel row) {
                    final boolean valueChanging = !Objects.equals(getValue(), value);
                    super.setValue(value, row);
                    if (valueChanging) {
                        row.setValueAt(ConsumptionPathCellValue.EMPTY, 1);
                    }
                }
            }, new DataTypeMappingTableCellModel<ConsumptionPathCellValue>(ConsumptionPathCellValue.class) {
                private static final long serialVersionUID = 0L;

                @Override
                protected List<ConsumptionPathCellValue> getValues(final DataTypeMappingTableModel<?> table,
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
                        settingsModel.getDataTypeMappingRegistry().getConsumptionPathsFor(sourceType);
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
                    values.sort(LIST_COMPARATOR);
                    if (!found) {
                        values.add(currentValue);
                    }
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
                final X externalType = rule.getExternalType();
                if (externalType == null) {
                    row.setValueAt(ConsumptionPathCellValue.EMPTY, 1);
                } else {
                    final Class<?> intermediateType = rule.getIntermediateType();
                    final String text = "\u2192 " + (intermediateType == null ? "?" : intermediateType.getSimpleName())
                        + " \u2192 " + settingsModel.convertExternalTypeToString(externalType);
                    row.setValueAt(new ConsumptionPathCellValue(text), 1);
                }
            } else {
                row.setValueAt(new ConsumptionPathCellValue(consumptionPath), 1);
            }
        }
        return row;
    }

    @Override
    protected void validateDuplications(final List<DataTypeMappingTableRowModel> rows) throws InvalidSettingsException {

        final Set<String> distinctKeys = rows.stream().map(r -> r.getValueAt(0).toString()).collect(Collectors.toSet());

        if (distinctKeys.size() < rows.size()) {
            throw new InvalidSettingsException("Table has key duplications.");
        }
    }

}
