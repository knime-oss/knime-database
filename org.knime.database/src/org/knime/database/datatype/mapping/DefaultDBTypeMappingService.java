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

import java.sql.JDBCType;
import java.sql.SQLType;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.knime.core.data.DataType;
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
import org.knime.core.data.time.localdate.LocalDateCellFactory;
import org.knime.core.data.time.localdatetime.LocalDateTimeCellFactory;
import org.knime.core.data.time.localtime.LocalTimeCellFactory;
import org.knime.core.util.Pair;
import org.knime.datatype.mapping.AbstractDataTypeMappingService;

/**
 * Database type mapping service.
 *
 * @author Noemi Balassa
 */
public final class DefaultDBTypeMappingService extends AbstractDataTypeMappingService<SQLType, DBSource, DBDestination>
    implements DBTypeMappingService<DBSource, DBDestination> {

    private static final DefaultDBTypeMappingService INSTANCE = new DefaultDBTypeMappingService();

    /**
     * Gets the singleton {@link DefaultDBTypeMappingService} instance.
     *
     * @return the only {@link DefaultDBTypeMappingService} instance.
     */
    static DefaultDBTypeMappingService getInstance() {
        return INSTANCE;
    }

    private DefaultDBTypeMappingService() {
        final ConsumerRegistry<SQLType, DBDestination> consumerRegistry =
            MappingFramework.forDestinationType(DBDestination.class);
        setConsumerRegistry(consumerRegistry);
        final ProducerRegistry<SQLType, DBSource> producerRegistry = MappingFramework.forSourceType(DBSource.class);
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

        // Default consumption paths
        final Map<Pair<DataType, SQLType>, ConsumptionPath> defaultConsumptionPaths = new LinkedHashMap<>();
        addConsumptionPath(consumerRegistry, defaultConsumptionPaths, StringCell.TYPE, JDBCType.VARCHAR);
        addConsumptionPath(consumerRegistry, defaultConsumptionPaths, BooleanCell.TYPE, JDBCType.BOOLEAN);
        addConsumptionPath(consumerRegistry, defaultConsumptionPaths, IntCell.TYPE, JDBCType.INTEGER);
        addConsumptionPath(consumerRegistry, defaultConsumptionPaths, LongCell.TYPE, JDBCType.BIGINT);
        addConsumptionPath(consumerRegistry, defaultConsumptionPaths, DoubleCell.TYPE, JDBCType.DOUBLE);
        addConsumptionPath(consumerRegistry, defaultConsumptionPaths, LocalDateCellFactory.TYPE, JDBCType.DATE);
        addConsumptionPath(consumerRegistry, defaultConsumptionPaths, LocalTimeCellFactory.TYPE, JDBCType.TIME);
        addConsumptionPath(consumerRegistry, defaultConsumptionPaths, LocalDateTimeCellFactory.TYPE,
            JDBCType.TIMESTAMP);
        setDefaultConsumptionPaths(Collections.unmodifiableMap(defaultConsumptionPaths));

        // Default production paths
        final Map<Pair<SQLType, DataType>, ProductionPath> defaultProductionPaths = new LinkedHashMap<>();
        addProductionPath(producerRegistry, defaultProductionPaths, JDBCType.NULL, StringCell.TYPE);
        addProductionPath(producerRegistry, defaultProductionPaths, JDBCType.CHAR, StringCell.TYPE);
        addProductionPath(producerRegistry, defaultProductionPaths, JDBCType.VARCHAR, StringCell.TYPE);
        addProductionPath(producerRegistry, defaultProductionPaths, JDBCType.BOOLEAN, BooleanCell.TYPE);
        addProductionPath(producerRegistry, defaultProductionPaths, JDBCType.BIT, BooleanCell.TYPE);
        addProductionPath(producerRegistry, defaultProductionPaths, JDBCType.SMALLINT, IntCell.TYPE);
        addProductionPath(producerRegistry, defaultProductionPaths, JDBCType.INTEGER, IntCell.TYPE);
        addProductionPath(producerRegistry, defaultProductionPaths, JDBCType.DOUBLE, DoubleCell.TYPE);
        addProductionPath(producerRegistry, defaultProductionPaths, JDBCType.NUMERIC, DoubleCell.TYPE);
        addProductionPath(producerRegistry, defaultProductionPaths, JDBCType.BIGINT, LongCell.TYPE);
        addProductionPath(producerRegistry, defaultProductionPaths, JDBCType.DECIMAL, DoubleCell.TYPE);
        addProductionPath(producerRegistry, defaultProductionPaths, JDBCType.DATE, LocalDateCellFactory.TYPE);
        addProductionPath(producerRegistry, defaultProductionPaths, JDBCType.TIME, LocalTimeCellFactory.TYPE);
        addProductionPath(producerRegistry, defaultProductionPaths, JDBCType.TIMESTAMP, LocalDateTimeCellFactory.TYPE);
        setDefaultProductionPaths(Collections.unmodifiableMap(defaultProductionPaths));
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

}
