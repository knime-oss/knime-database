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
 */

package org.knime.node.datatype.mapping;

import static java.util.Collections.emptySet;
import static org.apache.commons.lang3.StringUtils.isBlank;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import java.util.stream.Collectors;

import javax.swing.table.TableModel;

import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataType;
import org.knime.core.data.convert.map.ConsumptionPath;
import org.knime.core.data.convert.map.ProductionPath;
import org.knime.core.node.InvalidSettingsException;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.datatype.mapping.DataTypeMappingService;
import org.knime.datatype.mapping.ExternalDataColumnSpec;

/**
 * {@link TableModel} implementation for tables that contain name-to-data-type mappings.
 *
 * @param <X> the type whose instances describe the external data types.
 * @author Noemi Balassa
 */
public class NameToDataTypeMappingTableModel<X> extends DataTypeMappingTableModel<X> {
    private static class RowKey {
        private final String m_columnName;

        private final boolean m_regex;

        private final String m_externalSourceType;

        private final DataType m_knimeSourceType;

        /**
         * Constructs a {@link RowKey}.
         *
         * @param columnName the name of the column
         * @param regex if the column name is a regex
         * @param externalSourceType the source type of the row
         */
        RowKey(final String columnName, final boolean regex, final String externalSourceType) {
            m_columnName = columnName;
            m_regex = regex;
            m_externalSourceType = externalSourceType;
            m_knimeSourceType = null;
        }

        /**
         * Constructs a {@link RowKey}.
         *
         * @param columnName the name of the column
         * @param regex if the column name is a regex
         * @param knimeSourceType the source type of the row
         */
        RowKey(final String columnName, final boolean regex, final DataType knimeSourceType) {
            m_columnName = columnName;
            m_regex = regex;
            m_knimeSourceType = knimeSourceType;
            m_externalSourceType = null;
        }

        @Override
        public boolean equals(final Object other) {
            if (!(other instanceof RowKey)) {
                return false;
            }
            final RowKey castOther = (RowKey)other;
            return Objects.equals(m_columnName, castOther.m_columnName) && m_regex == castOther.m_regex
                && Objects.equals(m_externalSourceType, castOther.m_externalSourceType)
                && Objects.equals(m_knimeSourceType, castOther.m_knimeSourceType);
        }

        @Override
        public int hashCode() {
            return Objects.hash(m_columnName, m_regex, m_externalSourceType, m_knimeSourceType);
        }

    }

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
     * The name for columns that contain source type for given column name.
     */
    public static final String COLUMN_NAME_SOURCE_TYPE = "Source Type";

    private static final long serialVersionUID = 1200558125504727245L;

    private static final int COLUMN_INDEX_COLUMN_NAME = 0;

    private static final int COLUMN_INDEX_REGEX = 1;

    private static final int COLUMN_INDEX_SOURCE_TYPE = 2;

    private static final int COLUMN_INDEX_MAPPING = 3;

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
     * Gets the index of the regular expression indicator column.
     *
     * @return a column index; {@code -1} if there is no regular expression indicator column in this table.
     */
    int getRegexColumnIndex() {
        return COLUMN_INDEX_REGEX;
    }

    @Override
    int getSourceTypeColumnIndex() {
        return COLUMN_INDEX_SOURCE_TYPE;
    }

    @Override
    int getMappingColumnIndex() {
        return COLUMN_INDEX_MAPPING;
    }

    /**
     * Constructs a {@link NameToDataTypeMappingTableModel}.
     *
     * @param settingsModel the model of the data type mapping settings.
     * @param mappingServiceSupplier a function that returns a data type mapping service.
     */
    public NameToDataTypeMappingTableModel(final SettingsModelDataTypeMapping<X> settingsModel,
        final Supplier<DataTypeMappingService<X, ?, ?>> mappingServiceSupplier) {
        super(settingsModel, mappingServiceSupplier, COLUMN_NAME_COLUMN_NAME, COLUMN_NAME_REGEX,
            COLUMN_NAME_SOURCE_TYPE, COLUMN_NAME_MAPPING);
    }

