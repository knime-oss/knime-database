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
 *   3 Mar 2026 (Manuel Hotz, KNIME GmbH, Konstanz, Germany): created
 */
package org.knime.database.node.manipulation.filter;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.knime.base.data.filter.row.dialog.model.Operator;
import org.knime.core.data.DataType;
import org.knime.core.data.def.BooleanCell;
import org.knime.core.data.def.DoubleCell;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.LongCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.data.time.localdate.LocalDateCellFactory;
import org.knime.core.data.time.localdatetime.LocalDateTimeCellFactory;
import org.knime.core.data.time.localtime.LocalTimeCellFactory;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.DBType;
import org.knime.database.agent.rowfilter.DBOperators;
import org.knime.database.node.manipulation.filter.operators.FilterOperators;
import org.knime.database.node.manipulation.filter.parameters.BetweenParameters;
import org.knime.database.node.manipulation.filter.parameters.BooleanValueParameters;
import org.knime.database.node.manipulation.filter.parameters.DBFilterValueParameters;
import org.knime.database.node.manipulation.filter.parameters.DoubleValueParameters;
import org.knime.database.node.manipulation.filter.parameters.LikeParameters;
import org.knime.database.node.manipulation.filter.parameters.LongValueParameters;
import org.knime.database.node.manipulation.filter.parameters.RLikeParameters;
import org.knime.database.node.manipulation.filter.parameters.StringValueParameters;
import org.knime.database.node.manipulation.filter.parameters.datetime.LocalDateBetweenParameters;
import org.knime.database.node.manipulation.filter.parameters.datetime.LocalDateTimeBetweenParameters;
import org.knime.database.node.manipulation.filter.parameters.datetime.LocalDateTimeValueParameters;
import org.knime.database.node.manipulation.filter.parameters.datetime.LocalDateValueParameters;
import org.knime.database.node.manipulation.filter.parameters.datetime.LocalTimeBetweenParameters;
import org.knime.database.node.manipulation.filter.parameters.datetime.LocalTimeValueParameters;
import org.knime.database.port.AbstractDBPortObject;
import org.knime.database.session.DBSessionSummary;
import org.knime.database.util.ExtensionPoints;

/**
 * Registry that defines which filter operators are supported by the DB nodes that have filter criteria, e.g.
 * DB Row Filter and DB Row Deleter.
 * It provides per-{@link DBType} instances that can carry dialect-specific parameter class overrides,
 * with the default instance (obtained via {@link #getDefaultInstance()}) providing the built-in operator table as a
 * fallback.
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 *
 * @since 5.12
 */
