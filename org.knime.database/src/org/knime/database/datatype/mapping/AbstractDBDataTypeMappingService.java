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
 *   Nov 15, 2018 (Mor_Kalla): created
 */
package org.knime.database.datatype.mapping;

import java.sql.JDBCType;
import java.sql.SQLType;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import org.knime.core.data.DataType;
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

    private final Map<SQLType, String> m_columnTypes = new HashMap<>();

    /**
     * Constructs AbstractDBDataTypeMappingService with default column types.
     */
    public AbstractDBDataTypeMappingService() {
        for (JDBCType type : JDBCType.values()) {
            m_columnTypes.put(type, type.getName().toLowerCase());
        }
        addColumnType(JDBCType.VARCHAR, "varchar(255)");
    }

    @Override
    public String getColumnType(final SQLType sqlType) {
        return m_columnTypes.get(sqlType);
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

}
