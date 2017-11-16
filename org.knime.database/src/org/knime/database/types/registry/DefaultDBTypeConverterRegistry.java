/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME GmbH, Konstanz, Germany
 *  Website: http://www.knime.org; Email: contact@knime.org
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
 *  KNIME and ECLIPSE being a combined program, KNIME GMBH herewith grants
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
package org.knime.database.types.registry;

import java.sql.SQLType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.stream.Collectors;

import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.node.NodeLogger;
import org.knime.core.util.Version;
import org.knime.database.api.DBTableSpec;
import org.knime.database.api.KNIMEDBProperties;
import org.knime.database.metadata.model.DBColumn;
import org.knime.database.types.DB2KNIMETypeConverterFactory;
import org.knime.database.types.DBTypeConverterFactory;
import org.knime.database.types.KNIME2DBTypeConverterFactory;
import org.knime.database.types.converter.DefaultDB2KNIMETypeConverter;
import org.knime.database.types.converter.DefaultKNIME2DBTypeConverter;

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

    private final DB2KNIMETypeConverterFactory[] DEFAULT_DB2KNIME =
        new DB2KNIMETypeConverterFactory[]{DefaultDB2KNIMETypeConverter.INSTANCE};

    private final KNIME2DBTypeConverterFactory[] DEFAULT_KNIME2DB =
        new KNIME2DBTypeConverterFactory[]{DefaultKNIME2DBTypeConverter.INSTANCE};

    /**
     * {@inheritDoc}
     */
    @Override
    public void add(final KNIME2DBTypeConverterFactory... factories) {
        for (KNIME2DBTypeConverterFactory factory : factories) {
            DefaultDBTypeConverterRegistry.<DataType, KNIME2DBTypeConverterFactory> add(m_knime, factory,
                factory.getSupportedKNIMEType());
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void add(final DB2KNIMETypeConverterFactory... factories) {
        for (DB2KNIMETypeConverterFactory factory : factories) {
            DefaultDBTypeConverterRegistry.<SQLType, DB2KNIMETypeConverterFactory> add(m_db, factory,
                factory.getSupportedSQLType());
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public KNIME2DBTypeConverterFactory[] getConverters(final KNIMEDBProperties knimeDBProperties,
        final DataType knimeType) {
        //TODO return normal array
        return new KNIME2DBTypeConverterFactory[]{getFactory(knimeDBProperties, m_knime, knimeType, DEFAULT_KNIME2DB)};
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public KNIME2DBTypeConverterFactory[] getConverters(final KNIMEDBProperties knimeDBProperties,
        final DataTableSpec dataTableSpec) {
        if (dataTableSpec == null) {
            return null;
        }
        final KNIME2DBTypeConverterFactory[] converter =
            new KNIME2DBTypeConverterFactory[dataTableSpec.getNumColumns()];
        int idx = 0;
        for (final DataColumnSpec colSpec : dataTableSpec) {
            converter[idx++] = getConverters(knimeDBProperties, colSpec.getType())[0];
        }
        return converter;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DB2KNIMETypeConverterFactory[] getConverters(final KNIMEDBProperties knimeDBProperties, final SQLType type) {
        //TODO return normal array
        return new DB2KNIMETypeConverterFactory[]{getFactory(knimeDBProperties, m_db, type, DEFAULT_DB2KNIME)};
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DB2KNIMETypeConverterFactory[] getConverters(final KNIMEDBProperties knimeDBProperties,
        final DBTableSpec dbTableSpec) {
        List<DB2KNIMETypeConverterFactory> factories = new ArrayList<>();
        for (DBColumn dbColumn : dbTableSpec) {
            factories.add(getConverters(knimeDBProperties, dbColumn.getColumnType())[0]);
        }
        return factories.toArray(new DB2KNIMETypeConverterFactory[0]);
    }

    private static <K, F extends DBTypeConverterFactory> F getFactory(final KNIMEDBProperties knimeDBProperties,
        final Map<K, SortedSet<F>> map, final K key, final F[] defaultFactories) {
        final SortedSet<F> factories = map.get(key);
        //TK_TODO: get the version from the KNIMEDBProperties
        final Version conVersion = DBTypeConverterFactory.V_3_3_0;
        F factory = null;
        if (factories != null) {
            for (final F f : factories) {
                if (f.getVersion().compareTo(conVersion) <= 0) {
                    //the converter was introduced prior the connection creation => return it
                    factory = f;
                    break;
                }
            }
        }
        if (factory == null) {
            for (final F f : defaultFactories) {
                if (f.getVersion().compareTo(conVersion) <= 0) {
                    //the converter was introduced prior the connection creation => return it
                    factory = f;
                    break;
                }
            }
        }
        return factory;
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
                    final int comp = o1.getVersion().compareTo(o2.getVersion());
                    if (comp != 0) {
                        return comp;
                    }
                    return Integer.compare(o1.getPriority(), o2.getPriority());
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
        List<SQLType> sqlTypes =
            Arrays.stream(DEFAULT_KNIME2DB).map(converter -> converter.getSQLType()).collect(Collectors.toList());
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
            sqlTypesMap.put(type, sqlTypes);
        }

        sqlTypesMap = addDefaultSqlTypeToMap(sqlTypesMap);

        return sqlTypesMap;
    }

    private Map<DataType, List<SQLType>> addDefaultSqlTypeToMap(final Map<DataType, List<SQLType>> sqlTypesMap) {

        for (int i=0; i<DEFAULT_KNIME2DB.length;i++) {
            DataType type = DEFAULT_KNIME2DB[i].getSupportedKNIMEType();
            SQLType sqlType = DEFAULT_KNIME2DB[i].getSQLType();
            if (sqlTypesMap.containsKey(type)) {
                List<SQLType> sqlTypes = sqlTypesMap.get(type);
                if (!sqlTypes.contains(sqlType)) {
                    sqlTypes.add(sqlType);
                }

            }else {
                List<SQLType> sqlTypes = new ArrayList<>(Arrays.asList(sqlType));
                sqlTypesMap.put(type, sqlTypes);
            }
         }

        return sqlTypesMap;
    }


    /**
     */
    @Override
    public List<DataType> getKnimeTypes() {
        List<DataType> dataTypes =
            Arrays.stream(DEFAULT_DB2KNIME).map(converter -> converter.getKNIMEType()).collect(Collectors.toList());
        dataTypes.addAll(m_knime.keySet());
        return dataTypes;

    }
}
