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

package org.knime.datatype.mapping;

import static java.util.Collections.emptySet;
import static java.util.Collections.unmodifiableCollection;
import static java.util.Objects.requireNonNull;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.data.DataTypeRegistry;
import org.knime.core.data.convert.ConverterFactory;
import org.knime.core.data.convert.datacell.JavaToDataCellConverterFactory;
import org.knime.core.data.convert.map.CellValueConsumerFactory;
import org.knime.core.data.convert.map.CellValueProducerFactory;
import org.knime.core.data.convert.map.ConsumerRegistry;
import org.knime.core.data.convert.map.ConsumptionPath;
import org.knime.core.data.convert.map.Destination;
import org.knime.core.data.convert.map.ProducerRegistry;
import org.knime.core.data.convert.map.ProductionPath;
import org.knime.core.data.convert.map.Source;
import org.knime.core.node.InvalidSettingsException;

/**
 * A collection of data type mapping rules.
 *
 * @param <X> the type whose instances describe the external data types the configuration contains mappings to or from.
 * @author Noemi Balassa
 */
public class DataTypeMappingConfiguration<X> {
    /**
     * A data type mapping rule.
     *
     * @author Noemi Balassa
     */
    public class Rule {
        private final String m_columnName;

        private final CellValueConsumerFactory<?, ?, X, ?> m_consumerFactory;

        private final ConsumptionPath m_consumptionPath;

        private final JavaToDataCellConverterFactory<?> m_converterFactory;

        private final Collection<String> m_errorMessages;

        private final X m_externalType;

        private final Class<?> m_intermediateType;

        private final DataType m_knimeType;

        private final ProductionPath m_productionPath;

        private final Pattern m_pattern;

        private final boolean m_valid;

        /**
         * Constructs a {@link Rule}.
         *
         * @param knimeType the object that represents the KNIME type to map from.
         * @param consumptionPath the consumption path to be taken to write data from the KNIME data cell to an external
         *            destination.
         */
        public Rule(final DataType knimeType, final ConsumptionPath consumptionPath) {
            ensureKnimeToExternal();
            m_knimeType = requireNonNull(knimeType, "knimeType");
            m_consumptionPath = requireNonNull(consumptionPath, "consumptionPath");
            @SuppressWarnings("unchecked") // This must be true.
            final CellValueConsumerFactory<?, ?, X, ?> consumerFactory =
                (CellValueConsumerFactory<?, ?, X, ?>)consumptionPath.m_consumerFactory;
            m_consumerFactory = consumerFactory;
            m_externalType = consumerFactory.getDestinationType();
            m_intermediateType = consumerFactory.getSourceType();
            m_columnName = null;
            m_pattern = null;
            m_converterFactory = null;
            m_productionPath = null;
            m_valid = true;
            m_errorMessages = emptySet();
        }

        /**
         * Constructs a {@link Rule}.
         *
         * @param columnName the name of the column(s) the rule applies to.
         * @param regex indicates whether {@code columnName} is a regular expression or not.
         * @param knimeType the object that represents the KNIME type to map from.
         * @param consumptionPath the consumption path to be taken to write data from the KNIME data cell to an external
         *            destination.
         */
        public Rule(final String columnName, final boolean regex, final DataType knimeType,
            final ConsumptionPath consumptionPath) {
            ensureKnimeToExternal();
            m_columnName = requireNonNull(columnName, "columnName");
            m_pattern = regex ? Pattern.compile(columnName) : null;
            m_knimeType = requireNonNull(knimeType, "knimeType");
            m_consumptionPath = requireNonNull(consumptionPath, "consumptionPath");
            @SuppressWarnings("unchecked") // This must be true.
            final CellValueConsumerFactory<?, ?, X, ?> consumerFactory =
                (CellValueConsumerFactory<?, ?, X, ?>)consumptionPath.m_consumerFactory;
            m_consumerFactory = consumerFactory;
            m_externalType = consumerFactory.getDestinationType();
            m_intermediateType = consumerFactory.getSourceType();
            m_converterFactory = null;
            m_productionPath = null;
            m_valid = true;
            m_errorMessages = emptySet();
        }

