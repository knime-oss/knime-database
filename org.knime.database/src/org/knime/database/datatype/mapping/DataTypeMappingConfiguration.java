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
 *   Jun 12, 2018 (Noemi_Balassa): created
 */
package org.knime.database.datatype.mapping;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.data.convert.map.ConsumptionPath;
import org.knime.core.data.convert.map.ProductionPath;
import org.knime.core.node.InvalidSettingsException;

/**
 * A collection of data type mapping rules.
 *
 * @param <X> the type whose instances describe the external data types the configuration contains mappings to or from.
 * @author Noemi Balassa
 */
public class DataTypeMappingConfiguration<X> {
    /**
     * A data type mapping rules.
     *
     * @author Noemi_Balassa
     */
    public class Rule {
        private final String m_columnName;

        private final ConsumptionPath m_consumptionPath;

        private final X m_externalType;

        private final Class<?> m_intermediateType;

        private final DataType m_knimeType;

        private final ProductionPath m_productionPath;

        private final Pattern m_pattern;

        private final boolean m_valid;

        /**
         * Constructs a {@link Rule}.
         *
         * @param columnName the name of the column(s) the rule applies to.
         * @param regex indicates whether {@code columnName} is a regular expression or not.
         * @param intermediateType the object that represents the intermediate Java type.
         * @param externalType the object that represents the external type to map to.
         */
        Rule(final String columnName, final boolean regex, final Class<?> intermediateType, final X externalType) {
            ensureKnimeToExternal();
            m_columnName = Objects.requireNonNull(columnName, "columnName");
            m_pattern = regex ? Pattern.compile(columnName) : null;
            m_intermediateType = Objects.requireNonNull(intermediateType, "intermediateType");
            m_externalType = Objects.requireNonNull(externalType, "externalType");
            m_consumptionPath = null;
            m_knimeType = null;
            m_productionPath = null;
            m_valid = true;
        }

        /**
         * Constructs a {@link Rule}.
         *
         * @param columnName the name of the column(s) the rule applies to.
         * @param regex indicates whether {@code columnName} is a regular expression or not.
         * @param knimeType the object that represents the KNIME type to map to.
         */
        Rule(final String columnName, final boolean regex, final DataType knimeType) {
            ensureExternalToKnime();
            m_columnName = Objects.requireNonNull(columnName, "columnName");
            m_knimeType = Objects.requireNonNull(knimeType, "knimeType");
            m_pattern = regex ? Pattern.compile(columnName) : null;
            m_productionPath = null;
            m_consumptionPath = null;
            m_externalType = null;
            m_intermediateType = null;
            m_valid = true;
        }

        /**
         * Constructs an invalid {@link Rule}.
         *
         * @param knimeType the object that represents the KNIME type to map from.
         * @param intermediateType the object that represents the intermediate Java type.
         * @param externalType the object that represents the external type to map to.
         */
        Rule(final DataType knimeType, final Class<?> intermediateType, final X externalType) {
            ensureKnimeToExternal();
            m_knimeType = Objects.requireNonNull(knimeType, "knimeType");
            m_intermediateType = Objects.requireNonNull(intermediateType, "intermediateType");
            m_externalType = Objects.requireNonNull(externalType, "externalType");
            m_columnName = null;
            m_consumptionPath = null;
            m_pattern = null;
            m_productionPath = null;
            m_valid = false;
        }

        /**
         * Constructs a {@link Rule}.
         *
         * @param knimeType the object that represents the KNIME type to map from.
         * @param externalType the object that represents the external type to map to.
         * @param consumptionPath the consumption path to be taken to write data from the KNIME data cell to an external
         *            destination.
         */
        Rule(final DataType knimeType, final X externalType, final ConsumptionPath consumptionPath) {
            ensureKnimeToExternal();
            m_knimeType = Objects.requireNonNull(knimeType, "knimeType");
            m_externalType = Objects.requireNonNull(externalType, "externalType");
            m_consumptionPath = Objects.requireNonNull(consumptionPath, "consumptionPath");
            m_intermediateType = consumptionPath.m_consumerFactory.getSourceType();
            m_columnName = null;
            m_pattern = null;
            m_productionPath = null;
            m_valid = true;
        }

