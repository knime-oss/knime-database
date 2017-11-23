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

package org.knime.database.api.impl.writer;

import java.util.stream.IntStream;

import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.streamable.RowInput;
import org.knime.database.api.KNIMEDBProperties;
import org.knime.database.types.KNIME2DBTypeConverter;
import org.knime.database.types.KNIME2DBTypeConverterFactory;
import org.knime.database.types.registry.DBTypeConverterRegistry;

/**
 * This is a container for filling statements DBWriter.
 *
 * @author Mor Kalla, KNIME.com
 */
public class FillProperties {

    private DBTypeConverterRegistry m_dbTypeConverterRegistry;

    private KNIMEDBProperties m_knimeDbProps;

    private int[] m_columnMapping;

    private KNIME2DBTypeConverter[] m_knime2DBConverterArray;

    private RowInput m_rowInput;

    /**
     * Constructor for class ConverterProperties.
     *
     * @param dbTypeConverterRegistry
     * @param knimeDbProps
     * @param rowInput
     * @param columns
     */
    public FillProperties(final DBTypeConverterRegistry dbTypeConverterRegistry, final KNIMEDBProperties knimeDbProps,
        final RowInput rowInput, final String[] columns) {

        initCommonVariables(dbTypeConverterRegistry, knimeDbProps, rowInput);
        DataTableSpec dataTableSpec = m_rowInput.getDataTableSpec();
        m_columnMapping = getColumnsDataSpecMapping(columns, dataTableSpec);
        m_knime2DBConverterArray = getKnime2DBConverterArray(dataTableSpec, m_columnMapping);
    }

    /**
     * Constructor for class ConverterProperties.
     *
     * @param dbTypeConverterRegistry
     * @param knimeDbProps
     * @param rowInput
     */
    public FillProperties(final DBTypeConverterRegistry dbTypeConverterRegistry, final KNIMEDBProperties knimeDbProps,
        final RowInput rowInput) {

        initCommonVariables(dbTypeConverterRegistry, knimeDbProps, rowInput);
        DataTableSpec dataTableSpec = m_rowInput.getDataTableSpec();
        m_columnMapping = IntStream.range(0, dataTableSpec.getNumColumns()).toArray();
        m_knime2DBConverterArray = getKnime2DBConverterArray(dataTableSpec, m_columnMapping);
    }

    private void initCommonVariables(final DBTypeConverterRegistry dbTypeConverterRegistry,
        final KNIMEDBProperties knimeDbProps, final RowInput rowInput) {

        m_dbTypeConverterRegistry = dbTypeConverterRegistry;
        m_knimeDbProps = knimeDbProps;
        m_rowInput = rowInput;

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
    public KNIME2DBTypeConverter[] getKnime2DBConverterArray() {
        return m_knime2DBConverterArray;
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

    private KNIME2DBTypeConverterFactory[] getConverterFactoriesFromColumnMapping(final DataTableSpec dataTableSpec,
        final int[] columnMapping) {

        int columnMappingLength = columnMapping.length;
        KNIME2DBTypeConverterFactory[] knime2DBTypeConverterFactories =
            new KNIME2DBTypeConverterFactory[columnMappingLength];
        for (int i = 0; i < columnMappingLength; i++) {
            DataColumnSpec cspec = dataTableSpec.getColumnSpec(columnMapping[i]);
            //TODO decide if we using only the default
            knime2DBTypeConverterFactories[i] = m_dbTypeConverterRegistry.getConverters(cspec.getType())[0];
        }
        return knime2DBTypeConverterFactories;
    }

    private KNIME2DBTypeConverter[] getKnime2DBConverterArray(final DataTableSpec dataTableSpec,
        final int[] columnMapping) {

        KNIME2DBTypeConverterFactory[] knime2DBTypeConverterFactories =
            getConverterFactoriesFromColumnMapping(dataTableSpec, columnMapping);

        int columnLength = columnMapping.length;
        KNIME2DBTypeConverter[] knime2DBTypeConverters = new KNIME2DBTypeConverter[columnLength];
        for (int i = 0; i < columnLength; i++) {
            final DataColumnSpec cspec = dataTableSpec.getColumnSpec(columnMapping[i]);
            knime2DBTypeConverters[i] = knime2DBTypeConverterFactories[i].getConverter(m_knimeDbProps, cspec.getType());
        }
        return knime2DBTypeConverters;
    }

}
