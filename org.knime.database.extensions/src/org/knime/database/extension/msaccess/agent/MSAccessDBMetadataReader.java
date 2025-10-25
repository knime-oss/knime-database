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

package org.knime.database.extension.msaccess.agent;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.agent.metadata.impl.DefaultDBMetadataReader;
import org.knime.database.model.DBColumnContainer;
import org.knime.database.model.DBSchema;
import org.knime.database.model.impl.DefaultDBSchema;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.session.DBSessionReference;

/**
 * Microsoft specific metadata reader for UCanAccess.
 *
 * @author Gal Rubinstein
 */
public class MSAccessDBMetadataReader extends DefaultDBMetadataReader {

    private static final String TABLE_TYPE = "TABLE";

    private static final String SCHEMA = "PUBLIC";

    private static final String SELECT_ALL_TABLE_FROM_IS = "SELECT TABLE_NAME FROM UCA_METADATA.TABLES";

    /**
     * Constructor for {@link MSAccessDBMetadataReader}.
     *
     * @param sessionReference the reference to the agent's session.
     */
    public MSAccessDBMetadataReader(final DBSessionReference sessionReference) {
        super(sessionReference);
    }

    @Override
    public List<DBSchema> getDBSchemas(final ExecutionMonitor exec) throws CanceledExecutionException, SQLException {
        final DefaultDBSchema sc = new DefaultDBSchema(SCHEMA, (e) -> {
            try (Connection connection = getConnectionProvider().getConnection(exec)) {
                //we need to fetch the meta data again to get the latest info
                final DatabaseMetaData metaData = connection.getMetaData();
                return getTablesAndViews(e, metaData, null, SCHEMA);
            }
        });
        return Collections.singletonList(sc);
    }

    @Deprecated
    @Override
    protected List<DBColumnContainer> getTablesAndViews(final ExecutionMonitor exec, final Connection connection,
        final String catalog, final String schema) throws SQLException, CanceledExecutionException {
        //As of UCanAccess 4.0.4, views are not supported
        final List<DBColumnContainer> tables = new ArrayList<>();
        try (Statement stm = connection.createStatement(); ResultSet rs = stm.executeQuery(SELECT_ALL_TABLE_FROM_IS)) {
            while (rs.next()) {
                final DefaultDBTable table = new DefaultDBTable(rs.getString(1), SCHEMA, null, TABLE_TYPE);
                table.setMetadataReader(this);
                tables.add(table);
            }
        }
        return tables;
    }
}