        /**
         * Constructs an invalid {@link Rule}.
         *
         * @param externalType the object that represents the external type to map from.
         * @param intermediateType the object that represents the intermediate Java type.
         * @param knimeType the object that represents the KNIME type to map to.
         */
        Rule(final X externalType, final Class<?> intermediateType, final DataType knimeType) {
            ensureKnimeToExternal();
            m_externalType = Objects.requireNonNull(externalType, "externalType");
            m_intermediateType = Objects.requireNonNull(intermediateType, "intermediateType");
            m_knimeType = Objects.requireNonNull(knimeType, "knimeType");
            m_columnName = null;
            m_consumptionPath = null;
            m_pattern = null;
            m_productionPath = null;
            m_valid = false;
        }

        /**
         * Constructs a {@link Rule}.
         *
         * @param externalType the object that represents the external type to map from.
         * @param knimeType the object that represents the KNIME type to map to.
         * @param productionPath the production path to be taken to write the external data into a KNIME data cell.
         */
        Rule(final X externalType, final DataType knimeType, final ProductionPath productionPath) {
            ensureExternalToKnime();
            m_externalType = Objects.requireNonNull(externalType, "externalType");
            m_knimeType = Objects.requireNonNull(knimeType, "knimeType");
            m_productionPath = Objects.requireNonNull(productionPath, "productionPath");
            m_intermediateType = productionPath.m_producerFactory.getDestinationType();
            m_columnName = null;
            m_consumptionPath = null;
            m_pattern = null;
            m_valid = true;
        }

        /**
         * Gets the name of the column(s) the rule applies to.
         *
         * @return a string value.
         */
        public String getColumnName() {
            return m_columnName;
        }

        /**
         * Gets the consumption path to be taken to write data from the KNIME data cell to an external destination.
         *
         * @return a {@link ConsumptionPath} object.
         */
        public ConsumptionPath getConsumptionPath() {
            ensureKnimeToExternal();
            return m_consumptionPath;
        }

        /**
         * Gets the object that represents the external type to map to or from.
         *
         * @return an object that represents the external type.
         */
        public X getExternalType() {
            return m_externalType;
        }

        /**
         * Gets the object that represents the intermediate Java type.
         *
         * @return a {@link Class} object.
         */
        public Class<?> getIntermediateType() {
            return m_intermediateType;
        }

        /**
         * Gets the object that represents the KNIME type to map to or from.
         *
         * @return a {@link DataType} object.
         */
        public DataType getKnimeType() {
            return m_knimeType;
        }

        /**
         * Gets the production path to be taken to write the external data into a KNIME data cell.
         *
         * @return a {@link ProductionPath} object.
         */
        public ProductionPath getProductionPath() {
            ensureExternalToKnime();
            return m_productionPath;
        }

        /**
         * Gets whether the {@linkplain #getColumnName() column name} is a regular expression or not.
         *
         * @return {@code true} iff the column name is a regular expression.
         */
        public boolean isRegex() {
            return m_pattern != null;
        }

        /**
         * Gets whether this rules is valid or not.
         *
         * @return {@code true} iff this rule is valid.
         */
        public boolean isValid() {
            return m_valid;
        }

        boolean isApplicableTo(final DataColumnSpec knimeColumnSpec) {
            return isApplicableTo(Objects.requireNonNull(knimeColumnSpec, "knimeColumnSpec").getName(),
                knimeColumnSpec.getType(), null);
        }

        boolean isApplicableTo(final ExternalDataColumnSpec<X> externalColumnSpec) {
            return isApplicableTo(Objects.requireNonNull(externalColumnSpec, "externalColumnSpec").getName(),
                externalColumnSpec.getDataType(), null);
        }

        boolean isApplicableTo(final String columnName, final X externalType, final DataType knimeType) {
            ensureExternalToKnime();
            return (m_columnName == null ? externalType == m_externalType : isApplicableToColumnName(columnName))
                && (knimeType == null || knimeType == m_knimeType);
        }

        boolean isApplicableTo(final String columnName, final DataType knimeType, final X externalType) {
            ensureKnimeToExternal();
            return (m_columnName == null ? knimeType == m_knimeType : isApplicableToColumnName(columnName))
                && (externalType == null || externalType == m_externalType);
        }

        private boolean isApplicableToColumnName(final String columnName) {
            return columnName != null
                && (m_pattern == null ? m_columnName.equals(columnName) : m_pattern.matcher(columnName).matches());
        }
    }

