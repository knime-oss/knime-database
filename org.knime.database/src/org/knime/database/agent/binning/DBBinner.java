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
 *   May 17, 2018 (Mor Kalla): created
 */
package org.knime.database.agent.binning;

import java.io.IOException;
import java.sql.SQLException;
import java.sql.SQLType;
import java.util.Map;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.util.Pair;
import org.knime.database.SQLQuery;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;

/**
 * Database agent for database binner nodes.
 *
 * @author Mor Kalla
 */
public interface DBBinner {

    /**
     * Creates the binned statement.
     *
     * @param parameters {@link DBBinnerParameters} object
     * @return the {@link SQLQuery} object.
     * @throws InvalidSettingsException if settings are invalid
     */
    SQLQuery createBinnerQuery(DBBinnerParameters parameters) throws InvalidSettingsException;

    /**
     * Gets the Max and Min map for included columns.
     *
     * @param exec the {@link ExecutionMonitor} from the node
     * @param query the input {@link SQLQuery} object
     * @param includeCols the included columns
     * @param dataTypeMappingConfiguration the configuration that contains the data type mapping rules
     * @return the map of maxs and mins from database for included columns
     * @throws CanceledExecutionException if the user cancels the execution
     * @throws InvalidSettingsException if there is no data type mapping for any of the result columns
     * @throws SQLException if something happens while reading from database
     * @throws IOException if an I/O error occurs
     */
    Map<String, Pair<Double, Double>> createBinnerMaxMinMap(ExecutionMonitor exec, SQLQuery query, String[] includeCols,
        DataTypeMappingConfiguration<SQLType> dataTypeMappingConfiguration)
        throws CanceledExecutionException, InvalidSettingsException, SQLException, IOException;

}
