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
 *   Sep 13, 2017 (Tobias): created
 *   July 12, 2018 (Gal Rubinstein): Modified
 */
package org.knime.database.node.utility.tableselector;

import static org.knime.core.node.port.database.DatabaseQueryConnectionSettings.TABLE_PLACEHOLDER;

import java.sql.SQLException;

import org.apache.commons.lang3.StringUtils;
import org.knime.base.util.flowvariable.FlowVariableProvider;
import org.knime.base.util.flowvariable.FlowVariableResolver;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.database.DBDataObject;
import org.knime.database.SQLQuery;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.node.DBNodeModel;
import org.knime.database.node.component.dbrowser.SettingsModelDBMetadata;
import org.knime.database.port.AbstractDBSessionPortObject;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.port.DBSessionPortObjectSpec;
import org.knime.database.session.DBSession;

/**
 * A node model for the <em>database table selector</em> node.
 *
 * @author Tobias Koetter, KNIME
 */
public class DBTableSelectorNodeModel extends DBNodeModel implements FlowVariableProvider {

    private static final String MESSAGE_NO_TABLE = "No table or view defined";

    private static final String MESSAGE_CANNT_REPLACE_TABLE_PLACEHOLDER =
        "Cann't replace the " + TABLE_PLACEHOLDER + " placeholder. Please select a database table above or remove the "
            + TABLE_PLACEHOLDER + " from the custom query.";

    private static final String MESSAGE_QUERY_MUST_BE_ENTERED = "If Custom Query is enabled a query must be entered.";

    /**
     * A node settings key for the custom SQL query.
     */
    public static final String CFG_SQL_STATEMENT = "sql_statement";

    /**
     * A node settings key for the output enabling custom query.
     */
    public static final String CFG_CUSTOM_QUERY_ENABLE = "custom_query";

    /**
     * Default SQL editor's text.
     */
    public static final String DEFAULT_SQL_STATEMENT = "SELECT * FROM " + TABLE_PLACEHOLDER;

    private final SettingsModelDBMetadata m_model = createModel();

    private String m_query = DEFAULT_SQL_STATEMENT;

    private boolean m_enableCustomQuery = false;

    /**
     * Creates settings model for a database schema and a table name.
     *
     * @return the {@link SettingsModelDBMetadata}
     */
    static SettingsModelDBMetadata createModel() {
        return new SettingsModelDBMetadata("dbTable");
    }

    /**
     * Constructs an {@link DBTableSelectorNodeModel}.
     */
    public DBTableSelectorNodeModel() {
        super(new PortType[]{DBSessionPortObject.TYPE}, new PortType[]{DBDataPortObject.TYPE});
    }

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {
        if (!m_enableCustomQuery && StringUtils.isBlank(m_model.getTable())) {
            throw new InvalidSettingsException(MESSAGE_NO_TABLE);
        }
        final DBSessionPortObjectSpec sessionSpec = (DBSessionPortObjectSpec)inSpecs[0];
        final DBSession session = sessionSpec.getDBSession();
        final DBDataObject data;
        try {
            data = createDBDataObject(new ExecutionMonitor(), session);
        } catch (CanceledExecutionException | SQLException e) {
            throw new InvalidSettingsException(e);
        }
        return new PortObjectSpec[]{new DBDataPortObjectSpec(session.getID(), data)};
    }

    private DBDataObject createDBDataObject(final ExecutionMonitor exec, final DBSession session)
        throws CanceledExecutionException, InvalidSettingsException, SQLException {
        final SQLQuery selectTableStatement = m_enableCustomQuery ? generateCustomQuery(session)
            : session.getDialect().dataManipulation().createSelectStatement(m_model.getSchema(), m_model.getTable());
        final DBDataObject data = session.getAgent(DBMetadataReader.class).getDBDataObject(exec, selectTableStatement);
        return data;
    }

    private SQLQuery generateCustomQuery(final DBSession session) throws InvalidSettingsException {
        String query = m_query;
        if (query.contains(TABLE_PLACEHOLDER)) {

            if (StringUtils.isBlank(m_model.getTable())) {
                throw new InvalidSettingsException(MESSAGE_CANNT_REPLACE_TABLE_PLACEHOLDER);

            } else {
                query = query.trim().replaceAll(TABLE_PLACEHOLDER,
                    session.getDialect().createFullName(m_model.getSchema(), m_model.getTable()));
            }
        }
        query = FlowVariableResolver.parse(query, this);
        return new SQLQuery(query.endsWith(";") ? query.substring(0, query.length() - 1) : query);
    }

    @Override
    protected PortObject[] execute(final PortObject[] inObjects, final ExecutionContext exec) throws Exception {
        final AbstractDBSessionPortObject sessionPortObject = (AbstractDBSessionPortObject)inObjects[0];
        final DBSession session = sessionPortObject.getDBSession();
        final DBDataObject data = createDBDataObject(exec, session);
        return new PortObject[]{new DBDataPortObject(session.getID(), data)};
    }

    @Override
    protected void saveSettingsToInternal(final NodeSettingsWO settings) {
        m_model.saveSettingsTo(settings);
        if (m_enableCustomQuery) {
            settings.addString(CFG_SQL_STATEMENT, m_query);
            settings.addBoolean(CFG_CUSTOM_QUERY_ENABLE, m_enableCustomQuery);
        }
    }

    @Override
    protected void validateSettingsInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_model.validateSettings(settings);
        final boolean enableCustomQuery = settings.getBoolean(CFG_CUSTOM_QUERY_ENABLE, false);
        if (enableCustomQuery) {
            final String query = settings.getString(CFG_SQL_STATEMENT);
            if (StringUtils.isBlank(query)) {
                throw new InvalidSettingsException(MESSAGE_QUERY_MUST_BE_ENTERED);
            }
        }
    }

    @Override
    protected void loadValidatedSettingsFromInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_model.loadSettingsFrom(settings);
        m_enableCustomQuery = settings.getBoolean(CFG_CUSTOM_QUERY_ENABLE, false);
        if (m_enableCustomQuery) {
            m_query = settings.getString(CFG_SQL_STATEMENT);
        }

    }

}