    private static String createMissingInputMappingMessage(final Collection<DataColumnSpec> columns) {
        final boolean plural = Objects.requireNonNull(columns, "columns").size() > 1;
        final StringBuilder buffer =
            new StringBuilder("Input data type mapping").append(plural ? "s are" : " is").append(" missing for column");
        if (plural) {
            buffer.append('s');
        }
        buffer.append(':');
        boolean separate = false;
        for (DataColumnSpec column : columns) {
            if (separate) {
                buffer.append(',');
            } else {
                separate = true;
            }
            buffer.append('\n').append(column);
        }
        return buffer.toString();
    }

    private final DataTypeMappingDirection m_direction;

    private final List<Rule> m_nameRules = new ArrayList<>();

    private final List<Rule> m_typeRules = new ArrayList<>();

    private final List<Rule> m_unmodifiableNameRules = Collections.unmodifiableList(m_nameRules);

    private final List<Rule> m_unmodifiableTypeRules = Collections.unmodifiableList(m_typeRules);

    /**
     * Constructs a {@link DataTypeMappingConfiguration}.
     *
     * @param direction the direction of the data type mapping.
     */
    public DataTypeMappingConfiguration(final DataTypeMappingDirection direction) {
        m_direction = Objects.requireNonNull(direction, "direction");
    }

    /**
     * Adds a new invalid rule to this configuration from a KNIME type to an external type.
     *
     * @param knimeType the object that represents the KNIME type to map from.
     * @param intermediateType the object that represents the intermediate Java type.
     * @param externalType the object that represents the external type to map to.
     * @return this configuration.
     */
    public DataTypeMappingConfiguration<X> addInvalidRule(final DataType knimeType, final Class<?> intermediateType,
        final X externalType) {
        ensureKnimeToExternal();
        m_typeRules.add(new Rule(knimeType, intermediateType, externalType));
        return this;
    }

    /**
     * Adds a new invalid rule to this configuration from an external type to a KNIME type.
     *
     * @param externalType the object that represents the external type to map from.
     * @param intermediateType the object that represents the intermediate Java type.
     * @param knimeType the object that represents the KNIME type to map to.
     * @return this configuration.
     */
    public DataTypeMappingConfiguration<X> addInvalidRule(final X externalType, final Class<?> intermediateType,
        final DataType knimeType) {
        ensureExternalToKnime();
        m_typeRules.add(new Rule(externalType, intermediateType, knimeType));
        return this;
    }

    /**
     * Adds a new rule to this configuration from a KNIME type to an external type.
     *
     * @param knimeType the object that represents the KNIME type to map from.
     * @param externalType the object that represents the external type to map to.
     * @param consumptionPath the consumption path to be taken to write data from the KNIME data cell to an external
     *            destination.
     * @return this configuration.
     */
    public DataTypeMappingConfiguration<X> addRule(final DataType knimeType, final X externalType,
        final ConsumptionPath consumptionPath) {
        ensureKnimeToExternal();
        m_typeRules.add(new Rule(knimeType, externalType, consumptionPath));
        return this;
    }

    /**
     * Adds a new rule to this configuration from an external type to a KNIME type.
     *
     * @param externalType the object that represents the external type to map from.
     * @param knimeType the object that represents the KNIME type to map to.
     * @param productionPath the production path to be taken to write the external data into a KNIME data cell.
     * @return this configuration.
     */
    public DataTypeMappingConfiguration<X> addRule(final X externalType, final DataType knimeType,
        final ProductionPath productionPath) {
        ensureExternalToKnime();
        m_typeRules.add(new Rule(externalType, knimeType, productionPath));
        return this;
    }

    /**
     * Gets the consumption paths for a KNIME data table's required columns.
     *
     * @param tableSpec the specification of the KNIME data table.
     * @param requiredColumnIndices a set of bits with {@code true} values at the indices to get consumption paths for.
     * @return the consumption paths for each required column of the table, with {@code null} in the array for those
     *         columns that are not required.
     * @throws InvalidSettingsException if no mapping is found for any of the columns.
     */
    public ConsumptionPath[] getAndValidateConsumptionPathsFor(final DataTableSpec tableSpec,
        final BitSet requiredColumnIndices) throws InvalidSettingsException {
        ensureKnimeToExternal();
        final Collection<DataColumnSpec> invalidColumns =
            new ArrayList<>(Objects.requireNonNull(tableSpec, "tableSpec").getNumColumns());
        final ConsumptionPath[] consumptionPaths = consumptionPathsFor(tableSpec,
            Objects.requireNonNull(requiredColumnIndices, "requiredColumnIndices"), invalidColumns);
        if (invalidColumns.isEmpty()) {
            return consumptionPaths;
        }
        throw new InvalidSettingsException(createMissingInputMappingMessage(invalidColumns));
    }

