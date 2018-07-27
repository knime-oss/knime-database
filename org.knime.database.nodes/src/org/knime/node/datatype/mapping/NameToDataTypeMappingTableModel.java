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
 *   Jun 07, 2018 (Noemi_Balassa): created
 */
package org.knime.node.datatype.mapping;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

import javax.swing.table.TableModel;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.data.DataType;
import org.knime.core.data.convert.ConverterFactory;
import org.knime.core.data.convert.datacell.JavaToDataCellConverterFactory;
import org.knime.core.data.convert.map.CellValueConsumerFactory;
import org.knime.core.node.InvalidSettingsException;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;

/**
 * {@link TableModel} implementation for tables that contain name-to-data-type mappings.
 *
 * @param <X> the type whose instances describe the external data types.
 * @author Noemi Balassa
 */
public class NameToDataTypeMappingTableModel<X> extends DataTypeMappingTableModel<X> {

    /**
     * The name for columns that contain column name literals or patterns.
     */
    public static final String COLUMN_NAME_COLUMN_NAME = "Column Name";

    /**
     * The name for columns that contain check boxes for indicating whether another column contains a regular expression
     * or not.
     */
    public static final String COLUMN_NAME_REGEX = "Regex";

    /**
     * An unmodifiable list that contains only the empty converter factory cell value.
     */
    public static final List<ConverterFactoryCellValue> VALUES_EMPTY_CONVERTER_FACTORY_ONLY =
        Collections.singletonList(ConverterFactoryCellValue.EMPTY);

    private static final long serialVersionUID = 1200558125504727245L;

    private static final int COLUMN_INDEX_REGEX = 1;