public final class DBFilterOperatorRegistry {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBFilterOperatorRegistry.class);

    /**
     * Resolution of how a filter operator can be configured for a concrete column type.
     */
    public sealed interface ParameterResolution permits Parameterized, Parameterless, Unsupported {
    }

    /**
     * The operator is supported and requires parameters of the given class.
     *
     * @param nodeParameterClass the parameter class to use for this operator/type combination
     */
    public record Parameterized(Class<? extends DBFilterValueParameters> nodeParameterClass)
        implements ParameterResolution {
    }

    /** The operator is supported and does not require parameters. */
    public record Parameterless() implements ParameterResolution {
    }

    private static final Parameterless PARAMETERLESS = new Parameterless();

    /** The operator is known but not supported for the requested column type. */
    public record Unsupported() implements ParameterResolution {
    }

    private static final Unsupported UNSUPPORTED = new Unsupported();

    /**
     * A {@code DBFilterOperator} maps an operator param ID to a database operator ({@link Operator}) and determines
     * whether the operator is parameterless, parameterized, or unsupported for the given column type.
     *
     * @param paramId unique operator ID as used in the parameters
     * @param dbOperator the database operator this filter operator maps to
     * @param parameterResolution parameter handling for the given operator/type combination
     *
     */
    public record DBFilterOperator(String paramId, Operator dbOperator, ParameterResolution parameterResolution) {
    }

    /**
     * Each entry maps a dialog ID and DB operator to a data-type-aware parameter resolution function.
     *
     * @param paramId unique operator ID as used in the parameters
     * @param dbOperator the corresponding DB operator
     * @param factory produces the parameter resolution for a given column {@link DataType}
     */
    private record OperatorEntry(String paramId, Operator dbOperator, Function<DataType, ParameterResolution> factory) {
    }

    /** Key for per-dialect parameter class overrides: (paramId, columnType). */
    private record OperatorParamKey(String paramId, DataType columnType) {
    }

    // ==== Built-in operator table ====

    private static final Map<DataType, Class<? extends DBFilterValueParameters>> SINGLE_VALUE_PARAMS = Map.of( //
        BooleanCell.TYPE, BooleanValueParameters.class, //
        IntCell.TYPE, LongValueParameters.IntValueParameters.class, //
        LongCell.TYPE, LongValueParameters.class, //
        DoubleCell.TYPE, DoubleValueParameters.class, //
        LocalDateCellFactory.TYPE, LocalDateValueParameters.class, //
        LocalTimeCellFactory.TYPE, LocalTimeValueParameters.class, //
        LocalDateTimeCellFactory.TYPE, LocalDateTimeValueParameters.class //
    );

    // Parameter function that can fallback to a single String parameter.
    private static final Function<DataType, ParameterResolution> SINGLE_VALUE_FALLBACK_STRING =
        t -> new Parameterized(SINGLE_VALUE_PARAMS.getOrDefault(t, StringValueParameters.class));

    // Parameter function for BETWEEN operator
    private static final Map<DataType, ParameterResolution> BETWEEN_PARAMS = Map.of( //
        IntCell.TYPE, new Parameterized(BetweenParameters.IntParameters.class), //
        LongCell.TYPE, new Parameterized(BetweenParameters.LongParameters.class), //
        DoubleCell.TYPE, new Parameterized(BetweenParameters.DoubleParameters.class), //
        LocalDateCellFactory.TYPE, new Parameterized(LocalDateBetweenParameters.class), //
        LocalTimeCellFactory.TYPE, new Parameterized(LocalTimeBetweenParameters.class), //
        LocalDateTimeCellFactory.TYPE, new Parameterized(LocalDateTimeBetweenParameters.class) //
    );

    // Built-in operator table mapping parameter IDs to DBOperator instances with data-type-aware parameters.
    private static final List<OperatorEntry> OPERATORS = List.of(
        // Nullability
        new OperatorEntry(FilterOperators.IS_NULL.id(), DBOperators.IS_NULL, t -> PARAMETERLESS),
        new OperatorEntry(FilterOperators.IS_NOT_NULL.id(), DBOperators.IS_NOT_NULL, t -> PARAMETERLESS),

        // Equality
        new OperatorEntry(FilterOperators.EQUALS.id(), DBOperators.EQUAL, SINGLE_VALUE_FALLBACK_STRING),
        new OperatorEntry(FilterOperators.NOT_EQUALS.id(), DBOperators.NOT_EQUAL, SINGLE_VALUE_FALLBACK_STRING),

        // Ordering
        new OperatorEntry(FilterOperators.LESS_THAN.id(), DBOperators.LESS, SINGLE_VALUE_FALLBACK_STRING),
        new OperatorEntry(FilterOperators.LESS_THAN_OR_EQUAL.id(), DBOperators.LESS_OR_EQUAL,
            SINGLE_VALUE_FALLBACK_STRING),
        new OperatorEntry(FilterOperators.GREATER_THAN.id(), DBOperators.GREATER, SINGLE_VALUE_FALLBACK_STRING),
        new OperatorEntry(FilterOperators.GREATER_THAN_OR_EQUAL.id(), DBOperators.GREATER_OR_EQUAL,
            SINGLE_VALUE_FALLBACK_STRING),

        // Like
        new OperatorEntry(FilterOperators.LIKE.id(), DBOperators.LIKE,
            t -> StringCell.TYPE.equals(t) ? new Parameterized(LikeParameters.class) : UNSUPPORTED),
        new OperatorEntry(FilterOperators.NOT_LIKE.id(), DBOperators.NOT_LIKE,
            t -> StringCell.TYPE.equals(t) ? new Parameterized(LikeParameters.class) : UNSUPPORTED),
        new OperatorEntry(FilterOperators.RLIKE.id(), DBOperators.RLIKE,
            t -> StringCell.TYPE.equals(t) ? new Parameterized(RLikeParameters.class) : UNSUPPORTED),

        // Between
        new OperatorEntry(FilterOperators.BETWEEN.id(), DBOperators.BETWEEN,
            t -> BETWEEN_PARAMS.getOrDefault(t, UNSUPPORTED)));

    // We need bi-directional mappings between parameter IDs and DBOperators IDs since the NULL/IS_NULL DBOperators
    // instances share the same "ID" value... (they are unique in combination with their label/name)
    private static final Map<String, OperatorEntry> BY_PARAM_ID =
        OPERATORS.stream().collect(Collectors.toUnmodifiableMap(OperatorEntry::paramId, e -> e));

    private static final Map<Operator, String> DB_OPERATOR_TO_PARAM_ID =
        OPERATORS.stream().collect(Collectors.toUnmodifiableMap(OperatorEntry::dbOperator, OperatorEntry::paramId));

    // ==== Per-DBType instance registry ====

    private static final String EXTENSION_POINT_ATTRIBUTE_INITIALIZER = "initializer";

    private static final String EXTENSION_POINT_ID = "org.knime.database.nodes.RowFilterParameters";

    private static final Map<DBType, DBFilterOperatorRegistry> REGISTRIES = new HashMap<>();

    static {
        ExtensionPoints.loadExecutableExtensions(EXTENSION_POINT_ID, EXTENSION_POINT_ATTRIBUTE_INITIALIZER,
            Runnable.class, (initializer, configuration) -> {
                try {
                    initializer.run();
                } catch (final Throwable throwable) { // NOSONAR java:S2139 (robustness)
                    LOGGER.error("Failure while running the DB Row Filter parameter initialization performed by "
                        + configuration.getAttribute(EXTENSION_POINT_ATTRIBUTE_INITIALIZER) + ". Extension: "
                        + configuration.getDeclaringExtension().getNamespaceIdentifier(), throwable);
                }
            });
    }

    /** Per-instance overrides: (uiOperatorId, columnType) -> parameter class. Overrides only affect supported cases. */
    private final Map<OperatorParamKey, Class<? extends DBFilterValueParameters>> m_overrides = new HashMap<>();

    /**
     * Gets the single instance of the operator registry for the given database type.
     *
     * @param dbType the {@link DBType}
     * @return the {@link DBFilterOperatorRegistry} instance for {@code dbType}
     */
    public static synchronized DBFilterOperatorRegistry getInstance(final DBType dbType) {
        Objects.requireNonNull(dbType, "dbType");
        return REGISTRIES.computeIfAbsent(dbType, type -> new DBFilterOperatorRegistry());
    }

    /**
     * Gets the default instance of the operator registry, which provides the built-in operator table.
     *
     * @return the default {@link DBFilterOperatorRegistry} instance
     */
    public static synchronized DBFilterOperatorRegistry getDefaultInstance() {
        return REGISTRIES.computeIfAbsent(null, type -> new DBFilterOperatorRegistry());
    }

    /**
     * Registers a parameter class override for a specific operator and column type on this instance's {@link DBType}.
     * Intended to be called from {@code RowFilterParameters} extension point initializers via
     * {@link #getInstance(DBType)}.
     *
     * <p>
     * Overrides can replace the parameter class for parameterized or parameterless combinations, including promoting a
     * parameterless operator to a parameterized one. Attempting to override an unsupported operator/type combination
     * throws an {@link IllegalArgumentException}.
     *
     * @param paramId the parameter operator ID (e.g. {@link FilterOperators#EQUALS})
     * @param columnType the column data type this override applies to
     * @param paramClass the parameter class to use instead of the default
     * @throws IllegalArgumentException if {@code paramId} is unknown or the operator/type combination is unsupported
     */
    public void addParameterClassOverride(final String paramId, final DataType columnType,
        final Class<? extends DBFilterValueParameters> paramClass) {
        Objects.requireNonNull(paramId, "paramId");
        Objects.requireNonNull(columnType, "columnType");
        Objects.requireNonNull(paramClass, "paramClass");
        final var entry = BY_PARAM_ID.get(paramId);
        if (entry == null) {
            throw new IllegalArgumentException("Unknown filter operator ID: \"" + paramId + "\".");
        }
        if (entry.factory().apply(columnType) instanceof Unsupported) {
            throw new IllegalArgumentException(
                "Cannot register a parameter class override for unsupported operator/type combination: \"" + paramId
                    + "\" / \"" + columnType + "\".");
        }
        m_overrides.put(new OperatorParamKey(paramId, columnType), paramClass);
    }

    /**
     * Gets the filter operator for the given parameter ID and column data type. Per-dialect overrides registered via
     * {@link #addParameterClassOverride} take precedence over the built-in defaults; if no override is found the
     * default instance's built-in table is used as fallback.
     *
     * <p>
     * The returned operator always carries an explicit {@link ParameterResolution}: parameterized, parameterless, or
     * unsupported for the requested type. An empty optional is returned for unknown parameter IDs.
     *
     * @param paramId the parameter operator ID (e.g. {@code "EQ"}, {@code "LIKE"}, {@code "BETWEEN"})
     * @param type the column data type, may be {@code null}
     * @return the filter operator, or empty if the operator ID is unknown
     */
    public Optional<DBFilterOperator> getOperator(final String paramId, final DataType type) {
        final var entry = BY_PARAM_ID.get(paramId);
        if (entry == null) {
            return Optional.empty();
        }
        if (type != null) {
            final var override = m_overrides.get(new OperatorParamKey(paramId, type));
            if (override != null) {
                return Optional
                    .of(new DBFilterOperator(entry.paramId(), entry.dbOperator(), new Parameterized(override)));
            }
        }
        return Optional.of(new DBFilterOperator(entry.paramId(), entry.dbOperator(), entry.factory().apply(type)));
    }

    /**
     * Translates a parameter operator ID to the corresponding database operator.
     *
     * @param paramId the parameter operator ID
     * @return the database operator, or empty if the ID is unknown
     */
    public static Optional<Operator> toDBOperator(final String paramId) {
        if (paramId == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(BY_PARAM_ID.get(paramId)).map(OperatorEntry::dbOperator);
    }

    /**
     * Translates a database operator (as returned by
     * {@link org.knime.database.agent.rowfilter.registry.DBOperatorRegistry#findRegisteredOperators}) to the
     * corresponding param operator ID.
     *
     * @param dbOperator the database operator
     * @return the param operator ID, or empty if the operator is not supported
     */
    public static Optional<String> toParamId(final Operator dbOperator) {
        if (dbOperator == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(DB_OPERATOR_TO_PARAM_ID.get(dbOperator));
    }

    /**
     * Gets all parameter classes used by supported DB filter operators. Needed for the {@code ClassIdStrategy} used in
     * dynamic parameter serialization. Includes both built-in classes and any classes registered via
     * {@link #addParameterClassOverride}.
     *
     * @return list of all parameter classes
     */
    public static List<Class<? extends DBFilterValueParameters>> getAllParameterClasses() {
        return Stream.concat( //
            Stream.<Class<? extends DBFilterValueParameters>> of( //
                // built-in parameter classes
                StringValueParameters.class, LongValueParameters.IntValueParameters.class, LongValueParameters.class,
                DoubleValueParameters.class, BooleanValueParameters.class, LocalDateValueParameters.class,
                LocalTimeValueParameters.class, LocalDateTimeValueParameters.class, LikeParameters.class,
                RLikeParameters.class, BetweenParameters.IntParameters.class, BetweenParameters.LongParameters.class,
                BetweenParameters.DoubleParameters.class, BetweenParameters.StringParameters.class,
                LocalDateBetweenParameters.class, LocalTimeBetweenParameters.class,
                LocalDateTimeBetweenParameters.class), //
            // registered classes from all registries
            REGISTRIES.values().stream().flatMap(r -> r.m_overrides.values().stream() //
            )).distinct().toList();
    }

    /**
     * Convenience accessor that routes to the correct per-{@link DBType} instance (or the default instance when
     * {@code dbType} is {@code null}).
     *
     * @param operatorId the parameter operator ID
     * @param type the column data type
     * @param dbType the database type, or {@code null} to use the default instance
     * @return the matching operator, or empty if not found
     */
    public static Optional<DBFilterOperator> getOperator(final String operatorId, final DataType type,
        final DBType dbType) {
        return (dbType != null ? getInstance(dbType) : getDefaultInstance()).getOperator(operatorId, type);
    }

    /**
     * Extracts the {@link DBType} from any DB port object spec (both {@code DBDataPortObjectSpec} and
     * {@code DBSessionPortObjectSpec}). Uses the serialized session summary so this works even for stale sessions.
     *
     * @param spec the port object spec, may be {@code null}
     * @return the DB type, or empty if the spec is not a DB spec or no session summary is available
     */
    public static Optional<DBType> getDBTypeFromSpec(final PortObjectSpec spec) {
        if (spec instanceof AbstractDBPortObject dbSpec) {
            return dbSpec.getSessionSummary().map(DBSessionSummary::getDBType);
        }
        return Optional.empty();
    }
}