    /**
     * Gets the production paths for an external data table.
     *
     * @param tableSpec the specification of the external data table.
     * @return the production paths for each value in the rows of the table.
     * @throws InvalidSettingsException if no mapping is found for any of the columns.
     */
    public ProductionPath[] getAndValidateProductionPathsFor(final ExternalDataTableSpec<X> tableSpec)
        throws InvalidSettingsException {
        ensureExternalToKnime();
        final Collection<ExternalDataColumnSpec<X>> invalidColumns =
            new ArrayList<>(Objects.requireNonNull(tableSpec, "tableSpec").getColumns().size());
        final ProductionPath[] productionPaths = productionPathsFor(tableSpec, invalidColumns);
        if (invalidColumns.isEmpty()) {
            return productionPaths;
        }
        throw new InvalidSettingsException(createMissingOutputMappingMessage(invalidColumns));
    }

    /**
     * Gets the consumption paths for a KNIME data table.
     *
     * @param tableSpec the specification of the KNIME data table.
     * @return the consumption paths for each value in the rows of the table.
     * @throws IllegalStateException if no mapping is found for any of the columns.
     */
    public ConsumptionPath[] getConsumptionPathsFor(final DataTableSpec tableSpec) {
        ensureKnimeToExternal();
        final Collection<DataColumnSpec> invalidColumns =
            new ArrayList<>(Objects.requireNonNull(tableSpec, "tableSpec").getNumColumns());
        final ConsumptionPath[] consumptionPaths = consumptionPathsFor(tableSpec, null, invalidColumns);
        if (invalidColumns.isEmpty()) {
            return consumptionPaths;
        }
        throw new IllegalStateException(createMissingInputMappingMessage(invalidColumns));
    }

    /**
     * Gets the consumption paths for a KNIME data table's required columns.
     *
     * @param tableSpec the specification of the KNIME data table.
     * @param requiredColumnIndices a set of bits with {@code true} values at the indices to get consumption paths for.
     * @return the consumption paths for each required column of the table, with {@code null} in the array for those
     *         columns that are not required.
     * @throws IllegalStateException if no mapping is found for any of the columns.
     */
    public ConsumptionPath[] getConsumptionPathsFor(final DataTableSpec tableSpec, final BitSet requiredColumnIndices) {
        ensureKnimeToExternal();
        final Collection<DataColumnSpec> invalidColumns =
            new ArrayList<>(Objects.requireNonNull(tableSpec, "tableSpec").getNumColumns());
        final ConsumptionPath[] consumptionPaths = consumptionPathsFor(tableSpec,
            Objects.requireNonNull(requiredColumnIndices, "requiredColumnIndices"), invalidColumns);
        if (invalidColumns.isEmpty()) {
            return consumptionPaths;
        }
        throw new IllegalStateException(createMissingInputMappingMessage(invalidColumns));
    }

    /**
     * Gets the data type mapping direction of this configuration.
     *
     * @return the data type mapping direction of this configuration.
     */
    public DataTypeMappingDirection getDirection() {
        return m_direction;
    }

    /**
     * Gets the name-based type mapping rules of this configuration.
     *
     * @return a list of {@link Rule} objects.
     */
    public List<Rule> getNameRules() {
        return m_unmodifiableNameRules;
    }

    /**
     * Gets the production paths for an external data table.
     *
     * @param tableSpec the specification of the external data table.
     * @return the production paths for each value in the rows of the table.
     * @throws IllegalStateException if no mapping is found for any of the columns.
     */
    public ProductionPath[] getProductionPathsFor(final ExternalDataTableSpec<X> tableSpec) {
        ensureExternalToKnime();
        final Collection<ExternalDataColumnSpec<X>> invalidColumns =
            new ArrayList<>(Objects.requireNonNull(tableSpec, "tableSpec").getColumns().size());
        final ProductionPath[] productionPaths = productionPathsFor(tableSpec, invalidColumns);
        if (invalidColumns.isEmpty()) {
            return productionPaths;
        }
        throw new IllegalStateException(createMissingOutputMappingMessage(invalidColumns));
    }

    /**
     * Gets the type-based type mapping rules of this configuration.
     *
     * @return a list of {@link Rule} objects.
     */
    public List<Rule> getTypeRules() {
        return m_unmodifiableTypeRules;
    }