        /**
         * Constructs a {@link Rule}.
         *
         * @param productionPath the production path to be taken to write the external data into a KNIME data cell.
         */
        public Rule(final ProductionPath productionPath) {
            ensureExternalToKnime();
            m_productionPath = requireNonNull(productionPath, "productionPath");
            @SuppressWarnings("unchecked") // This must be true.
            final CellValueProducerFactory<?, X, ?, ?> producerFactory =
                (CellValueProducerFactory<?, X, ?, ?>)productionPath.m_producerFactory;
            m_externalType = producerFactory.getSourceType();
            m_intermediateType = producerFactory.getDestinationType();
            final JavaToDataCellConverterFactory<?> converterFactory = productionPath.m_converterFactory;
            m_knimeType = converterFactory.getDestinationType();
            m_converterFactory = converterFactory;
            m_consumerFactory = null;
            m_consumptionPath = null;
            m_columnName = null;
            m_pattern = null;
            m_valid = true;
            m_errorMessages = emptySet();
        }

        /**
         * Constructs a {@link Rule}.
         *
         * @param columnName the name of the column(s) the rule applies to.
         * @param regex indicates whether {@code columnName} is a regular expression or not.
         * @param productionPath the production path to be taken to write the external data into a KNIME data cell.
         */
        public Rule(final String columnName, final boolean regex, final ProductionPath productionPath) {
            ensureExternalToKnime();
            m_columnName = requireNonNull(columnName, "columnName");
            m_pattern = regex ? Pattern.compile(columnName) : null;
            m_productionPath = requireNonNull(productionPath, "productionPath");
            @SuppressWarnings("unchecked") // This must be true.
            final CellValueProducerFactory<?, X, ?, ?> producerFactory =
                (CellValueProducerFactory<?, X, ?, ?>)productionPath.m_producerFactory;
            m_externalType = producerFactory.getSourceType();
            m_intermediateType = producerFactory.getDestinationType();
            final JavaToDataCellConverterFactory<?> converterFactory = productionPath.m_converterFactory;
            m_knimeType = converterFactory.getDestinationType();
            m_converterFactory = converterFactory;
            m_consumerFactory = null;
            m_consumptionPath = null;
            m_valid = true;
            m_errorMessages = emptySet();
        }

        /**
         * Constructs a copy of a {@link Rule}.
         *
         * @param rule the rule to copy.
         */
        public Rule(final Rule rule) {
            m_columnName = requireNonNull(rule, "rule").m_columnName;
            m_consumerFactory = rule.m_consumerFactory;
            m_consumptionPath = rule.m_consumptionPath;
            m_converterFactory = rule.m_converterFactory;
            m_errorMessages = rule.m_errorMessages;
            m_externalType = rule.m_externalType;
            m_intermediateType = rule.m_intermediateType;
            m_knimeType = rule.m_knimeType;
            m_productionPath = rule.m_productionPath;
            m_pattern = rule.m_pattern;
            m_valid = rule.m_valid;
        }

        /**
         * Constructs an invalid {@link Rule}.
         *
         * @param columnName the name of the column(s) the rule applies to.
         * @param regex indicates whether {@code columnName} is a regular expression or not.
         * @param knimeType the object that represents the KNIME type to map from.
         * @param intermediateType the object that represents the intermediate Java type.
         * @param externalType the object that represents the external type to map to.
         * @param errorMessages the messages describing the errors that make the rule invalid.
         */
        public Rule(final String columnName, final boolean regex, final DataType knimeType,
            final Class<?> intermediateType, final X externalType, final Collection<String> errorMessages) {
            ensureKnimeToExternal();
            m_knimeType = knimeType;
            m_intermediateType = intermediateType;
            m_externalType = externalType;
            m_columnName = columnName;
            m_pattern = regex ? columnName == null ? PATTERN_NONE : Pattern.compile(columnName) : null;
            m_consumerFactory = null;
            m_consumptionPath = null;
            m_converterFactory = null;
            m_productionPath = null;
            m_valid = false;
            m_errorMessages = unmodifiableCollection(new ArrayList<>(requireNonEmpty(errorMessages, "errorMessages")));
        }

        /**
         * Constructs an invalid {@link Rule}.
         *
         * @param columnName the name of the column(s) the rule applies to.
         * @param regex indicates whether {@code columnName} is a regular expression or not.
         * @param externalType the object that represents the external type to map from.
         * @param intermediateType the object that represents the intermediate Java type.
         * @param knimeType the object that represents the KNIME type to map to.
         * @param errorMessages the messages describing the errors that make the rule invalid.
         */
        public Rule(final String columnName, final boolean regex, final X externalType, final Class<?> intermediateType,
            final DataType knimeType, final Collection<String> errorMessages) {
            ensureExternalToKnime();
            m_externalType = externalType;
            m_intermediateType = intermediateType;
            m_knimeType = knimeType;
            m_columnName = columnName;
            m_pattern = regex ? columnName == null ? PATTERN_NONE : Pattern.compile(columnName) : null;
            m_consumerFactory = null;
            m_consumptionPath = null;
            m_converterFactory = null;
            m_productionPath = null;
            m_valid = false;
            m_errorMessages = unmodifiableCollection(new ArrayList<>(requireNonEmpty(errorMessages, "errorMessages")));
        }

