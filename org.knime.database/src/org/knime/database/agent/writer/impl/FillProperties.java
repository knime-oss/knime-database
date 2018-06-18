/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME.com, Zurich, Switzerland
 *
 * You may not modify, publish, transmit, transfer or sell, reproduce,
 * create derivative works from, distribute, perform, display, or in
 * any way exploit any of the content, in whole or in part, except as
 * otherwise expressly permitted in writing by the copyright owner or
 * as specified in the license file distributed with this product.
 *
 * If you have any questions please contact the copyright holder:
 * website: www.knime.com
 * email: contact@knime.com
 * ---------------------------------------------------------------------
 */

package org.knime.database.agent.writer.impl;

import java.util.Optional;
import java.util.stream.IntStream;

import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.streamable.RowInput;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.datatype.converter.KNIME2DBTypeConverter;
import org.knime.database.datatype.converter.KNIME2DBTypeConverterFactory;
import org.knime.database.datatype.converter.registry.DBTypeConverterRegistry;
import org.knime.database.datatype.converter.registry.impl.DefaultDBTypeConverterRegistry;

/**
 * This is a container for filling statements DBWriter.
 *
 * @author Mor Kalla
 */
public class FillProperties {

    private final AttributeValueRepository m_attributeValues;

    private final int[] m_columnMapping;

    private final KNIME2DBTypeConverter[] m_knime2DBConverters;

    private final RowInput m_rowInput;

    private final long m_rowCount;

    /**
     * Constructs a {@link FillProperties} object with empty converters and columns.
     *
     * @param attributeValues {@link AttributeValueRepository} object for the session
     * @param rowInput {@link RowInput} object
     * @param rowCount the size of the rows
     */
    public FillProperties(final AttributeValueRepository attributeValues, final RowInput rowInput,
        final long rowCount) {
        this(attributeValues, rowInput, rowCount, Optional.empty(), Optional.empty());
    }

    /**
     * Constructs a {@link FillProperties} object.
     *
     * @param attributeValues {@link AttributeValueRepository} object for the session
     * @param rowInput {@link RowInput} object
     * @param rowCount the size of the rows
     * @param columns the columns to work with
     * @param converterFactories the converter factories for the columns
     */
    public FillProperties(final AttributeValueRepository attributeValues, final RowInput rowInput, final long rowCount,
        final Optional<String[]> columns, final Optional<KNIME2DBTypeConverterFactory[]> converterFactories) {
        m_attributeValues = attributeValues;
        m_rowInput = rowInput;
        m_rowCount = rowCount;
        final DataTableSpec dataTableSpec = m_rowInput.getDataTableSpec();
        m_columnMapping = columns.isPresent() ? getColumnsDataSpecMapping(columns.get(), dataTableSpec)
            : IntStream.range(0, dataTableSpec.getNumColumns()).toArray();
        m_knime2DBConverters = getKnime2DBConverters(dataTableSpec, m_columnMapping,
            converterFactories.orElseGet(() -> getDefaultConverterFactoriesBy(dataTableSpec, m_columnMapping)));
    }

    /**
     * Gets the column mapping.
     *
     * @return the column mapping
     */
    public int[] getColumnMapping() {
        return m_columnMapping;
    }

    /**
     * Gets the converters.
     *
     * @return the {@link KNIME2DBTypeConverter} objects.
     */
    public KNIME2DBTypeConverter[] getKnime2DBConverters() {
        return m_knime2DBConverters;
    }

    /**
     * Gets the row input.
     *
     * @return the {@link RowInput} object.
     */
    public RowInput getRowInput() {
        return m_rowInput;
    }

    /**
     * Gets the row count.
     *
     * @return the row count
     */
    public long getRowCount() {
        return m_rowCount;
    }

    private static int[] getColumnsDataSpecMapping(final String[] columns, final DataTableSpec dataTableSpec) {
        final int columnsLength = columns.length;
        final int[] columnsDataSpecMapping = new int[columnsLength];
        final String[] columnNamesInDataSpec = dataTableSpec.getColumnNames();

        for (int i = 0; i < columnsLength; i++) {
            final String columnName = columns[i];
            if (!dataTableSpec.containsName(columnName)) {
                throw new RuntimeException("column not find");
            }

            for (int j = 0; j < columnNamesInDataSpec.length; j++) {
                if (columnNamesInDataSpec[j].equals(columnName)) {
                    columnsDataSpecMapping[i] = j;
                    break;
                }
            }
        }
        return columnsDataSpecMapping;
    }

    private KNIME2DBTypeConverter[] getKnime2DBConverters(final DataTableSpec dataTableSpec, final int[] columnMapping,
        final KNIME2DBTypeConverterFactory[] converterFactories) {

        final int columnLength = columnMapping.length;
        final KNIME2DBTypeConverter[] converters = new KNIME2DBTypeConverter[columnLength];
        for (int i = 0; i < columnLength; i++) {
            final DataColumnSpec cspec = dataTableSpec.getColumnSpec(columnMapping[i]);
            converters[i] = converterFactories[i].getConverter(m_attributeValues, cspec.getType());
        }
        return converters;
    }

    private static KNIME2DBTypeConverterFactory[] getDefaultConverterFactoriesBy(final DataTableSpec dataTableSpec,
        final int[] columnMapping) {

        final int columnMappingLength = columnMapping.length;
        final KNIME2DBTypeConverterFactory[] converterFactories = new KNIME2DBTypeConverterFactory[columnMappingLength];
        final DBTypeConverterRegistry typeConverterRegistry = DefaultDBTypeConverterRegistry.getInstance();
        for (int i = 0; i < columnMappingLength; i++) {
            final DataColumnSpec cspec = dataTableSpec.getColumnSpec(columnMapping[i]);
            converterFactories[i] = typeConverterRegistry.getConverters(cspec.getType())[0];
        }
        return converterFactories;
    }

}
