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
 *   17.04.2017 (koetter): created
 */
package org.knime.database.datatype.converter.registry.impl;

import java.sql.SQLType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;

import org.knime.base.data.aggregation.dialogutil.type.DataTypeNameSorter;
import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.data.collection.ListCell;
import org.knime.core.data.collection.SetCell;
import org.knime.core.node.NodeLogger;
import org.knime.database.DBTableSpec;
import org.knime.database.agent.metadata.model.DBColumn;
import org.knime.database.datatype.converter.DB2KNIMETypeConverterFactory;
import org.knime.database.datatype.converter.DBTypeConverterFactory;
import org.knime.database.datatype.converter.KNIME2DBTypeConverterFactory;
import org.knime.database.datatype.converter.impl.DefaultDB2KNIMETypeConverter;
import org.knime.database.datatype.converter.impl.DefaultKNIME2DBTypeConverter;
import org.knime.database.datatype.converter.impl.GenericKNIMEDBTypeConverter;
import org.knime.database.datatype.converter.impl.bit.DBTypeConverterBit;
import org.knime.database.datatype.converter.impl.bit.DBTypeConverterBoolean;
import org.knime.database.datatype.converter.impl.character.DBTypeConverterString;
import org.knime.database.datatype.converter.impl.date.legacy.DBTypeConverterDate;
import org.knime.database.datatype.converter.impl.date.legacy.DBTypeConverterTime;
import org.knime.database.datatype.converter.impl.date.legacy.DBTypeConverterTimestamp;
import org.knime.database.datatype.converter.impl.date.newtypes.DBTypeConverterDuration;
import org.knime.database.datatype.converter.impl.date.newtypes.DBTypeConverterLocalDate;
import org.knime.database.datatype.converter.impl.date.newtypes.DBTypeConverterLocalDateTime;
import org.knime.database.datatype.converter.impl.date.newtypes.DBTypeConverterLocalTime;
import org.knime.database.datatype.converter.impl.date.newtypes.DBTypeConverterPeriod;
import org.knime.database.datatype.converter.impl.date.newtypes.DBTypeConverterZonedDateTime;
import org.knime.database.datatype.converter.impl.numeric.DBTypeConverterDecimal;
import org.knime.database.datatype.converter.impl.numeric.DBTypeConverterDouble;
import org.knime.database.datatype.converter.impl.numeric.DBTypeConverterFloat;
import org.knime.database.datatype.converter.impl.numeric.DBTypeConverterInteger;
import org.knime.database.datatype.converter.impl.numeric.DBTypeConverterLong;
import org.knime.database.datatype.converter.impl.numeric.DBTypeConverterNumeric;
import org.knime.database.datatype.converter.impl.numeric.DBTypeConverterReal;
import org.knime.database.datatype.converter.impl.numeric.DBTypeConverterSmallInt;
import org.knime.database.datatype.converter.impl.numeric.DBTypeConverterTinyInt;
import org.knime.database.datatype.converter.registry.DBTypeConverterRegistry;

/**
 *
 * @noextend Pending API.
 * @noimplement Pending API.
 * @author Tobias Koetter, KNIME.com
 */
