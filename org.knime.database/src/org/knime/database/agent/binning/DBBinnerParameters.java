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

import org.knime.core.data.DataTableSpec;
import org.knime.core.node.port.pmml.PMMLPortObject;
import org.knime.database.SQLQuery;

/**
 * This class contains parameters for {@link DBBinner} agent.
 *
 * @author Mor Kalla
 */
public class DBBinnerParameters {

    private final SQLQuery m_query;

    private final String[] m_binnedCols;

    private final String[] m_additionalCols;

    private final DataTableSpec m_dataTableSpec;

    private final PMMLPortObject m_pmmlPortObject;

    /**
     * Constructs a {@link DBBinnerParameters} object.
     *
     * @param query the input {@link SQLQuery} object
     * @param binnedCols names of columns that are binned
     * @param additionalCols names of columns that are not binned but should be selected
     * @param pmmlPortObject output {@link PMMLPortObject} from the node
     * @param dataTableSpec input {@link DataTableSpec} from the node
     */
    public DBBinnerParameters(final SQLQuery query, final String[] binnedCols, final String[] additionalCols,
        final DataTableSpec dataTableSpec, final PMMLPortObject pmmlPortObject) {
        m_query = query;
        m_binnedCols = binnedCols;
        m_additionalCols = additionalCols;
        m_pmmlPortObject = pmmlPortObject;
        m_dataTableSpec = dataTableSpec;
    }

    /**
     * Gets the SQL query.
     *
     * @return the {@link SQLQuery} object
     */
    public SQLQuery getQuery() {
        return m_query;
    }

    /**
     * Gets the names of binned columns.
     *
     * @return the binned column names
     */
    public String[] getBinnedCols() {
        return m_binnedCols;
    }

    /**
     * Gets the selected but not binned columns.
     *
     * @return the additional columns
     */
    public String[] getAdditionalCols() {
        return m_additionalCols;
    }

    /**
     * Gets the data table spec object.
     *
     * @return the {@link DataTableSpec} object
     */
    public DataTableSpec getDataTableSpec() {
        return m_dataTableSpec;
    }

    /**
     * Gets the pmml port object.
     *
     * @return the {@link PMMLPortObject} object
     */
    public PMMLPortObject getPmmlPortObject() {
        return m_pmmlPortObject;
    }

}
