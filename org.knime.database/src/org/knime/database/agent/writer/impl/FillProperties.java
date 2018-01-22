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
import org.knime.database.KNIMEDBProperties;
import org.knime.database.datatype.converter.KNIME2DBTypeConverter;
import org.knime.database.datatype.converter.KNIME2DBTypeConverterFactory;
import org.knime.database.datatype.converter.registry.DBTypeConverterRegistry;

/**
 * This is a container for filling statements DBWriter.
 *
 * @author Mor Kalla, KNIME.com
 */
public class FillProperties {

    private final DBTypeConverterRegistry m_typeConverterRegistry;

    private final KNIMEDBProperties m_knimeDbProps;

    private final int[] m_columnMapping;

    private final KNIME2DBTypeConverter[] m_knime2DBConverters;

    private final RowInput m_rowInput;

    /**
     * Default Constructor for class ConverterProperties
     *
     * @param typeConverterRegistry
     * @param knimeDbProps
     * @param rowInput
     */
    public FillProperties(final DBTypeConverterRegistry typeConverterRegistry, final KNIMEDBProperties knimeDbProps,
        final RowInput rowInput) {
        this(typeConverterRegistry, knimeDbProps, rowInput, Optional.empty(), Optional.empty());
    }

    /**
     * Constructor for class ConverterProperties.
     *
     * @param typeConverterRegistry
     * @param knimeDbProps
     * @param rowInput
     * @param columns
     * @param converterFactories
     */
    public FillProperties(final DBTypeConverterRegistry typeConverterRegistry, final KNIMEDBProperties knimeDbProps,
        final RowInput rowInput, final Optional<String[]> columns,
        final Optional<KNIME2DBTypeConverterFactory[]> converterFactories) {

        m_typeConverterRegistry = typeConverterRegistry;
        m_knimeDbProps = knimeDbProps;
        m_rowInput = rowInput;
        DataTableSpec dataTableSpec = m_rowInput.getDataTableSpec();
        m_columnMapping = columns.isPresent() ? getColumnsDataSpecMapping(columns.get(), dataTableSpec)
            : IntStream.range(0, dataTableSpec.getNumColumns()).toArray();
        m_knime2DBConverters = getKnime2DBConverters(dataTableSpec, m_columnMapping,
            converterFactories.orElseGet(() -> getDefaultConverterFactoriesBy(dataTableSpec, m_columnMapping)));
    }

    /**
     * @return the columnMapping
     */
    public int[] getColumnMapping() {
        return m_columnMapping;
    }

    /**
     * @return the knime2DBConverterArray
     */
    public KNIME2DBTypeConverter[] getKnime2DBConverters() {
        return m_knime2DBConverters;
    }

    /**
     * @return the rowInput
     */
    public RowInput getRowInput() {
        return m_rowInput;
    }

    private int[] getColumnsDataSpecMapping(final String[] columns, final DataTableSpec dataTableSpec) {
        int columnsLength = columns.length;
        int[] columnsDataSpecMapping = new int[columnsLength];
        String[] columnNamesInDataSpec = dataTableSpec.getColumnNames();

        for (int i = 0; i < columnsLength; i++) {
            String columnName = columns[i];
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

        int columnLength = columnMapping.length;
        KNIME2DBTypeConverter[] converters = new KNIME2DBTypeConverter[columnLength];
        for (int i = 0; i < columnLength; i++) {
            final DataColumnSpec cspec = dataTableSpec.getColumnSpec(columnMapping[i]);
            converters[i] = converterFactories[i].getConverter(m_knimeDbProps, cspec.getType());
        }
        return converters;
    }

    private KNIME2DBTypeConverterFactory[] getDefaultConverterFactoriesBy(final DataTableSpec dataTableSpec,
        final int[] columnMapping) {

        int columnMappingLength = columnMapping.length;
        KNIME2DBTypeConverterFactory[] converterFactories = new KNIME2DBTypeConverterFactory[columnMappingLength];
        for (int i = 0; i < columnMappingLength; i++) {
            DataColumnSpec cspec = dataTableSpec.getColumnSpec(columnMapping[i]);
            converterFactories[i] = m_typeConverterRegistry.getConverters(cspec.getType())[0];
        }
        return converterFactories;
    }

}
