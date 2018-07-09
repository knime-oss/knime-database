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
 *   Jun 07, 2018 (Noemi_Balassa): created
 */
package org.knime.database.node.datatype.mapping;

import java.util.Collections;
import java.util.List;

import javax.swing.table.TableModel;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.data.convert.ConverterFactory;
import org.knime.core.data.convert.datacell.JavaToDataCellConverterFactory;
import org.knime.core.data.convert.map.CellValueConsumerFactory;
import org.knime.core.node.InvalidSettingsException;
import org.knime.database.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.database.datatype.mapping.DataTypeMappingDirection;

/**
 * {@link TableModel} implementation for tables that contain name-to-data-type mappings.
 *
 * @param <X> the type whose instances describe the external data types.
 * @author Noemi Balassa
 */
public abstract class NameToDataTypeMappingTableModel<X> extends DataTypeMappingTableModel<X> {

    /**
     * The name for columns that contain column name literals or patterns.
     */
    public static final String COLUMN_NAME_COLUMN_NAME = "Column Name";

    /**
     * The name for columns that contain check boxes for indicating whether another column contains a regular expression
     * or not.
     */
    public static final String COLUMN_NAME_REGEX = "Regex";

    /**
     * An unmodifiable list that contains only the empty converter factory cell value.
     */
    public static final List<ConverterFactoryCellValue> VALUES_EMPTY_CONVERTER_FACTORY_ONLY =
        Collections.singletonList(ConverterFactoryCellValue.EMPTY);

    private static final long serialVersionUID = 1200558125504727245L;

    private static final int COLUMN_INDEX_REGEX = 1;

    /**
     * Constructs a {@link NameToDataTypeMappingTableModel}.
     *
     * @param mappingDirection the direction of the data type mapping.
     */
    public NameToDataTypeMappingTableModel(final DataTypeMappingDirection mappingDirection) {
        super(mappingDirection, COLUMN_NAME_COLUMN_NAME, COLUMN_NAME_REGEX, COLUMN_NAME_MAPPING);
    }

    @Override
    public Class<?> getColumnClass(final int columnIndex) {
        if (COLUMN_INDEX_REGEX == columnIndex) {
            return Boolean.class;
        }
        return super.getColumnClass(columnIndex);
    }

    @Override
    public boolean isCustomValueAllowed(final int rowIndex, final int columnIndex) {
        return columnIndex == 0 || columnIndex == 1;
    }

    @Override
    void addRowsFrom(final DataTypeMappingConfiguration<X> configuration) {
        configuration.getNameRules().forEach(this::addRow);
    }

    @Override
    void addRule(final DataTypeMappingTableRowModel row, final DataTypeMappingConfiguration<X> configuration)
        throws InvalidSettingsException {
        final String columnName = (String)row.getValueAt(0);
        if (StringUtils.isBlank(columnName)) {
            throw new InvalidSettingsException(getColumnName(0) + " must not be empty.");
        }
        final ConverterFactoryCellValue cellValue = (ConverterFactoryCellValue)row.getValueAt(2);
        if (cellValue == ConverterFactoryCellValue.EMPTY) {
            throw new InvalidSettingsException(getColumnName(2) + " must not be empty.");
        }
        final ConverterFactory<Class<?>, ?> factory = cellValue.getFactory();
        if (factory == null) {
            throw new InvalidSettingsException(getColumnName(2) + " contains invalid value.");
        }
        if (geDataTypeMappingDirection() == DataTypeMappingDirection.EXTERNAL_TO_KNIME) {
            configuration.addRule(columnName, (Boolean)row.getValueAt(1), (JavaToDataCellConverterFactory<?>)factory);
        } else {
            @SuppressWarnings("unchecked") // The row must be populated accordingly.
            final CellValueConsumerFactory<?, ?, X, ?> consumerFactory = (CellValueConsumerFactory<?, ?, X, ?>)factory;
            configuration.addRule(columnName, (Boolean)row.getValueAt(1), consumerFactory);
        }
    }

    /**
     * Gets the index of the regular expression indicator column.
     *
     * @return a column index; {@code -1} if there is no regular expression indicator column in this table.
     */
    int getRegexColumnIndex() {
        return COLUMN_INDEX_REGEX;
    }

}