    /**
     * Makes sure that the {@linkplain #getDirection() direction of this configuration} is
     * {@link DataTypeMappingDirection.EXTERNAL_TO_KNIME EXTERNAL_TO_KNIME}.
     *
     * @throws UnsupportedOperationException if the direction of this configuration is not the expected.
     */
    void ensureExternalToKnime() {
        if (getDirection() != DataTypeMappingDirection.EXTERNAL_TO_KNIME) {
            throw new UnsupportedOperationException(
                "This operation is only supported from external to KNIME data type mapping.");
        }
    }

    /**
     * Makes sure that the {@linkplain #getDirection() direction of this configuration} is
     * {@link DataTypeMappingDirection.KNIME_TO_EXTERNAL KNIME_TO_EXTERNAL}.
     *
     * @throws UnsupportedOperationException if the direction of this configuration is not the expected.
     */
    void ensureKnimeToExternal() {
        if (getDirection() != DataTypeMappingDirection.KNIME_TO_EXTERNAL) {
            throw new UnsupportedOperationException(
                "This operation is only supported from KNIME to external data type mapping.");
        }
    }

    private ConsumptionPath[] consumptionPathsFor(final DataTableSpec tableSpec, final BitSet requiredColumnIndices,
        final Collection<DataColumnSpec> invalidColumns) {
        ensureKnimeToExternal();
        final int columnCount = tableSpec.getNumColumns();
        final ConsumptionPath[] result = new ConsumptionPath[columnCount];
        for (int i = 0; i < columnCount; i++) {
            // Get no paths for columns that are not needed.
            if (requiredColumnIndices != null && !requiredColumnIndices.get(i)) {
                continue;
            }
            // Get the path for the column.
            final DataColumnSpec columnSpec = tableSpec.getColumnSpec(i);
            boolean ruleFound = false;
            // Name-based rules override type rules.
            for (final Rule rule : m_nameRules) {
                if (rule.isValid() && rule.isApplicableTo(columnSpec)) {
                    result[i] = rule.getConsumptionPath();
                    ruleFound = true;
                    break;
                }
            }
            if (!ruleFound) {
                // Type-based rules, only if no name-based one was found.
                for (final Rule rule : m_typeRules) {
                    if (rule.isValid() && rule.isApplicableTo(columnSpec)) {
                        result[i] = rule.getConsumptionPath();
                        ruleFound = true;
                        break;
                    }
                }
                if (!ruleFound) {
                    invalidColumns.add(columnSpec);
                }
            }
        }
        return result;
    }

    private String createMissingOutputMappingMessage(final Collection<ExternalDataColumnSpec<X>> columns) {
        final boolean plural = Objects.requireNonNull(columns, "columns").size() > 1;
        final StringBuilder buffer = new StringBuilder("Output data type mapping").append(plural ? "s are" : " is")
            .append(" missing for column");
        if (plural) {
            buffer.append('s');
        }
        buffer.append(':');
        boolean separate = false;
        for (ExternalDataColumnSpec<X> column : columns) {
            if (separate) {
                buffer.append(',');
            } else {
                separate = true;
            }
            buffer.append('\n').append(column);
        }
        return buffer.toString();
    }

    private ProductionPath[] productionPathsFor(final ExternalDataTableSpec<X> tableSpec,
        final Collection<ExternalDataColumnSpec<X>> invalidColumns) {
        ensureExternalToKnime();
        final List<ExternalDataColumnSpec<X>> columns = Objects.requireNonNull(tableSpec, "tableSpec").getColumns();
        final int columnCount = columns.size();
        final ProductionPath[] result = new ProductionPath[columnCount];
        for (int i = 0; i < columnCount; i++) {
            final ExternalDataColumnSpec<X> columnSpec = columns.get(i);
            boolean ruleFound = false;
            // Name-based rules override type rules.
            for (final Rule rule : m_nameRules) {
                if (rule.isValid() && rule.isApplicableTo(columnSpec)) {
                    result[i] = rule.getProductionPath();
                    ruleFound = true;
                    break;
                }
            }
            if (!ruleFound) {
                // Type-based rules, only if no name-based one was found.
                for (final Rule rule : m_typeRules) {
                    if (rule.isValid() && rule.isApplicableTo(columnSpec)) {
                        result[i] = rule.getProductionPath();
                        ruleFound = true;
                        break;
                    }
                }
                if (!ruleFound) {
                    invalidColumns.add(columnSpec);
                }
            }
        }
        return result;
    }

}
