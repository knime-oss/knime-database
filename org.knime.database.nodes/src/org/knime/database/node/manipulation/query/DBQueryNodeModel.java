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

import java.sql.SQLException;
import java.util.regex.Matcher;

import org.knime.base.util.flowvariable.FlowVariableProvider;
import org.knime.base.util.flowvariable.FlowVariableResolver;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.database.DBDataObject;
import org.knime.database.SQLQuery;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.datatype.mapping.DataTypeMappingDirection;
import org.knime.database.node.DBDataNodeModel;
import org.knime.database.node.datatype.mapping.SettingsModelDatabaseDataTypeMapping;
import org.knime.database.session.DBSession;

/**
 * The node model for Database Query node.
 *
 * @author Viktor Buria
 */
final class DBQueryNodeModel extends DBDataNodeModel implements FlowVariableProvider {

    /**
     * A node settings key for the output SQL query.
     */
    static final String CFG_SQL_STATEMENT = "sql_statement";

    /**
     * Default SQL editor's text.
     */
    public static final String DEFAULT_SQL_STATEMENT = "SELECT * FROM " + TABLE_PLACEHOLDER;

    private String m_query = DEFAULT_SQL_STATEMENT;

    private final SettingsModelDatabaseDataTypeMapping m_outputTypeMappingModel =
        new SettingsModelDatabaseDataTypeMapping("output_type_mapping", DataTypeMappingDirection.EXTERNAL_TO_KNIME);

    @Override
    protected DBDataObject configure(final DBSession session, final DBDataObject data) throws InvalidSettingsException {
        try {
            return createDBDataObject(new ExecutionMonitor(), session, data);
        } catch (CanceledExecutionException | SQLException e) {
            throw new InvalidSettingsException(e);
        }
    }

    @Override
    protected DBDataObject execute(final ExecutionContext exec, final DBSession session, final DBDataObject data)
        throws Exception {
        return createDBDataObject(exec, session, data);
    }

    private DBDataObject createDBDataObject(final ExecutionMonitor exec, final DBSession session,
        final DBDataObject data) throws CanceledExecutionException, InvalidSettingsException, SQLException {
        final SQLQuery newQuery = parseQuery(data.getQuery().getQuery());
        return session.getAgent(DBMetadataReader.class).getDBDataObject(exec, newQuery,
            m_outputTypeMappingModel.getDataTypeMappingConfiguration());
    }

    /**
     * Parses the given SQL query and resolves the table placeholder and variables.
     *
     * @param inputQuery query to be replaced from input port
     * @return a new query string
     */
    private SQLQuery parseQuery(final String inputQuery) {
        String query = m_query.trim().replaceAll(TABLE_PLACEHOLDER, "(" + Matcher.quoteReplacement(inputQuery) + ")");
        query = FlowVariableResolver.parse(query, this);
        return new SQLQuery(query.endsWith(";") ? query.substring(0, query.length() - 1) : query);
    }

    @Override
    protected void saveSettingsToInternal(final NodeSettingsWO settings) {
        settings.addString(CFG_SQL_STATEMENT, m_query);
        m_outputTypeMappingModel.saveSettingsTo(settings);
    }

    @Override
    protected void validateSettingsInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        final String query = settings.getString(CFG_SQL_STATEMENT);
        if (query != null && !query.contains(TABLE_PLACEHOLDER)) {
            throw new InvalidSettingsException(
                "Database view place holder (" + TABLE_PLACEHOLDER + ") must not be replaced.");
        }
        m_outputTypeMappingModel.validateSettings(settings);
    }

    @Override
    protected void loadValidatedSettingsFromInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_query = settings.getString(CFG_SQL_STATEMENT);
        m_outputTypeMappingModel.loadSettingsFrom(settings);
    }

}
