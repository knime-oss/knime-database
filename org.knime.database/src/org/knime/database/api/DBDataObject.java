/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME GmbH, Konstanz, Germany
 *  Website: http://www.knime.org; Email: contact@knime.org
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
 *  KNIME and ECLIPSE being a combined program, KNIME GMBH herewith grants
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
 *   Sep 22, 2017 (Tobias): created
 */
package org.knime.database.api;

import org.knime.core.data.DataTableSpec;
import org.knime.database.metadata.model.DBColumnContainer;

/**
 * Container that describes a data object in the DB such as a table or a SQl queryDBDataObject.
 *
 * @author Tobias Koetter, KNIME
 */
public class DBDataObject {

    private final SQLQuery m_query;
    private final DataTableSpec m_knimeSpec;
    private final DBColumnContainer m_dbSpec;

    /**
     * @param query {@link SQLQuery}
     * @param knimeSpec {@link DataTableSpec}
     * @param dbSpec {@link DBColumnContainer}
     *
     */
    public DBDataObject(final SQLQuery query, final DataTableSpec knimeSpec, final DBColumnContainer dbSpec) {
        m_query = query;
        m_knimeSpec = knimeSpec;
        m_dbSpec = dbSpec;
    }

    /**
     * @return the {@link SQLQuery} of this {@link DBDataObject}
     */
    public SQLQuery getQuery() {
        return m_query;
    }

    /**
     * @return the KNIME {@link DataTableSpec} that represents the result of the query
     * @see #getQuery()
     */
    public DataTableSpec getKNIMETableSpec() {
        return m_knimeSpec;
    }

    /**
     * @return the {@link DBColumnContainer} that represents the result of the query
     */
    DBColumnContainer getDBTableSpec() {
        //TK_TODO: We should replace the DBColumnContainer with a new interface e.g. DBDataObjectSpec also see DBRowOutput class
        return m_dbSpec;
    }

}
