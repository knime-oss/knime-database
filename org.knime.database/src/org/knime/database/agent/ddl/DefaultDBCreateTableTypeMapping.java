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
 *   Aug 03, 2018 (mor_kalla): created
 */
package org.knime.database.agent.ddl;

import java.sql.JDBCType;
import java.sql.SQLType;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.knime.base.data.aggregation.dialogutil.type.DataTypeNameSorter;
import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.data.DataTypeRegistry;
import org.knime.core.data.collection.ListCell;
import org.knime.core.data.collection.SetCell;
import org.knime.database.datatype.mapping.DBDestination;
import org.knime.database.datatype.mapping.DBSource;
import org.knime.database.datatype.mapping.DBTypeMappingProvider;
import org.knime.database.datatype.mapping.DefaultDBTypeMappingProvider;

/**
 * Default implementation of {@link DBCreateTableTypeMapping}.
 *
 * @author Mor Kalla
 */
public class DefaultDBCreateTableTypeMapping implements DBCreateTableTypeMapping {

    private final Map<JDBCType, String> m_types = new HashMap<>();

    private final DBTypeMappingProvider<DBSource, DBDestination> m_typeMappingRegistry =
            DefaultDBTypeMappingProvider.getInstance();

    private final Map<DataType, List<SQLType>> m_typeMap = new HashMap<>();

    /**
     * Constructs a {@link DefaultDBCreateTableTypeMapping}.
     */
    public DefaultDBCreateTableTypeMapping() {
        for (JDBCType type : JDBCType.values()) {
            m_types.put(type, type.getName().toLowerCase());
        }
        m_types.put(JDBCType.VARCHAR, "varchar(255)");

        for (final DataType knimeType : DataTypeRegistry.getInstance().availableDataTypes()) {
            final List<SQLType> availableSQLTypes = m_typeMappingRegistry.getConsumptionPathsFor(knimeType).stream()
                .map(c -> (SQLType)c.m_consumerFactory.getDestinationType()).distinct().collect(Collectors.toList());
            if (!availableSQLTypes.isEmpty()) {
                m_typeMap.put(knimeType, availableSQLTypes);
            }
        }
    }

    /**
     * Adds a type mapping.
     *
     * @param sqlType the source {@link JDBCType}
     * @param type the destination type
     */
    public void addType(final JDBCType sqlType, final String type) {
        m_types.put(sqlType, type);
    }

    @Override
    public List<SQLType> getAllTypes() {
        return m_types.entrySet().stream().map(v -> v.getKey()).collect(Collectors.toList());
    }

    @Override
    public String getType(final SQLType type) {
        return m_types.get(type);
    }

    @Override
    public SQLType getDefaultType() {
        return JDBCType.VARCHAR;
    }

    @Override
    public List<DataType> getKNIMETypeList(final DataTableSpec spec) {

        final Collection<DataType> basicTypes = DataTypeRegistry.getInstance().availableDataTypes();

        final Set<DataType> types = new HashSet<>(basicTypes);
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
        typeList.sort(DataTypeNameSorter.getInstance());
        return typeList;
    }

    @Override
    public Map<DataType, List<SQLType>> getTypesMap() {
        return m_typeMap;
    }

    @Override
    public SQLType getDefaultSQLTypeFromKnimeType(final DataType knimeType) {
        if (m_typeMap.containsKey(knimeType)) {
            return m_typeMap.get(knimeType).get(0);
        } else {
            return getDefaultType();
        }
    }

}
