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

package org.knime.database.agent.writer;

import java.sql.SQLType;
import java.util.List;

import org.knime.database.SQLCommand;
import org.knime.database.agent.writer.dml.DMLStatusListener;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;

/**
 * Container for all information to manipulate data in the DB.
 *
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 * @since 4.7
 */
public class ParameterizedWriteParameters extends WriterParameters {

    private final SQLCommand m_command;

    private String[] m_columns;

    /**
     * Constructs a {@link WriterParameters} object.
     *
     * @param command the {@link SQLCommand} that performs the manipulation in the database
     * @param columns the column names used in the query
     * @param uiParameters the {@link UIParameters} object
     * @param inputData the {@link InputData} object
     * @param knimeToExternal the configuration that contains the data type mapping rules
     * @param listeners {@link DMLStatusListener} that provides status information on a data manipulation operation
     */
    public ParameterizedWriteParameters(final SQLCommand command, final List<String> columns,
        final UIParameters uiParameters, final InputData inputData,
        final DataTypeMappingConfiguration<SQLType> knimeToExternal, final DMLStatusListener... listeners) {
        super(uiParameters, inputData, knimeToExternal, listeners);
        m_command = command;
        m_columns = columns.toArray(new String[0]);
    }

    /**
     * Getter for the {@link SQLCommand} that performs the manipulation in the database.
     *
     * @return the {@link SQLCommand} to execute
     */
    public SQLCommand getSQLCommand() {
        return m_command;
    }

    /**
     * Returns the column names.
     *
     * @return the column names
     */
    public String[] getColumns() {
        return m_columns;
    }

}
