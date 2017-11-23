/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME GmbH, Konstanz, Germany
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
 *   Nov 20, 2015 (budiyanto): created
 */
package org.knime.database.api.impl;

import java.sql.SQLType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.knime.base.data.aggregation.dialogutil.type.DataTypeNameSorter;
import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.data.collection.ListCell;
import org.knime.core.data.collection.SetCell;
import org.knime.database.types.DB2KNIMETypeConverterFactory;
import org.knime.database.types.KNIME2DBTypeConverterFactory;
import org.knime.database.types.registry.DBTypeConverterRegistry;

/**
 *
 * @author Budi Yanto, KNIME.com
 */
public class TypeConverterUtil {

    private final DBTypeConverterRegistry m_dbBTypeConverterRegistry;

    private final String m_dbType;

    /**
     * @param dbBTypeConverterRegistry
     * @param dbType
     */
    public TypeConverterUtil(final DBTypeConverterRegistry dbBTypeConverterRegistry, final String dbType) {
        m_dbBTypeConverterRegistry = dbBTypeConverterRegistry;
        m_dbType = dbType;
    }

    /**
     * @return the knimeDBProperties
     */
    public String getDBType() {
        return m_dbType;
    }

    /**
     * @param spec of datatable
     * @return the {@link List} of {@link DataType}s the user can choose from
     */
    public List<DataType> getKNIMETypeList(final DataTableSpec spec) {

        final List<DataType> basicTypes = m_dbBTypeConverterRegistry.getKnimeTypes();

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

    /**
     * @param sqlType the given SQL type
     * @return knime data type for given SQL type
     */
    public DataType getDefaultDataType(final SQLType sqlType) {
        return m_dbBTypeConverterRegistry.getConverters(sqlType)[0].getKNIMEType();
    }

    /**
     * @return @{Map<SQLType, DataType>} for every supported @{SQLType} with a default @{DataType}
     */
    public Map<SQLType, DataType> getSQLTypesMapWithDefaultDataTypes() {
        Map<SQLType, DataType> sqlTypesToDefaultDataTypes = new HashMap<>();
        for (SQLType sqlType : getSqlTypes()) {
            sqlTypesToDefaultDataTypes.put(sqlType, getDefaultDataType(sqlType));
        }
        return sqlTypesToDefaultDataTypes;
    }

    /**
     * @return @{Map<DataType, List<SQLType>>} Knime data types with their compatible SQL types
     */
    public Map<DataType, List<SQLType>> getSqlTypesMap() {

        List<DataType> knimeTypes = m_dbBTypeConverterRegistry.getKnimeTypes();
        Map<DataType, List<SQLType>> map = new LinkedHashMap<>();
        List<SQLType> compatibleTypes;

        for (DataType knimeType : knimeTypes) {
            KNIME2DBTypeConverterFactory[] converterFactories = m_dbBTypeConverterRegistry.getConverters(knimeType);

            compatibleTypes = Arrays.stream(converterFactories).map(converterFactory -> converterFactory.getSQLType())
                .collect(Collectors.toList());

            map.put(knimeType, compatibleTypes);
        }

        return map;
    }

    /**
     * @return all supported SQL types
     */
    public List<SQLType> getSqlTypes() {
        return m_dbBTypeConverterRegistry.getSqlTypes();
    }

    /**
     * @param knimeType the KNIME data type whose default SQL type should be returned
     * @return the default SQL type of the given KNIME data type
     */
    public String getDefaultSQLTypeString(final DataType knimeType) {
        //TODO decide if we using only the default
        return getDefaultSQLType(knimeType).getName().toLowerCase();
    }

    /**
     * @param knimeType the KNIME data type whose default SQL type should be returned
     * @return the default SQL type of the given KNIME data type
     */
    public SQLType getDefaultSQLType(final DataType knimeType) {
        //TODO decide if we using only the default
        return m_dbBTypeConverterRegistry.getConverters(knimeType)[0].getSQLType();
    }

    /**
     * @param sqlType the given SQL type
     * @return the supported {@link DataType}s for the given {@link SQLType}
     */
    public List<DataType> getDataTypes(final SQLType sqlType) {
        DB2KNIMETypeConverterFactory[] converters = m_dbBTypeConverterRegistry.getConverters(sqlType);
        return Arrays.stream(converters).map(converter -> converter.getKNIMEType()).collect(Collectors.toList());
    }


    /**
     * @param sqlType the given SQL type
     * @return the supported {@link DataType}s for the given {@link SQLType}
     */
    public DB2KNIMETypeConverterFactory[] getDB2KnimeConverters(final SQLType sqlType) {
        return m_dbBTypeConverterRegistry.getConverters(sqlType);
    }

    /**
     * @param sqlType the given SQL type
     * @return the supported {@link DataType}s for the given {@link SQLType}
     */
    public DB2KNIMETypeConverterFactory getDB2KnimeDefaultConverter(final SQLType sqlType) {
        return m_dbBTypeConverterRegistry.getConverters(sqlType)[0];
    }

    /**
     * @param sqlType the given SQL type
     * @return the supported {@link DataType}s for the given {@link SQLType}
     */
    public DB2KNIMETypeConverterFactory getDB2KnimeDefaultConverter(final String id) {
        return m_dbBTypeConverterRegistry.getDB2KNIMEConverter(id);
    }

}