    private static List<ConverterFactoryCellValue> createCellValues(
        final Collection<? extends ConverterFactory<Class<?>, ?>> factories,
        final ConverterFactoryCellValue currentValue) {
        Objects.requireNonNull(factories, "factories");
        Objects.requireNonNull(currentValue, "currentValue");
        // Space is left for the empty or erroneous current value.
        final List<ConverterFactoryCellValue> values = new ArrayList<>(factories.size() + 1);
        boolean found = currentValue == ConverterFactoryCellValue.EMPTY;
        if (found) {
            values.add(currentValue);
        }
        for (final ConverterFactory<Class<?>, ?> factory : factories) {
            final ConverterFactoryCellValue value = new ConverterFactoryCellValue(factory);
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

    private static List<String> getFilteredSourceColumnNames(final DataTypeMappingTableModel<?> table,
        final DataTypeMappingTableCellModel<String> cell, final int rowIndex, final int columnIndex) {
        final Collection<String> columnNames = table.getSourceColumnNames();
        if (columnNames == null || columnNames.isEmpty()) {
            return Collections.emptyList();
        }
        final List<Object> columnValues = table.getValuesOfColumnAt(rowIndex, columnIndex);
        final Collection<Object> valuesAlreadyPresent =
            columnValues.isEmpty() ? Collections.emptySet() : new HashSet<>(columnValues);
        final List<String> values = new ArrayList<>(columnNames.size());
        final String currentValue = cell.getValue();
        for (final String columnName : columnNames) {
            if (!valuesAlreadyPresent.contains(columnName) || Objects.equals(currentValue, columnName)) {
                values.add(columnName);
            }
        }
        return values.isEmpty() ? Collections.emptyList() : values;
    }

    /**
     * Constructs a {@link NameToDataTypeMappingTableModel}.
     *
     * @param settingsModel the model of the data type mapping settings.
     */
    public NameToDataTypeMappingTableModel(final SettingsModelDataTypeMapping<X> settingsModel) {
        super(settingsModel, COLUMN_NAME_COLUMN_NAME, COLUMN_NAME_REGEX, COLUMN_NAME_MAPPING);
    }

    @Override
    public Class<?> getColumnClass(final int columnIndex) {
        if (COLUMN_INDEX_REGEX == columnIndex) {
            return Boolean.class;
        }
        return super.getColumnClass(columnIndex);
    }

    @Override
    public boolean isCustomValueAllowed(final int rowIndex, final int columnIndex) {
        return columnIndex == 0 || columnIndex == 1;
    }

    @Override
    void addRowsFrom(final DataTypeMappingConfiguration<X> configuration) {
        configuration.getNameRules().forEach(this::addRow);
    }

    @Override
    void addRule(final DataTypeMappingTableRowModel row, final DataTypeMappingConfiguration<X> configuration)
        throws InvalidSettingsException {
        final String columnName = (String)row.getValueAt(0);
        if (StringUtils.isBlank(columnName)) {
            throw new InvalidSettingsException(getColumnName(0) + " must not be empty.");
        }
        final ConverterFactoryCellValue cellValue = (ConverterFactoryCellValue)row.getValueAt(2);
        if (cellValue == ConverterFactoryCellValue.EMPTY) {
            throw new InvalidSettingsException(getColumnName(2) + " must not be empty.");
        }
        final ConverterFactory<Class<?>, ?> factory = cellValue.getFactory();
        if (factory == null) {
            throw new InvalidSettingsException(getColumnName(2) + " contains invalid value.");
        }
        final boolean regex = (Boolean)row.getValueAt(1);
        if (regex) {
            try {
                Pattern.compile(columnName);
            } catch (final PatternSyntaxException exception) {
                throw new InvalidSettingsException(getColumnName(0) + ": " + exception.getMessage());
            }
        }
        if (geDataTypeMappingDirection() == DataTypeMappingDirection.EXTERNAL_TO_KNIME) {
            configuration.addRule(columnName, regex, (JavaToDataCellConverterFactory<?>)factory);
        } else {
            @SuppressWarnings("unchecked") // The row must be populated accordingly.
            final CellValueConsumerFactory<?, ?, X, ?> consumerFactory = (CellValueConsumerFactory<?, ?, X, ?>)factory;
            configuration.addRule(columnName, regex, consumerFactory);
        }
    }

    @Override
    DataTypeMappingTableRowModel createRow(final DataTypeMappingConfiguration<X>.Rule rule) {
        return geDataTypeMappingDirection() == DataTypeMappingDirection.EXTERNAL_TO_KNIME
            ? createExternalToKnimeRow(rule) : createKnimeToExternalRow(rule);
    }

    /**
     * Gets the index of the regular expression indicator column.
     *
     * @return a column index; {@code -1} if there is no regular expression indicator column in this table.
     */
    int getRegexColumnIndex() {
        return COLUMN_INDEX_REGEX;
    }

    private DataTypeMappingTableRowModel createExternalToKnimeRow(final DataTypeMappingConfiguration<X>.Rule rule) {
        final SettingsModelDataTypeMapping<X> settingsModel = getDataTypeMappingModel();
        final DataTypeMappingTableRowModel row =
            new DataTypeMappingTableRowModel(new DataTypeMappingTableCellModel<String>(String.class) {
                private static final long serialVersionUID = 0L;

                @Override
                protected List<String> getValues(final DataTypeMappingTableModel<?> table,
                    @SuppressWarnings("hiding") final DataTypeMappingTableRowModel row, final int rowIndex,
                    final int columnIndex) {
                    return getFilteredSourceColumnNames(table, this, rowIndex, columnIndex);
                }
            }, new DataTypeMappingTableCellModel<>(Boolean.class),
                new DataTypeMappingTableCellModel<ConverterFactoryCellValue>(ConverterFactoryCellValue.class) {
                    private static final long serialVersionUID = 0L;

                    @Override
                    protected List<ConverterFactoryCellValue> getValues(final DataTypeMappingTableModel<?> table,
                        @SuppressWarnings("hiding") final DataTypeMappingTableRowModel row, final int rowIndex,
                        final int columnIndex) {
                        final Collection<? extends ConverterFactory<Class<?>, ?>> factories =
                            settingsModel.getDataTypeMappingRegistry().getKnimeMappings();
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

    private DataTypeMappingTableRowModel createKnimeToExternalRow(final DataTypeMappingConfiguration<X>.Rule rule) {
        final SettingsModelDataTypeMapping<X> settingsModel = getDataTypeMappingModel();
        final DataTypeMappingTableRowModel row =
            new DataTypeMappingTableRowModel(new DataTypeMappingTableCellModel<String>(String.class) {
                private static final long serialVersionUID = 0L;

                @Override
                protected List<String> getValues(final DataTypeMappingTableModel<?> table,
                    @SuppressWarnings("hiding") final DataTypeMappingTableRowModel row, final int rowIndex,
                    final int columnIndex) {
                    return getFilteredSourceColumnNames(table, this, rowIndex, columnIndex);
                }
            }, new DataTypeMappingTableCellModel<>(Boolean.class),
                new DataTypeMappingTableCellModel<ConverterFactoryCellValue>(ConverterFactoryCellValue.class) {
                    private static final long serialVersionUID = 0L;

                    @Override
                    protected List<ConverterFactoryCellValue> getValues(final DataTypeMappingTableModel<?> table,
                        @SuppressWarnings("hiding") final DataTypeMappingTableRowModel row, final int rowIndex,
                        final int columnIndex) {
                        final Collection<? extends ConverterFactory<Class<?>, ?>> factories =
                            settingsModel.getDataTypeMappingRegistry().getExternalMappings();
                        return createCellValues(factories, getValue());
                    }
                });
        if (rule == null) {
            row.setValueAt(Boolean.FALSE, 1);
            row.setValueAt(ConverterFactoryCellValue.EMPTY, 2);
        } else {
            row.setValueAt(rule.getColumnName(), 0);
            row.setValueAt(rule.isRegex(), 1);
            final ConverterFactory<Class<?>, X> factory = rule.getConsumerFactory();
            if (factory == null) {
                final X externalType = rule.getExternalType();
                if (externalType == null) {
                    row.setValueAt(ConverterFactoryCellValue.EMPTY, 2);
                } else {
                    final Class<?> intermediateType = rule.getIntermediateType();
                    final String text = "\u2192 " + (intermediateType == null ? "?" : intermediateType.getSimpleName())
                        + " \u2192 " + settingsModel.convertExternalTypeToString(externalType);
                    row.setValueAt(new ConverterFactoryCellValue(text), 2);
                }
            } else {
                row.setValueAt(new ConverterFactoryCellValue(factory), 2);
            }
        }
        return row;
    }

}
