/*
 * ------------------------------------------------------------------------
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
 * ------------------------------------------------------------------------
 */

package org.knime.database.datatype.mapping;

import java.io.InputStream;
import java.sql.JDBCType;
import java.sql.SQLType;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.apache.commons.lang3.tuple.ImmutableTriple;
import org.apache.commons.lang3.tuple.Triple;
import org.knime.core.data.DataType;
import org.knime.core.data.blob.BinaryObjectDataCell;
import org.knime.core.data.convert.datacell.JavaToDataCellConverterRegistry;
import org.knime.core.data.convert.map.CellValueProducerFactory;
import org.knime.core.data.convert.map.ConsumerRegistry;
import org.knime.core.data.convert.map.ConsumptionPath;
import org.knime.core.data.convert.map.MappingFramework;
import org.knime.core.data.convert.map.ProducerRegistry;
import org.knime.core.data.convert.map.ProductionPath;
import org.knime.core.data.def.BooleanCell;
import org.knime.core.data.def.DoubleCell;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.LongCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.data.time.duration.DurationCellFactory;
import org.knime.core.data.time.localdate.LocalDateCellFactory;
import org.knime.core.data.time.localdatetime.LocalDateTimeCellFactory;
import org.knime.core.data.time.localtime.LocalTimeCellFactory;
import org.knime.core.data.time.period.PeriodCellFactory;
import org.knime.core.data.time.zoneddatetime.ZonedDateTimeCellFactory;
import org.knime.core.data.xml.XMLCell;
import org.knime.core.node.NodeLogger;
import org.knime.core.util.Pair;
import org.knime.datatype.mapping.AbstractDataTypeMappingService;
import org.w3c.dom.Document;

/**
 * Abstract DB data type mapping service.
 *
 * @param <S> the type that represents the external source.
 * @param <D> the type that represents the external destination.
 * @author Mor_Kalla
 */
