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

package org.knime.database.agent.writer.impl;

import java.sql.SQLType;

import org.knime.core.data.convert.java.DataCellToJavaConverter;
import org.knime.core.data.convert.map.CellValueConsumer;
import org.knime.core.data.convert.map.ConsumptionPath;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.streamable.RowInput;
import org.knime.database.agent.impl.DataRowMappingConfiguration;
import org.knime.database.datatype.mapping.DBDestination;
import org.knime.database.datatype.mapping.DBParameters;
import org.knime.database.datatype.mapping.DBSource;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;

/**
 * This is a container for filling statements DBWriter.
 *
 * @author Mor Kalla
 */
public class FillProperties extends DataRowMappingConfiguration {

    private final RowInput m_rowInput;

    private final long m_rowCount;

    private final DataCellToJavaConverter<?, ?>[] m_converters;

    private final CellValueConsumer<DBDestination, Object, DBParameters<DBDestination, DBSource>>[] m_consumers;

    /**
     * Constructs a {@link FillProperties} object.
     *
     * @param rowInput {@link RowInput} object
     * @param rowCount the size of the rows
     * @param columns the columns to work with
     * @param knimeToExternal the configuration that contains the data type mapping rules
     * @throws InvalidSettingsException if there is no data type mapping for any of the parameter columns
     */
    @SuppressWarnings("unchecked")
    public FillProperties(final RowInput rowInput, final long rowCount, final String[] columns,
        final DataTypeMappingConfiguration<SQLType> knimeToExternal) throws InvalidSettingsException {
        super(rowInput.getDataTableSpec(), columns, knimeToExternal);
        m_rowInput = rowInput;
        m_rowCount = rowCount;
        final ConsumptionPath[] consumptionPaths = getConsumptionPaths();
        final int mappingLength = consumptionPaths.length;
        m_converters = new DataCellToJavaConverter[mappingLength];
        m_consumers = new CellValueConsumer[mappingLength];
        for (int i = 0; i < mappingLength; i++) {
            final ConsumptionPath consumptionPath = consumptionPaths[i];
            m_converters[i] = consumptionPath.m_converterFactory.create();
            m_consumers[i] = (CellValueConsumer<DBDestination, Object, DBParameters<DBDestination, DBSource>>)
                    consumptionPath.m_consumerFactory.create();
        }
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

    /**
     * The data type mapping {@link CellValueConsumer} to use.
     * @return the consumers
     */
    public CellValueConsumer<DBDestination, Object, DBParameters<DBDestination, DBSource>>[] getConsumers() {
        return m_consumers;
    }

    /**
     * The data type mapping {@link DataCellToJavaConverter} to use.
     * @return the converters
     */
    public DataCellToJavaConverter<?, ?>[] getConverters() {
        return m_converters;
    }

}