public class DefaultDBTypeConverterRegistry implements DBTypeConverterRegistry {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DefaultDBTypeConverterRegistry.class);

    private final Map<DataType, SortedSet<KNIME2DBTypeConverterFactory>> m_knime = new HashMap<>();

    private final Map<SQLType, SortedSet<DB2KNIMETypeConverterFactory>> m_db = new HashMap<>();

    private final Map<String, KNIME2DBTypeConverterFactory> m_knimeByID = new HashMap<>();

    private final Map<String, DB2KNIMETypeConverterFactory> m_dbByID = new HashMap<>();

    private final DB2KNIMETypeConverterFactory m_defaultDb2Knime = DefaultDB2KNIMETypeConverter.INSTANCE;

    private final KNIME2DBTypeConverterFactory m_defaultKnime2Db = DefaultKNIME2DBTypeConverter.INSTANCE;

    /**
     *
     */
    public DefaultDBTypeConverterRegistry() {
        super();
        add(m_defaultKnime2Db,
            //binary
            //TODO: How to handle all different KNIME types in one converterDataType knimeType

            //bit
            DBTypeConverterBoolean.INSTANCE,

            //character
            DBTypeConverterString.INSTANCE,

            //date&time (legacy)
            DBTypeConverterDate.INSTANCE, DBTypeConverterTime.INSTANCE, DBTypeConverterTimestamp.INSTANCE,

            //date&time
            DBTypeConverterDuration.INSTANCE, DBTypeConverterLocalDate.INSTANCE, DBTypeConverterLocalDateTime.INSTANCE,
            DBTypeConverterLocalTime.INSTANCE, DBTypeConverterPeriod.INSTANCE, DBTypeConverterZonedDateTime.INSTANCE,

            //numeric
            DBTypeConverterDouble.INSTANCE, DBTypeConverterInteger.INSTANCE, DBTypeConverterLong.INSTANCE);
        add((KNIME2DBTypeConverterFactory[])GenericKNIMEDBTypeConverter.getDefaultConverter());
        add(m_defaultDb2Knime,
            //binary
            //TODO: How to handle all different KNIME types in one converter

            //bit
            DBTypeConverterBoolean.INSTANCE, DBTypeConverterBit.INSTANCE,

            //character
            DBTypeConverterString.INSTANCE,

            //date&time (legacy)
            DBTypeConverterDate.INSTANCE, DBTypeConverterTime.INSTANCE, DBTypeConverterTimestamp.INSTANCE,

            //date&time
            DBTypeConverterDuration.INSTANCE, DBTypeConverterLocalDate.INSTANCE, DBTypeConverterLocalDateTime.INSTANCE,
            DBTypeConverterLocalTime.INSTANCE, DBTypeConverterPeriod.INSTANCE, DBTypeConverterZonedDateTime.INSTANCE,

            //numeric
            DBTypeConverterDecimal.INSTANCE, DBTypeConverterDouble.INSTANCE, DBTypeConverterFloat.INSTANCE,
            DBTypeConverterInteger.INSTANCE, DBTypeConverterLong.INSTANCE, DBTypeConverterNumeric.INSTANCE,
            DBTypeConverterReal.INSTANCE, DBTypeConverterSmallInt.INSTANCE, DBTypeConverterTinyInt.INSTANCE);
        add((DB2KNIMETypeConverterFactory[])GenericKNIMEDBTypeConverter.getDefaultConverter());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void add(final KNIME2DBTypeConverterFactory... factories) {
        for (KNIME2DBTypeConverterFactory factory : factories) {
            addByID(m_knimeByID, factory);
            add(m_knime, factory, factory.getSupportedKNIMEType());
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void add(final DB2KNIMETypeConverterFactory... factories) {
        for (DB2KNIMETypeConverterFactory factory : factories) {
            addByID(m_dbByID, factory);
            add(m_db, factory, factory.getSupportedSQLType());
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Optional<KNIME2DBTypeConverterFactory> getKNIME2DBConverter(final String id) {
        return Optional.ofNullable(m_knimeByID.get(id));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Optional<DB2KNIMETypeConverterFactory> getDB2KNIMEConverter(final String id) {
        return Optional.ofNullable(m_dbByID.get(id));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public KNIME2DBTypeConverterFactory[] getConverters(final DataTableSpec dataTableSpec) {
        if (dataTableSpec == null) {
            return null;
        }
        final KNIME2DBTypeConverterFactory[] converter =
            new KNIME2DBTypeConverterFactory[dataTableSpec.getNumColumns()];
        int idx = 0;
        for (final DataColumnSpec colSpec : dataTableSpec) {
            converter[idx++] = getConverters(colSpec.getType())[0];
        }
        return converter;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public KNIME2DBTypeConverterFactory[] getConverters(final DataType knimeType) {
        final List<KNIME2DBTypeConverterFactory> factories = getConverters(m_knime, knimeType, m_defaultKnime2Db);
        return factories.toArray(new KNIME2DBTypeConverterFactory[0]);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DB2KNIMETypeConverterFactory[] getConverters(final SQLType type) {
        final List<DB2KNIMETypeConverterFactory> factories = getConverters(m_db, type, m_defaultDb2Knime);
        return factories.toArray(new DB2KNIMETypeConverterFactory[0]);
    }

    private static <K, F extends DBTypeConverterFactory> List<F> getConverters(final Map<K, SortedSet<F>> map,
        final K key, final F defaultFactory) {
        final SortedSet<F> factories = map.get(key);
        if (factories == null) {
            return Arrays.asList(defaultFactory);
        }
        final List<F> result = new ArrayList<>(factories.size() + 1);
        for (F factory : factories) {
            if (!factory.isDeprecated()) {
                result.add(factory);
            }
        }
        result.add(defaultFactory);
        return result;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DB2KNIMETypeConverterFactory getDB2KnimeDefaultConverter(final SQLType sqlType) {
        return getConverters(sqlType)[0];
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DB2KNIMETypeConverterFactory[] getConverters(final DBTableSpec dbTableSpec) {
        final List<DB2KNIMETypeConverterFactory> factories = new ArrayList<>();
        for (DBColumn dbColumn : dbTableSpec) {
            factories.add(getConverters(dbColumn.getColumnType())[0]);
        }
        return factories.toArray(new DB2KNIMETypeConverterFactory[0]);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public KNIME2DBTypeConverterFactory getKnime2DBDefaultConverter(final DataType knimeType) {
        return getConverters(knimeType)[0];
    }

    private static <F extends DBTypeConverterFactory> void addByID(final Map<String, F> map, final F factory) {
        final String id = factory.getID();
        F existingFactory = map.get(id);
        if (existingFactory != null) {
            throw new IllegalStateException("Failure to register converter factory " + factory.getClass().getName()
                + " ID " + id + " already taken by converter factory " + existingFactory.getClass().getName());
        }
        map.put(id, factory);
    }

    private static <K, F extends DBTypeConverterFactory> void add(final Map<K, SortedSet<F>> map, final F converter,
        final K key) {
        SortedSet<F> converterCollection = map.get(key);
        if (converterCollection == null) {
            converterCollection = new TreeSet<>(new Comparator<DBTypeConverterFactory>() {
                @Override
                public int compare(final DBTypeConverterFactory o1, final DBTypeConverterFactory o2) {
                    if (o1 == o2) {
                        return 0;
                    }
                    if (o1 == null) {
                        return -1;
                    }
                    if (o2 == null) {
                        return 1;
                    }
                    final int compare = Integer.compare(o2.getPriority(), o1.getPriority());
                    if (compare != 0) {
                        return compare;
                    }
                    //use id for factories with the same priority
                    return o2.getID().compareTo(o1.getID());
                }
            });
            map.put(key, converterCollection);
        }
        if (!converterCollection.add(converter)) {
            LOGGER.warn(
                "Duplicate converter factory found. Duplicate entry class: " + converter.getClass().getCanonicalName());
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<SQLType> getSqlTypes() {
        List<SQLType> sqlTypes = new LinkedList<>();
        sqlTypes.add(m_defaultKnime2Db.getSQLType());
        sqlTypes.addAll(m_db.keySet());
        return sqlTypes;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<DataType, List<SQLType>> getSqlTypesMap() {

        Map<DataType, List<SQLType>> sqlTypesMap = new HashMap<>();
        for (DataType type : m_knime.keySet()) {
            List<SQLType> sqlTypes = new ArrayList<>();
            for (KNIME2DBTypeConverterFactory converterFactory : m_knime.get(type)) {
                sqlTypes.add(converterFactory.getSQLType());
            }
            sqlTypes.add(m_defaultKnime2Db.getSQLType());
            sqlTypesMap.put(type, sqlTypes);
        }

        sqlTypesMap = addDefaultSqlTypeToMap(sqlTypesMap);

        return sqlTypesMap;
    }

    private Map<DataType, List<SQLType>> addDefaultSqlTypeToMap(final Map<DataType, List<SQLType>> sqlTypesMap) {
        DataType type = m_defaultKnime2Db.getSupportedKNIMEType();
        SQLType sqlType = m_defaultKnime2Db.getSQLType();
        if (sqlTypesMap.containsKey(type)) {
            List<SQLType> sqlTypes = sqlTypesMap.get(type);
            if (!sqlTypes.contains(sqlType)) {
                sqlTypes.add(sqlType);
            }
        } else {
            List<SQLType> sqlTypes = new ArrayList<>();
            sqlTypes.add(sqlType);
            sqlTypesMap.put(type, sqlTypes);
        }
        return sqlTypesMap;
    }

    /**
     */
    @Override
    public List<DataType> getKnimeTypes() {
        List<DataType> dataTypes = new LinkedList<>();
        dataTypes.add(m_defaultDb2Knime.getKNIMEType());
        dataTypes.addAll(m_knime.keySet());
        return dataTypes;
    }

    @Override
    public List<DataType> getKNIMETypeList(final DataTableSpec spec) {

        final List<DataType> basicTypes = getKnimeTypes();

        final Set<DataType> types = new HashSet<>();
        types.addAll(basicTypes);
        for (DataType type : basicTypes) {
            types.add(ListCell.getCollectionType(type));
            types.add(SetCell.getCollectionType(type));
        }
        //also add the types from the input spec if available
        if (spec != null) {
            for (DataColumnSpec colSpec : spec) {
                final DataType type = colSpec.getType();
                types.add(type);
                if (!type.isCollectionType()) {
                    types.add(ListCell.getCollectionType(type));
                    types.add(SetCell.getCollectionType(type));
                }
            }
        }
        final List<DataType> typeList = new ArrayList<>(types);
        Collections.sort(typeList, DataTypeNameSorter.getInstance());
        return typeList;
    }

    @Override
    public Map<SQLType, DataType> getSQLTypesMapWithDefaultDataTypes() {
        Map<SQLType, DataType> sqlTypesToDefaultDataTypes = new HashMap<>();
        for (SQLType sqlType : getSqlTypes()) {
            sqlTypesToDefaultDataTypes.put(sqlType, getDB2KnimeDefaultConverter(sqlType).getKNIMEType());
        }
        return sqlTypesToDefaultDataTypes;
    }

    @Override
    public List<DB2KNIMETypeConverterFactory> getAvailableConverterFactories(final SQLType[] sqlTypes) {
        List<DB2KNIMETypeConverterFactory> converters = getConverters(m_db, sqlTypes[0], m_defaultDb2Knime);

        Arrays.stream(sqlTypes).map(sqlType -> getConverters(m_db, sqlType, m_defaultDb2Knime)).reduce(converters,
            (l1, l2) -> {
                l1.retainAll(l2);
                return l1;
            });

        return converters;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<KNIME2DBTypeConverterFactory> getAvailableConverterFactories(final DataType[] dataTypes) {
        List<KNIME2DBTypeConverterFactory> converters = getConverters(m_knime, dataTypes[0], m_defaultKnime2Db);

        Arrays.stream(dataTypes).map(dataType -> getConverters(m_knime, dataType, m_defaultKnime2Db)).reduce(converters,
            (l1, l2) -> {
                l1.retainAll(l2);
                return l1;
            });

        return converters;
    }

}
