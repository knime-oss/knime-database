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
 *   Jun 6, 2017 (oole): created
 */
package org.knime.database.connectors.athena.utility;

import java.sql.ResultSet;
import java.sql.SQLException;

import org.knime.core.data.DataCell;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.data.blob.BinaryObjectCellFactory;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.port.database.DatabaseConnectionSettings;
import org.knime.core.node.port.database.reader.DBRowIteratorImpl;

/**
 * The extended {@link DBRowIteratorImpl} for Amazon Athena. Fixes the fact that getNString(..) is not supported by
 * the Amazon Athena JDBC driver.
 *
 * @author Ole Ostergaard, KNIME.com
 */
public class AthenaRowIterator extends DBRowIteratorImpl {

    /**
     * Constructor.
     *
     * @param spec The tablespecs
     * @param conn The connection settings
     * @param blobFactory the blob factory
     * @param result the resultset
     * @param useDbRowId whether or not to use the db row id
     */
    protected AthenaRowIterator(final DataTableSpec spec, final DatabaseConnectionSettings conn,
        final BinaryObjectCellFactory blobFactory, final ResultSet result, final boolean useDbRowId) {
        super(spec, conn, blobFactory, result, useDbRowId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected DataCell readNString(final int i) throws SQLException {
        String str = m_result.getString(i + 1);
        if (wasNull() || str == null) {
            return DataType.getMissingCell();
        } else {
            return new StringCell(str);
        }
    }

}
