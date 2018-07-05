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
 *   Jun 08, 2018 (Tobias): created
 */
package org.knime.database.datatype.mapping;

import java.sql.SQLType;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.IntStream;

import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.data.convert.map.ConsumerRegistry;
import org.knime.core.data.convert.map.ConsumptionPath;
import org.knime.core.data.convert.map.MappingFramework;
import org.knime.core.data.convert.map.ProducerRegistry;
import org.knime.core.data.convert.map.ProductionPath;
import org.knime.database.DBTableSpec;
import org.knime.database.model.DBColumn;

/**
 *
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 */
public final class DBTypeMapperUtil {

    public static DBParameter[] getColumnsDataSpecParameter(final Optional<String[]> columns,
        final DataTableSpec spec) {
        if (columns.isPresent()) {
            final String[] colNames = columns.get();
            final DBParameter[] parameter = new DBParameter[colNames.length];
            for (int j = 0, length = colNames.length; j < length; j++) {
                final int colIdx = spec.findColumnIndex(colNames[j]);
                if (colIdx < 0) {
                    throw new IllegalArgumentException("Could not find column: " + colNames[j] + " in input spec");
                }
                parameter[j] = new DBParameter(colIdx + 1);
            }
            return parameter;
        }
        return IntStream.range(1, spec.getNumColumns()).mapToObj(i -> {
            return new DBParameter(i + 1);
        }).toArray(DBParameter[]::new);
    }

    public static ConsumptionPath[] getDefaultConsumptionPaths(final DataTableSpec spec, final int[] columnMapping) {
        final int columnMappingLength = columnMapping.length;
        final ConsumptionPath[] paths = new ConsumptionPath[columnMappingLength];
        final ConsumerRegistry<SQLType, DBDestination> mf = MappingFramework.forDestinationType(DBDestination.class);
        for (int i = 0; i < columnMappingLength; i++) {
            final DataColumnSpec cspec = spec.getColumnSpec(columnMapping[i]);
            paths[i] = getDefaultConsumptionPath(mf, cspec.getType()).orElseThrow(() -> new IllegalArgumentException(
                "Could not find consumption path for KNIME type: " + cspec.getType().getName()));
        }
        return paths;
    }

    /**
     * @param spec
     * @return
     */
    public static ConsumptionPath[] getDefaultConsumptionPaths(final DataTableSpec spec) {
        final int columnMappingLength = spec.getNumColumns();
        final ConsumptionPath[] paths = new ConsumptionPath[columnMappingLength];
        final ConsumerRegistry<SQLType, DBDestination> mf = MappingFramework.forDestinationType(DBDestination.class);
        for (int i = 0; i < columnMappingLength; i++) {
            final DataColumnSpec cspec = spec.getColumnSpec(i);
            paths[i] = getDefaultConsumptionPath(mf, cspec.getType()).orElseThrow(() -> new IllegalArgumentException(
                "Could not find consumption path for KNIME type: " + cspec.getType().getName()));
        }
        return paths;
    }

    public static Optional<ConsumptionPath> getDefaultConsumptionPath(final DataType type) {
        final ConsumerRegistry<SQLType, DBDestination> mf = MappingFramework.forDestinationType(DBDestination.class);
        return getDefaultConsumptionPath(mf, type);
    }

    private static Optional<ConsumptionPath>
        getDefaultConsumptionPath(final ConsumerRegistry<SQLType, DBDestination> mf, final DataType type) {
        Objects.requireNonNull(mf, "mf must not be null");
        Objects.requireNonNull(type, "type must not be null");
        final List<ConsumptionPath> availableConsumptionPaths = mf.getAvailableConsumptionPaths(type);
        if (availableConsumptionPaths == null || availableConsumptionPaths.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(availableConsumptionPaths.get(0));
    }

    //*******************************PRODUCER*****************************************************

    public static ProductionPath getDefaultProductionPath(final SQLType dbType, final DataType knimeType) {
        return findDefaultProductionPath(dbType, knimeType).orElseThrow(() -> new IllegalArgumentException(
            "Could not find default production path for JDBC type: " + dbType + " and KNIME type: " + knimeType));
    }

    public static Optional<ProductionPath> findDefaultProductionPath(final SQLType dbType, final DataType knimeType) {
        final ProducerRegistry<SQLType, DBSource> mf = MappingFramework.forSourceType(DBSource.class);
        return getDefaultProductionPath(mf, dbType, knimeType);
    }

    private static Optional<ProductionPath> getDefaultProductionPath(final ProducerRegistry<SQLType, DBSource> mf,
        final SQLType sqlType, final DataType knimeType) {
        Objects.requireNonNull(mf, "mf must not be null");
        Objects.requireNonNull(sqlType, "type must not be null");
        final List<ProductionPath> availablePaths = mf.getAvailableProductionPaths(sqlType);
        if (availablePaths != null && !availablePaths.isEmpty()) {
            if (knimeType == null) {
                // TODO: Here we should have at least for the most prominent types
                // e.g. varchar, double, integer, long a reasonable path
                return Optional.of(availablePaths.get(0));
            }
            for (ProductionPath path : availablePaths) {
                if (path.m_converterFactory.getDestinationType().isASuperTypeOf(knimeType)) {
                    return Optional.of(path);
                }
            }
        }
        return Optional.empty();
    }

    /**
     * @param dbTableSpec
     * @return
     */
    public static ProductionPath[] getDefaultProductionPath(final DBTableSpec dbTableSpec) {
        final DBColumn[] dbCols = dbTableSpec.getColumns();
        final ProductionPath[] paths = new ProductionPath[dbCols.length];
        for (int i = 0, length = dbCols.length; i < length; i++) {
            final DBColumn dbCol = dbCols[i];
            paths[i] = getDefaultProductionPath(dbCol.getColumnType(), null);
        }
        return paths;
    }

    private DBTypeMapperUtil() {
        throw new UnsupportedOperationException();
    }

}
