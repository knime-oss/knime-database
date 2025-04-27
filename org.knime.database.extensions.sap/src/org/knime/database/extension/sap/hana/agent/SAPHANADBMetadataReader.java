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

package org.knime.database.extension.sap.hana.agent;

import static java.util.Objects.requireNonNull;
import static org.knime.database.agent.metadata.DBMetaDataHelper.createKNIMETableSpec;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLType;
import java.util.ArrayList;
import java.util.List;

import org.knime.core.data.DataTableSpec;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.database.DBDataObject;
import org.knime.database.DBTableSpec;
import org.knime.database.SQLQuery;
import org.knime.database.agent.metadata.impl.DefaultDBMetadataReader;
import org.knime.database.agent.metadata.impl.DefaultDBTableSpec;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.model.DBColumn;
import org.knime.database.model.DBColumnContainer;
import org.knime.database.model.DBTable;
import org.knime.database.model.impl.DefaultDBColumn;
import org.knime.database.session.DBSession;
import org.knime.database.session.DBSessionReference;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;

/**
 * Oracle database metadata reader.
 *
 * @author Viktor Buria
 */
public class SAPHANADBMetadataReader extends DefaultDBMetadataReader {

    /**
     * Constructs an {@link SAPHANADBMetadataReader} object.
     *
     * @param sessionReference the reference to the agent's session.
     */
    public SAPHANADBMetadataReader(final DBSessionReference sessionReference) {
        super(sessionReference);
    }

    @Override
    public DBDataObject getDBDataObject(final ExecutionMonitor exec, final DBColumnContainer container,
        final DataTypeMappingConfiguration<SQLType> externalToKnime)
        throws CanceledExecutionException, InvalidSettingsException, SQLException {
        final SQLQuery query = getSession().getDialect().dataManipulation().createSelectStatement(container);
        exec.checkCanceled();
        final DBTableSpec dbTableSpec = getDBTableSpecInternal(exec, container);
        exec.checkCanceled();
        final DataTableSpec knimeSpec = createKNIMETableSpec(dbTableSpec,
            externalToKnime.getProductionPathsFor(dbTableSpec.toExternalDataTableSpec()));
        return new DBDataObject(query, knimeSpec, dbTableSpec);
    }

    @Override
    public DBTableSpec getDBTableSpec(final ExecutionMonitor exec, final DBTable table)
        throws CanceledExecutionException, SQLException {
        return getDBTableSpecInternal(exec, table);
    }

    private DBTableSpec getDBTableSpecInternal(final ExecutionMonitor exec, final DBColumnContainer table)
        throws CanceledExecutionException, SQLException {
        requireNonNull(exec, "exec");
        final DBSession session = getSession();
        final DBSQLDialect dialect = session.getDialect();
        exec.checkCanceled();
        try (Connection connection = session.getConnectionProvider().getConnection(exec);) {
            final DatabaseMetaData meta = connection.getMetaData();
            final List<DBColumn> columns = new ArrayList<DBColumn>();
            try (ResultSet rs =
                meta.getColumns(table.getCatalogName(), table.getSchemaName(), table.getName(), null);) {
                while (rs.next()) {
                    final String columnName = rs.getString("COLUMN_NAME");
                    final String columnTypeName = rs.getString("TYPE_NAME");
                    final int columnType = rs.getInt("DATA_TYPE");
                    final SQLType sqlType = getSqlType(exec, columnType, columnTypeName);
                    String columnAlias = rs.getString("REMARKS");
                    if (rs.wasNull() || columnAlias.isBlank()) {
                        columnAlias = null;
                    }
                    exec.checkCanceled();
                    columns.add(new DefaultDBColumn(dialect.getUnqualifiedColumnName(columnName), columnAlias, sqlType,
                        columnTypeName));
                }
                return new DefaultDBTableSpec(columns.toArray(new DBColumn[0]));
            }
        }
    }
}
