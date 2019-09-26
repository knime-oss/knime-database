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

package org.knime.database.agent.impl;

import java.sql.SQLType;
import java.util.BitSet;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.stream.IntStream;

import org.knime.core.data.DataTableSpec;
import org.knime.core.data.convert.java.DataCellToJavaConverter;
import org.knime.core.data.convert.map.CellValueConsumer;
import org.knime.core.data.convert.map.ConsumptionPath;
import org.knime.core.node.InvalidSettingsException;
import org.knime.database.datatype.mapping.DBDestination;
import org.knime.database.datatype.mapping.DBParameters;
import org.knime.database.datatype.mapping.DBSource;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;

/**
 * The configuration of how the cells and cell data of a row are to mapped.
 *
 * @author Noemi Balassa
 */
public class DataRowMappingConfiguration {
    private static int[] getColumnsDataSpecMapping(final String[] columns, final DataTableSpec dataTableSpec) {
        final int columnsLength = columns.length;
        final int[] columnsDataSpecMapping = new int[columnsLength];
        for (int i = 0; i < columnsLength; i++) {
            final String columnName = columns[i];
            final int columnIndex = dataTableSpec.findColumnIndex(columnName);
            if (columnIndex < 0) {
                throw new RuntimeException("column not found");
            }
            columnsDataSpecMapping[i] = columnIndex;
        }
        return columnsDataSpecMapping;
    }

    private static BitSet createColumnBitSet(final int[] columnMapping) {
        int max = -1;
        for (final int columnIndex : columnMapping) {
            if (columnIndex > max) {
                max = columnIndex;
            }
        }
        final BitSet result = new BitSet(max + 1);
        for (final int columnIndex : columnMapping) {
            result.set(columnIndex);
        }
        return result;
    }

    private final int[] m_cellIndices;

    private final ConsumptionPath[] m_consumptionPaths;

    private final DataTypeMappingConfiguration<SQLType> m_knimeToExternal;

    private final int[] m_uniqueCellIndices;

    private final DataCellToJavaConverter<?, ?>[] m_converter;

    private final CellValueConsumer<DBDestination, Object, DBParameters<DBDestination, DBSource>>[] m_consumer;

    /**
     * Constructs a {@link DataRowMappingConfiguration}.
     *
     * @param dataTableSpec the specification of a tabular data structure.
     * @param columns the column names that specify the order of the cells within each row during the operation.
     * @param knimeToExternal the configuration that contains the data type mapping rules.
     * @throws InvalidSettingsException if there is no data type mapping for any of the parameter columns.
     */
    @SuppressWarnings("unchecked")
    public DataRowMappingConfiguration(final DataTableSpec dataTableSpec, final String[] columns,
        final DataTypeMappingConfiguration<SQLType> knimeToExternal) throws InvalidSettingsException {
        // Map the columns i.e. cells in rows
        final int[] cellIndices = columns != null ? getColumnsDataSpecMapping(columns, dataTableSpec)
            : IntStream.range(0, dataTableSpec.getNumColumns()).toArray();
        m_cellIndices = cellIndices;
        // Get only the required consumption paths; avoids errors due to missing mappings for columns that are not used.
        m_knimeToExternal = knimeToExternal;
        final BitSet usedColumnIndices = createColumnBitSet(cellIndices);
        final ConsumptionPath[] consumptionPaths =
            knimeToExternal.getConsumptionPathsFor(dataTableSpec, usedColumnIndices);
        // Map the consumption paths
        final int mappingLength = cellIndices.length;
        m_consumptionPaths = new ConsumptionPath[mappingLength];
        m_converter = new DataCellToJavaConverter[mappingLength];
        m_consumer = new CellValueConsumer[mappingLength];
        for (int i = 0; i < mappingLength; i++) {
            final int columnIndex = cellIndices[i];
            // Throw early if a consumption path is missing
            final ConsumptionPath consumptionPath =
                    Objects.requireNonNull(consumptionPaths[columnIndex], "consumptionPaths[" + columnIndex + ']');
            m_consumptionPaths[i] = consumptionPath;
            m_converter[i] = consumptionPath.m_converterFactory.create();
            m_consumer[i] = (CellValueConsumer<DBDestination, Object, DBParameters<DBDestination, DBSource>>)
                    consumptionPath.m_consumerFactory.create();
        }
        // Filter the cell indices
        final Set<Integer> uniqueIndices = new LinkedHashSet<>(mappingLength);
        for (final int index : cellIndices) {
            uniqueIndices.add(index);
        }
        final int uniqueIndexCount = uniqueIndices.size();
        if (uniqueIndexCount == mappingLength) {
            // Every index is unique.
            m_uniqueCellIndices = cellIndices;
        } else {
            final int[] uniqueCellIndices = new int[uniqueIndexCount];
            int i = 0;
            for (final int index : uniqueIndices) {
                uniqueCellIndices[i++] = index;
            }
            m_uniqueCellIndices = uniqueCellIndices;
        }
    }

    /**
     * Gets the indices of the cells after the mapping.
     * <p>
     * Cell indices may be present in the array zero or more times. If a cell index is present more than one time, this
     * array cannot be used for creating {@link DataTableSpec} instances.
     * </p>
     *
     * @return an array of cell, i.e. column indices.
     */
    public int[] getCellIndices() {
        return m_cellIndices;
    }

    /**
     * Gets the consumption paths for the parameters to be filled.
     *
     * @return an array of consumption paths.
     */
    public ConsumptionPath[] getConsumptionPaths() {
        return m_consumptionPaths;
    }

    /**
     * The data type mapping {@link CellValueConsumer} to use.
     * @return the consumers
     */
    public CellValueConsumer<DBDestination, Object, DBParameters<DBDestination, DBSource>>[] getConsumer() {
        return m_consumer;
    }

    /**
     * The data type mapping {@link DataCellToJavaConverter} to use.
     * @return the converters
     */
    public DataCellToJavaConverter<?, ?>[] getConverter() {
        return m_converter;
    }

    /**
     * Gets the configuration that contains the data type mapping rules.
     *
     * @return the configuration that contains the data type mapping rules.
     */
    public DataTypeMappingConfiguration<SQLType> getKnimeToExternal() {
        return m_knimeToExternal;
    }

    /**
     * Gets the unique indices of the cells after the mapping.
     * <p>
     * Cell indices may be present in the array zero or one time only. This array can always be used for creating
     * {@link DataTableSpec} instances.
     * </p>
     *
     * @return an array of unique cell, i.e. column indices.
     */
    public int[] getUniqueCellIndices() {
        return m_uniqueCellIndices;
    }
}
