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

import java.sql.JDBCType;
import java.sql.SQLType;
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
     */
    protected void setDefaultConsumptionPathsFrom(final Map<DataType, SQLType> consumptionMap) {
        final Map<Pair<DataType, SQLType>, ConsumptionPath> defaultConsumptionPaths = new LinkedHashMap<>();
        final ConsumerRegistry<SQLType, D> consumerRegistry = getConsumerRegistry();
        consumptionMap.forEach((dataType, sqlType) -> {
            addConsumptionPath(consumerRegistry, defaultConsumptionPaths, dataType, sqlType);
        });
        setDefaultConsumptionPaths(Collections.unmodifiableMap(defaultConsumptionPaths));

    }

    /**
     * Sets the default production paths from production type mapping .
     *
     * @param productionMap the default production type mapping to set
     */
    protected void setDefaultProductionPathsFrom(final Map<SQLType, DataType> productionMap) {
        final Map<Pair<SQLType, DataType>, ProductionPath> defaultProductionPaths = new LinkedHashMap<>();
        final ProducerRegistry<SQLType, S> producerRegistry = getProducerRegistry();
        productionMap.forEach((sqlType, dataType) -> {
            addProductionPath(producerRegistry, defaultProductionPaths, sqlType, dataType);
        });
        setDefaultProductionPaths(Collections.unmodifiableMap(defaultProductionPaths));
    }

    /**
     * Default mappings that can be used as basis for all other databases. The map is always created new and thus
     * can be adapted.
     * @return the default mapping from KNIME {@link DataType} to database {@link SQLType}.
     */
    public static Map<DataType, SQLType> getDefaultConsumptionMap() {
        final Map<DataType, SQLType> defaultConsumptionMap = new LinkedHashMap<>();
        defaultConsumptionMap.put(StringCell.TYPE, JDBCType.VARCHAR);
        defaultConsumptionMap.put(BooleanCell.TYPE, JDBCType.BIT);
        defaultConsumptionMap.put(IntCell.TYPE, JDBCType.INTEGER);
        defaultConsumptionMap.put(LongCell.TYPE, JDBCType.BIGINT);
        defaultConsumptionMap.put(DoubleCell.TYPE, JDBCType.DOUBLE);
        defaultConsumptionMap.put(LocalDateCellFactory.TYPE, JDBCType.DATE);
        defaultConsumptionMap.put(LocalTimeCellFactory.TYPE, JDBCType.TIME);
        defaultConsumptionMap.put(LocalDateTimeCellFactory.TYPE, JDBCType.TIMESTAMP);
        defaultConsumptionMap.put(ZonedDateTimeCellFactory.TYPE, JDBCType.TIMESTAMP_WITH_TIMEZONE);
        defaultConsumptionMap.put(DurationCellFactory.TYPE, JDBCType.VARCHAR);
        defaultConsumptionMap.put(PeriodCellFactory.TYPE, JDBCType.VARCHAR);
        return defaultConsumptionMap;
    }

    /**
     * Default mappings that should be used as basis for all other databases. The map is always created new and thus
     * can be adapted.
     * @return the default mapping from database {@link SQLType} to KNIME {@link DataType}
     */
    public static Map<SQLType, DataType> getDefaultProductionMap() {
        final Map<SQLType, DataType> defaultProductionMap = new LinkedHashMap<>();
        defaultProductionMap.put(JDBCType.BOOLEAN, BooleanCell.TYPE);
        defaultProductionMap.put(JDBCType.BIT, BooleanCell.TYPE);
        defaultProductionMap.put(JDBCType.TINYINT, IntCell.TYPE);
        defaultProductionMap.put(JDBCType.SMALLINT, IntCell.TYPE);
        defaultProductionMap.put(JDBCType.INTEGER, IntCell.TYPE);
        defaultProductionMap.put(JDBCType.BIGINT, LongCell.TYPE);
        defaultProductionMap.put(JDBCType.FLOAT, DoubleCell.TYPE);
        defaultProductionMap.put(JDBCType.REAL, DoubleCell.TYPE);
        defaultProductionMap.put(JDBCType.DOUBLE, DoubleCell.TYPE);
        defaultProductionMap.put(JDBCType.NUMERIC, DoubleCell.TYPE);
        defaultProductionMap.put(JDBCType.DECIMAL, DoubleCell.TYPE);
        defaultProductionMap.put(JDBCType.DATE, LocalDateCellFactory.TYPE);
        defaultProductionMap.put(JDBCType.TIME, LocalTimeCellFactory.TYPE);
        defaultProductionMap.put(JDBCType.TIMESTAMP, LocalDateTimeCellFactory.TYPE);
        defaultProductionMap.put(JDBCType.TIME_WITH_TIMEZONE, StringCell.TYPE);
        defaultProductionMap.put(JDBCType.TIMESTAMP_WITH_TIMEZONE, ZonedDateTimeCellFactory.TYPE);
        defaultProductionMap.put(JDBCType.CHAR, StringCell.TYPE);
        defaultProductionMap.put(JDBCType.VARCHAR, StringCell.TYPE);
        defaultProductionMap.put(JDBCType.LONGVARCHAR, StringCell.TYPE);
        defaultProductionMap.put(JDBCType.CLOB, StringCell.TYPE);
        defaultProductionMap.put(JDBCType.NCHAR, StringCell.TYPE);
        defaultProductionMap.put(JDBCType.NVARCHAR, StringCell.TYPE);
        defaultProductionMap.put(JDBCType.LONGNVARCHAR, StringCell.TYPE);
        defaultProductionMap.put(JDBCType.NCLOB, StringCell.TYPE);
        defaultProductionMap.put(JDBCType.BLOB, BinaryObjectDataCell.TYPE);
        defaultProductionMap.put(JDBCType.BINARY, BinaryObjectDataCell.TYPE);
        defaultProductionMap.put(JDBCType.VARBINARY, BinaryObjectDataCell.TYPE);
        defaultProductionMap.put(JDBCType.LONGVARBINARY, BinaryObjectDataCell.TYPE);
        defaultProductionMap.put(JDBCType.SQLXML, XMLCell.TYPE);
        defaultProductionMap.put(JDBCType.ARRAY, StringCell.TYPE);
        defaultProductionMap.put(JDBCType.NULL, StringCell.TYPE);
        defaultProductionMap.put(JDBCType.OTHER, StringCell.TYPE);
        defaultProductionMap.put(JDBCType.ROWID, StringCell.TYPE);
        defaultProductionMap.put(JDBCType.DISTINCT, StringCell.TYPE);
        defaultProductionMap.put(JDBCType.STRUCT, StringCell.TYPE);
        defaultProductionMap.put(JDBCType.REF, StringCell.TYPE);
        defaultProductionMap.put(JDBCType.DATALINK, StringCell.TYPE);
        defaultProductionMap.put(JDBCType.REF_CURSOR, StringCell.TYPE);
        defaultProductionMap.put(JDBCType.JAVA_OBJECT, StringCell.TYPE);
        return defaultProductionMap;
    }

}