    @Override
    public boolean isCellEditable(final int rowIndex, final int columnIndex) {
        final DataTypeMappingTableRowType rowType = getRowType(rowIndex);
        return (columnIndex > 2 || rowType == DataTypeMappingTableRowType.NEW)
            && super.isCellEditable(rowIndex, columnIndex);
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
        return columnIndex == COLUMN_INDEX_COLUMN_NAME || columnIndex == COLUMN_INDEX_REGEX;
    }

    @Override
    void addRowsFrom(final DataTypeMappingConfiguration<X> inputConfiguration,
        final DataTypeMappingConfiguration<X> userConfiguration) {

        final List<DataTypeMappingConfiguration<X>.Rule> inputNameRules = inputConfiguration.getNameRules();
        final List<DataTypeMappingConfiguration<X>.Rule> userNameRules = userConfiguration.getNameRules();

        final List<DataTypeMappingConfiguration<X>.Rule> addedNameRules = new ArrayList<>();
        inputNameRules.forEach(t -> {
            if (userNameRules.contains(t)) {
                final DataTypeMappingConfiguration<X>.Rule userRule = userNameRules.get(userNameRules.indexOf(t));
                addRow(userRule, DataTypeMappingTableRowType.CHANGED);
                addedNameRules.add(t);
            } else {
                addRow(t, DataTypeMappingTableRowType.INPUT);
            }
        });

        userNameRules.forEach(t -> {
            if (!addedNameRules.contains(t)) {
                addRow(t, DataTypeMappingTableRowType.NEW);
            }
        });

    }

    @Override
    void addRule(final DataTypeMappingTableRowModel row, final DataTypeMappingConfiguration<X> configuration)
        throws InvalidSettingsException {
        final String columnName = findColumnName(row);
        final boolean regex = findRegex(row, columnName);
        if (getDataTypeMappingDirection() == DataTypeMappingDirection.EXTERNAL_TO_KNIME) {
            final ProductionPath productionPath = findProductionPath(row);
            configuration.addRule(columnName, regex, productionPath);
        } else {
            final DataType knimeType = findKnimeType(row);
            final ConsumptionPath consumptionPath = findConsumptionPath(row);
            configuration.addRule(columnName, regex, knimeType, consumptionPath);
        }
    }

    @Override
    DataTypeMappingTableRowModel createRow(final DataTypeMappingTableRowType rowType,
        final DataTypeMappingConfiguration<X>.Rule rule) {
        return getDataTypeMappingDirection() == DataTypeMappingDirection.EXTERNAL_TO_KNIME
            ? createExternalToKnimeRow(rowType, rule) : createKnimeToExternalRow(rowType, rule);
    }

    @Override
    void resetRowValue(final DataTypeMappingTableRowModel row) {
        final List<DataTypeMappingConfiguration<X>.Rule> rules = getInputDataTypeMappingConfiguration().getNameRules();
        final String columnName = findColumnName(row);
        final boolean regex = findRegex(row, columnName);
        if (getDataTypeMappingDirection() == DataTypeMappingDirection.EXTERNAL_TO_KNIME) {
            final ProductionPath productionPath = findProductionPath(row);
            final DataTypeMappingConfiguration<X>.Rule rule =
                getInputDataTypeMappingConfiguration().new Rule(columnName, regex, productionPath);
            final DataTypeMappingConfiguration<X>.Rule inputRule =
                rules.stream().filter(r -> r.equals(rule)).findFirst().get();
            row.setValueAt(new ProductionPathCellValue(inputRule.getProductionPath()), COLUMN_INDEX_MAPPING);
        } else {
            final DataType knimeType = findKnimeType(row);
            final ConsumptionPath consumptionPath = findConsumptionPath(row);
            final DataTypeMappingConfiguration<X>.Rule rule =
                getInputDataTypeMappingConfiguration().new Rule(columnName, regex, knimeType, consumptionPath);
            final DataTypeMappingConfiguration<X>.Rule inputRule =
                rules.stream().filter(r -> r.equals(rule)).findFirst().get();
            row.setValueAt(new ConsumptionPathCellValue(inputRule.getConsumptionPath()), COLUMN_INDEX_MAPPING);
        }

    }

