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
package org.knime.database.extension.mssql.agent;

import static java.sql.JDBCType.TIMESTAMP_WITH_TIMEZONE;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLType;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.agent.metadata.impl.DefaultDBMetadataReader;
import org.knime.database.model.DBSchema;
import org.knime.database.model.impl.DefaultDBSchema;
import org.knime.database.session.DBSession;
import org.knime.database.session.DBSessionReference;

/**
 * Microsoft SQL Server database metadata reader.
 *
 * @author Noemi Balassa
 */
public class MSSQLServerDBMetadataReader extends DefaultDBMetadataReader {

    private static final String TABLE_CATALOG = "TABLE_CATALOG";

    private static final String TABLE_SCHEM = "TABLE_SCHEM";

    /**
     * Numeric constant of microsoft.sql.Types.DATETIMEOFFSET (-155).
     *
     * @see <a href=
     *      "https://docs.microsoft.com/en-us/sql/connect/jdbc/reference/getcolumns-method-sqlserverdatabasemetadata">
     *      <code>getColumns</code> Method (<code>SQLServerDatabaseMetaData</code>)</a>
     */
    private static final int COLUMN_TYPE_DATETIMEOFFSET = -155;

    /**
     * Constructs an {@link MSSQLServerDBMetadataReader} object.
     *
     * @param sessionReference the reference to the agent's session.
     */
    public MSSQLServerDBMetadataReader(final DBSessionReference sessionReference) {
        super(sessionReference);
    }

    @Override
    protected List<DBSchema> getDBSchemasForCatalog(final ExecutionMonitor exec, final DatabaseMetaData dbMetaData,
        final String catalog) throws CanceledExecutionException, SQLException {
        if (isJTDSDriver(getSession())) {
            //jTDS does not support the geSchemas() method with arguments so we fetch all schemas and attach them to
            //each catalog empty schemas are anyway filtered in the UI so only the relevant once are shown
            //https://sourceforge.net/p/jtds/discussion/104389/thread/fba2b1f6/
            final List<String> schemaNames = new ArrayList<>();
            try (ResultSet rsSchemas = dbMetaData.getSchemas()) {
                while (rsSchemas.next()) {
                    final String catalogName = rsSchemas.getString(TABLE_CATALOG);
                    if (!rsSchemas.wasNull() && !catalogName.equalsIgnoreCase(catalog)) {
                        continue;
                    }
                    schemaNames.add(rsSchemas.getString(TABLE_SCHEM));
                }
            }
            //sort alphabetically
            Collections.sort(schemaNames);

            final List<DBSchema> schemas = new ArrayList<>(schemaNames.size());
            for (String schemaName : schemaNames) {
                schemas.add(new DefaultDBSchema(schemaName, (e) -> {
                    try (Connection connection = getConnectionProvider().getConnection(exec)) {
                        //we need to fetch the meta data again to get the latest info
                        final DatabaseMetaData metaData = connection.getMetaData();
                        return getTablesAndViews(e, metaData, catalog, schemaName);
                    }
                }));
            }
            return schemas;
        }
        return super.getDBSchemasForCatalog(exec, dbMetaData, catalog);
    }

    private static boolean isJTDSDriver(final DBSession session) {
        return session.getSessionInformation().getDriverDefinition().getDriverClass()
            .startsWith("net.sourceforge.jtds.jdbc.");
    }

    @Override
    protected SQLType getSqlType(final ExecutionMonitor exec, final int columnType, final String columnTypeName)
        throws CanceledExecutionException, SQLException {
        if (COLUMN_TYPE_DATETIMEOFFSET == columnType) {
            return TIMESTAMP_WITH_TIMEZONE;
        }
        return super.getSqlType(exec, columnType, columnTypeName);
    }

}
