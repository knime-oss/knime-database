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
 *   2018. febr. 15. (Mor_Kalla): created
 */
package org.knime.database.node.util;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;

import org.knime.core.data.DataType;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.database.datatype.converter.KNIME2DBTypeConverterFactory;
import org.knime.database.datatype.converter.registry.DBTypeConverterRegistry;
import org.knime.database.node.component.typeconverter.TypeConverterTableRow;
import org.knime.database.node.component.typeconverter.datatype.SettingsModelDataToSQLTypeConverter;

/**
 * Helper to get the right converters based on UI selections.
 *
 * @author Mor_Kalla
 */
public final class ConverterUIHelper {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(ConverterUIHelper.class);

    private ConverterUIHelper() {
        throw new UnsupportedOperationException();
    }

    /**
     * @param typeConverter
     * @param dbTypeConverterRegistry
     * @return converter array based on the registered converter factories from UI
     * @throws InvalidSettingsException
     */
    public static KNIME2DBTypeConverterFactory[] getConverters(final SettingsModelDataToSQLTypeConverter typeConverter,
        final DBTypeConverterRegistry dbTypeConverterRegistry) throws InvalidSettingsException {

        final List<KNIME2DBTypeConverterFactory> converters = new ArrayList<>();

        final List<TypeConverterTableRow<DataType>> rows = typeConverter.getRows();
        for (TypeConverterTableRow<DataType> row : rows) {
            final String converterId = row.getTypeConverterId();

            final Optional<KNIME2DBTypeConverterFactory> converter =
                dbTypeConverterRegistry.getKNIME2DBConverter(converterId);

            if (!converter.isPresent()) {
                LOGGER.warn(
                    String.format("Converter [%s] doesn't exists. It's replaced with the default one.", converter));
                converters.add(dbTypeConverterRegistry.getKnime2DBDefaultConverter(row.getType().getRawValue()));
            } else {
                converters.add(converter.get());
            }
        }

        return converters.toArray(new KNIME2DBTypeConverterFactory[converters.size()]);
    }

    private static HashMap<String, KNIME2DBTypeConverterFactory> getConverterMap(
        final SettingsModelDataToSQLTypeConverter typeConverter, final DBTypeConverterRegistry dbTypeConverterRegistry)
        throws InvalidSettingsException {
        final List<TypeConverterTableRow<DataType>> rows = typeConverter.getRows();
        final HashMap<String, KNIME2DBTypeConverterFactory> converters = new HashMap<>();
        for (TypeConverterTableRow<DataType> row : rows) {
            final String converterId = row.getTypeConverterId();
            final String columnName = row.getName();

            final Optional<KNIME2DBTypeConverterFactory> converter =
                dbTypeConverterRegistry.getKNIME2DBConverter(converterId);

            if (!converter.isPresent()) {
                LOGGER.warn(
                    String.format("Converter [%s] doesn't exists. It's replaced with the default one.", converter));
                converters.put(columnName,
                    dbTypeConverterRegistry.getKnime2DBDefaultConverter(row.getType().getRawValue()));
            } else {
                converters.put(columnName, converter.get());
            }
        }
        return converters;
    }

    /**
     * @param typeConverter
     * @param dbTypeConverterRegistry
     * @param columns selected columns on the UI
     * @return get the converters back based on where and set column selection
     * @throws InvalidSettingsException
     */
    public static KNIME2DBTypeConverterFactory[] getConvertersForColumns(
        final SettingsModelDataToSQLTypeConverter typeConverter, final DBTypeConverterRegistry dbTypeConverterRegistry,
        final String[] columns) throws InvalidSettingsException {
        final HashMap<String, KNIME2DBTypeConverterFactory> converterMap =
            getConverterMap(typeConverter, dbTypeConverterRegistry);
        return Arrays.stream(columns).map(c -> converterMap.get(c)).toArray(KNIME2DBTypeConverterFactory[]::new);
    }

}
