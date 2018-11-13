/*
 * ------------------------------------------------------------------------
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
 * -------------------------------------------------------------------
 *
 */
package org.knime.database.node.manipulation.query;

import static org.knime.core.node.port.database.DatabaseQueryConnectionSettings.TABLE_PLACEHOLDER;

import java.util.regex.Matcher;

import org.knime.base.util.flowvariable.FlowVariableProvider;
import org.knime.base.util.flowvariable.FlowVariableResolver;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.database.DBDataObject;
import org.knime.database.SQLQuery;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.node.DBDataNodeModel;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.node.datatype.mapping.DataTypeMappingConfigurationData;

/**
 * The node model for Database Query node.
 *
 * @author Viktor Buria
 */
final class DBSQLQueryNodeModel extends DBDataNodeModel implements FlowVariableProvider {

    /**
     * A node settings key for the output SQL query.
     */
    static final String CFG_SQL_STATEMENT = "sql_statement";

    /**
     * Default SQL editor's text.
     */
    public static final String DEFAULT_SQL_STATEMENT = "SELECT * FROM " + TABLE_PLACEHOLDER;

    private String m_query = DEFAULT_SQL_STATEMENT;

    /**
     * Gets the default SQL statement with table alias.
     *
     * @param dialect the {@link DBSQLDialect} object
     * @return the default SQL statement with alias
     */
    public static String getDefaultSqlStatementWithAlias(final DBSQLDialect dialect) {
        return "SELECT * FROM " + dialect.asTable(TABLE_PLACEHOLDER, "table");
    }

    @Override
    protected DBDataObject createDataObject(final ExecutionMonitor exec, final DBSession session,
        final DBDataObject data, final DataTypeMappingConfigurationData externalToKnime) throws Exception {

        if (m_query.equals(DEFAULT_SQL_STATEMENT)) {
            m_query = getDefaultSqlStatementWithAlias(session.getDialect());
        }

        final SQLQuery newQuery = parseQuery(data.getQuery().getQuery());

        final DBTypeMappingService<?, ?> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());
        return session.getAgent(DBMetadataReader.class).getDBDataObject(exec, newQuery,
            externalToKnime.resolve(mappingService, DataTypeMappingDirection.EXTERNAL_TO_KNIME));
    }

    /**
     * Parses the given SQL query and resolves the table placeholder and variables.
     *
     * @param inputQuery query to be replaced from input port
     * @return a new query string
     */
    private SQLQuery parseQuery(final String inputQuery) {
        String query = m_query.trim().replaceAll(TABLE_PLACEHOLDER, "(" + Matcher.quoteReplacement(inputQuery) + "\n)");
        query = FlowVariableResolver.parse(query, this);
        return new SQLQuery(query.endsWith(";") ? query.substring(0, query.length() - 1) : query);
    }

    @Override
    protected void saveSettingsToInternal(final NodeSettingsWO settings) {
        settings.addString(CFG_SQL_STATEMENT, m_query);
    }

    @Override
    protected void validateSettingsInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        final String query = settings.getString(CFG_SQL_STATEMENT);
        if (query != null && !query.contains(TABLE_PLACEHOLDER)) {
            throw new InvalidSettingsException(
                "Database view place holder (" + TABLE_PLACEHOLDER + ") must not be replaced.");
        }
    }

    @Override
    protected void loadValidatedSettingsFromInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_query = settings.getString(CFG_SQL_STATEMENT);
    }

}
