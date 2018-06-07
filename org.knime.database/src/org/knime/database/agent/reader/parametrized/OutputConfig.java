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
 *   Mar 22, 2018 (Viktor_Buria): created
 */
package org.knime.database.agent.reader.parametrized;

import java.util.Objects;

import org.knime.core.data.DataTableSpec;
import org.knime.database.SQLQuery;
import org.knime.database.datatype.converter.DB2KNIMETypeConverterFactory;
import org.knime.database.model.DBColumn;

/**
 * An output data configuration for the {@code ParametrizedReader}.
 *
 * @author Viktor Buria
 */
public class OutputConfig {

    private final SQLQuery m_query;

    private final DataTableSpec m_outputDataSpec;

    private final DBColumn[] m_dbColumns;

    private final DB2KNIMETypeConverterFactory[] m_converterFactories;

    /**
     * Constructs an oputput data configuration.
     *
     * @param query the {@link SQLQuery} object
     * @param outputDataSpec the input data specification
     * @param dbColumns the array of database columns
     * @param convertersFactories the array of database to KNIME type converter factories
     */
    public OutputConfig(final SQLQuery query, final DataTableSpec outputDataSpec, final DBColumn[] dbColumns,
        final DB2KNIMETypeConverterFactory[] convertersFactories) {
        m_query = Objects.requireNonNull(query, "query");
        m_outputDataSpec = Objects.requireNonNull(outputDataSpec, "outputDataSpec");
        m_dbColumns = Objects.requireNonNull(dbColumns, "dbColumns");
        m_converterFactories = Objects.requireNonNull(convertersFactories, "convertersFactories");
    }

    /**
     * Gets the query.
     *
     * @return the input {@link SQLQuery} object
     */
    public SQLQuery getQuery() {
        return m_query;
    }

    /**
     * Gets the output data specification.
     *
     * @return the output data specification
     */
    public DataTableSpec getOutputDataSpec() {
        return m_outputDataSpec;
    }

    /**
     * Gets the DB columns.
     *
     * @return the array of database columns
     */
    public DBColumn[] getDBColumns() {
        return m_dbColumns;
    }

    /**
     * Gets the converter factories.
     *
     * @return the array of database to KNIME type converter factories
     */
    public DB2KNIMETypeConverterFactory[] getConverterFactories() {
        return m_converterFactories;
    }

}
