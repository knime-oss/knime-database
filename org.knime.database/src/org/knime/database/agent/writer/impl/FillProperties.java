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
 */

package org.knime.database.agent.writer.impl;

import static org.knime.core.data.convert.map.MappingFramework.createMapper;

import java.sql.SQLType;

import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.convert.map.KnimeToExternalMapper;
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

    private final KnimeToExternalMapper<DBDestination, DBParameters<DBDestination, DBSource>> m_knimeToExternalMapper;

    private final RowInput m_rowInput;

    private final long m_rowCount;

    /**
     * {@link Pair} for column mapping consisting of the column name and a flag which indicates whether the column is a
     * where column or not.
     */
    private final Pair<String, Boolean>[] m_columnMapping;

    private final boolean m_checkMissing;

    /**
     * Constructs a {@link FillProperties} object.
     *
     * @param rowInput {@link RowInput} object
     * @param rowCount the size of the rows
     * @param columns the columns to work with
     * @param knimeToExternal the configuration that contains the data type mapping rules
     * @throws InvalidSettingsException if there is no data type mapping for any of the parameter columns
     */
    public FillProperties(final RowInput rowInput, final long rowCount, final String[] columns,
        final DataTypeMappingConfiguration<SQLType> knimeToExternal) throws InvalidSettingsException {
        super(rowInput.getDataTableSpec(), columns, knimeToExternal);
        m_rowInput = rowInput;
        m_rowCount = rowCount;
        m_knimeToExternalMapper = createMapper(getConsumptionPaths());
        m_columnMapping =
            columns == null ? getColumnMapping(rowInput.getDataTableSpec()) : getColumnMapping(columns, false);
        m_checkMissing = false;
    }

    /**
     * Constructs a {@link FillProperties} object.
     *
     * @param rowInput {@link RowInput} object
     * @param rowCount the size of the rows
     * @param setColumns the columns to set
     * @param whereColumns the where columns
     * @param checkMissing flag whether missing values should be checked for where columns
     * @param knimeToExternal the configuration that contains the data type mapping rules
     * @throws InvalidSettingsException if there is no data type mapping for any of the parameter columns
     * @since 4.5
     */
    public FillProperties(final RowInput rowInput, final long rowCount, final String[] setColumns,
        final String[] whereColumns, final boolean checkMissing,
        final DataTypeMappingConfiguration<SQLType> knimeToExternal)
        throws InvalidSettingsException {
        super(rowInput.getDataTableSpec(), ArrayUtils.addAll(setColumns, whereColumns), knimeToExternal);
        m_rowInput = rowInput;
        m_rowCount = rowCount;
        m_knimeToExternalMapper = createMapper(getConsumptionPaths());
        final Pair<String, Boolean>[] setPairs = getColumnMapping(setColumns, false);
        final Pair<String, Boolean>[] wherePairs = getColumnMapping(whereColumns, true);
        m_columnMapping = ArrayUtils.addAll(setPairs, wherePairs);
        m_checkMissing = checkMissing;
    }

    /**
     * Maps the column names to a {@link Pair} array consisting of of column name and a flag indicating whether this
     * column is a where column or not as values.
     *
     * @param columns the column names
     * @param isWhereColumn flag indicating whether this column is a where column or not
     * @return the column mapping
     */
    @SuppressWarnings("unchecked")
    private static Pair<String, Boolean>[] getColumnMapping(final String[] columns, final boolean isWhereColumn) {
        if (columns != null) {
            final Pair<String, Boolean>[] pairs = new Pair[columns.length];
            for (int i = 0; i < columns.length; i++) {
                final String columnName = columns[i];
                pairs[i] = Pair.of(columnName, isWhereColumn);
            }
            return pairs;
        } else {
            return new Pair[0];
        }
    }

    /**
     * Returns the column mapping as it is in the input table.
     *
     * @param dataTableSpec the {@link DataTableSpec}
     * @return the column mapping
     */
    private static Pair<String, Boolean>[] getColumnMapping(final DataTableSpec dataTableSpec) {
        final int numColumns = dataTableSpec.getNumColumns();
        @SuppressWarnings("unchecked")
        final Pair<String, Boolean>[] pairs = new Pair[dataTableSpec.getNumColumns()];
        for (int i = 0; i < numColumns; i++) {
            pairs[i] = Pair.of(dataTableSpec.getColumnSpec(i).getName(), false);

        }
        return pairs;
    }

    /**
     * Gets the executor of consumption and KNIME to database type mapping operations.
     *
     * @return a {@link KnimeToExternalMapper} object.
     */
    public KnimeToExternalMapper<DBDestination, DBParameters<DBDestination, DBSource>> getKnimeToExternalMapper() {
        return m_knimeToExternalMapper;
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
     * Returns a {@link Pair} array consisting of column name and a flag which indicates whether it is a where column or
     * not.
     *
     * @return Returns a {@link Pair} array consisting of column name and a flag which indicates whether it is a where
     *         column or not
     * @since 4.5
     * @see #checkMissing()
     */
    public Pair<String, Boolean>[] getColumnMapping() {
        return m_columnMapping;
    }

    /**
     * Returns <code>true</code> if a missing check should be performed for where columns otherwise <code>false</code>.
     *
     * @return <code>true</code> if a missing check should be performed for where columns
     * @since 4.5
     * @see #getColumnMapping()
     */
    public boolean checkMissing() {
        return m_checkMissing;
    }

}
