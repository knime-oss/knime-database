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

package org.knime.database.extension.oracle.agent;

import static java.sql.JDBCType.BINARY;
import static java.sql.JDBCType.BLOB;
import static java.sql.JDBCType.BOOLEAN;
import static java.sql.JDBCType.DOUBLE;
import static java.sql.JDBCType.FLOAT;
import static java.sql.JDBCType.NUMERIC;
import static java.sql.JDBCType.OTHER;
import static java.sql.JDBCType.TIMESTAMP;
import static java.sql.JDBCType.TIMESTAMP_WITH_TIMEZONE;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.agent.metadata.impl.DefaultDBMetadataReader;
import org.knime.database.model.DBSchema;
import org.knime.database.model.impl.DefaultDBSchema;
import org.knime.database.session.DBSessionReference;

/**
 * Oracle database metadata reader.
 *
 * @author Viktor Buria
 */
public class OracleDBMetadataReader extends DefaultDBMetadataReader {

    private static final Set<String> IGNORED_ORACLE_SCHEMAS = new HashSet<>(Arrays.asList("APEX_040000",
        "APEX_PUBLIC_USER", "CTXSYS", "FLOWS_FILES", "MDSYS", "OUTLN", "SYS", "SYSTEM", "XDB", "XS$NULL"));

    /**
     * Constructs an {@link OracleDBMetadataReader} object.
     *
     * @param sessionReference the reference to the agent's session.
     */
    public OracleDBMetadataReader(final DBSessionReference sessionReference) {
        super(sessionReference);
    }

    @Override
    public List<DBSchema> getDBSchemas(final ExecutionMonitor exec) throws CanceledExecutionException, SQLException {
        List<String> schemaNames = new ArrayList<String>();
        try (Connection connection = getConnectionProvider().getConnection(exec)) {
            final DatabaseMetaData dbMetaData = connection.getMetaData();
            try (ResultSet rsSchemas = dbMetaData.getSchemas()) {
                while (rsSchemas.next()) {
                    final String schema = rsSchemas.getString("TABLE_SCHEM");
                    if (!IGNORED_ORACLE_SCHEMAS.contains(schema)) {
                        schemaNames.add(schema);
                    }
                }
            }
        }
        final List<DBSchema> schemas = new ArrayList<>();
        for (String schemaName : schemaNames) {
            schemas.add(new DefaultDBSchema(schemaName, (e) -> {
                try (Connection connection = getConnectionProvider().getConnection(exec)) {
                    //we need to fetch the meta data again to get the latest info
                    final DatabaseMetaData metaData = connection.getMetaData();
                    return getTablesAndViews(e, metaData, null, schemaName);
                }
            }));
        }
        return schemas;
    }

    @Override
    protected SQLType getSqlType(final ExecutionMonitor exec, final int columnType, final String columnTypeName)
        throws CanceledExecutionException, SQLException {
        /*OracleType specific types as of Oracle 19c not covered by the switch below
        CURSOR              -10
        FIXED_CHAR          999 Use this type when binding to a CHAR column in the where clause of a Select statement
        INTERVALDS          -104
        INTERVALYM          -103
        JAVA_STRUCT         2008
        OPAQUE              2007
        PLSQL_INDEX_TABLE   -14
        TIMESTAMPLTZ        -102
         */
        switch (columnType) {
            case -101: //TIMESTAMPTZ
                return TIMESTAMP_WITH_TIMEZONE;
            case -100: //TIMESTAMPNS deprecated since 9.2.0. Use OracleTypes.TIMESTAMP instead
                return TIMESTAMP;
            case -2: //RAW shares same value as BINARY as it is synonym
                return BINARY;
            case -13: //BFILE is a BLOB stored in an external file
                return BLOB;
            case 2: //NUMBER shares same value as NUMERIC as it is synonym
                return NUMERIC;
            case 100: //BINARY_FLOAT
                return FLOAT;
            case 101: //BINARY_DOUBLE
                return DOUBLE;
            case 252: //PLSQL_BOOLEAN binds BOOLEAN type for input/output parameters when executing a PLSQL procedure
                return BOOLEAN;
            case 2007: //OPAQUE An opaque type is one whose internal structure is not known to the database
                return OTHER;
            default:
                return super.getSqlType(exec, columnType, columnTypeName);
        }
    }
}
