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
 *   Sep 21, 2017 (Tobias): created
 */
package org.knime.database.agent.writer;

import java.sql.SQLType;

import org.knime.database.agent.writer.dml.DMLStatusListener;
import org.knime.database.datatype.mapping.DefaultDBTypeMappingRegistry;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;

/**
 * Container for all information to update data in the DB.
 *
 * @author Mor Kalla
 */
public class UpdateParameters extends WriterParameters {

    private String[] m_setColumns;

    private String[] m_whereColumns;

    /**
     * Constructs a {@link UpdateParameters} object with empty converters.
     *
     * @param uiParameters the {@link UIParameters} object
     * @param inputData the {@link InputData} object
     * @param setColumns the set columns for the update statement
     * @param whereColumns the where columns for the update statement
     * @param listeners the {@link DMLStatusListener} that provide status information on a data manipulation operation
     */
    public UpdateParameters(final UIParameters uiParameters, final InputData inputData, final String[] setColumns,
        final String[] whereColumns, final DMLStatusListener... listeners) {
        super(uiParameters, inputData,
            DefaultDBTypeMappingRegistry.getInstance().newDefaultKnimeToExternalMappingConfiguration(), listeners);
        m_setColumns = setColumns;
        m_whereColumns = whereColumns;
    }

    /**
     * Constructs a {@link UpdateParameters} object.
     *
     * @param uiParameters the {@link UIParameters} object
     * @param inputData the {@link InputData} object
     * @param setColumns the set columns for the update statement
     * @param whereColumns the where columns for the update statement
     * @param dataTypeMappingConfiguration the configuration that contains the data type mapping rules
     * @param listeners the {@link DMLStatusListener} that provides status information on a data manipulation operation
     */
    public UpdateParameters(final UIParameters uiParameters, final InputData inputData, final String[] setColumns,
        final String[] whereColumns, final DataTypeMappingConfiguration<SQLType> dataTypeMappingConfiguration,
        final DMLStatusListener... listeners) {
        super(uiParameters, inputData, dataTypeMappingConfiguration, listeners);
        m_setColumns = setColumns;
        m_whereColumns = whereColumns;
    }

    /**
     * Gets the set columns for the update statement.
     *
     * @return the name of the columns that should be used in the SET part of the statement e.g. to identify the rows to
     *         update
     */
    public String[] setColumns() {
        return m_setColumns;
    }

    /**
     * Gets the where columns for the update statement.
     *
     * @return the name of the columns that should be used in the WHERE part of the statement e.g. to identify the rows
     *         to update
     */
    public String[] whereColumns() {
        return m_whereColumns;
    }

}