        /**
         * Constructs an invalid {@link Rule}.
         *
         * @param externalType the object that represents the external type to map from.
         * @param intermediateType the object that represents the intermediate Java type.
         * @param knimeType the object that represents the KNIME type to map to.
         * @param errorMessages the messages describing the errors that make the rule invalid.
         */
        public Rule(final X externalType, final Class<?> intermediateType, final DataType knimeType,
            final Collection<String> errorMessages) {
            ensureExternalToKnime();
            m_externalType = externalType;
            m_intermediateType = intermediateType;
            m_knimeType = knimeType;
            m_columnName = null;
            m_consumerFactory = null;
            m_consumptionPath = null;
            m_converterFactory = null;
            m_pattern = null;
            m_productionPath = null;
            m_valid = false;
            m_errorMessages = unmodifiableCollection(new ArrayList<>(requireNonEmpty(errorMessages, "errorMessages")));
        }

        /**
         * Constructs an invalid {@link Rule}.
         *
         * @param knimeType the object that represents the KNIME type to map from.
         * @param intermediateType the object that represents the intermediate Java type.
         * @param externalType the object that represents the external type to map to.
         * @param errorMessages the messages describing the errors that make the rule invalid.
         */
        public Rule(final DataType knimeType, final Class<?> intermediateType, final X externalType,
            final Collection<String> errorMessages) {
            ensureKnimeToExternal();
            m_knimeType = knimeType;
            m_intermediateType = intermediateType;
            m_externalType = externalType;
            m_columnName = null;
            m_consumerFactory = null;
            m_consumptionPath = null;
            m_converterFactory = null;
            m_pattern = null;
            m_productionPath = null;
            m_valid = false;
            m_errorMessages = unmodifiableCollection(new ArrayList<>(requireNonEmpty(errorMessages, "errorMessages")));
        }