public class AbstractDBDataTypeMappingService<S extends DBSource, D extends DBDestination>
    extends AbstractDataTypeMappingService<SQLType, S, D> implements DBTypeMappingService<S, D> {

    private static final Map<SQLType, String> DEFAULT_COLUMN_TYPES = Collections.unmodifiableMap(Stream
        .of(JDBCType.values()).collect(Collectors.toMap(Function.identity(), type -> type.getName().toLowerCase())));

    private static final NodeLogger LOGGER = NodeLogger.getLogger(AbstractDBDataTypeMappingService.class);

    private final Map<SQLType, String> m_columnTypes = new HashMap<>(DEFAULT_COLUMN_TYPES);

    /**
     * Constructs AbstractDBDataTypeMappingService with default column types.
     *
     * @param sourceClass the {@linkplain DBSource database source} class
     * @param destinationClass the {@linkplain DBDestination database destination} class
     */
    public AbstractDBDataTypeMappingService(final Class<S> sourceClass, final Class<D> destinationClass) {

        final ConsumerRegistry<SQLType, D> consumerRegistry = MappingFramework.forDestinationType(destinationClass);
        setConsumerRegistry(consumerRegistry);

        final ProducerRegistry<SQLType, S> producerRegistry = MappingFramework.forSourceType(sourceClass);
        setProducerRegistry(producerRegistry);
        // External source types
        setExternalSourceTypes(producerRegistry.getAllSourceTypes());
        // KNIME source types are lazily prepared. See getKnimeSourceTypes()
        // External destination type consumer factories
        setConsumerFactories(Collections.unmodifiableCollection(consumerRegistry.getAllConverterFactories()));
        // KNIME destination type converter factories
        final JavaToDataCellConverterRegistry javaToKnimeTypeConverterRegistry =
            JavaToDataCellConverterRegistry.getInstance();
        setConverterFactories(Collections.unmodifiableCollection(
            producerRegistry.getAllConverterFactories().stream().map(CellValueProducerFactory::getDestinationType)
                .map(javaToKnimeTypeConverterRegistry::getFactoriesForSourceType).flatMap(Collection::stream)
                .collect(Collectors.toCollection(LinkedHashSet::new))));

        addColumnType(JDBCType.VARCHAR, "varchar(255)");
    }

    @Override
    public String getColumnType(final SQLType sqlType) {
        final String columnType = m_columnTypes.get(sqlType);
        LOGGER.debugWithFormat("Column type of %s: %s", sqlType, columnType);
        return columnType;
    }

    /**
     * Adds or overrides column type for a specific sql type.
     *
     * @param sqlType the source {@link JDBCType}
     * @param columnType the column type for create table
     */
    protected void addColumnType(final SQLType sqlType, final String columnType) {
        m_columnTypes.put(sqlType, columnType);
    }

    @Override
    public SQLType getDefaultSQLTypeFor(final DataType type) {
        final Optional<SQLType> sqlType = getDefaultConsumptionPaths().entrySet().stream().map(Entry::getKey)
            .filter(p -> p.getFirst() == type).map(Pair::getSecond).findFirst();

        return sqlType.orElseGet(this::getDefaultSQLType);
    }

    @Override
    public SQLType getDefaultSQLType() {
        return JDBCType.VARCHAR;
    }

    @Override
    public List<SQLType> getSQLTypes(final DataType type) {
        return getConsumptionPathsFor(type).stream()
            .map(consumer -> (SQLType)consumer.m_consumerFactory.getDestinationType()).distinct()
            .collect(Collectors.toList());
    }

    @Override
    public String convertExternalTypeToString(final SQLType externalType) {
        if (Objects.requireNonNull(externalType, "externalType") instanceof JDBCType) {
            return externalType.getName();
        }
        throw new IllegalArgumentException("externalType must be an instance of " + JDBCType.class.getTypeName());
    }

    @Override
    public SQLType convertStringToExternalType(final String string) {
        return JDBCType.valueOf(Objects.requireNonNull(string, "string"));
    }

    /**
     * Sets the default consumptions paths from consumption type mapping.
     *
     * @param consumptionMap the default consumption type mapping to set
     * @deprecated use {@link #setDefaultConsumptionTriples(Map)} to control the full consumption path
     */
    @Deprecated
    protected void setDefaultConsumptionPathsFrom(final Map<DataType, SQLType> consumptionMap) {
        final Map<Pair<DataType, SQLType>, ConsumptionPath> defaultConsumptionPaths = new LinkedHashMap<>();
        final ConsumerRegistry<SQLType, D> consumerRegistry = getConsumerRegistry();
        consumptionMap.forEach((dataType, sqlType) ->
            addConsumptionPath(consumerRegistry, defaultConsumptionPaths, dataType, null, sqlType));
        setDefaultConsumptionPaths(Collections.unmodifiableMap(defaultConsumptionPaths));
    }

    /**
     * Sets the default production paths from production type mapping .
     *
     * @param productionMap the default production type mapping to set
     * @deprecated use {@link #setDefaultProductionTriples(Map)} instead to have full control of
     * the production path
     */
    @Deprecated
    protected void setDefaultProductionPathsFrom(final Map<SQLType, DataType> productionMap) {
        final Map<Pair<SQLType, DataType>, ProductionPath> defaultProductionPaths = new LinkedHashMap<>();
        final ProducerRegistry<SQLType, S> producerRegistry = getProducerRegistry();
        productionMap.forEach((sqlType, dataType) ->
            addProductionPath(producerRegistry, defaultProductionPaths, sqlType, null, dataType));
        setDefaultProductionPaths(Collections.unmodifiableMap(defaultProductionPaths));
    }

    /**
     * Sets the default consumptions paths from consumption type mapping.
     *
     * @param consumptionTriples Triples that define the default production paths with the db type as left,
     * the Java class as middle and the KNIME type as right element.
     * @since 4.4
     */
    protected void setDefaultConsumptionTriples(
        final Map<DataType, Triple<DataType, Class<?>, SQLType>> consumptionTriples) {
        final Map<Pair<DataType, SQLType>, ConsumptionPath> defaultConsumptionPaths = new LinkedHashMap<>();
        final ConsumerRegistry<SQLType, D> consumerRegistry = getConsumerRegistry();
        consumptionTriples.values().forEach(triple -> addConsumptionPath(consumerRegistry, defaultConsumptionPaths,
            triple.getLeft(), triple.getMiddle(), triple.getRight()));
        setDefaultConsumptionPaths(Collections.unmodifiableMap(defaultConsumptionPaths));
    }

    /**
     * Sets the default production paths from production type mapping .
     *
     * @param productionTriples Triples that define the default production paths with the db type as left,
     * the Java class as middle and the KNIME type as right element.
     * @since 4.4
     */
    protected void setDefaultProductionTriples(
        final Map<SQLType, Triple<SQLType, Class<?>, DataType>> productionTriples) {
        final Map<Pair<SQLType, DataType>, ProductionPath> defaultProductionPaths = new LinkedHashMap<>();
        final ProducerRegistry<SQLType, S> producerRegistry = getProducerRegistry();
        productionTriples.values().forEach(triple -> addProductionPath(producerRegistry, defaultProductionPaths,
            triple.getLeft(), triple.getMiddle(), triple.getRight()));
        setDefaultProductionPaths(Collections.unmodifiableMap(defaultProductionPaths));
    }

    /**
     * Default mappings that can be used as basis for all other databases. The map is always created new and thus
     * can be adapted.
     * @return the default mapping from KNIME {@link DataType} to database {@link SQLType}.
     * @deprecated use {@link #getDefaultConsumptionTriples()} instead to have control of the full consumption path
     */
    @Deprecated
    public static Map<DataType, SQLType> getDefaultConsumptionMap() {
        return tripleToLinkedMap(getDefaultConsumptionTriples().values());
    }

    /**
     * Default mappings that should be used as basis for all other databases. The map is always created new and thus
     * can be adapted.
     * @return the default mapping from database {@link SQLType} to KNIME {@link DataType}
     * @deprecated use {@link #getDefaultProductionTriples()} instead to have control of the full production path
     */
    @Deprecated
    public static Map<SQLType, DataType> getDefaultProductionMap() {
        return tripleToLinkedMap(getDefaultProductionTriples().values());
    }

    private static <L, R> Map<L, R> tripleToLinkedMap(final Collection<Triple<L, Class<?>, R>> triples) {
        final Map<L, R> map = new LinkedHashMap<>(triples.size());
        for (Triple<L, Class<?>, R> triple : triples) {
            map.put(triple.getLeft(), triple.getRight());
        }
        return map;
    }

    /**
     * Default triples that can be used as basis for all other databases. The collection is always created new and thus
     * can be adapted.
     * @return Collection of Triples that define a production path with the Knime type as left, the Java class as middle
     * and the db type as right element.
     * @since 4.4
     */
    public static Map<DataType, Triple<DataType, Class<?>, SQLType>> getDefaultConsumptionTriples() {
        final Map<DataType, Triple<DataType, Class<?>, SQLType>> defaultConsumptionPath = new LinkedHashMap<>();
        addTriple(defaultConsumptionPath, StringCell.TYPE, String.class, JDBCType.VARCHAR);
        addTriple(defaultConsumptionPath, BooleanCell.TYPE, Boolean.class, JDBCType.BIT);
        addTriple(defaultConsumptionPath, IntCell.TYPE, Integer.class, JDBCType.INTEGER);
        addTriple(defaultConsumptionPath, LongCell.TYPE, Long.class, JDBCType.BIGINT);
        addTriple(defaultConsumptionPath, DoubleCell.TYPE, Double.class, JDBCType.DOUBLE);
        addTriple(defaultConsumptionPath, LocalDateCellFactory.TYPE, LocalDate.class, JDBCType.DATE);
        addTriple(defaultConsumptionPath, LocalTimeCellFactory.TYPE, LocalTime.class, JDBCType.TIME);
        addTriple(defaultConsumptionPath, LocalDateTimeCellFactory.TYPE, LocalDateTime.class, JDBCType.TIMESTAMP);
        addTriple(defaultConsumptionPath, ZonedDateTimeCellFactory.TYPE, ZonedDateTime.class,
            JDBCType.TIMESTAMP_WITH_TIMEZONE);
        addTriple(defaultConsumptionPath, DurationCellFactory.TYPE, String.class, JDBCType.VARCHAR);
        addTriple(defaultConsumptionPath, PeriodCellFactory.TYPE, String.class, JDBCType.VARCHAR);
        return defaultConsumptionPath;
    }

    /**
     * Default mappings that should be used as basis for all other databases. The map is always created new and thus
     * can be adapted.
     * @return Collection of Triples that define a production path with the db type as left, the Java class as middle
     * and the KNIME type as right element.
     * @since 4.4
     */
    public static Map<SQLType, Triple<SQLType, Class<?>, DataType>> getDefaultProductionTriples() {
        final Map<SQLType, Triple<SQLType, Class<?>, DataType>> defaultProductionMap = new LinkedHashMap<>();
        addTriple(defaultProductionMap, JDBCType.BOOLEAN, Boolean.class, BooleanCell.TYPE);
        addTriple(defaultProductionMap, JDBCType.BIT, Boolean.class, BooleanCell.TYPE);
        addTriple(defaultProductionMap, JDBCType.TINYINT, Integer.class, IntCell.TYPE);
        addTriple(defaultProductionMap, JDBCType.SMALLINT, Integer.class, IntCell.TYPE);
        addTriple(defaultProductionMap, JDBCType.INTEGER, Integer.class, IntCell.TYPE);
        addTriple(defaultProductionMap, JDBCType.BIGINT, Long.class, LongCell.TYPE);
        //The recommended Java mapping for the REAL type is as a Java float.
        //see https://docs.oracle.com/javase/6/docs/technotes/guides/jdbc/getstart/mapping.html
        addTriple(defaultProductionMap, JDBCType.REAL, Float.class, DoubleCell.TYPE);
        //The JDBC type FLOAT is basically equivalent to the JDBC type DOUBLE.
        //The recommended Java mapping for the FLOAT type is as a Java double.
        //see https://docs.oracle.com/javase/6/docs/technotes/guides/jdbc/getstart/mapping.html
        addTriple(defaultProductionMap, JDBCType.FLOAT, Double.class, DoubleCell.TYPE);
        addTriple(defaultProductionMap, JDBCType.DOUBLE, Double.class, DoubleCell.TYPE);
        addTriple(defaultProductionMap, JDBCType.NUMERIC, Double.class, DoubleCell.TYPE);
        addTriple(defaultProductionMap, JDBCType.DECIMAL, Double.class, DoubleCell.TYPE);
        addTriple(defaultProductionMap, JDBCType.DATE, LocalDate.class, LocalDateCellFactory.TYPE);
        addTriple(defaultProductionMap, JDBCType.TIME, LocalTime.class, LocalTimeCellFactory.TYPE);
        addTriple(defaultProductionMap, JDBCType.TIMESTAMP, LocalDateTime.class, LocalDateTimeCellFactory.TYPE);
        addTriple(defaultProductionMap, JDBCType.TIME_WITH_TIMEZONE, String.class, StringCell.TYPE);
        addTriple(defaultProductionMap, JDBCType.TIMESTAMP_WITH_TIMEZONE, ZonedDateTime.class,
            ZonedDateTimeCellFactory.TYPE);
        addTriple(defaultProductionMap, JDBCType.CHAR, String.class, StringCell.TYPE);
        addTriple(defaultProductionMap, JDBCType.VARCHAR, String.class, StringCell.TYPE);
        addTriple(defaultProductionMap, JDBCType.LONGVARCHAR, String.class, StringCell.TYPE);
        addTriple(defaultProductionMap, JDBCType.CLOB, String.class, StringCell.TYPE);
        addTriple(defaultProductionMap, JDBCType.NCHAR, String.class, StringCell.TYPE);
        addTriple(defaultProductionMap, JDBCType.NVARCHAR, String.class, StringCell.TYPE);
        addTriple(defaultProductionMap, JDBCType.LONGNVARCHAR, String.class, StringCell.TYPE);
        addTriple(defaultProductionMap, JDBCType.NCLOB, String.class, StringCell.TYPE);
        addTriple(defaultProductionMap, JDBCType.BLOB, InputStream.class, BinaryObjectDataCell.TYPE);
        addTriple(defaultProductionMap, JDBCType.BINARY, InputStream.class, BinaryObjectDataCell.TYPE);
        addTriple(defaultProductionMap, JDBCType.VARBINARY, InputStream.class, BinaryObjectDataCell.TYPE);
        addTriple(defaultProductionMap, JDBCType.LONGVARBINARY, InputStream.class, BinaryObjectDataCell.TYPE);
        addTriple(defaultProductionMap, JDBCType.SQLXML, Document.class, XMLCell.TYPE);
        addTriple(defaultProductionMap, JDBCType.ARRAY, String.class, StringCell.TYPE);
        addTriple(defaultProductionMap, JDBCType.NULL, String.class, StringCell.TYPE);
        addTriple(defaultProductionMap, JDBCType.OTHER, String.class, StringCell.TYPE);
        addTriple(defaultProductionMap, JDBCType.ROWID, String.class, StringCell.TYPE);
        addTriple(defaultProductionMap, JDBCType.DISTINCT, String.class, StringCell.TYPE);
        addTriple(defaultProductionMap, JDBCType.STRUCT, String.class, StringCell.TYPE);
        addTriple(defaultProductionMap, JDBCType.REF, String.class, StringCell.TYPE);
        addTriple(defaultProductionMap, JDBCType.DATALINK, String.class, StringCell.TYPE);
        addTriple(defaultProductionMap, JDBCType.REF_CURSOR, String.class, StringCell.TYPE);
        addTriple(defaultProductionMap, JDBCType.JAVA_OBJECT, String.class, StringCell.TYPE);
        return defaultProductionMap;
    }

    /**
     * Creates a Triple for the given path attributes and adds it to the provided Map.
     *
     * @param <S> source type
     * @param <I> intermediate type
     * @param <D> destination type
     * @param map the map to add the path to
     * @param sourceType source type of the path
     * @param intermediateType intermediate type of the path
     * @param destinationType destination type of the path
     * @since 4.4
     */
    public static final <S, I, D> void addTriple(final Map<S, Triple<S, I, D>> map,
        final S sourceType, final I intermediateType, final D destinationType) {
        map.put(sourceType, new ImmutableTriple<>(sourceType, intermediateType, destinationType));
    }
}