    @Override
    void updateRowStatus(final DataTypeMappingTableRowModel row) {
        if (DataTypeMappingTableRowType.NEW != row.getRowType()) {
            final List<DataTypeMappingConfiguration<X>.Rule> rules =
                getInputDataTypeMappingConfiguration().getNameRules();
            final String columnName = findColumnName(row);
            final boolean regex = findRegex(row, columnName);
            if (getDataTypeMappingDirection() == DataTypeMappingDirection.EXTERNAL_TO_KNIME) {
                final ProductionPath productionPath = findProductionPath(row);
                final DataTypeMappingConfiguration<X>.Rule rule =
                    getInputDataTypeMappingConfiguration().new Rule(columnName, regex, productionPath);
                final Optional<DataTypeMappingConfiguration<X>.Rule> foundInputRule =
                    rules.stream().filter(r -> r.equals(rule)).findFirst();
                if (foundInputRule.isPresent()) {
                    final DataTypeMappingConfiguration<X>.Rule inputRule = foundInputRule.get();
                    assert inputRule.isValid();
                    final ProductionPath inputProductionPath = inputRule.getProductionPath();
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
                    getInputDataTypeMappingConfiguration().new Rule(columnName, regex, knimeType, consumptionPath);
                final Optional<DataTypeMappingConfiguration<X>.Rule> foundInputRule =
                    rules.stream().filter(r -> r.equals(rule)).findFirst();
                if (foundInputRule.isPresent()) {
                    final DataTypeMappingConfiguration<X>.Rule inputRule = foundInputRule.get();
                    assert inputRule.isValid();
                    final DataType inputKnimeType = inputRule.getKnimeType();
                    final ConsumptionPath inputConsumptionPath = inputRule.getConsumptionPath();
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

    private DataType getKnimeSourceType(final String columnName, final boolean isRegex) {
        final Collection<DataColumnSpec> sourceColumns = getKnimeSourceColumnSpecs();

        if (columnName == null || sourceColumns == null || sourceColumns.isEmpty()) {
            return null;
        }

        if (!isRegex) {
            for (DataColumnSpec sourceColumn : sourceColumns) {
                if (sourceColumn.getName().equals(columnName)) {
                    return sourceColumn.getType();
                }
            }
        } else {
            final Pattern pattern = Pattern.compile(columnName);
            final Set<DataType> compatibleKNIMETypes = getAllCompatibleKnimeSourceTypes(sourceColumns, pattern);
            if (compatibleKNIMETypes.size() == 1) {
                return compatibleKNIMETypes.iterator().next();
            }

        }

        return null;

    }

    private static Set<DataType> getAllCompatibleKnimeSourceTypes(final Collection<DataColumnSpec> sourceColumns,
        final Pattern pattern) {
        final Set<DataType> compatibleKNIMETypes = new HashSet<>();
        for (DataColumnSpec sourceColumn : sourceColumns) {
            if (pattern.matcher(sourceColumn.getName()).matches()) {
                compatibleKNIMETypes.add(sourceColumn.getType());
            }
        }
        return compatibleKNIMETypes;
    }

    private String getExternalSourceType(final String columnName, final boolean isRegex) {

        final Collection<ExternalDataColumnSpec<X>> sourceColumns = getExternalSourceColumnSpecs();

        if (columnName == null || sourceColumns == null || sourceColumns.isEmpty()) {
            return "";
        }

        if (!isRegex) {
            for (ExternalDataColumnSpec<X> sourceColumn : sourceColumns) {
                if (sourceColumn.getName().equals(columnName)) {
                    return getMappingService().convertExternalTypeToString(sourceColumn.getType());
                }
            }
        } else {
            final Pattern pattern = Pattern.compile(columnName);
            final Set<String> compatibleExternalTypes = getAllCompatibleExternalSourceTypes(sourceColumns, pattern);
            if (compatibleExternalTypes.size() == 1) {
                return compatibleExternalTypes.iterator().next();
            }

        }

        return "";
    }

    private Set<String> getAllCompatibleExternalSourceTypes(final Collection<ExternalDataColumnSpec<X>> sourceColumns,
        final Pattern pattern) {
        final Set<String> compatibleExternalTypes = new HashSet<>();
        for (ExternalDataColumnSpec<X> sourceColumn : sourceColumns) {
            if (pattern.matcher(sourceColumn.getName()).matches()) {
                compatibleExternalTypes.add(getMappingService().convertExternalTypeToString(sourceColumn.getType()));
            }
        }
        return compatibleExternalTypes;
    }

    private DataTypeMappingTableRowModel createExternalToKnimeRow(final DataTypeMappingTableRowType rowType,
        final DataTypeMappingConfiguration<X>.Rule rule) {
        final DataTypeMappingService<X, ?, ?> mappingService = getMappingService();
        final boolean valid = rule == null || rule.isValid();
        final DataTypeMappingTableRowModel row =
            new DataTypeMappingTableRowModel(rowType, valid, rule == null ? emptySet() : rule.getErrorMessages(),
                new DataTypeMappingTableCellModel<String>(String.class) {
                    private static final long serialVersionUID = 0L;

                    @Override
                    protected List<String> getValues(final DataTypeMappingTableModel<?> table,
                        @SuppressWarnings("hiding") final DataTypeMappingTableRowModel row, final int rowIndex,
                        final int columnIndex) {
                        return getFilteredSourceColumnNames(table, this, rowIndex, columnIndex);
                    }

                    @Override
                    void setValue(final Object value,
                        @SuppressWarnings("hiding") final DataTypeMappingTableRowModel row) {
                        if (!Objects.equals(getValue(), value)) {
                            super.setValue(value, row);
                            final Object regex = row.getValueAt(COLUMN_INDEX_REGEX);
                            if (regex != null) {
                                final String sourceType = getExternalSourceType((String)value, (boolean)regex);
                                if (!isBlank(sourceType)) {
                                    final String currentSourceType = (String)row.getValueAt(COLUMN_INDEX_SOURCE_TYPE);
                                    if (isBlank(currentSourceType) || !Objects.equals(sourceType, currentSourceType)) {
                                        row.setValueAt(sourceType, COLUMN_INDEX_SOURCE_TYPE);
                                    }
                                }
                            }
                        }
                    }

                }, new DataTypeMappingTableCellModel<Boolean>(Boolean.class) {
                    private static final long serialVersionUID = 0L;

                    @Override
                    void setValue(final Object value,
                        @SuppressWarnings("hiding") final DataTypeMappingTableRowModel row) {
                        if (!Objects.equals(getValue(), value)) {
                            super.setValue(value, row);
                            final String sourceType =
                                getExternalSourceType((String)row.getValueAt(COLUMN_INDEX_COLUMN_NAME), (boolean)value);
                            if (!isBlank(sourceType)) {
                                final String currentSourceType = (String)row.getValueAt(COLUMN_INDEX_SOURCE_TYPE);
                                if (isBlank(currentSourceType) || !Objects.equals(sourceType, currentSourceType)) {
                                    row.setValueAt(sourceType, COLUMN_INDEX_SOURCE_TYPE);
                                }
                            }
                        }
                    }
                }, getExternalSourceTypeColumnCell(mappingService), getTypeMappingProductionPathCell());

        if (valid) {
            if (rule == null) {
                row.setValueAt(Boolean.FALSE, COLUMN_INDEX_REGEX);
                row.setValueAt("", COLUMN_INDEX_SOURCE_TYPE);
                row.setValueAt(ProductionPathCellValue.EMPTY, COLUMN_INDEX_MAPPING);
            } else {
                row.setValueAt(rule.getColumnName(), COLUMN_INDEX_COLUMN_NAME);
                row.setValueAt(rule.isRegex(), COLUMN_INDEX_REGEX);
                row.setValueAt(mappingService.convertExternalTypeToString(rule.getExternalType()),
                    COLUMN_INDEX_SOURCE_TYPE);
                final ProductionPath productionPath = rule.getProductionPath();
                if (productionPath == null) {
                    final DataType knimeType = rule.getKnimeType();
                    if (knimeType == null) {
                        row.setValueAt(ProductionPathCellValue.EMPTY, COLUMN_INDEX_MAPPING);
                    } else {
                        final Class<?> intermediateType = rule.getIntermediateType();
                        final String text =
                            "\u2192 " + (intermediateType == null ? "?" : intermediateType.getSimpleName()) + " \u2192 "
                                + knimeType.getName();
                        row.setValueAt(new ProductionPathCellValue(text), COLUMN_INDEX_MAPPING);
                    }
                } else {
                    row.setValueAt(new ProductionPathCellValue(productionPath), COLUMN_INDEX_MAPPING);
                }
            }
        } else {
            final String columnName = rule.getColumnName();
            row.setValueAt(columnName == null ? "<missing column name>" : columnName, COLUMN_INDEX_COLUMN_NAME);
            row.setValueAt(rule.isRegex(), COLUMN_INDEX_REGEX);
            final X externalType = rule.getExternalType();
            row.setValueAt(externalType == null ? "<invalid external type>"
                : mappingService.convertExternalTypeToString(externalType), COLUMN_INDEX_SOURCE_TYPE);
            final Class<?> intermediateType = rule.getIntermediateType();
            final DataType knimeType = rule.getKnimeType();
            final String text = "\u2192 "
                + (intermediateType == null ? "<invalid intermediate type>" : intermediateType.getSimpleName())
                + " \u2192 " + (knimeType == null ? "<invalid KNIME type>" : knimeType.getName());
            row.setValueAt(new ProductionPathCellValue(text), COLUMN_INDEX_MAPPING);
        }
        return row;
    }

    private DataTypeMappingTableCellModel<String>
        getExternalSourceTypeColumnCell(final DataTypeMappingService<X, ?, ?> mappingService) {
        return new DataTypeMappingTableCellModel<String>(String.class) {
            private static final long serialVersionUID = 0L;

            @Override
            List<String> getValues(final DataTypeMappingTableModel<?> table, final DataTypeMappingTableRowModel row,
                final int rowIndex, final int columnIndex) {
                final Collection<X> sourceTypes = mappingService.getExternalSourceTypes();
                return sourceTypes.stream().sorted(LIST_COMPARATOR).map(mappingService::convertExternalTypeToString)
                    .collect(Collectors.toList());
            }

            @Override
            void setValue(final Object value, final DataTypeMappingTableRowModel row) {
                final boolean valueChanging = !Objects.equals(getValue(), value);
                super.setValue(value, row);
                if (valueChanging) {
                    row.setValueAt(ProductionPathCellValue.EMPTY, COLUMN_INDEX_MAPPING);
                }
            }

        };
    }

    private DataTypeMappingTableRowModel createKnimeToExternalRow(final DataTypeMappingTableRowType rowType,
        final DataTypeMappingConfiguration<X>.Rule rule) {
        final DataTypeMappingService<X, ?, ?> mappingService = getMappingService();
        final boolean valid = rule == null || rule.isValid();
        final DataTypeMappingTableRowModel row =
            new DataTypeMappingTableRowModel(rowType, valid, rule == null ? emptySet() : rule.getErrorMessages(),
                new DataTypeMappingTableCellModel<String>(String.class) {
                    private static final long serialVersionUID = 0L;

                    @Override
                    protected List<String> getValues(final DataTypeMappingTableModel<?> table,
                        @SuppressWarnings("hiding") final DataTypeMappingTableRowModel row, final int rowIndex,
                        final int columnIndex) {
                        return getFilteredSourceColumnNames(table, this, rowIndex, columnIndex);
                    }

                    @Override
                    void setValue(final Object value,
                        @SuppressWarnings("hiding") final DataTypeMappingTableRowModel row) {
                        if (!Objects.equals(getValue(), value)) {
                            super.setValue(value, row);
                            final Object regex = row.getValueAt(COLUMN_INDEX_REGEX);
                            if (regex != null) {
                                final DataType dataType = getKnimeSourceType((String)value, (boolean)regex);
                                if (dataType != null) {
                                    final DataTypeCellValue sourceTypeValue =
                                        (DataTypeCellValue)row.getValueAt(COLUMN_INDEX_SOURCE_TYPE);
                                    if (sourceTypeValue == null || !dataType.equals(sourceTypeValue.getDataType())) {
                                        row.setValueAt(
                                            mappingService.getKnimeSourceTypes().contains(dataType)
                                                ? new DataTypeCellValue(dataType) : DataTypeCellValue.EMPTY,
                                            COLUMN_INDEX_SOURCE_TYPE);
                                    }
                                }
                            }
                        }
                    }

                }, new DataTypeMappingTableCellModel<Boolean>(Boolean.class) {
                    private static final long serialVersionUID = 0L;

                    @Override
                    void setValue(final Object value,
                        @SuppressWarnings("hiding") final DataTypeMappingTableRowModel row) {
                        if (!Objects.equals(getValue(), value)) {
                            super.setValue(value, row);
                            final DataType dataType =
                                getKnimeSourceType((String)row.getValueAt(COLUMN_INDEX_COLUMN_NAME), (boolean)value);
                            if (dataType != null) {
                                final DataTypeCellValue sourceTypeValue =
                                    (DataTypeCellValue)row.getValueAt(COLUMN_INDEX_SOURCE_TYPE);
                                if (sourceTypeValue == null || !dataType.equals(sourceTypeValue.getDataType())) {
                                    row.setValueAt(new DataTypeCellValue(dataType), COLUMN_INDEX_SOURCE_TYPE);
                                }
                            }
                        }
                    }

                }, getKNIMESourceTypeColumnCell(mappingService), getTypeMappingConsumptionPathCell());

        if (valid) {
            if (rule == null) {
                row.setValueAt(Boolean.FALSE, COLUMN_INDEX_REGEX);
                row.setValueAt(DataTypeCellValue.EMPTY, COLUMN_INDEX_SOURCE_TYPE);
                row.setValueAt(ConsumptionPathCellValue.EMPTY, COLUMN_INDEX_MAPPING);
            } else {
                row.setValueAt(rule.getColumnName(), COLUMN_INDEX_COLUMN_NAME);
                row.setValueAt(rule.isRegex(), COLUMN_INDEX_REGEX);
                row.setValueAt(new DataTypeCellValue(rule.getKnimeType()), COLUMN_INDEX_SOURCE_TYPE);
                final ConsumptionPath consumptionPath = rule.getConsumptionPath();
                if (consumptionPath == null) {
                    final X externalType = rule.getExternalType();
                    if (externalType == null) {
                        row.setValueAt(ConsumptionPathCellValue.EMPTY, COLUMN_INDEX_MAPPING);
                    } else {
                        final Class<?> intermediateType = rule.getIntermediateType();
                        final String text =
                            "\u2192 " + (intermediateType == null ? "?" : intermediateType.getSimpleName()) + " \u2192 "
                                + mappingService.convertExternalTypeToString(externalType);
                        row.setValueAt(new ConsumptionPathCellValue(text), COLUMN_INDEX_MAPPING);
                    }
                } else {
                    row.setValueAt(new ConsumptionPathCellValue(consumptionPath), COLUMN_INDEX_MAPPING);
                }
            }
        } else {
            final String columnName = rule.getColumnName();
            row.setValueAt(columnName == null ? "<missing column name>" : columnName, COLUMN_INDEX_COLUMN_NAME);
            row.setValueAt(rule.isRegex(), COLUMN_INDEX_REGEX);
            final DataType knimeType = rule.getKnimeType();
            row.setValueAt(knimeType == null ? DataTypeCellValue.INVALID : new DataTypeCellValue(knimeType),
                COLUMN_INDEX_SOURCE_TYPE);
            final Class<?> intermediateType = rule.getIntermediateType();
            final X externalType = rule.getExternalType();
            final String text = "\u2192 "
                + (intermediateType == null ? "<invalid intermediate type>" : intermediateType.getSimpleName())
                + " \u2192 " + (externalType == null ? "<invalid external type>"
                    : mappingService.convertExternalTypeToString(externalType));
            row.setValueAt(new ConsumptionPathCellValue(text), COLUMN_INDEX_MAPPING);
        }
        return row;
    }

    private DataTypeMappingTableCellModel<DataTypeCellValue>
        getKNIMESourceTypeColumnCell(final DataTypeMappingService<X, ?, ?> mappingService) {
        return new DataTypeMappingTableCellModel<DataTypeCellValue>(DataTypeCellValue.class) {
            private static final long serialVersionUID = 0L;

            @Override
            List<DataTypeCellValue> getValues(final DataTypeMappingTableModel<?> table,
                final DataTypeMappingTableRowModel row, final int rowIndex, final int columnIndex) {
                final Collection<DataType> knimeSourceTypes = mappingService.getKnimeSourceTypes();
                // Space is left for the empty or erroneous current value.
                final List<DataTypeCellValue> values = new ArrayList<>(knimeSourceTypes.size() + 1);
                final DataTypeCellValue currentValue = getValue();
                boolean found = currentValue == DataTypeCellValue.EMPTY;
                if (found) {
                    values.add(currentValue);
                }
                for (final DataType sourceType : knimeSourceTypes) {
                    final DataTypeCellValue value = new DataTypeCellValue(sourceType);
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

            @Override
            void setValue(final Object value, final DataTypeMappingTableRowModel row) {
                final boolean valueChanging = !Objects.equals(getValue(), value);
                super.setValue(value, row);
                if (valueChanging) {
                    row.setValueAt(ConsumptionPathCellValue.EMPTY, COLUMN_INDEX_MAPPING);
                }
            }

        };
    }

    private String findColumnName(final DataTypeMappingTableRowModel row) {
        final String columnName = (String)row.getValueAt(COLUMN_INDEX_COLUMN_NAME);
        if (isBlank(columnName)) {
            throw new IllegalStateException(getColumnName(COLUMN_INDEX_COLUMN_NAME) + " must not be empty.");
        }
        return columnName;
    }

    private boolean findRegex(final DataTypeMappingTableRowModel row, final String columnName) {
        final boolean regex = (Boolean)row.getValueAt(COLUMN_INDEX_REGEX);
        if (regex) {
            try {
                Pattern.compile(columnName);
            } catch (final PatternSyntaxException exception) {
                throw new IllegalStateException(getColumnName(COLUMN_INDEX_REGEX) + ": " + exception.getMessage());
            }
        }
        return regex;
    }

    @Override
    void validateDuplications(final List<DataTypeMappingTableRowModel> rows) throws InvalidSettingsException {
        final Set<RowKey> keys = new HashSet<>(rows.size());
        for (final DataTypeMappingTableRowModel row : rows) {
            if (!isRowEmpty(row)) {
                final String columnName = String.valueOf(row.getValueAt(COLUMN_INDEX_COLUMN_NAME));
                final boolean isRegex = (boolean)row.getValueAt(COLUMN_INDEX_REGEX);
                if (getDataTypeMappingDirection() == DataTypeMappingDirection.EXTERNAL_TO_KNIME) {
                    if (!keys.add(
                        new RowKey(columnName, isRegex, String.valueOf(row.getValueAt(COLUMN_INDEX_SOURCE_TYPE))))) {
                        throw new InvalidSettingsException(
                            "There are duplicated name and data type to type mapping keys.");
                    }
                } else {
                    if (!keys.add(new RowKey(columnName, isRegex,
                        ((DataTypeCellValue)row.getValueAt(COLUMN_INDEX_SOURCE_TYPE)).getDataType()))) {
                        throw new InvalidSettingsException(
                            "There are duplicated name and data type to type mapping keys.");
                    }
                }
            }
        }
    }

    @Override
    boolean isRowEmpty(final DataTypeMappingTableRowModel row) {
        final String columnName = (String)row.getValueAt(COLUMN_INDEX_COLUMN_NAME);
        return (columnName == null || columnName.isEmpty()) && super.isRowEmpty(row);
    }

}
