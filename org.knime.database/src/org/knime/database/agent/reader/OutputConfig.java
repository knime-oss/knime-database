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

package org.knime.database.agent.reader;

import static java.util.Objects.requireNonNull;

import org.knime.core.data.DataTableSpec;
import org.knime.core.data.container.CellFactory;
import org.knime.core.data.convert.map.ProductionPath;
import org.knime.core.data.filestore.FileStoreFactory;
import org.knime.database.DBTableSpec;
import org.knime.database.SQLQuery;

/**
 * An output data configuration for the {@code ParameterizedReader}.
 *
 * @author Viktor Buria
 */
public class OutputConfig {

    private final SQLQuery m_query;

    private final DataTableSpec m_outputDataSpec;

    private final DBTableSpec m_dbTableSpec;

    private final ProductionPath[] m_productionPaths;

    private final FileStoreFactoryCreator m_fileStoreFactory;

    /**
     * Constructs an output data configuration.
     *
     * @param fileStoreFactory {@link FileStoreFactoryCreator} which may be used for creating {@link CellFactory}s.
     * @param query the {@link SQLQuery} object
     * @param outputDataSpec the input data specification
     * @param dbTableSpec the database table specification
     * @param productionPaths the production paths for the results obtained from the database
     */
    public OutputConfig(final FileStoreFactoryCreator fileStoreFactory, final SQLQuery query,
        final DataTableSpec outputDataSpec, final DBTableSpec dbTableSpec, final ProductionPath[] productionPaths) {
        m_fileStoreFactory = fileStoreFactory;
        m_query = requireNonNull(query, "query");
        m_outputDataSpec = requireNonNull(outputDataSpec, "outputDataSpec");
        m_dbTableSpec = requireNonNull(dbTableSpec, "dbTableSpec");
        m_productionPaths = requireNonNull(productionPaths, "productionPaths");
    }

    /**
     * Returns the fileStoreFactory {@link FileStoreFactory} which may be used for creating {@link CellFactory}s.
     *
     * @return the fileStoreFactory
     */
    public FileStoreFactoryCreator getFileStoreFactoryCreator() {
        return m_fileStoreFactory;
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
     * Gets the database table specification.
     *
     * @return the database table specification
     */
    public DBTableSpec getDBTableSpec() {
        return m_dbTableSpec;
    }

    /**
     * Gets the production paths for the results obtained from the database.
     *
     * @return an array of consumption paths.
     */
    public ProductionPath[] getProductionPaths() {
        return m_productionPaths;
    }

}