        @Override
        public boolean equals(final Object obj) {
            if (obj instanceof DataTypeMappingConfiguration.Rule) {
                @SuppressWarnings("unchecked")
                final Rule rule = (Rule)obj;
                if (rule.getColumnName() == null && getColumnName() == null
                    || rule.getColumnName().equals(getColumnName()) && rule.isRegex() == isRegex()) {
                    if (m_direction == DataTypeMappingDirection.EXTERNAL_TO_KNIME) {
                        return rule.getExternalType().equals(getExternalType());
                    } else if (m_direction == DataTypeMappingDirection.KNIME_TO_EXTERNAL) {
                        return rule.getKnimeType().equals(getKnimeType());
                    }
                }
            }
            return false;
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
         * Gets the consumer factory, i.e. the end of a consumption path from a KNIME data cell to an external
         * destination.
         *
         * @return a {@link CellValueConsumerFactory}, i.e. {@link ConverterFactory ConverterFactory&lt;Class&lt;?&gt;,
         *         X&gt;} object.
         */
        public CellValueConsumerFactory<?, ?, X, ?> getConsumerFactory() {
            ensureKnimeToExternal();
            return m_consumerFactory;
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
         * Gets the converter factory, i.e. the end of a production path from an external source to a KNIME data cell.
         *
         * @return a {@link JavaToDataCellConverterFactory}, i.e. {@link ConverterFactory
         *         ConverterFactory&lt;Class&lt;?&gt;, DataType&gt;} object.
         */
        public JavaToDataCellConverterFactory<?> getConverterFactory() {
            ensureExternalToKnime();
            return m_converterFactory;
        }

        /**
         * Gets the messages describing the errors that make this rule invalid. If this rules {@linkplain #isValid() is
         * valid} then the returned collection will be empty.
         *
         * @return a non-{@code null} and unmodifiable collection of strings.
         */
        public Collection<String> getErrorMessages() {
            return m_errorMessages;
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

        @Override
        public int hashCode() {
            final Object type =
                m_direction == DataTypeMappingDirection.EXTERNAL_TO_KNIME ? m_externalType : m_knimeType;
            return m_columnName == null ? Objects.hash(type) : Objects.hash(m_columnName, m_pattern != null, type);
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
         * Gets whether this rule is valid or not.
         *
         * @return {@code true} iff this rule is valid.
         */
        public boolean isValid() {
            return m_valid;
        }

        /**
         * Gets whether this rule is applicable to a KNIME column specification or not.
         *
         * @param knimeColumnSpec the KNIME column specification to test.
         * @return {@code true} iff this rule is applicable to the column specification.
         */
        boolean isApplicableTo(final DataColumnSpec knimeColumnSpec) {
            return isApplicableTo(requireNonNull(knimeColumnSpec, "knimeColumnSpec").getName(),
                knimeColumnSpec.getType(), null);
        }

        /**
         * Gets whether this rule is applicable to a external column specification or not.
         *
         * @param externalColumnSpec the external column specification to test.
         * @return {@code true} iff this rule is applicable to the column specification.
         */
        boolean isApplicableTo(final ExternalDataColumnSpec<X> externalColumnSpec) {
            return isApplicableTo(requireNonNull(externalColumnSpec, "externalColumnSpec").getName(),
                externalColumnSpec.getType(), null);
        }

        private boolean isApplicableTo(final String columnName, final X externalType, final DataType knimeType) {
            ensureExternalToKnime();
            return (m_columnName == null || isApplicableToColumnName(columnName)) && externalType.equals(m_externalType)
                && (knimeType == null || isApplicableColumnType(knimeType, m_knimeType));
        }

        private boolean isApplicableTo(final String columnName, final DataType knimeType, final X externalType) {
            ensureKnimeToExternal();
            return (m_columnName == null || isApplicableToColumnName(columnName))
                && isApplicableColumnType(knimeType, m_knimeType)
                && (externalType == null || externalType.equals(m_externalType));
        }

        /**
         * Tests if a registered type mapping {@link DataType} is the same as a column's {@link DataType}, or a
         * 'registered' sub type. The latter is defined through
         * {@link DataTypeRegistry#getImplementationSubDataTypes(DataType)}. Only then type mapping can be applied.
         *
         * @param runtimeColumnType A column's type
         * @param typeMappingType A type for which the type mapping was registered (Rule only apply to elements returned
         *            by {@link DataTypeRegistry#availableDataTypes()}
         * @return That property
         */
        // Added as part of AP-12956
        private boolean isApplicableColumnType(final DataType runtimeColumnType, final DataType typeMappingType) {
            if (Objects.equals(runtimeColumnType, typeMappingType)) {
                return true;
            }
            final var runtimeColumnTypeCellClass = runtimeColumnType.getCellClass();
            if (runtimeColumnTypeCellClass == null) { // "non-native" type (often put together via table concatenation)
                return false;
            }
            final var runtimeColumnTypeCellClassname = runtimeColumnTypeCellClass.getName();
            final var typeRegistry = DataTypeRegistry.getInstance();
            return typeRegistry.getImplementationSubDataTypes(typeMappingType) //
                    .anyMatch(runtimeColumnTypeCellClassname::equals);
        }

        private boolean isApplicableToColumnName(final String columnName) {
            return columnName != null
                && (m_pattern == null ? m_columnName.equals(columnName) : m_pattern.matcher(columnName).matches());
        }
    }

    private static final Pattern PATTERN_NONE = Pattern.compile("^$");

    /**
     * Makes sure that the actual direction is the expected.
     *
     * @param actualDirection the actual data type mapping direction.
     * @param expectedDirection the expected data type mapping direction.
     * @throws UnsupportedOperationException if the direction is not the expected.
     */
    public static void ensureMappingDirection(final DataTypeMappingDirection actualDirection,
        final DataTypeMappingDirection expectedDirection) {
        if (requireNonNull(actualDirection, "actualDirection") != requireNonNull(expectedDirection,
            "expectedDirection")) {
            throw new UnsupportedOperationException(expectedDirection == DataTypeMappingDirection.EXTERNAL_TO_KNIME
                ? "This operation is only supported from external to KNIME data type mapping."
                : "This operation is only supported from KNIME to external data type mapping.");
        }
    }

    private static <X> void mergeRules(final List<DataTypeMappingConfiguration<X>.Rule> rules,
        final List<DataTypeMappingConfiguration<X>.Rule> rulesToMerge, final DataTypeMappingConfiguration<X> result,
        final List<DataTypeMappingConfiguration<X>.Rule> resultRules) {
        final Map<DataTypeMappingConfiguration<X>.Rule, DataTypeMappingConfiguration<X>.Rule> rulesToReplaceOrAdd;
        if (!rulesToMerge.isEmpty()) {
            rulesToReplaceOrAdd = new LinkedHashMap<>(rulesToMerge.size());
            rulesToMerge.forEach(rule -> rulesToReplaceOrAdd.put(rule, rule));
        } else {
            rulesToReplaceOrAdd = Collections.emptyMap();
        }
        for (final DataTypeMappingConfiguration<X>.Rule rule : rules) {
            final DataTypeMappingConfiguration<X>.Rule ruleToMerge = rulesToReplaceOrAdd.remove(rule);
            resultRules.add(result.new Rule(ruleToMerge == null ? rule : ruleToMerge));
        }
        rulesToReplaceOrAdd.keySet().forEach(resultRules::add);
    }

    private static <T> Collection<T> requireNonEmpty(final Collection<T> collection, final String name) {
        if (requireNonNull(collection, requireNonNull(name, "name")).isEmpty()) {
            throw new IllegalArgumentException(name.concat(" must not be empty."));
        }
        return collection;
    }

    private final DataTypeMappingDirection m_direction;

    private final DataTypeMappingService<X, ?, ?> m_mappingService;

    private final List<Rule> m_nameRules = new ArrayList<>();

    private final List<Rule> m_typeRules = new ArrayList<>();

    private final List<Rule> m_unmodifiableNameRules = Collections.unmodifiableList(m_nameRules);

    private final List<Rule> m_unmodifiableTypeRules = Collections.unmodifiableList(m_typeRules);

    /**
     * Constructs a {@link DataTypeMappingConfiguration}.
     *
     * @param mappingService the data type mapping service that creates the configuration.
     * @param direction the direction of the data type mapping.
     */
    DataTypeMappingConfiguration(final DataTypeMappingService<X, ?, ?> mappingService,
        final DataTypeMappingDirection direction) {
        m_mappingService = requireNonNull(mappingService, "mappingService");
        m_direction = requireNonNull(direction, "direction");
    }

    /**
     * Adds a new invalid rule to this configuration from a KNIME type to an external type.
     *
     * @param columnName the name of the column(s) the rule applies to.
     * @param regex indicates whether {@code columnName} is a regular expression or not.
     * @param knimeType the object that represents the KNIME type to map from.
     * @param intermediateType the object that represents the intermediate Java type.
     * @param externalType the object that represents the external type to map to.
     * @param errorMessages the messages describing the errors that make the rule invalid.
     * @return this configuration.
     */
    public DataTypeMappingConfiguration<X> addInvalidRule(final String columnName, final boolean regex,
        final DataType knimeType, final Class<?> intermediateType, final X externalType,
        final Collection<String> errorMessages) {
        ensureKnimeToExternal();
        m_nameRules.add(new Rule(columnName, regex, knimeType, intermediateType, externalType, errorMessages));
        return this;
    }

    /**
     * Adds a new invalid rule to this configuration from an external type to a KNIME type.
     *
     * @param columnName the name of the column(s) the rule applies to.
     * @param regex indicates whether {@code columnName} is a regular expression or not.
     * @param externalType the object that represents the external type to map from.
     * @param intermediateType the object that represents the intermediate Java type.
     * @param knimeType the object that represents the KNIME type to map to.
     * @param errorMessages the messages describing the errors that make the rule invalid.
     * @return this configuration.
     */
    public DataTypeMappingConfiguration<X> addInvalidRule(final String columnName, final boolean regex,
        final X externalType, final Class<?> intermediateType, final DataType knimeType,
        final Collection<String> errorMessages) {
        ensureExternalToKnime();
        m_nameRules.add(new Rule(columnName, regex, externalType, intermediateType, knimeType, errorMessages));
        return this;
    }

    /**
     * Adds a new invalid rule to this configuration from an external type to a KNIME type.
     *
     * @param externalType the object that represents the external type to map from.
     * @param intermediateType the object that represents the intermediate Java type.
     * @param knimeType the object that represents the KNIME type to map to.
     * @param errorMessages the messages describing the errors that make the rule invalid.
     * @return this configuration.
     */
    public DataTypeMappingConfiguration<X> addInvalidRule(final X externalType, final Class<?> intermediateType,
        final DataType knimeType, final Collection<String> errorMessages) {
        ensureExternalToKnime();
        m_typeRules.add(new Rule(externalType, intermediateType, knimeType, errorMessages));
        return this;
    }

    /**
     * Adds a new invalid rule to this configuration from an external type to a KNIME type.
     *
     * @param knimeType the object that represents the KNIME type to map from.
     * @param intermediateType the object that represents the intermediate Java type.
     * @param externalType the object that represents the external type to map to.
     * @param errorMessages the messages describing the errors that make the rule invalid.
     * @return this configuration.
     */
    public DataTypeMappingConfiguration<X> addInvalidRule(final DataType knimeType, final Class<?> intermediateType,
        final X externalType, final Collection<String> errorMessages) {
        ensureKnimeToExternal();
        m_typeRules.add(new Rule(knimeType, intermediateType, externalType, errorMessages));
        return this;
    }

    /**
     * Adds a new rule to this configuration from a KNIME type to an external type.
     *
     * @param knimeType the object that represents the KNIME type to map from.
     * @param consumptionPath the consumption path to be taken to write data from the KNIME data cell to an external
     *            destination.
     * @return this configuration.
     */
    public DataTypeMappingConfiguration<X> addRule(final DataType knimeType, final ConsumptionPath consumptionPath) {
        ensureKnimeToExternal();
        m_typeRules.add(new Rule(knimeType, consumptionPath));
        return this;
    }

    /**
     * Adds a new rule to this configuration from an external type to a KNIME type.
     *
     * @param productionPath the production path to be taken to write the external data into a KNIME data cell.
     * @return this configuration.
     */
    public DataTypeMappingConfiguration<X> addRule(final ProductionPath productionPath) {
        ensureExternalToKnime();
        m_typeRules.add(new Rule(productionPath));
        return this;
    }

    /**
     * Adds a new rule to this configuration from a KNIME table column name to an external type.
     *
     * @param columnName the name of the column(s) the rule applies to.
     * @param regex indicates whether {@code columnName} is a regular expression or not.
     * @param knimeType the object that represents the KNIME type to map from.
     * @param consumptionPath the consumption path to be taken to write data from the KNIME data cell to an external
     *            destination.
     * @return this configuration.
     */
    public DataTypeMappingConfiguration<X> addRule(final String columnName, final boolean regex,
        final DataType knimeType, final ConsumptionPath consumptionPath) {
        ensureKnimeToExternal();
        m_nameRules.add(new Rule(columnName, regex, knimeType, consumptionPath));
        return this;
    }

    /**
     * Adds a new rule to this configuration from an external table column name to an external type.
     *
     * @param columnName the name of the column(s) the rule applies to.
     * @param regex indicates whether {@code columnName} is a regular expression or not.
     * @param productionPath the production path to be taken to write the external data into a KNIME data cell.
     * @return this configuration.
     */
    public DataTypeMappingConfiguration<X> addRule(final String columnName, final boolean regex,
        final ProductionPath productionPath) {
        ensureExternalToKnime();
        m_nameRules.add(new Rule(columnName, regex, productionPath));
        return this;
    }

    /**
     * Gets the consumption paths for a KNIME data table's required columns.
     *
     * @param tableSpec the specification of the KNIME data table.
     * @return the consumption paths for each required column of the table, with {@code null} in the array for those
     *         columns that are not required.
     * @throws InvalidSettingsException if no mapping is found for any of the columns.
     */
    public ConsumptionPath[] getConsumptionPathsFor(final DataTableSpec tableSpec) throws InvalidSettingsException {
        ensureKnimeToExternal();
        final Map<DataColumnSpec, Rule> invalidColumns =
            new LinkedHashMap<>(requireNonNull(tableSpec, "tableSpec").getNumColumns());
        final ConsumptionPath[] consumptionPaths = consumptionPathsFor(tableSpec, null, invalidColumns);
        if (invalidColumns.isEmpty()) {
            return consumptionPaths;
        }
        throw new InvalidSettingsException(createMissingKnimeToExternalMappingMessage(invalidColumns));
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
    public ConsumptionPath[] getConsumptionPathsFor(final DataTableSpec tableSpec, final BitSet requiredColumnIndices)
        throws InvalidSettingsException {
        ensureKnimeToExternal();
        final Map<DataColumnSpec, Rule> invalidColumns =
            new LinkedHashMap<>(requireNonNull(tableSpec, "tableSpec").getNumColumns());
        final ConsumptionPath[] consumptionPaths = consumptionPathsFor(tableSpec,
            requireNonNull(requiredColumnIndices, "requiredColumnIndices"), invalidColumns);
        if (invalidColumns.isEmpty()) {
            return consumptionPaths;
        }
        throw new InvalidSettingsException(createMissingKnimeToExternalMappingMessage(invalidColumns));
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
     * Gets the data type mapping service that is being used by this configuration.
     *
     * @param <S> the type that represents the external source.
     * @param <D> the type that represents the external destination.
     * @return a {@link DataTypeMappingService} object.
     */
    @SuppressWarnings("unchecked") // The source and destination types are unspecified.
    // The type parameters can be used when getting a service to denote the same (not known) type.
    public <S extends Source<X>, D extends Destination<X>> DataTypeMappingService<X, S, D> getMappingService() {
        return (DataTypeMappingService<X, S, D>)m_mappingService;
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
     * @throws InvalidSettingsException if no mapping is found for any of the columns.
     */
    public ProductionPath[] getProductionPathsFor(final ExternalDataTableSpec<X> tableSpec)
        throws InvalidSettingsException {
        ensureExternalToKnime();
        final Map<ExternalDataColumnSpec<X>, Rule> invalidColumns =
            new LinkedHashMap<>(requireNonNull(tableSpec, "tableSpec").getColumns().size());
        final ProductionPath[] productionPaths = productionPathsFor(tableSpec, invalidColumns);
        if (invalidColumns.isEmpty()) {
            return productionPaths;
        }
        throw new InvalidSettingsException(createMissingExternalToKnimeMappingMessage(invalidColumns));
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
     * Gets whether all the rules of this configuration are valid.
     *
     * @return {@code true} iff every rule is valid.
     */
    public boolean isValid() {
        for (final Rule rule : m_nameRules) {
            if (!rule.isValid()) {
                return false;
            }
        }
        for (final Rule rule : m_typeRules) {
            if (!rule.isValid()) {
                return false;
            }
        }
        return true;
    }

    /**
     * Creates a data type mapping configuration that contains this configuration's rules merged with the argument's.
     *
     * @param configuration the data type mapping configuration whose rules to merge with this configuration's.
     * @return a {@link DataTypeMappingConfiguration} object.
     */
    public DataTypeMappingConfiguration<X> with(final DataTypeMappingConfiguration<X> configuration) {
        final DataTypeMappingDirection direction = getDirection();
        if (direction != requireNonNull(configuration, "configuration").getDirection()) {
            throw new IllegalArgumentException(
                "configuration has different direction: " + configuration.getDirection());
        }
        if (getMappingService() != configuration.getMappingService()) {
            throw new IllegalArgumentException("configuration has a different data type mapping service.");
        }
        final DataTypeMappingConfiguration<X> result = getMappingService().createMappingConfiguration(direction);
        // Name rules
        mergeRules(getNameRules(), configuration.getNameRules(), result, result.m_nameRules);
        // Type rules
        mergeRules(getTypeRules(), configuration.getTypeRules(), result, result.m_typeRules);
        return result;
    }

    /**
     * Makes sure that the {@linkplain #getDirection() direction of this configuration} is
     * {@link DataTypeMappingDirection.EXTERNAL_TO_KNIME EXTERNAL_TO_KNIME}.
     *
     * @throws UnsupportedOperationException if the direction of this configuration is not the expected.
     */
    void ensureExternalToKnime() {
        ensureMappingDirection(getDirection(), DataTypeMappingDirection.EXTERNAL_TO_KNIME);
    }

    /**
     * Makes sure that the {@linkplain #getDirection() direction of this configuration} is
     * {@link DataTypeMappingDirection.KNIME_TO_EXTERNAL KNIME_TO_EXTERNAL}.
     *
     * @throws UnsupportedOperationException if the direction of this configuration is not the expected.
     */
    void ensureKnimeToExternal() {
        ensureMappingDirection(getDirection(), DataTypeMappingDirection.KNIME_TO_EXTERNAL);
    }

    private ConsumptionPath[] consumptionPathsFor(final DataTableSpec tableSpec, final BitSet requiredColumnIndices,
        final Map<DataColumnSpec, Rule> invalidColumns) {
        ensureKnimeToExternal();
        final int columnCount = requireNonNull(tableSpec, "tableSpec").getNumColumns();
        final ConsumerRegistry<X, ?> consumerRegistry = m_mappingService.getConsumerRegistry();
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
                    final CellValueConsumerFactory<?, ?, X, ?> factory = rule.getConsumerFactory();
                    assert factory != null : "no converter factory for consumption rule";
                    for (final ConsumptionPath consumptionPath : consumerRegistry
                        .getAvailableConsumptionPaths(columnSpec.getType())) {
                        if (factory.equals(consumptionPath.m_consumerFactory)) {
                            result[i] = consumptionPath;
                            ruleFound = true;
                            break;
                        }
                    }
                    // A name-based rule has been found but not a whole path.
                    if (!ruleFound) {
                        invalidColumns.put(columnSpec, rule);
                        ruleFound = true;
                    }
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
                    invalidColumns.put(columnSpec, null);
                }
            }
        }
        return result;
    }

    private String createMissingKnimeToExternalMappingMessage(
        final Map<DataColumnSpec, DataTypeMappingConfiguration<X>.Rule> columns) {
        final boolean plural = requireNonNull(columns, "columns").size() > 1;
        final StringBuilder buffer =
            new StringBuilder("Output type mapping").append(plural ? "s are" : " is").append(" missing for column");
        if (plural) {
            buffer.append('s');
        }
        buffer.append(':');
        boolean separate = false;
        for (final Map.Entry<DataColumnSpec, DataTypeMappingConfiguration<X>.Rule> entry : columns.entrySet()) {
            if (separate) {
                buffer.append(',');
            } else {
                separate = true;
            }
            final DataColumnSpec column = entry.getKey();
            buffer.append('\n').append(column);
            final DataTypeMappingConfiguration<?>.Rule rule = entry.getValue();
            if (rule != null) {
                buffer.append(" \u21cf ").append(rule.getIntermediateType().getTypeName()).append(" \u2192 ")
                    .append(rule.getKnimeType());
            }
        }
        return buffer.toString();
    }

    private String createMissingExternalToKnimeMappingMessage(final Map<ExternalDataColumnSpec<X>, Rule> columns) {
        final boolean plural = requireNonNull(columns, "columns").size() > 1;
        final StringBuilder buffer =
            new StringBuilder("Input type mapping").append(plural ? "s are" : " is").append(" missing for column");
        if (plural) {
            buffer.append('s');
        }
        buffer.append(':');
        boolean separate = false;
        for (final Map.Entry<ExternalDataColumnSpec<X>, Rule> entry : columns.entrySet()) {
            if (separate) {
                buffer.append(',');
            } else {
                separate = true;
            }
            final ExternalDataColumnSpec<X> column = entry.getKey();
            buffer.append('\n').append(column);
            final Rule rule = entry.getValue();
            if (rule != null) {
                buffer.append(" \u21cf ").append(rule.getIntermediateType().getTypeName()).append(" \u2192 ")
                    .append(rule.getKnimeType());
            }
        }
        return buffer.toString();
    }

    private ProductionPath[] productionPathsFor(final ExternalDataTableSpec<X> tableSpec,
        final Map<ExternalDataColumnSpec<X>, Rule> invalidColumns) {
        ensureExternalToKnime();
        final List<ExternalDataColumnSpec<X>> columns = requireNonNull(tableSpec, "tableSpec").getColumns();
        final ProducerRegistry<X, ?> producerRegistry = m_mappingService.getProducerRegistry();
        final int columnCount = columns.size();
        final ProductionPath[] result = new ProductionPath[columnCount];
        for (int i = 0; i < columnCount; i++) {
            final ExternalDataColumnSpec<X> columnSpec = columns.get(i);
            boolean ruleFound = false;
            // Name-based rules override type rules.
            for (final Rule rule : m_nameRules) {
                if (rule.isValid() && rule.isApplicableTo(columnSpec)) {
                    final JavaToDataCellConverterFactory<?> factory = rule.getConverterFactory();
                    assert factory != null : "no converter factory for production rule";
                    for (final ProductionPath productionPath : producerRegistry
                        .getAvailableProductionPaths(columnSpec.getType())) {
                        if (factory.equals(productionPath.m_converterFactory)) {
                            result[i] = productionPath;
                            ruleFound = true;
                            break;
                        }
                    }
                    // A name-based rule has been found but not a whole path.
                    if (!ruleFound) {
                        invalidColumns.put(columnSpec, rule);
                        ruleFound = true;
                    }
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
                    invalidColumns.put(columnSpec, null);
                }
            }
        }
        return result;
    }

}
