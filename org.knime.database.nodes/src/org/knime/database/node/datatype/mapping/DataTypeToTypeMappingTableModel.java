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
 *   May 31, 2018 (Noemi_Balassa): created
 */
package org.knime.database.node.datatype.mapping;

import java.util.Objects;

import javax.swing.table.TableModel;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.data.DataType;
import org.knime.core.data.convert.map.ConsumptionPath;
import org.knime.core.data.convert.map.ProductionPath;
import org.knime.core.node.InvalidSettingsException;
import org.knime.database.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.database.datatype.mapping.DataTypeMappingDirection;

/**
 * {@link TableModel} implementation for tables that contain data-type-to-data-type mappings.
 *
 * @param <X> the type whose instances describe the external data types.
 * @author Noemi Balassa
 */
public abstract class DataTypeToTypeMappingTableModel<X> extends DataTypeMappingTableModel<X> {

    private static final long serialVersionUID = -8158308888664271752L;

    /**
     * Constructs a {@link DataTypeToTypeMappingTableModel}.
     *
     * @param mappingDirection the direction of the data type mapping.
     * @param externalTypeColumnName the name for the column that contains external types.
     */
    public DataTypeToTypeMappingTableModel(final DataTypeMappingDirection mappingDirection,
        final String externalTypeColumnName) {
        super(mappingDirection,
            Objects.requireNonNull(mappingDirection, "mappingDirection") == DataTypeMappingDirection.EXTERNAL_TO_KNIME
                ? externalTypeColumnName : COLUMN_NAME_KNIME_TYPE,
            COLUMN_NAME_MAPPING);
    }

    @Override
    void addRowsFrom(final DataTypeMappingConfiguration<X> configuration) {
        configuration.getTypeRules().forEach(this::addRow);
    }

    @Override
    void addRule(final DataTypeMappingTableRowModel row, final DataTypeMappingConfiguration<X> configuration)
        throws InvalidSettingsException {
        if (geDataTypeMappingDirection() == DataTypeMappingDirection.EXTERNAL_TO_KNIME) {
            final String externalTypeValue = (String)row.getValueAt(0);
            if (StringUtils.isBlank(externalTypeValue)) {
                throw new InvalidSettingsException(getColumnName(0) + " must not be empty.");
            }
            final ProductionPathCellValue cellValue = (ProductionPathCellValue)row.getValueAt(1);
            if (cellValue == ProductionPathCellValue.EMPTY) {
                throw new InvalidSettingsException(getColumnName(1) + " must not be empty.");
            }
            final ProductionPath productionPath = cellValue.getProductionPath();
            if (productionPath == null) {
                throw new InvalidSettingsException(getColumnName(1) + " contains invalid value.");
            }
            configuration.addRule(productionPath);
        } else {
            final DataTypeCellValue dataTypeValue = (DataTypeCellValue)row.getValueAt(0);
            if (dataTypeValue == DataTypeCellValue.EMPTY) {
                throw new InvalidSettingsException(getColumnName(0) + " must not be empty.");
            }
            final DataType knimeType = dataTypeValue.getDataType();
            final ConsumptionPathCellValue cellValue = (ConsumptionPathCellValue)row.getValueAt(1);
            if (cellValue == ConsumptionPathCellValue.EMPTY) {
                throw new InvalidSettingsException(getColumnName(1) + " must not be empty.");
            }
            final ConsumptionPath consumptionPath = cellValue.getConsumptionPath();
            if (consumptionPath == null) {
                throw new InvalidSettingsException(getColumnName(1) + " contains invalid value.");
            }
            configuration.addRule(knimeType, consumptionPath);
        }
    }

}
